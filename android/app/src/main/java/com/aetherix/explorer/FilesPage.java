package com.aetherix.explorer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class FilesPage {
    private static final int CHUNK = 256 * 1024;
    private static final long TRASH_LIMIT = 100 * 1024 * 1024;

    private final Activity activity;
    private final List<Location> locations = new ArrayList<Location>();
    private final Map<String, List<String>> histories = new HashMap<String, List<String>>();
    private final Map<String, List<String>> forwards = new HashMap<String, List<String>>();
    private final Map<String, Boolean> accessCache = new HashMap<String, Boolean>();
    private final List<Entry> entries = new ArrayList<Entry>();

    private LinearLayout rail;
    private LinearLayout breadcrumbs;
    private TextView pathText;
    private TextView statusText;
    private TextView clipboardText;
    private ListView list;
    private EntryAdapter adapter;
    private Button homeButton;
    private Button backButton;
    private Button upButton;
    private Button forwardButton;
    private Button refreshButton;
    private Button hiddenButton;
    private boolean showHidden;
    private LinearLayout actions;
    private LinearLayout actions2;
    private LinearLayout trashActions;
    private LinearLayout trashActions2;
    private boolean trashIndexError;
    private Location current;
    private String selected;
    private String selectedType;
    private int lastClickPosition = -1;
    private long lastClickTime = 0L;
    private Clipboard clipboard;
    private boolean busy;
    private long copyBytes;
    private long copyTotal;
    private int copyFiles;
    private int copyFileCount;
    private AlertDialog progressDialog;
    private ProgressBar progressBar;
    private TextView progressText;

    private FilesPage(Activity activity) {
        this.activity = activity;
        this.showHidden = activity.getSharedPreferences("sojourner_prefs", 0)
                .getBoolean("show_hidden", false);
    }

    static View build(Activity activity) {
        return new FilesPage(activity).buildView();
    }

    private View buildView() {
        loadLocations();
        for (int i = 0; i < locations.size(); i++) {
            if ("downloads".equals(locations.get(i).type)) {
                current = locations.get(i);
                break;
            }
        }
        if (current == null && !locations.isEmpty()) current = locations.get(0);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(Ui.BG);

        ScrollView railScroll = new ScrollView(activity);
        railScroll.setHorizontalScrollBarEnabled(false);
        railScroll.setVerticalScrollBarEnabled(false);
        railScroll.setBackground(Ui.card(activity, Ui.CARD, Ui.BORDER, 0));
        rail = new LinearLayout(activity);
        rail.setOrientation(LinearLayout.VERTICAL);
        railScroll.addView(rail, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        int railWidth = Ui.dp(activity, 78);
        root.addView(railScroll, new LinearLayout.LayoutParams(railWidth,
                LinearLayout.LayoutParams.MATCH_PARENT));
        renderRail();

        LinearLayout pane = new LinearLayout(activity);
        pane.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 12);
        pane.setPadding(pad, pad, pad, pad);
        root.addView(pane, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        pane.addView(Ui.text(activity, "File explorer", 18f, Ui.TEXT, Ui.sansBold()));
        TextView hint = Ui.text(activity, "Local storage on this device",
                10f, Ui.MUTED, Ui.sans());
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Ui.dp(activity, 1), 0, Ui.dp(activity, 6));
        pane.addView(hint);

        LinearLayout tools = new LinearLayout(activity);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(android.view.Gravity.CENTER_VERTICAL);
        homeButton = iconButton("⌂", "Home", new View.OnClickListener() {
            public void onClick(View view) { home(); }
        });
        backButton = iconButton("←", "Back", new View.OnClickListener() {
            public void onClick(View view) { back(); }
        });
        upButton = iconButton("↑", "Parent folder", new View.OnClickListener() {
            public void onClick(View view) { up(); }
        });
        forwardButton = iconButton("→", "Forward", new View.OnClickListener() {
            public void onClick(View view) { forward(); }
        });
        refreshButton = iconButton("⟳", "Refresh", new View.OnClickListener() {
            public void onClick(View view) { refresh(); }
        });
        tools.addView(homeButton);
        tools.addView(backButton);
        tools.addView(upButton);
        tools.addView(forwardButton);
        tools.addView(refreshButton);
        pane.addView(tools);

        HorizontalScrollView crumbScroll = new HorizontalScrollView(activity);
        crumbScroll.setHorizontalScrollBarEnabled(false);
        breadcrumbs = new LinearLayout(activity);
        breadcrumbs.setOrientation(LinearLayout.HORIZONTAL);
        breadcrumbs.setGravity(android.view.Gravity.CENTER_VERTICAL);
        crumbScroll.addView(breadcrumbs);
        pane.addView(crumbScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 34)));

        LinearLayout pathRow = new LinearLayout(activity);
        pathRow.setOrientation(LinearLayout.HORIZONTAL);
        pathRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        pathText = Ui.text(activity, "", 10.5f, Ui.FAINT, Ui.mono());
        pathText.setSingleLine(true);
        pathText.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        pathText.setPadding(0, 0, 0, Ui.dp(activity, 6));
        pathRow.addView(pathText, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        hiddenButton = Ui.button(activity, "Hidden: off", Ui.KIND_SECONDARY, Ui.TEAL, true);
        hiddenButton.setTextSize(10.5f);
        hiddenButton.setSingleLine(true);
        hiddenButton.setContentDescription("Toggle hidden files");
        hiddenButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                showHidden = !showHidden;
                activity.getSharedPreferences("sojourner_prefs", 0).edit()
                        .putBoolean("show_hidden", showHidden).apply();
                updateHiddenButton();
                refresh();
            }
        });
        LinearLayout hiddenParams = new LinearLayout(activity);
        hiddenParams.addView(hiddenButton, new LinearLayout.LayoutParams(
                Ui.dp(activity, 92), Ui.dp(activity, 30)));
        pathRow.addView(hiddenParams, new LinearLayout.LayoutParams(
                Ui.dp(activity, 92), Ui.dp(activity, 30)));
        pane.addView(pathRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        list = new ListView(activity);
        list.setDividerHeight(0);
        list.setBackgroundColor(Ui.CARD);
        list.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        adapter = new EntryAdapter(entries);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Entry entry = entries.get(position);
                long now = System.currentTimeMillis();
                boolean doubleTap = position == lastClickPosition
                        && now - lastClickTime < 500L
                        && entry.path.equals(selected);
                lastClickPosition = position;
                lastClickTime = now;
                if (doubleTap && !isTrash()) {
                    openSelected();
                    return;
                }
                selected = entry.path;
                selectedType = entry.type;
                adapter.notifyDataSetChanged();
                setStatus("Selected: " + entry.name);
            }
        });
        pane.addView(list);

        clipboardText = Ui.text(activity, "Clipboard: empty", 10.5f, Ui.MUTED, Ui.sans());
        clipboardText.setPadding(0, Ui.dp(activity, 6), 0, Ui.dp(activity, 6));
        pane.addView(clipboardText);

        actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.addView(actionButton("Open", Ui.KIND_SECONDARY, new View.OnClickListener() {
            public void onClick(View view) { openSelected(); }
        }, "Open selected folder"));
        actions.addView(actionButton("Copy", Ui.KIND_PRIMARY, new View.OnClickListener() {
            public void onClick(View view) { copySelected(); }
        }, "Copy selected item"));
        actions.addView(actionButton("Paste", Ui.KIND_PRIMARY, new View.OnClickListener() {
            public void onClick(View view) { pasteClipboard(); }
        }, "Paste clipboard here"));
        pane.addView(actions);

        actions2 = new LinearLayout(activity);
        actions2.setOrientation(LinearLayout.HORIZONTAL);
        actions2.addView(actionButton("New folder", Ui.KIND_SECONDARY,
                new View.OnClickListener() {
                    public void onClick(View view) { newFolder(); }
                }, "New folder"));
        actions2.addView(actionButton("Delete", Ui.KIND_DANGER, new View.OnClickListener() {
            public void onClick(View view) { deleteSelected(); }
        }, "Delete selected item"));
        actions2.addView(actionButton("Details", Ui.KIND_MUTED, new View.OnClickListener() {
            public void onClick(View view) { showDetails(); }
        }, "Show details"));
        pane.addView(actions2);

        trashActions = new LinearLayout(activity);
        trashActions.setOrientation(LinearLayout.HORIZONTAL);
        trashActions.addView(actionButton("Restore", Ui.KIND_SECONDARY,
                new View.OnClickListener() {
                    public void onClick(View view) { restoreSelected(); }
                }, "Restore selected item"));
        trashActions.addView(actionButton("Delete forever", Ui.KIND_DANGER,
                new View.OnClickListener() {
                    public void onClick(View view) { deleteForeverSelected(); }
                }, "Delete selected item permanently"));
        trashActions.addView(actionButton("Empty Trash", Ui.KIND_DANGER,
                new View.OnClickListener() {
                    public void onClick(View view) { emptyTrash(); }
                }, "Empty Trash"));
        pane.addView(trashActions);

        trashActions2 = new LinearLayout(activity);
        trashActions2.setOrientation(LinearLayout.HORIZONTAL);
        trashActions2.addView(actionButton("Details", Ui.KIND_MUTED,
                new View.OnClickListener() {
                    public void onClick(View view) { showDetails(); }
                }, "Show details"));
        pane.addView(trashActions2);

        statusText = Ui.text(activity, "", 11f, Ui.MUTED, Ui.sans());
        statusText.setPadding(0, Ui.dp(activity, 6), 0, 0);
        pane.addView(statusText);

        updateHiddenButton();
        refresh();
        return root;
    }

    private void updateHiddenButton() {
        hiddenButton.setText(showHidden ? "Hidden: on" : "Hidden: off");
        hiddenButton.setTextColor(showHidden ? Ui.TEAL : Ui.FAINT);
    }

    private Button iconButton(String glyph, String description, View.OnClickListener listener) {
        Button button = Ui.button(activity, glyph, Ui.KIND_SECONDARY, Ui.TEAL, true);
        button.setTextSize(16f);
        button.setSingleLine(true);
        button.setContentDescription(description);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                Ui.dp(activity, 44), Ui.dp(activity, 38));
        params.rightMargin = Ui.dp(activity, 4);
        button.setLayoutParams(params);
        return button;
    }

    private Button actionButton(String label, int kind, View.OnClickListener listener,
                                String description) {
        Button button = Ui.button(activity, label, kind, Ui.TEAL, true);
        button.setSingleLine(true);
        button.setTextSize(11.5f);
        button.setContentDescription(description);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                Ui.dp(activity, 38), 1f);
        params.rightMargin = Ui.dp(activity, 3);
        button.setLayoutParams(params);
        return button;
    }

    private void loadLocations() {
        locations.clear();
        String removable = removableStorage();
        if (removable != null) {
            locations.add(new Location("sdcard", removable, "SDCARD", removable,
                    R.drawable.ic_folder));
        }
        locations.add(new Location("main", "", "MainStorage", "/", R.drawable.ic_home));
        locations.add(new Location("downloads", "", "Downloads",
                downloadPath(), R.drawable.ic_folder));
        locations.add(new Location("images", "", "Images", imagePath(),
                R.drawable.ic_camera));
        locations.add(new Location("trash", "", "Recycle Bin", trashRoot(),
                android.R.drawable.ic_menu_delete));
    }

    private String removableStorage() {
        File storage = new File("/storage");
        File[] children = storage.listFiles();
        if (children == null) return null;
        for (int i = 0; i < children.length; i++) {
            String name = children[i].getName();
            if (!children[i].isDirectory() || name.equalsIgnoreCase("emulated")
                    || name.equalsIgnoreCase("self")) continue;
            if (children[i].canRead()) return children[i].getAbsolutePath();
        }
        return null;
    }

    private String downloadPath() {
        File shared = Environment.getExternalStorageDirectory();
        return new File(shared, "Download").getAbsolutePath();
    }

    private String imagePath() {
        File shared = Environment.getExternalStorageDirectory();
        return new File(shared, "DCIM").getAbsolutePath();
    }

    private String trashRoot() {
        File root = new File("/sdcard/Android/.Trash/com.aetherix.explorer");
        if (!root.isDirectory()) root.mkdirs();
        return root.getAbsolutePath();
    }

    private File trashIndexFile() {
        return new File(trashRoot(), "index.tsv");
    }

    private List<TrashIndex.TrashRecord> loadTrashRecords() throws Exception {
        return TrashIndex.read(trashIndexFile());
    }

    private void saveTrashRecords(List<TrashIndex.TrashRecord> records) throws Exception {
        TrashIndex.write(trashIndexFile(), records);
    }

    private TrashIndex.TrashRecord findTrashRecord(String id) {
        try {
            List<TrashIndex.TrashRecord> records = loadTrashRecords();
            for (int i = 0; i < records.size(); i++) {
                if (id.equals(records.get(i).id)) return records.get(i);
            }
        } catch (Exception failure) {
            trashIndexError = true;
        }
        return null;
    }

    private boolean trashIndexWritable() {
        if (trashIndexError) return false;
        if (!FileOps.canWriteDirectory(new File(trashRoot()))
                || (trashIndexFile().exists() && !trashIndexFile().canWrite())) {
            trashIndexError = true;
            Toast.makeText(activity, "Trash index is not writable", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private boolean isTrash() {
        return current != null && "trash".equals(current.type);
    }

    private void renderRail() {
        rail.removeAllViews();
        for (int i = 0; i < locations.size(); i++) {
            final Location location = locations.get(i);
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(android.view.Gravity.CENTER);
            int pad = Ui.dp(activity, 8);
            item.setPadding(pad, pad, pad, pad);
            if (current != null && location.key().equals(current.key())) {
                item.setBackground(Ui.card(activity, Ui.CARD_DEEP, Ui.TEAL, 10));
            }
            ImageView icon = Ui.icon(activity, location.icon, Ui.TEAL, 20);
            TextView label = Ui.text(activity, location.label, 10f, Ui.TEXT, Ui.sansMedium());
            label.setMaxLines(2);
            label.setGravity(android.view.Gravity.CENTER);
            item.addView(icon);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    current = location;
                    selected = null;
                    selectedType = null;
                    renderRail();
                    refresh();
                }
            });
            rail.addView(item);
        }
    }

    private String path() {
        return current == null ? "/" : current.path;
    }

    private List<String> history() {
        String key = current == null ? "none" : current.key();
        List<String> stack = histories.get(key);
        if (stack == null) {
            stack = new ArrayList<String>();
            histories.put(key, stack);
        }
        return stack;
    }

    private List<String> forwards() {
        String key = current == null ? "none" : current.key();
        List<String> stack = forwards.get(key);
        if (stack == null) {
            stack = new ArrayList<String>();
            forwards.put(key, stack);
        }
        return stack;
    }

    private void navigate(String target, boolean remember) {
        if (remember && current != null && !target.equals(current.path)) {
            history().add(current.path);
            forwards().clear();
        }
        current.path = target;
        selected = null;
        selectedType = null;
    }

    private void back() {
        List<String> stack = history();
        if (stack.isEmpty()) return;
        forwards().add(current.path);
        current.path = stack.remove(stack.size() - 1);
        selected = null;
        selectedType = null;
        refresh();
    }

    private void forward() {
        List<String> stack = forwards();
        if (stack.isEmpty()) return;
        history().add(current.path);
        current.path = stack.remove(stack.size() - 1);
        selected = null;
        selectedType = null;
        refresh();
    }

    private void up() {
        File parent = new File(path()).getParentFile();
        if (parent != null) {
            navigate(parent.getAbsolutePath(), true);
            refresh();
        }
    }

    private void home() {
        if (current == null) return;
        navigate(current.defaultPath, true);
        refresh();
    }

    private void openSelected() {
        if (selected == null) {
            Toast.makeText(activity, "Select an item first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isTrash()) {
            Toast.makeText(activity, "Restore it first", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("dir".equals(selectedType)) {
            if (!canOpen(current, selected)) {
                Toast.makeText(activity, "This folder cannot be opened", Toast.LENGTH_SHORT).show();
                return;
            }
            navigate(selected, true);
            refresh();
        } else {
            viewSelected();
        }
    }

    private void viewSelected() {
        if (selected == null) {
            Toast.makeText(activity, "Select a file first", Toast.LENGTH_SHORT).show();
            return;
        }
        File file = new File(selected);
        if (!file.isFile()) {
            Toast.makeText(activity, "Select a file first", Toast.LENGTH_SHORT).show();
            return;
        }
        String encoded = Uri.encode(file.getAbsolutePath(), "/");
        Uri uri = Uri.parse("content://" + SojournerFileProvider.AUTHORITY + encoded);
        String extension = extensionOf(file.getName()).replace(".", "");
        String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        if (type == null) type = "*/*";
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, type);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (intent.resolveActivity(activity.getPackageManager()) == null) {
            Toast.makeText(activity, "No app can open this file", Toast.LENGTH_SHORT).show();
            return;
        }
        activity.startActivity(intent);
    }

    private void refreshNavButtons() {
        history();
        forwards();
        backButton.setEnabled(!history().isEmpty());
        forwardButton.setEnabled(!forwards().isEmpty());
        backButton.setAlpha(backButton.isEnabled() ? 1f : 0.4f);
        forwardButton.setAlpha(forwardButton.isEnabled() ? 1f : 0.4f);
        File parent = new File(path()).getParentFile();
        upButton.setEnabled(parent != null && canOpen(current, parent.getAbsolutePath()));
        homeButton.setEnabled(current != null && canOpen(current, current.defaultPath));
        upButton.setAlpha(upButton.isEnabled() ? 1f : 0.4f);
        homeButton.setAlpha(homeButton.isEnabled() ? 1f : 0.4f);
    }

    private void refresh() {
        if (current == null) {
            entries.clear();
            adapter.notifyDataSetChanged();
            return;
        }
        selected = null;
        selectedType = null;
        lastClickPosition = -1;
        entries.clear();
        accessCache.clear();
        trashIndexError = false;
        entries.addAll(listEntries(current, current.path, showHidden));
        actions.setVisibility(isTrash() ? View.GONE : View.VISIBLE);
        actions2.setVisibility(isTrash() ? View.GONE : View.VISIBLE);
        trashActions.setVisibility(isTrash() ? View.VISIBLE : View.GONE);
        trashActions2.setVisibility(isTrash() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        pathText.setText(current.label + "  ·  " + current.path);
        renderBreadcrumbs();
        renderRail();
        refreshNavButtons();
        updateClipboardText();
    }

    private List<Entry> listEntries(Location location, String directoryPath, boolean includeHidden) {
        List<Entry> out = new ArrayList<Entry>();
        if (location == null) return out;
        if ("trash".equals(location.type)) {
            try {
                List<TrashIndex.TrashRecord> records = loadTrashRecords();
                for (int i = 0; i < records.size(); i++) {
                    TrashIndex.TrashRecord record = records.get(i);
                    Entry entry = new Entry(record.name, record.id, record.type,
                            record.size, record.trashedAt);
                    entry.meta = "was: " + record.originalPath;
                    out.add(entry);
                }
            } catch (Exception failure) {
                trashIndexError = true;
                out.add(new Entry("Trash index is unreadable", "", "other", 0, 0));
            }
            return out;
        }
        File directory = new File(directoryPath);
        File[] children = directory.listFiles();
        if (children == null) {
            out.add(new Entry("Cannot list this folder; check All-files access",
                    "", "other", 0, 0));
            return out;
        }
        Arrays.sort(children, new Comparator<File>() {
            public int compare(File a, File b) {
                boolean aDir = "dir".equals(FileOps.entryType(a));
                boolean bDir = "dir".equals(FileOps.entryType(b));
                if (aDir != bDir) return aDir ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            if (!includeHidden && child.getName().startsWith(".")) continue;
            String type = FileOps.entryType(child);
            out.add(new Entry(child.getName(), child.getAbsolutePath(),
                    type, child.length(), child.lastModified()));
        }
        return out;
    }

    private boolean canOpen(Location location, String directoryPath) {
        if (location == null || directoryPath == null) return false;
        String cacheKey = location.key() + ":" + directoryPath;
        Boolean cached = accessCache.get(cacheKey);
        if (cached != null) return cached.booleanValue();
        File directory = new File(directoryPath);
        boolean openable = !FileOps.isSymbolicLink(directoryPath)
                && directory.isDirectory() && directory.canRead()
                && directory.listFiles() != null;
        accessCache.put(cacheKey, Boolean.valueOf(openable));
        return openable;
    }

    private void renderBreadcrumbs() {
        breadcrumbs.removeAllViews();
        if ("/".equals(path())) {
            breadcrumbs.addView(crumb("/", "/"));
            return;
        }
        String[] parts = path().split("/");
        StringBuilder built = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.length() == 0) {
                if (i == 0) breadcrumbs.addView(crumb("/", "/"));
                continue;
            }
            built.append("/").append(part);
            final String target = built.toString();
            if (i > 1) breadcrumbs.addView(Ui.text(activity, "›", 11f, Ui.FAINT, Ui.sans()));
            breadcrumbs.addView(crumb(part, target));
        }
    }

    private Button crumb(String label, final String target) {
        final Location location = current;
        boolean openable = canOpen(location, target);
        Button button = Ui.button(activity, label,
                openable ? Ui.KIND_SECONDARY : Ui.KIND_DANGER,
                openable ? Ui.TEAL : Ui.RED, true);
        button.setTextSize(11.5f);
        button.setSingleLine(true);
        button.setEnabled(openable);
        button.setAlpha(1f);
        if (openable) {
            button.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    navigate(target, true);
                    refresh();
                }
            });
        }
        return button;
    }

    private void copySelected() {
        if (isTrash()) {
            Toast.makeText(activity, "Restore items before copying them", Toast.LENGTH_SHORT).show();
            return;
        }
        if (selected == null || (!"file".equals(selectedType) && !"dir".equals(selectedType))) {
            Toast.makeText(activity, "Select a file or folder first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!exists(current, selected)) {
            Toast.makeText(activity, "That item no longer exists", Toast.LENGTH_SHORT).show();
            return;
        }
        clipboard = new Clipboard(current, selected,
                new File(selected).getName(), selectedType);
        updateClipboardText();
        setStatus("Copied " + clipboard.name + " to clipboard");
    }

    private void pasteClipboard() {
        if (isTrash()) {
            Toast.makeText(activity, "Cannot paste into Trash", Toast.LENGTH_SHORT).show();
            return;
        }
        if (clipboard == null) {
            Toast.makeText(activity, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        if (current == null) return;
        final Location source = clipboard.location;
        final String from = clipboard.path;
        final Location target = current;
        final String toPath = join(target.path, clipboard.name);
        final String type = clipboard.type;
        if (!exists(target, toPath)) {
            startPaste(source, from, target, toPath, type, clipboard.name);
            return;
        }
        String message = "dir".equals(type)
                ? "A folder named " + clipboard.name + " already exists here.\n\n"
                        + "Rename creates a new folder. Replace merges and overwrites matching files."
                : "A file named " + clipboard.name + " already exists here.\n\n"
                        + "Rename creates a copy under a new name. Replace overwrites it.";
        new AlertDialog.Builder(activity).setTitle("Name already exists")
                .setMessage(message)
                .setCancelable(false)
                .setItems(new CharSequence[] { "Rename", "Replace", "Skip", "Cancel" },
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                if (which == 0) {
                                    String name = uniqueName(target, target.path, clipboard.name);
                                    startPaste(source, from, target,
                                            join(target.path, name), type, name);
                                } else if (which == 1) {
                                    startPaste(source, from, target, toPath, type, clipboard.name);
                                } else if (which == 2) {
                                    setStatus("Skipped " + clipboard.name);
                                } else {
                                    setStatus("Paste cancelled");
                                }
                            }
                        })
                .show();
    }

    private String uniqueName(Location location, String directory, String original) {
        int dot = original.lastIndexOf('.');
        String base = dot > 0 ? original.substring(0, dot) : original;
        String extension = dot > 0 ? original.substring(dot) : "";
        for (int i = 2; i < 1000; i++) {
            String candidate = base + " (" + i + ")" + extension;
            if (!exists(location, join(directory, candidate))) return candidate;
        }
        return base + " (" + System.currentTimeMillis() + ")" + extension;
    }

    private int countTransferFiles(Location location, String path, String type) {
        if (!"dir".equals(type)) return 1;
        List<Entry> children = listEntries(location, path, true);
        int count = 0;
        for (int i = 0; i < children.size(); i++) {
            Entry child = children.get(i);
            if (child.path.length() == 0 || "other".equals(child.type)
                    || "link".equals(child.type)) continue;
            if ("dir".equals(child.type)) {
                count += countTransferFiles(location, child.path, child.type);
            } else {
                count++;
            }
        }
        return count;
    }

    private void startPaste(final Location source, final String from,
                            final Location target, final String toPath, final String type,
                            final String displayName) {
        copyBytes = 0L;
        copyFiles = 0;
        copyFileCount = countTransferFiles(source, from, type);
        try {
            copyTotal = "dir".equals(type)
                    ? FileOps.directorySize(new File(from))
                    : new File(from).length();
        } catch (Exception failure) {
            copyTotal = 0L;
        }
        runTransfer("Copying " + displayName, new Runnable() {
            public void run() {
                try {
                    if ("dir".equals(type)) {
                        copyTree(source, from, target, toPath);
                    } else {
                        transfer(source, from, target, toPath);
                    }
                    finish("Copied " + displayName + " to " + target.label);
                } catch (final Exception failure) {
                    fail(failure);
                }
            }
        });
    }

    private boolean exists(Location location, String path) {
        return new File(path).exists();
    }

    private void copyTree(Location source, String fromDir, Location target, String toDir)
            throws Exception {
        if (FileOps.isInside(toDir, fromDir)) {
            throw new Exception("cannot copy a folder into itself");
        }
        ensureDirectory(target, toDir);
        List<Entry> children = listEntries(source, fromDir, true);
        if (children.size() == 1 && children.get(0).path.length() == 0) {
            throw new Exception("cannot list folder " + fromDir);
        }
        for (int i = 0; i < children.size(); i++) {
            Entry child = children.get(i);
            if (child.path.length() == 0 || "other".equals(child.type)
                    || "link".equals(child.type)) continue;
            String destination = join(toDir, child.name);
            if ("dir".equals(child.type)) {
                copyTree(source, child.path, target, destination);
            } else {
                transfer(source, child.path, target, destination);
            }
        }
    }

    private void ensureDirectory(Location location, String path) throws Exception {
        File directory = new File(path);
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new Exception("could not create " + path);
        }
    }

    private void transfer(Location source, String from, Location target, String to)
            throws Exception {
        if (FileOps.isSame(from, to)) {
            throw new Exception("source and destination are the same file");
        }
        byte[] buffer = new byte[CHUNK];
        long offset = 0L;
        long total = sizeOf(source, from);
        boolean first = true;
        while (true) {
            byte[] data = readChunk(source, from, offset, buffer.length);
            if (data == null || data.length == 0) break;
            writeChunk(target, to, data, offset, first);
            offset += data.length;
            copyBytes += data.length;
            first = false;
            progress(copyBytes, copyTotal);
            if (data.length < buffer.length) break;
        }
        if (first) writeChunk(target, to, new byte[0], 0, true);
        copyFiles++;
        progress(copyBytes, copyTotal);
    }

    private long sizeOf(Location location, String path) throws Exception {
        return new File(path).length();
    }

    private byte[] readChunk(Location location, String path, long offset, int length)
            throws Exception {
        RandomAccessFile in = new RandomAccessFile(path, "r");
        try {
            in.seek(offset);
            byte[] data = new byte[length];
            int count = in.read(data);
            return count <= 0 ? new byte[0] : Arrays.copyOf(data, count);
        } finally {
            in.close();
        }
    }

    private void writeChunk(Location location, String path, byte[] data, long offset,
                            boolean truncate) throws Exception {
        RandomAccessFile out = new RandomAccessFile(path, "rw");
        try {
            if (truncate) out.setLength(0L);
            out.seek(truncate ? 0L : out.length());
            out.write(data);
        } finally {
            out.close();
        }
    }

    private boolean protectedPath(String target) {
        try {
            String canonical = FileOps.canonical(target);
            String[] roots = {
                    "/", "/sdcard", "/storage", "/storage/emulated", "/storage/emulated/0",
                    Environment.getExternalStorageDirectory().getAbsolutePath()
            };
            for (int i = 0; i < roots.length; i++) {
                if (canonical.equals(FileOps.canonical(roots[i]))) return true;
            }
            for (int i = 0; i < locations.size(); i++) {
                if (canonical.equals(FileOps.canonical(locations.get(i).defaultPath))) return true;
            }
            return false;
        } catch (Exception failure) {
            return true;
        }
    }

    private void deleteLocal(File file) throws Exception {
        boolean symbolic = java.nio.file.Files.isSymbolicLink(file.toPath());
        if (!symbolic && file.isDirectory() && !file.isFile()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (int i = 0; i < children.length; i++) deleteLocal(children[i]);
            }
        }
        if (!file.delete()) throw new Exception("could not delete " + file.getAbsolutePath());
    }

    private void confirmTrashTarget(final String target, final boolean directory) {
        File source = new File(target);
        long size;
        try {
            size = FileOps.directorySize(source);
        } catch (Exception failure) {
            size = source.length();
        }
        boolean crossVolume = !sameStore(source.getParentFile(), new File(trashRoot()));
        if (size > TRASH_LIMIT || crossVolume) {
            new AlertDialog.Builder(activity).setTitle("Permanent delete?")
                    .setMessage(target + "\n\nThis item is too large for Trash or is on a "
                            + "different volume. Deleting it now is permanent.")
                    .setCancelable(false)
                    .setPositiveButton("Delete forever",
                            new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface dialog, int which) {
                                    try {
                                        deleteLocal(new File(target));
                                        refresh();
                                        setStatus("Deleted " + target);
                                    } catch (Exception failure) {
                                        setStatus("Delete failed: " + failure.getMessage());
                                    }
                                }
                            })
                    .setNegativeButton("Cancel", null).show();
            return;
        }
        try {
            moveToTrash(target, directory);
            refresh();
            setStatus("Moved to Trash: " + target);
        } catch (Exception failure) {
            setStatus("Move to Trash failed: " + failure.getMessage());
        }
    }

    private boolean sameStore(File left, File right) {
        if (left == null || right == null) return false;
        try {
            java.nio.file.FileStore a = java.nio.file.Files.getFileStore(left.toPath());
            java.nio.file.FileStore b = java.nio.file.Files.getFileStore(right.toPath());
            return a.name().equals(b.name());
        } catch (Exception failure) {
            return false;
        }
    }

    private void moveToTrash(String path, boolean directory) throws Exception {
        if (trashIndexError || !trashIndexWritable()) {
            throw new Exception("trash index is unreadable or unwritable");
        }
        File source = new File(path);
        List<TrashIndex.TrashRecord> records = loadTrashRecords();
        String id = UUID.randomUUID().toString();
        String name = source.getName();
        String type = directory ? "dir" : "file";
        String destinationName = directory ? id : id + extensionOf(name);
        File destination = new File(trashRoot(), destinationName);
        TrashIndex.TrashRecord record = new TrashIndex.TrashRecord(id, name, type,
                source.getAbsolutePath(), System.currentTimeMillis(),
                FileOps.directorySize(source), storeName(source));
        records.add(record);
        saveTrashRecords(records);
        try {
            java.nio.file.Files.move(source.toPath(), destination.toPath());
        } catch (Exception failure) {
            records.remove(record);
            saveTrashRecords(records);
            throw failure;
        }
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(dot) : "";
    }

    private String storeName(File file) {
        try {
            return java.nio.file.Files.getFileStore(file.toPath()).name();
        } catch (Exception failure) {
            return "unknown";
        }
    }

    private File trashedFile(TrashIndex.TrashRecord record) {
        File direct = new File(trashRoot(), record.id);
        if (direct.exists()) return direct;
        File[] children = new File(trashRoot()).listFiles();
        if (children == null) return null;
        for (int i = 0; i < children.length; i++) {
            if (children[i].getName().startsWith(record.id)) return children[i];
        }
        return null;
    }

    private void restoreSelected() {
        if (selected == null || trashIndexError) {
            Toast.makeText(activity, "Trash index is unreadable", Toast.LENGTH_SHORT).show();
            return;
        }
        TrashIndex.TrashRecord record = findTrashRecord(selected);
        if (record == null) return;
        File source = trashedFile(record);
        if (source == null) {
            Toast.makeText(activity, "Trashed item is missing", Toast.LENGTH_SHORT).show();
            return;
        }
        final TrashIndex.TrashRecord pending = record;
        final File pendingSource = source;
        String destinationPath = record.originalPath;
        if (new File(destinationPath).exists()) {
            String parent = new File(destinationPath).getParent();
            if (parent == null) parent = "/";
            String name = uniqueName(current, parent, record.name);
            showRestoreConflict(pending, pendingSource, destinationPath, name);
            return;
        }
        performRestore(pending, pendingSource, destinationPath, record.name);
    }

    private void showRestoreConflict(final TrashIndex.TrashRecord record, final File source,
                                     final String destination, final String renamed) {
        new AlertDialog.Builder(activity).setTitle("Restore conflict")
                .setMessage("An item already exists at the original location.\n\n"
                        + destination + "\n\nChoose how to restore " + record.name + ".")
                .setCancelable(false)
                .setItems(new CharSequence[] { "Rename", "Replace", "Skip", "Cancel" },
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                if (which == 0) {
                                    String parent = new File(destination).getParent();
                                    if (parent == null) parent = "/";
                                    String target = join(parent, renamed);
                                    performRestore(record, source, target, renamed);
                                } else if (which == 1) {
                                    performRestore(record, source, destination, record.name);
                                } else if (which == 2) {
                                    setStatus("Skipped " + record.name);
                                } else {
                                    setStatus("Restore cancelled");
                                }
                            }
                        })
                .show();
    }

    private void performRestore(final TrashIndex.TrashRecord record, final File source,
                                final String destination, final String displayName) {
        if (!trashIndexWritable()) return;
        try {
            File target = new File(destination);
            File parent = target.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new Exception("could not create " + parent.getAbsolutePath());
            }
            if (target.exists()) deleteLocal(target);
            java.nio.file.Files.move(source.toPath(), target.toPath());
            List<TrashIndex.TrashRecord> records = loadTrashRecords();
            for (int i = records.size() - 1; i >= 0; i--) {
                if (record.id.equals(records.get(i).id)) records.remove(i);
            }
            saveTrashRecords(records);
            refresh();
            setStatus("Restored " + displayName);
        } catch (Exception failure) {
            setStatus("Restore failed: " + failure.getMessage());
        }
    }

    private void deleteForeverSelected() {
        if (selected == null || trashIndexError) return;
        final TrashIndex.TrashRecord record = findTrashRecord(selected);
        if (record == null) return;
        new AlertDialog.Builder(activity).setTitle("Delete forever?")
                .setMessage(record.name + "\n\nThis cannot be undone.")
                .setCancelable(false)
                .setPositiveButton("Delete forever",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                try {
                                    if (!trashIndexWritable()) return;
                                    File source = trashedFile(record);
                                    if (source != null) deleteLocal(source);
                                    List<TrashIndex.TrashRecord> records = loadTrashRecords();
                                    for (int i = records.size() - 1; i >= 0; i--) {
                                        if (record.id.equals(records.get(i).id)) records.remove(i);
                                    }
                                    saveTrashRecords(records);
                                    refresh();
                                    setStatus("Deleted " + record.name);
                                } catch (Exception failure) {
                                    setStatus("Delete failed: " + failure.getMessage());
                                }
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private void emptyTrash() {
        if (trashIndexError) {
            Toast.makeText(activity, "Trash index is unreadable", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!trashIndexWritable()) return;
        try {
            final List<TrashIndex.TrashRecord> records = loadTrashRecords();
            long total = 0L;
            for (int i = 0; i < records.size(); i++) total += records.get(i).size;
            new AlertDialog.Builder(activity).setTitle("Empty Trash?")
                    .setMessage(records.size() + " item(s), " + formatSize(total)
                            + ".\n\nAll items in Trash will be permanently deleted.")
                    .setCancelable(false)
                    .setPositiveButton("Empty Trash",
                            new android.content.DialogInterface.OnClickListener() {
                                public void onClick(android.content.DialogInterface dialog, int which) {
                                    try {
                                        if (!trashIndexWritable()) return;
                                        for (int i = 0; i < records.size(); i++) {
                                            File source = trashedFile(records.get(i));
                                            if (source != null) deleteLocal(source);
                                        }
                                        saveTrashRecords(new ArrayList<TrashIndex.TrashRecord>());
                                        refresh();
                                        setStatus("Trash emptied");
                                    } catch (Exception failure) {
                                        setStatus("Empty Trash failed: " + failure.getMessage());
                                    }
                                }
                            })
                    .setNegativeButton("Cancel", null).show();
        } catch (Exception failure) {
            setStatus("Empty Trash failed: " + failure.getMessage());
        }
    }

    private void newFolder() {
        if (current == null || isTrash()) return;
        final android.widget.EditText input = new android.widget.EditText(activity);
        input.setHint("Folder name");
        new AlertDialog.Builder(activity).setTitle("New folder").setView(input)
                .setPositiveButton("Create", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (name.length() == 0) return;
                        String target = join(path(), name);
                        try {
                            File directory = new File(target);
                            if (!directory.isDirectory() && !directory.mkdirs()) {
                                throw new Exception("could not create " + target);
                            }
                            refresh();
                            setStatus("Created " + name);
                        } catch (Exception failure) {
                            setStatus("Create failed: " + failure.getMessage());
                        }
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void deleteSelected() {
        if (selected == null) {
            Toast.makeText(activity, "Select an item first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (isTrash()) {
            deleteForeverSelected();
            return;
        }
        final String target = selected;
        if (protectedPath(target)) {
            Toast.makeText(activity, "This storage location cannot be deleted",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        final boolean directory = "dir".equals(selectedType);
        String message = directory
                ? target + "\n\nThis folder and everything inside it will be moved to Trash."
                : target + "\n\nThis file will be moved to Trash.";
        new AlertDialog.Builder(activity)
                .setTitle(directory ? "Move folder to Trash?" : "Move file to Trash?")
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton("Move to Trash",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                confirmTrashTarget(target, directory);
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private void showDetails() {
        String extra = "";
        if (isTrash() && selected != null) {
            TrashIndex.TrashRecord record = findTrashRecord(selected);
            if (record != null) {
                extra = "\nOriginal: " + record.originalPath
                        + "\nTrashed: " + record.trashedAt;
            }
        }
        String text = "Location: " + (current == null ? "none" : current.label)
                + "\nPath: " + (current == null ? "-" : current.path)
                + "\nSelected: " + (selected == null ? "none" : selected)
                + "\nType: " + (selectedType == null ? "none" : selectedType)
                + "\nClipboard: " + (clipboard == null ? "empty" : clipboard.path)
                + extra;
        new AlertDialog.Builder(activity).setTitle("Details").setMessage(text)
                .setPositiveButton("Close", null).show();
    }

    private void runTransfer(String title, Runnable work) {
        if (busy) {
            Toast.makeText(activity, "A transfer is already running", Toast.LENGTH_SHORT).show();
            return;
        }
        busy = true;
        showProgress(title);
        new Thread(work, "wayfarer-ui-transfer").start();
    }

    private void showProgress(String title) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 18);
        box.setPadding(pad, pad, pad, pad);
        progressText = Ui.text(activity, "Starting...", 12f, Ui.MUTED, Ui.mono());
        progressBar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        box.addView(progressText);
        box.addView(progressBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 8)));
        progressDialog = new AlertDialog.Builder(activity).setTitle(title)
                .setView(box).setCancelable(false).create();
        progressDialog.show();
    }

    private void progress(final long done, final long total) {
        activity.runOnUiThread(new Runnable() {
            public void run() {
                if (progressText != null) {
                    progressText.setText(done + " / " + total + " bytes  ·  file "
                            + copyFiles + "/" + copyFileCount);
                }
                if (progressBar != null) {
                    int percent = total > 0 ? (int) (done * 100 / total) : 0;
                    progressBar.setProgress(Math.max(0, Math.min(100, percent)));
                }
            }
        });
    }

    private void finish(final String message) {
        activity.runOnUiThread(new Runnable() {
            public void run() {
                dismissProgress();
                setStatus(message);
                refresh();
            }
        });
    }

    private void fail(final Exception failure) {
        activity.runOnUiThread(new Runnable() {
            public void run() {
                dismissProgress();
                setStatus("Transfer failed: " + failure.getMessage());
            }
        });
    }

    private void dismissProgress() {
        if (progressDialog != null && progressDialog.isShowing()) progressDialog.dismiss();
        progressDialog = null;
        busy = false;
    }

    private void setStatus(String text) {
        statusText.setText(text);
    }

    private void updateClipboardText() {
        clipboardText.setText(clipboard == null
                ? "Clipboard: empty"
                : "Clipboard: " + clipboard.name + "  (" + clipboard.location.label + ")");
    }

    private static String join(String dir, String name) {
        if (dir.endsWith("/")) return dir + name;
        return dir + "/" + name;
    }

    private static String formatSize(long size) {
        if (size < 1024L) return size + " B";
        if (size < 1024L * 1024L) return (size / 1024L) + " KiB";
        return (size / (1024L * 1024L)) + " MiB";
    }

    private final class EntryAdapter extends BaseAdapter {
        private final List<Entry> rows;

        EntryAdapter(List<Entry> rows) {
            this.rows = rows;
        }

        public int getCount() { return rows.size(); }
        public Object getItem(int position) { return rows.get(position); }
        public long getItemId(int position) { return position; }

        public View getView(int position, View convertView, ViewGroup parent) {
            Entry entry = rows.get(position);
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            int pad = Ui.dp(activity, 9);
            row.setPadding(pad, pad, pad, pad);
            if (entry.path.equals(selected)) {
                row.setBackground(Ui.card(activity, Ui.CARD_DEEP, Ui.TEAL, 10));
            }
            int iconRes = "dir".equals(entry.type)
                    ? R.drawable.ic_folder
                    : android.R.drawable.ic_menu_save;
            ImageView icon = Ui.icon(activity, iconRes,
                    "dir".equals(entry.type) ? Ui.TEAL : Ui.MUTED, 20);
            row.addView(icon);
            LinearLayout text = new LinearLayout(activity);
            text.setOrientation(LinearLayout.VERTICAL);
            text.setLayoutParams(new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            text.setPadding(Ui.dp(activity, 10), 0, 0, 0);
            text.addView(Ui.text(activity, entry.name, 12.5f, Ui.TEXT, Ui.sansMedium()));
            String meta = entry.meta != null ? entry.meta
                    : ("dir".equals(entry.type) ? "folder" : formatSize(entry.size));
            text.addView(Ui.text(activity, meta, 10f, Ui.FAINT, Ui.mono()));
            row.addView(text);
            return row;
        }
    }

    private static final class Entry {
        final String name;
        final String path;
        final String type;
        final long size;
        final long mtime;
        String meta;

        Entry(String name, String path, String type, long size, long mtime) {
            this.name = name;
            this.path = path;
            this.type = type;
            this.size = size;
            this.mtime = mtime;
        }
    }

    private static final class Location {
        final String type;
        final String id;
        final String label;
        final String defaultPath;
        final int icon;
        String path;

        Location(String type, String id, String label, String path, int icon) {
            this.type = type;
            this.id = id;
            this.label = label;
            this.defaultPath = path;
            this.path = path;
            this.icon = icon;
        }

        String key() {
            return type + ":" + id;
        }
    }

    private static final class Clipboard {
        final Location location;
        final String path;
        final String name;
        final String type;

        Clipboard(Location location, String path, String name, String type) {
            this.location = location;
            this.path = path;
            this.name = name;
            this.type = type;
        }
    }
}
