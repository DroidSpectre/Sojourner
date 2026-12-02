package com.aetherix.explorer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.view.View;
import android.webkit.MimeTypeMap;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class FilesPage {
    private static final int CHUNK = 256 * 1024;
    private static final long TRASH_LIMIT = 100 * 1024 * 1024;
    private static final String[] SORT_LABELS = {
            "No Sort", "Name ▲", "Name ▼", "Size ▲", "Size ▼",
            "Date ▲", "Date ▼", "Type ▲", "Type ▼"
    };
    private static final String[] SORT_VALUES = {
            "none", "name_asc", "name_desc", "size_asc", "size_desc",
            "date_asc", "date_desc", "type_asc", "type_desc"
    };

    private final Activity activity;
    private final List<Location> locations = new ArrayList<Location>();
    private final Map<String, List<String>> histories = new HashMap<String, List<String>>();
    private final Map<String, List<String>> forwards = new HashMap<String, List<String>>();
    private final Map<String, Boolean> accessCache = new HashMap<String, Boolean>();
    private final List<Entry> entries = new ArrayList<Entry>();
    private final List<DataItem> currentItems = new ArrayList<DataItem>();
    private final LocalDataStore localStore = new LocalDataStore();

    private LinearLayout rail;
    private LinearLayout browserPane;
    private View settingsPane;
    private FrameLayout contentHost;
    private LinearLayout breadcrumbs;
    private HorizontalScrollView crumbScroll;
    private int railWidthDp = 78;
    private TextView pathText;
    private TextView statusText;
    private TextView clipboardText;
    private ListView list;
    private EntryAdapter adapter;
    private GridView grid;
    private TileAdapter tileAdapter;
    private ThumbnailCache thumbnails;
    private String viewMode;
    private Button homeButton;
    private Button backButton;
    private Button upButton;
    private Button forwardButton;
    private Button refreshButton;
    private Button sortButton;
    private String sortMode;
    private DataItem archiveRoot;
    private String archivePrefix;
    private boolean showHidden;
    private LinearLayout actions;
    private LinearLayout actions2;
    private LinearLayout trashActions;
    private LinearLayout trashActions2;
    private LinearLayout archiveActions;
    private LinearLayout archiveSelectionActions;
    private LinearLayout selectionActions;
    private LinearLayout selectionActions2;
    private LinearLayout selectionActions3;
    private boolean clipboardMove;
    private boolean trashIndexError;
    private Location current;
    private String selected;
    private String selectedType;
    private final List<String> selectedIds = new ArrayList<String>();
    private boolean selectionMode;
    private int lastClickPosition = -1;
    private long lastClickTime = 0L;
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
        this.viewMode = activity.getSharedPreferences("sojourner_prefs", 0)
                .getString("view_mode", "list");
        this.sortMode = activity.getSharedPreferences("sojourner_prefs", 0)
                .getString("sort_mode", "name_asc");
        SafDataStore initialSafStore = safStore();
        if (initialSafStore != null) {
            ArchiveService.register(DataRegistry.SAF, initialSafStore);
        }
        this.thumbnails = new ThumbnailCache(activity);
    }

    static View build(Activity activity) {
        return new FilesPage(activity).buildView();
    }

    private View buildView() {
        loadLocations();
        if (ExplorerState.currentLocationKey != null) {
            for (int i = 0; i < locations.size(); i++) {
                Location candidate = locations.get(i);
                    if (ExplorerState.currentLocationKey.equals(candidate.key())) {
                        current = candidate.copy();
                        if (ExplorerState.currentPath != null) current.path = ExplorerState.currentPath;
                        break;
                    }
            }
        }
        if (current == null) {
            for (int i = 0; i < locations.size(); i++) {
                if ("downloads".equals(locations.get(i).type)) {
                    current = locations.get(i);
                    break;
                }
            }
        }
        if (current == null && !locations.isEmpty()) current = locations.get(0);
        saveExplorerState();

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
        android.util.DisplayMetrics metrics = activity.getResources().getDisplayMetrics();
        float density = metrics.density <= 0f ? 1f : metrics.density;
        float widthDp = metrics.widthPixels / density;
        railWidthDp = (int) Math.max(78f, Math.min(104f, widthDp * 0.24f));
        int railWidth = Ui.dp(activity, railWidthDp);
        root.addView(railScroll, new LinearLayout.LayoutParams(railWidth,
                LinearLayout.LayoutParams.MATCH_PARENT));
        renderRail();

        contentHost = new FrameLayout(activity);
        root.addView(contentHost, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 1f));

        browserPane = new LinearLayout(activity);
        browserPane.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 12);
        browserPane.setPadding(pad, pad, pad, pad);
        contentHost.addView(browserPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        browserPane.addView(Ui.text(activity, "File explorer", 18f, Ui.TEXT, Ui.sansBold()));
        TextView hint = Ui.text(activity, "Local storage on this device",
                10f, Ui.MUTED, Ui.sans());
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, Ui.dp(activity, 1), 0, Ui.dp(activity, 6));
        browserPane.addView(hint);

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
        sortButton = iconButton("⇅", "Sort files", new View.OnClickListener() {
            public void onClick(View view) { showSortDialog(); }
        });
        tools.addView(homeButton);
        tools.addView(backButton);
        tools.addView(upButton);
        tools.addView(forwardButton);
        tools.addView(refreshButton);
        tools.addView(sortButton);
        browserPane.addView(tools, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        crumbScroll = new HorizontalScrollView(activity);
        crumbScroll.setHorizontalScrollBarEnabled(false);
        breadcrumbs = new LinearLayout(activity);
        breadcrumbs.setOrientation(LinearLayout.HORIZONTAL);
        breadcrumbs.setGravity(android.view.Gravity.CENTER_VERTICAL);
        crumbScroll.addView(breadcrumbs);
        browserPane.addView(crumbScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 34)));

        pathText = Ui.text(activity, "", 10.5f, Ui.FAINT, Ui.mono());
        pathText.setSingleLine(true);
        pathText.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        pathText.setPadding(0, 0, 0, Ui.dp(activity, 6));
        browserPane.addView(pathText);

        list = new ListView(activity);
        list.setDividerHeight(0);
        list.setBackgroundColor(Ui.CARD);
        list.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        adapter = new EntryAdapter(entries);
        list.setAdapter(adapter);
        AdapterView.OnItemClickListener itemClick = new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Entry entry = entries.get(position);
                if (selectionMode) {
                    toggleSelected(entry.path, entry.type);
                    return;
                }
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
                notifyEntries();
                setStatus("Selected: " + entry.name);
            }
        };
        list.setOnItemClickListener(itemClick);
        AdapterView.OnItemLongClickListener itemLongClick =
                new AdapterView.OnItemLongClickListener() {
                    public boolean onItemLongClick(AdapterView<?> parent, View view,
                                                   int position, long id) {
                        onLongItemClick(position);
                        return true;
                    }
                };
        list.setOnItemLongClickListener(itemLongClick);
        browserPane.addView(list);

        grid = new GridView(activity);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(activity, 110));
        grid.setVerticalSpacing(Ui.dp(activity, 8));
        grid.setHorizontalSpacing(Ui.dp(activity, 8));
        grid.setBackgroundColor(Ui.CARD);
        grid.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        tileAdapter = new TileAdapter(activity, entries, thumbnails);
        grid.setAdapter(tileAdapter);
        grid.setOnItemClickListener(list.getOnItemClickListener());
        grid.setOnItemLongClickListener(list.getOnItemLongClickListener());
        browserPane.addView(grid);

        clipboardText = Ui.text(activity, "Clipboard: empty", 10.5f, Ui.MUTED, Ui.sans());
        clipboardText.setPadding(0, Ui.dp(activity, 6), 0, Ui.dp(activity, 6));
        browserPane.addView(clipboardText);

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
        browserPane.addView(actions);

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
        browserPane.addView(actions2);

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
        browserPane.addView(trashActions);

        trashActions2 = new LinearLayout(activity);
        trashActions2.setOrientation(LinearLayout.HORIZONTAL);
        trashActions2.addView(actionButton("Details", Ui.KIND_MUTED,
                new View.OnClickListener() {
                    public void onClick(View view) { showDetails(); }
                }, "Show details"));
        browserPane.addView(trashActions2);

        selectionActions = new LinearLayout(activity);
        selectionActions.setOrientation(LinearLayout.HORIZONTAL);
        selectionActions.addView(actionButton("Copy", Ui.KIND_PRIMARY,
                new View.OnClickListener() {
                    public void onClick(View view) { bulkCopy(); }
                }, "Copy selected items"));
        selectionActions.addView(actionButton("Move", Ui.KIND_PRIMARY,
                new View.OnClickListener() {
                    public void onClick(View view) { bulkMove(); }
                }, "Move selected items"));
        selectionActions.addView(actionButton("Delete", Ui.KIND_DANGER,
                new View.OnClickListener() {
                    public void onClick(View view) { bulkDelete(); }
                }, "Delete selected items"));
        browserPane.addView(selectionActions);

        selectionActions2 = new LinearLayout(activity);
        selectionActions2.setOrientation(LinearLayout.HORIZONTAL);
        selectionActions2.addView(actionButton("Share", Ui.KIND_SECONDARY,
                new View.OnClickListener() {
                    public void onClick(View view) { bulkShare(); }
                }, "Share selected items"));
        selectionActions2.addView(actionButton("Archive selected", Ui.KIND_SECONDARY,
                new View.OnClickListener() {
                    public void onClick(View view) { bulkArchive(); }
                }, "Archive selected items"));
        selectionActions2.addView(actionButton("Select all", Ui.KIND_MUTED,
                new View.OnClickListener() {
                    public void onClick(View view) { selectAll(); }
                }, "Select all items"));
        browserPane.addView(selectionActions2);

        selectionActions3 = new LinearLayout(activity);
        selectionActions3.setOrientation(LinearLayout.HORIZONTAL);
        selectionActions3.addView(actionButton("Cancel", Ui.KIND_MUTED,
                new View.OnClickListener() {
                    public void onClick(View view) { cancelSelection(); }
                }, "Cancel selection"));
        browserPane.addView(selectionActions3);

        archiveActions = new LinearLayout(activity);
        archiveActions.setOrientation(LinearLayout.HORIZONTAL);
        archiveActions.addView(actionButton("Extract archive", Ui.KIND_PRIMARY,
                new View.OnClickListener() {
                    public void onClick(View view) { extractArchive(); }
                }, "Extract archive entries"));
        archiveActions.addView(actionButton("Create archive", Ui.KIND_SECONDARY,
                new View.OnClickListener() {
                    public void onClick(View view) { openCreateArchiveDialog(); }
                }, "Create archive from selected items"));
        browserPane.addView(archiveActions);

        archiveSelectionActions = new LinearLayout(activity);
        archiveSelectionActions.setOrientation(LinearLayout.HORIZONTAL);
        archiveSelectionActions.addView(actionButton("Extract selected", Ui.KIND_PRIMARY,
                new View.OnClickListener() {
                    public void onClick(View view) { extractArchive(); }
                }, "Extract selected archive entries"));
        archiveSelectionActions.addView(actionButton("Cancel", Ui.KIND_MUTED,
                new View.OnClickListener() {
                    public void onClick(View view) { cancelSelection(); }
                }, "Cancel selection"));
        browserPane.addView(archiveSelectionActions);

        statusText = Ui.text(activity, "", 11f, Ui.MUTED, Ui.sans());
        statusText.setPadding(0, Ui.dp(activity, 6), 0, 0);
        browserPane.addView(statusText);

        showPane();
        refresh();
        return root;
    }

    private Button iconButton(String glyph, String description, View.OnClickListener listener) {
        Button button = Ui.button(activity, glyph, Ui.KIND_SECONDARY, Ui.ACCENT, true);
        button.setTextSize(15f);
        button.setSingleLine(true);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(Ui.dp(activity, 2), 0, Ui.dp(activity, 2), 0);
        button.setContentDescription(description);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                0, Ui.dp(activity, 36), 1f);
        params.rightMargin = Ui.dp(activity, 2);
        button.setLayoutParams(params);
        return button;
    }

    private Button actionButton(String label, int kind, View.OnClickListener listener,
                                String description) {
        Button button = Ui.button(activity, label, kind, Ui.ACCENT, true);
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
        locations.add(new Location("main", "", "MainStorage", mainStoragePath(),
                R.drawable.ic_home));
        locations.add(new Location("downloads", "", "Downloads",
                downloadPath(), R.drawable.ic_folder));
        locations.add(new Location("images", "", "Images", imagePath(),
                R.drawable.ic_camera));
        locations.add(new Location("trash", "", "Recycle Bin", trashRoot(),
                android.R.drawable.ic_menu_delete));
        List<DataItem> removable = RemovableStore.hasDirect(activity)
                ? RemovableStore.volumes(activity) : new ArrayList<DataItem>();
        if (removable.isEmpty()) {
            String tree = SafTreeStore.treeUri(activity);
            String sdPath = tree == null || !SafTreeStore.hasGrant(activity)
                    ? "saf:grant" : "saf:" + tree;
            locations.add(new Location("sdcard", "removable", "SDCard", sdPath,
                    R.drawable.ic_folder));
        } else {
            for (int i = 0; i < removable.size(); i++) {
                DataItem volume = removable.get(i);
                locations.add(new Location("sdcard", volume.id, volume.name,
                        volume.id, R.drawable.ic_folder));
            }
        }
        locations.add(new Location("settings", "", "Settings", "",
                R.drawable.ic_settings));
    }

    private String mainStoragePath() {
        return Environment.getExternalStorageDirectory().getAbsolutePath();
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

    private String deviceTrashRoot() {
        File shared = Environment.getExternalStorageDirectory();
        String[] candidates = {
                new File(new File(shared, "Android"), ".Trash").getAbsolutePath(),
                new File(shared, ".Trash").getAbsolutePath(),
                "/sdcard/Android/.Trash",
                new File(new File(shared, "Download"), ".Trash").getAbsolutePath()
        };
        for (int i = 0; i < candidates.length; i++) {
            File candidate = new File(candidates[i]);
            if (candidate.isDirectory()) return candidate.getAbsolutePath();
        }
        return candidates[0];
    }

    private void collectDeviceTrash(File directory, List<File> out, int depth) {
        if (out.size() >= 200 || depth > 4) return;
        File[] children = directory.listFiles();
        if (children == null) return;
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            String name = child.getName();
            if (depth == 0 && "com.aetherix.explorer".equals(name)) continue;
            if ("index.tsv".equals(name) || ".nomedia".equals(name)
                    || "is_legacy_not_exist_file".equals(name)) continue;
            if (FileOps.isSymbolicLink(child.getAbsolutePath())) continue;
            out.add(child);
            if (child.isDirectory()) collectDeviceTrash(child, out, depth + 1);
        }
    }

    private boolean isDeviceTrashEntry(String id) {
        return id != null && id.startsWith("device:");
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

    private boolean isArchive() {
        return current != null && "archive".equals(current.type);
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
            boolean active = isSettings()
                    ? "settings".equals(location.type)
                    : current != null && location.key().equals(current.key());
            if (active) {
                item.setBackground(Ui.card(activity, Ui.CARD_DEEP, Ui.ACCENT, 10));
            }
            int iconSize = Math.max(20, Math.min(28, railWidthDp / 4));
            ImageView icon = Ui.icon(activity, location.icon, Ui.ACCENT, iconSize);
            TextView label = Ui.text(activity, location.label, 11f, Ui.TEXT, Ui.sansMedium());
            label.setMaxLines(2);
            label.setGravity(android.view.Gravity.CENTER);
            item.addView(icon);
            item.addView(label);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    current = location.copy();
                    current.path = location.defaultPath;
                    selected = null;
                    selectedType = null;
                    if ("settings".equals(location.type)) {
                        ExplorerState.showSettings = true;
                        AppLogStore.log(activity, "nav", "settings", "opened");
                        renderSettingsPane();
                        showPane();
                    } else {
                        ExplorerState.showSettings = false;
                        if ("sdcard".equals(location.type)
                                && "saf:grant".equals(location.path)) {
                            SafTreeStore.requestGrant(activity);
                            renderRail();
                            return;
                        }
                        saveExplorerState();
                        AppLogStore.log(activity, "nav", "location", location.key());
                        showPane();
                        refresh();
                    }
                    renderRail();
                }
            });
            rail.addView(item);
        }
    }

    private void saveExplorerState() {
        if (current == null) return;
        ExplorerState.currentLocationKey = current.key();
        ExplorerState.currentPath = current.path;
    }

    private boolean isSettings() {
        return ExplorerState.showSettings;
    }

    private void showPane() {
        if (contentHost == null) return;
        if (settingsPane == null) {
            settingsPane = buildSettingsPane();
            contentHost.addView(settingsPane, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
        }
        browserPane.setVisibility(isSettings() ? View.GONE : View.VISIBLE);
        settingsPane.setVisibility(isSettings() ? View.VISIBLE : View.GONE);
    }

    private void renderSettingsPane() {
        if (settingsPane != null) contentHost.removeView(settingsPane);
        settingsPane = buildSettingsPane();
        contentHost.addView(settingsPane, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        showPane();
    }

    private View buildSettingsPane() {
        ScrollView scroll = new ScrollView(activity);
        LinearLayout settings = new LinearLayout(activity);
        settings.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 14);
        settings.setPadding(pad, pad, pad, pad);
        scroll.addView(settings, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        settings.addView(Ui.text(activity, "Settings", 18f, Ui.TEXT, Ui.sansBold()));
        addSection(settings, "Appearance");
        int theme = activity.getSharedPreferences("sojourner_prefs", 0)
                .getInt("theme", ThemePalette.THEME_TEAL);
        LinearLayout themes = new LinearLayout(activity);
        themes.setOrientation(LinearLayout.HORIZONTAL);
        themes.addView(rowButton("Teal", theme == ThemePalette.THEME_TEAL,
                new View.OnClickListener() {
                    public void onClick(View view) { chooseTheme(ThemePalette.THEME_TEAL); }
                }));
        themes.addView(rowButton("Purple", theme == ThemePalette.THEME_PURPLE,
                new View.OnClickListener() {
                    public void onClick(View view) { chooseTheme(ThemePalette.THEME_PURPLE); }
                }));
        themes.addView(rowButton("Amber", theme == ThemePalette.THEME_AMBER,
                new View.OnClickListener() {
                    public void onClick(View view) { chooseTheme(ThemePalette.THEME_AMBER); }
                }));
        LinearLayout.LayoutParams themeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        themeParams.bottomMargin = Ui.dp(activity, 6);
        settings.addView(themes, themeParams);

        String mode = activity.getSharedPreferences("sojourner_prefs", 0)
                .getString("view_mode", "list");
        LinearLayout modes = new LinearLayout(activity);
        modes.setOrientation(LinearLayout.HORIZONTAL);
        modes.addView(rowButton("List", "list".equals(mode), new View.OnClickListener() {
            public void onClick(View view) { chooseViewMode("list"); }
        }));
        modes.addView(rowButton("Grid", "grid".equals(mode), new View.OnClickListener() {
            public void onClick(View view) { chooseViewMode("grid"); }
        }));
        LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        modeParams.bottomMargin = Ui.dp(activity, 6);
        settings.addView(modes, modeParams);

        addSection(settings, "Storage");
        settings.addView(Ui.text(activity, "MainStorage: " + mainStoragePath(),
                11f, Ui.MUTED, Ui.mono()));

        addSection(settings, "Files");
        settings.addView(fullButton(showHidden ? "Hidden files: on" : "Hidden files: off",
                showHidden, new View.OnClickListener() {
                    public void onClick(View view) { toggleHidden(); }
                }));

        addSection(settings, "Clipboard");
        ClipboardItem pending = ClipboardStore.get();
        String clipboardLabel = pending == null ? "Clipboard: empty"
                : "Clipboard: " + pending.name + " (" + pending.source
                        + ", " + pending.type + ")";
        settings.addView(Ui.text(activity, clipboardLabel, 11f, Ui.MUTED, Ui.mono()));
        settings.addView(fullButton("Clear clipboard", false,
                new View.OnClickListener() {
                    public void onClick(View view) { clearClipboard(); }
                }));

        addSection(settings, "Permissions");
        settings.addView(Ui.text(activity, permissionStatus(), 11f, Ui.MUTED, Ui.sans()));
        settings.addView(Ui.text(activity, "Removable SD card: "
                + (SafTreeStore.hasGrant(activity) ? "granted" : "not granted"),
                11f, Ui.MUTED, Ui.sans()));
        settings.addView(fullButton("Grant / re-grant SD card", false,
                new View.OnClickListener() {
                    public void onClick(View view) { SafTreeStore.requestGrant(activity); }
                }));
        settings.addView(fullButton("Clear SD card grant", false,
                new View.OnClickListener() {
                    public void onClick(View view) {
                        SafTreeStore.clear(activity);
                        renderSettingsPane();
                    }
                }));
        settings.addView(fullButton("Open system permissions", false,
                new View.OnClickListener() {
                    public void onClick(View view) {
                        ((MainActivity) activity).openAllFilesSettings();
                        AppLogStore.log(activity, "settings", "permissions_open", "requested");
                    }
                }));

        addSection(settings, "Activity log");
        StringBuilder log = new StringBuilder();
        List<String> lines = AppLogStore.read(activity, 50);
        for (int i = 0; i < lines.size(); i++) log.append(lines.get(i)).append('\n');
        TextView logView = Ui.text(activity, log.length() == 0 ? "No activity yet" : log.toString(),
                9.5f, Ui.FAINT, Ui.mono());
        settings.addView(logView);
        settings.addView(fullButton("Save activity log", false,
                new View.OnClickListener() {
                    public void onClick(View view) { saveActivityLog(); }
                }));
        settings.addView(fullButton("Share activity log", false,
                new View.OnClickListener() {
                    public void onClick(View view) { shareActivityLog(); }
                }));
        settings.addView(fullButton("Copy activity log", false,
                new View.OnClickListener() {
                    public void onClick(View view) { copyActivityLog(); }
                }));
        settings.addView(fullButton("Clear activity log", false,
                new View.OnClickListener() {
                    public void onClick(View view) {
                        AppLogStore.clear(activity);
                        AppLogStore.log(activity, "settings", "log_clear", "done");
                        renderSettingsPane();
                    }
                }));
        return scroll;
    }

    private void addSection(LinearLayout parent, String label) {
        TextView section = Ui.text(activity, label, 12f, Ui.ACCENT, Ui.sansBold());
        section.setPadding(0, Ui.dp(activity, 12), 0, Ui.dp(activity, 4));
        parent.addView(section);
    }

    private Button rowButton(String label, boolean selected, View.OnClickListener listener) {
        Button button = styleSettingButton(label, selected, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                Ui.dp(activity, 36), 1f);
        params.rightMargin = Ui.dp(activity, 4);
        button.setLayoutParams(params);
        return button;
    }

    private Button fullButton(String label, boolean selected, View.OnClickListener listener) {
        Button button = styleSettingButton(label, selected, listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(activity, 36));
        params.topMargin = Ui.dp(activity, 6);
        params.bottomMargin = Ui.dp(activity, 6);
        button.setLayoutParams(params);
        return button;
    }

    private Button styleSettingButton(String label, boolean selected,
                                      View.OnClickListener listener) {
        Button button = Ui.button(activity, label,
                selected ? Ui.KIND_PRIMARY : Ui.KIND_SECONDARY, Ui.ACCENT, true);
        button.setTextSize(11f);
        button.setSingleLine(true);
        button.setOnClickListener(listener);
        return button;
    }

    private String permissionStatus() {
        if (Build.VERSION.SDK_INT >= 30) {
            return "All files access: "
                    + (Environment.isExternalStorageManager() ? "granted" : "not granted")
                    + "\nUri grants: per file, temporary";
        }
        return "Legacy storage: "
                + (activity.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        == PackageManager.PERMISSION_GRANTED ? "granted" : "not granted")
                + "\nUri grants: per file, temporary";
    }

    private void chooseTheme(int theme) {
        activity.getSharedPreferences("sojourner_prefs", 0).edit()
                .putInt("theme", theme).apply();
        Ui.applyTheme(theme);
        AppLogStore.log(activity, "theme", "change", ThemePalette.name(theme));
        activity.recreate();
    }

    private void chooseViewMode(String mode) {
        activity.getSharedPreferences("sojourner_prefs", 0).edit()
                .putString("view_mode", mode).apply();
        AppLogStore.log(activity, "view_mode", "change", mode);
        activity.recreate();
    }

    private void toggleHidden() {
        showHidden = !showHidden;
        activity.getSharedPreferences("sojourner_prefs", 0).edit()
                .putBoolean("show_hidden", showHidden).apply();
        AppLogStore.log(activity, "hidden", "toggle", showHidden ? "on" : "off");
        refresh();
        renderSettingsPane();
    }

    private String logText() {
        List<String> lines = AppLogStore.read(activity, 500);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) text.append(lines.get(i)).append('\n');
        return text.toString();
    }

    private File saveLogFile() throws Exception {
        File dir = new File("/sdcard/Download/Sojourner");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new Exception("could not create " + dir.getAbsolutePath());
        }
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File target = new File(dir, "activity-log-" + stamp + ".txt");
        Files.write(target.toPath(), logText().getBytes(StandardCharsets.UTF_8));
        return target;
    }

    private Uri contentUri(File file) {
        return Uri.parse("content://" + SojournerFileProvider.AUTHORITY
                + Uri.encode(file.getAbsolutePath(), "/"));
    }

    private void saveActivityLog() {
        try {
            File saved = saveLogFile();
            AppLogStore.log(activity, "settings", "log_save", saved.getAbsolutePath());
            setStatus("Activity log saved: " + saved.getAbsolutePath());
            Toast.makeText(activity, "Saved activity log", Toast.LENGTH_SHORT).show();
        } catch (Exception failure) {
            setStatus("Save log failed: " + failure.getMessage());
        }
    }

    private void shareActivityLog() {
        try {
            File saved = saveLogFile();
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_STREAM, contentUri(saved));
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            AppLogStore.log(activity, "settings", "log_share", saved.getAbsolutePath());
            activity.startActivity(Intent.createChooser(intent, "Share activity log"));
        } catch (Exception failure) {
            setStatus("Share log failed: " + failure.getMessage());
        }
    }

    private void copyActivityLog() {
        try {
            ClipboardManager manager = (ClipboardManager) activity
                    .getSystemService(Context.CLIPBOARD_SERVICE);
            manager.setPrimaryClip(ClipData.newPlainText("Sojourner activity log", logText()));
            AppLogStore.log(activity, "settings", "log_copy", "done");
            Toast.makeText(activity, "Activity log copied", Toast.LENGTH_SHORT).show();
        } catch (Exception failure) {
            setStatus("Copy log failed: " + failure.getMessage());
        }
    }

    private void clearClipboard() {
        ClipboardStore.clear();
        updateClipboardText();
        AppLogStore.log(activity, "clipboard", "clear", "done");
        renderSettingsPane();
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
        saveExplorerState();
    }

    private void back() {
        List<String> stack = history();
        if (stack.isEmpty()) return;
        forwards().add(current.path);
        current.path = stack.remove(stack.size() - 1);
        selected = null;
        selectedType = null;
        saveExplorerState();
        refresh();
    }

    private void forward() {
        List<String> stack = forwards();
        if (stack.isEmpty()) return;
        history().add(current.path);
        current.path = stack.remove(stack.size() - 1);
        selected = null;
        selectedType = null;
        saveExplorerState();
        refresh();
    }

    private void up() {
        if (isArchive()) {
            String currentPath = path();
            if (currentPath.endsWith("/")) {
                currentPath = currentPath.substring(0, currentPath.length() - 1);
            }
            int slash = currentPath.lastIndexOf('/');
            if (slash > archivePrefix.length() - 1) {
                navigate(currentPath.substring(0, slash) + "/", true);
                refresh();
            }
            return;
        }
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
            DataItem item = findDataItem(selected);
            String name = item == null ? nameFromId(selected) : item.name;
            String format = ArchiveFormatDetector.detect(name, new byte[0]);
            if (!"unknown".equals(format)) {
                openArchive(item == null ? new DataItem(selected, name, "file", 0L, 0L,
                        DataRegistry.backendFor(selected), "") : item);
                return;
            }
            viewSelected();
        }
    }

    private void openArchive(DataItem item) {
        archiveRoot = item;
        archivePrefix = "archive:" + item.id + "!";
        Location location = new Location("archive", item.id, item.name, archivePrefix,
                R.drawable.ic_folder);
        locations.add(location);
        current = location;
        ExplorerState.showSettings = false;
        showPane();
        refresh();
        AppLogStore.log(activity, "archive", "open", item.name);
    }

    private void viewSelected() {
        if (selected == null) {
            Toast.makeText(activity, "Select a file first", Toast.LENGTH_SHORT).show();
            return;
        }
        String backend = DataRegistry.backendFor(selected);
        String name;
        Uri uri;
        if (DataRegistry.SAF.equals(backend)) {
            name = nameFromId(selected);
            uri = Uri.parse(selected.substring(4));
        } else if (DataRegistry.LOCAL.equals(backend)) {
            File file = new File(selected);
            if (!file.isFile()) {
                Toast.makeText(activity, "Select a file first", Toast.LENGTH_SHORT).show();
                return;
            }
            name = file.getName();
            uri = Uri.parse("content://" + SojournerFileProvider.AUTHORITY
                    + Uri.encode(file.getAbsolutePath(), "/"));
        } else {
            Toast.makeText(activity, "This item cannot be opened yet", Toast.LENGTH_SHORT).show();
            return;
        }
        String extension = extensionOf(name).replace(".", "");
        String type = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        if (type == null) type = "*/*";
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, type);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            AppLogStore.log(activity, "view", "open", name);
            activity.startActivity(intent);
        } catch (ActivityNotFoundException failure) {
            AppLogStore.log(activity, "view", "no_app", name);
            Toast.makeText(activity, "No app can open this file", Toast.LENGTH_SHORT).show();
        }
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

    private void onLongItemClick(int position) {
        if (position < 0 || position >= entries.size() || isTrash()) return;
        Entry entry = entries.get(position);
        if (entry.path.length() == 0) return;
        selectionMode = true;
        toggleSelected(entry.path, entry.type);
    }

    private void toggleSelected(String id, String type) {
        if (selectedIds.contains(id)) {
            selectedIds.remove(id);
        } else {
            selectedIds.add(id);
        }
        if (selectedIds.isEmpty()) {
            selected = null;
            selectedType = null;
        } else {
            selected = selectedIds.get(selectedIds.size() - 1);
            selectedType = type;
        }
        refresh();
        if (selectionMode) {
            setStatus(selectedIds.size() + " selected");
        }
    }

    private void cancelSelection() {
        selectedIds.clear();
        selectionMode = false;
        selected = null;
        selectedType = null;
        refresh();
        setStatus("Selection cancelled");
    }

    private void selectAll() {
        selectedIds.clear();
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (entry.path.length() == 0 || "other".equals(entry.type)
                    || "link".equals(entry.type)) continue;
            selectedIds.add(entry.path);
        }
        if (!selectedIds.isEmpty()) {
            selected = selectedIds.get(selectedIds.size() - 1);
        }
        refresh();
        setStatus(selectedIds.size() + " selected");
    }

    private List<ClipboardItem> selectedClipboardItems() {
        List<ClipboardItem> items = new ArrayList<ClipboardItem>();
        for (int i = 0; i < selectedIds.size(); i++) {
            String id = selectedIds.get(i);
            DataItem item = findDataItem(id);
            if (item == null) continue;
            String source = DataRegistry.SAF.equals(item.backend) ? id : current.key();
            items.add(new ClipboardItem(source, id, item.name, item.type, item.size));
        }
        return items;
    }

    private void bulkCopy() {
        if (selectedIds.isEmpty()) return;
        int count = selectedIds.size();
        ClipboardStore.setAll(selectedClipboardItems());
        clipboardMove = false;
        updateClipboardText();
        AppLogStore.log(activity, "clipboard", "copy_bulk", count + " items");
        cancelSelection();
        setStatus("Copied " + count + " items to clipboard");
    }

    private void bulkMove() {
        if (selectedIds.isEmpty()) return;
        int count = selectedIds.size();
        ClipboardStore.setAll(selectedClipboardItems());
        clipboardMove = true;
        updateClipboardText();
        AppLogStore.log(activity, "clipboard", "move_bulk", count + " items");
        cancelSelection();
        setStatus("Selected " + count + " items for move");
    }

    private void bulkDelete() {
        final List<String> targets = new ArrayList<String>(selectedIds);
        if (targets.isEmpty()) return;
        new AlertDialog.Builder(activity).setTitle("Delete selected?")
                .setMessage(targets.size() + " item(s) will be deleted.")
                .setCancelable(false)
                .setPositiveButton("Delete",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                int deleted = 0;
                                for (int i = 0; i < targets.size(); i++) {
                                    String id = targets.get(i);
                                    try {
                                        if (DataRegistry.SAF.equals(DataRegistry.backendFor(id))) {
                                            if (storeFor(id).delete(id)) deleted++;
                                        } else {
                                            moveToTrash(id, "dir".equals(selectedTypeFor(id)));
                                            deleted++;
                                        }
                                    } catch (Exception ignored) {
                                    }
                                }
                                AppLogStore.log(activity, "clipboard", "delete_bulk",
                                        deleted + " items");
                                cancelSelection();
                                setStatus("Deleted " + deleted + " item(s)");
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private String selectedTypeFor(String id) {
        DataItem item = findDataItem(id);
        return item == null ? "file" : item.type;
    }

    private void bulkShare() {
        if (selectedIds.isEmpty()) return;
        ArrayList<Uri> uris = new ArrayList<Uri>();
        for (int i = 0; i < selectedIds.size(); i++) {
            String id = selectedIds.get(i);
            if (DataRegistry.SAF.equals(DataRegistry.backendFor(id))) {
                uris.add(Uri.parse(id.substring(4)));
            } else if (DataRegistry.LOCAL.equals(DataRegistry.backendFor(id))) {
                uris.add(Uri.parse("content://" + SojournerFileProvider.AUTHORITY
                        + Uri.encode(id, "/")));
            }
        }
        if (uris.isEmpty()) return;
        Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
        intent.setType("*/*");
        intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            activity.startActivity(Intent.createChooser(intent, "Share selected items"));
            AppLogStore.log(activity, "clipboard", "share_bulk", selectedIds.size() + " items");
        } catch (ActivityNotFoundException failure) {
            Toast.makeText(activity, "No app can share these items", Toast.LENGTH_SHORT).show();
        }
    }

    private void bulkArchive() {
        if (selectedIds.isEmpty()) return;
        AppLogStore.log(activity, "archive", "request", selectedIds.size() + " items");
        openCreateArchiveDialog();
    }

    private void openCreateArchiveDialog() {
        if (selectedIds.isEmpty()) {
            Toast.makeText(activity, "Select items first", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(activity).setTitle("Create archive")
                .setItems(new CharSequence[] { "ZIP", "TAR", "TAR.GZ" },
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                String format = which == 0 ? "zip" : (which == 1 ? "tar" : "tgz");
                                showCreateArchiveName(format);
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private void showCreateArchiveName(final String format) {
        final android.widget.EditText name = new android.widget.EditText(activity);
        name.setHint("Archive name");
        name.setText("archive." + ("tgz".equals(format) ? "tar.gz" : format));
        final android.widget.EditText destination = new android.widget.EditText(activity);
        destination.setHint("Destination folder");
        destination.setText(isArchive() || isTrash() ? downloadPath() : current.path);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 18);
        box.setPadding(pad, pad, pad, pad);
        box.addView(name);
        box.addView(destination);
        new AlertDialog.Builder(activity).setTitle("Create archive").setView(box)
                .setPositiveButton("Create",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                runCreateArchive(format, name.getText().toString(),
                                        destination.getText().toString());
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private void runCreateArchive(final String format, final String outputName,
                                  final String destination) {
        final List<ClipboardItem> sources = selectedClipboardItems();
        if (sources.isEmpty()) return;
        cancelSelection();
        runTransfer("Creating archive", new Runnable() {
            public void run() {
                try {
                    List<DataItem> items = new ArrayList<DataItem>();
                    for (int i = 0; i < sources.size(); i++) {
                        ClipboardItem item = sources.get(i);
                        items.add(new DataItem(item.path, item.name, item.type,
                                item.sizeEstimate, 0L, DataRegistry.backendFor(item.path), ""));
                    }
                    DataItem created = ArchiveCreator.create(items, format, outputName,
                            destination, null);
                    AppLogStore.log(activity, "archive", "create", created.name);
                    finish("Created " + created.name);
                    refresh();
                } catch (final Exception failure) {
                    fail(failure);
                }
            }
        });
    }

    private void extractArchive() {
        if (!isArchive() || archiveRoot == null) return;
        final android.widget.EditText destination = new android.widget.EditText(activity);
        destination.setHint("Destination folder");
        destination.setText(downloadPath());
        final android.widget.EditText password = new android.widget.EditText(activity);
        password.setHint("Password (optional)");
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(activity, 18);
        box.setPadding(pad, pad, pad, pad);
        box.addView(destination);
        box.addView(password);
        new AlertDialog.Builder(activity).setTitle("Extract archive").setView(box)
                .setPositiveButton("Extract",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                String value = password.getText().toString();
                                ArchivePasswordPrompt.set(value.length() == 0
                                        ? null : value.toCharArray());
                                checkArchiveConflicts(destination.getText().toString());
                            }
                        })
                .setNegativeButton("Cancel", null).show();
    }

    private void checkArchiveConflicts(final String destination) {
        int conflicts = 0;
        ArchiveHandle handle = null;
        try {
            DataStore target = ArchiveService.storeFor(destination);
            if (target == null) throw new IOException("destination unavailable");
            handle = ArchiveService.open(archiveRoot);
            List<ArchiveEntryItem> items = handle.list();
            for (int i = 0; i < items.size(); i++) {
                ArchiveEntryItem entry = items.get(i);
                if (entry.directory) continue;
                String id = archivePrefix + entry.name;
                if (!selectedIds.isEmpty() && !selectedIds.contains(id)
                        && !isDescendantArchiveEntry(id, entry.name)) continue;
                String relative = ArchivePaths.safeRelative(entry.name);
                String parent = ArchiveUtil.ensureDirChain(target, destination, relative);
                if (target.exists(ArchiveUtil.childId(target, parent,
                        ArchiveUtil.lastSegment(relative)))) conflicts++;
            }
        } catch (Exception failure) {
            setStatus("Conflict check failed: " + failure.getMessage());
            ArchivePasswordPrompt.clear();
            return;
        } finally {
            if (handle != null) {
                try {
                    handle.close();
                } catch (Exception ignored) {
                }
            }
        }
        if (conflicts == 0) {
            runExtractArchive(destination, true);
            return;
        }
        new AlertDialog.Builder(activity).setTitle("Extract archive")
                .setMessage(conflicts + " item(s) already exist in the destination.")
                .setCancelable(false)
                .setPositiveButton("Overwrite",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                runExtractArchive(destination, true);
                            }
                        })
                .setNeutralButton("Skip",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                runExtractArchive(destination, false);
                            }
                        })
                .setNegativeButton("Cancel",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                ArchivePasswordPrompt.clear();
                            }
                        })
                .show();
    }

    private void runExtractArchive(final String destination, final boolean overwrite) {
        runTransfer("Extracting archive", new Runnable() {
            public void run() {
                ArchiveHandle handle = null;
                try {
                    DataStore target = ArchiveService.storeFor(destination);
                    if (target == null) throw new IOException("destination unavailable");
                    handle = ArchiveService.open(archiveRoot);
                    List<ArchiveEntryItem> items = handle.list();
                    int extracted = 0;
                    for (int i = 0; i < items.size(); i++) {
                        ArchiveEntryItem entry = items.get(i);
                        if (entry.directory) continue;
                        String id = archivePrefix + entry.name;
                        if (!selectedIds.isEmpty() && !selectedIds.contains(id)
                                && !isDescendantArchiveEntry(id, entry.name)) continue;
                        String relative = ArchivePaths.safeRelative(entry.name);
                        String parent = ArchiveUtil.ensureDirChain(target, destination, relative);
                        if (!overwrite && target.exists(ArchiveUtil.childId(target, parent,
                                ArchiveUtil.lastSegment(relative)))) continue;
                        InputStream in = handle.open(entry.id);
                        OutputStream out = target.create(parent,
                                ArchiveUtil.lastSegment(relative), true);
                        try {
                            ArchiveService.copy(in, out, null, entry.size);
                        } finally {
                            out.close();
                            in.close();
                        }
                        extracted++;
                    }
                    AppLogStore.log(activity, "archive", "extract", extracted + " entries");
                    finish("Extracted " + extracted + " entries");
                    refresh();
                } catch (final Exception failure) {
                    fail(failure);
                } finally {
                    if (handle != null) {
                        try {
                            handle.close();
                        } catch (Exception ignored) {
                        }
                    }
                    ArchivePasswordPrompt.clear();
                }
            }
        });
    }

    private boolean isDescendantArchiveEntry(String selectedId, String entryName) {
        if (!selectedIds.contains(selectedId)) return false;
        String prefix = selectedId.endsWith("/") ? selectedId : selectedId + "/";
        return (archivePrefix + entryName).startsWith(prefix);
    }

    private void notifyEntries() {
        if (adapter != null) adapter.notifyDataSetChanged();
        if (tileAdapter != null) {
            tileAdapter.setSelected(selected);
            tileAdapter.setSelectedIds(selectedIds);
            tileAdapter.notifyDataSetChanged();
        }
    }

    private void updateViewVisibility() {
        if (list == null || grid == null) return;
        boolean gridMode = "grid".equals(viewMode);
        list.setVisibility(gridMode ? View.GONE : View.VISIBLE);
        grid.setVisibility(gridMode ? View.VISIBLE : View.GONE);
    }

    private void showSortDialog() {
        int checked = 0;
        for (int i = 0; i < SORT_VALUES.length; i++) {
            if (SORT_VALUES[i].equals(sortMode)) {
                checked = i;
                break;
            }
        }
        final AlertDialog[] holder = new AlertDialog[1];
        holder[0] = new AlertDialog.Builder(activity)
                .setTitle("Sort by")
                .setSingleChoiceItems(SORT_LABELS, checked,
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                sortMode = SORT_VALUES[which];
                                activity.getSharedPreferences("sojourner_prefs", 0).edit()
                                        .putString("sort_mode", sortMode).apply();
                                AppLogStore.log(activity, "sort", "change", sortMode);
                                refresh();
                                holder[0].dismiss();
                            }
                        })
                .setNegativeButton("Cancel", null)
                .create();
        holder[0].show();
    }

    private void sortEntries(List<Entry> rows) {
        if ("none".equals(sortMode)) return;
        final String mode = sortMode == null ? "name_asc" : sortMode;
        final boolean descending = mode.endsWith("_desc");
        Collections.sort(rows, new Comparator<Entry>() {
            public int compare(Entry a, Entry b) {
                boolean aDir = "dir".equals(a.type);
                boolean bDir = "dir".equals(b.type);
                if (aDir != bDir) return aDir ? -1 : 1;
                int result = 0;
                if (mode.startsWith("name")) {
                    result = a.name.compareToIgnoreCase(b.name);
                } else if (mode.startsWith("size")) {
                    result = a.size < b.size ? -1 : (a.size == b.size ? 0 : 1);
                } else if (mode.startsWith("date")) {
                    result = a.mtime < b.mtime ? -1 : (a.mtime == b.mtime ? 0 : 1);
                } else if (mode.startsWith("type")) {
                    result = typeRank(a.type) - typeRank(b.type);
                    if (result == 0) {
                        result = extensionOf(a.name).compareTo(extensionOf(b.name));
                    }
                }
                if (result == 0) result = a.name.compareToIgnoreCase(b.name);
                return descending ? -result : result;
            }
        });
    }

    private int typeRank(String type) {
        if ("dir".equals(type)) return 0;
        if ("link".equals(type)) return 1;
        if ("file".equals(type)) return 2;
        return 3;
    }

    private void refresh() {
        if (isSettings()) return;
        if (current == null) {
            entries.clear();
            notifyEntries();
            return;
        }
        selected = null;
        selectedType = null;
        lastClickPosition = -1;
        entries.clear();
        accessCache.clear();
        trashIndexError = false;
        entries.addAll(listEntries(current, current.path, showHidden));
        currentItems.clear();
        currentItems.addAll(toDataItems(entries));
        actions.setVisibility(isTrash() || selectionMode ? View.GONE : View.VISIBLE);
        actions2.setVisibility(isTrash() || selectionMode ? View.GONE : View.VISIBLE);
        trashActions.setVisibility(isTrash() && !selectionMode ? View.VISIBLE : View.GONE);
        trashActions2.setVisibility(isTrash() && !selectionMode ? View.VISIBLE : View.GONE);
        int selectionVisibility = selectionMode && !isTrash() && !isArchive()
                ? View.VISIBLE : View.GONE;
        int archiveSelectionVisibility = selectionMode && isArchive()
                ? View.VISIBLE : View.GONE;
        archiveActions.setVisibility(isArchive() && !selectionMode ? View.VISIBLE : View.GONE);
        archiveSelectionActions.setVisibility(archiveSelectionVisibility);
        selectionActions.setVisibility(selectionVisibility);
        selectionActions2.setVisibility(selectionVisibility);
        selectionActions3.setVisibility(selectionVisibility);
        updateViewVisibility();
        notifyEntries();
        pathText.setText(current.label + "  ·  " + current.path);
        renderBreadcrumbs();
        renderRail();
        refreshNavButtons();
        updateClipboardText();
    }

    private SafDataStore safStore() {
        String tree = SafTreeStore.treeUri(activity);
        if (tree == null) return null;
        SafDataStore store = new SafDataStore(activity, tree);
        ArchiveService.register(DataRegistry.SAF, store);
        return store;
    }

    private DataStore storeFor(String id) {
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(id))) return safStore();
        return localStore;
    }

    private String childId(String parentPath, String name) throws IOException {
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(parentPath))) {
            SafDataStore store = safStore();
            if (store == null) throw new IOException("SD card access is not granted");
            String existing = store.childId(parentPath, name);
            return existing == null ? parentPath + "/" + name : existing;
        }
        return join(parentPath, name);
    }

    private DataItem findDataItem(String id) {
        for (int i = 0; i < currentItems.size(); i++) {
            if (id.equals(currentItems.get(i).id)) return currentItems.get(i);
        }
        return null;
    }

    private List<DataItem> toDataItems(List<Entry> rows) {
        List<DataItem> out = new ArrayList<DataItem>();
        for (int i = 0; i < rows.size(); i++) {
            Entry row = rows.get(i);
            out.add(new DataItem(row.path, row.name, row.type, row.size, row.mtime,
                    DataRegistry.backendFor(row.path), row.meta));
        }
        return out;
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
            String deviceRoot = deviceTrashRoot();
            File deviceDir = new File(deviceRoot);
            if (deviceDir.isDirectory()) {
                List<File> deviceItems = new ArrayList<File>();
                collectDeviceTrash(deviceDir, deviceItems, 0);
                for (int i = 0; i < deviceItems.size(); i++) {
                    File item = deviceItems.get(i);
                    String relative = item.getAbsolutePath();
                    if (relative.startsWith(deviceRoot)) {
                        relative = relative.substring(deviceRoot.length());
                    }
                    while (relative.startsWith("/")) relative = relative.substring(1);
                    Entry entry = new Entry(relative, "device:" + item.getAbsolutePath(),
                            FileOps.entryType(item), item.isDirectory() ? 0L : item.length(),
                            item.lastModified());
                    entry.meta = "device trash · " + item.getParentFile().getName();
                    out.add(entry);
                }
            }
            sortEntries(out);
            return out;
        }
        if ("archive".equals(location.type)) {
            try {
                String prefix = directoryPath.startsWith(archivePrefix)
                        ? directoryPath.substring(archivePrefix.length()) : "";
                ArchiveHandle handle = ArchiveService.open(archiveRoot);
                List<ArchiveEntryItem> items = handle.list();
                handle.close();
                Map<String, Entry> direct = new HashMap<String, Entry>();
                for (int i = 0; i < items.size(); i++) {
                    ArchiveEntryItem item = items.get(i);
                    String name = item.name.endsWith("/")
                            ? item.name.substring(0, item.name.length() - 1) : item.name;
                    if (prefix.length() > 0) {
                        if (!name.startsWith(prefix)) continue;
                        name = name.substring(prefix.length());
                    }
                    int slash = name.indexOf('/');
                    String child = slash < 0 ? name : name.substring(0, slash);
                    if (child.length() == 0) continue;
                    boolean dir = slash >= 0 || item.directory;
                    String id = archivePrefix + (prefix.length() == 0 ? child : prefix + child)
                            + (dir ? "/" : "");
                    Entry entry = new Entry(child, id, dir ? "dir" : "file",
                            dir ? 0L : item.size, item.mtime);
                    direct.put(child, entry);
                }
                List<String> keys = new ArrayList<String>(direct.keySet());
                java.util.Collections.sort(keys);
                for (int i = 0; i < keys.size(); i++) out.add(direct.get(keys.get(i)));
            } catch (Exception failure) {
                out.add(new Entry("Cannot read archive: " + failure.getMessage(),
                        "", "other", 0, 0));
            }
            return out;
        }
        if ("sdcard".equals(location.type)) {
            if ("saf:grant".equals(directoryPath)) {
                out.add(new Entry("Tap SDCard again to grant removable storage access",
                        "", "other", 0, 0));
                return out;
            }
            if (DataRegistry.LOCAL.equals(DataRegistry.backendFor(directoryPath))) {
                try {
                    List<DataItem> docs = localStore.list(directoryPath);
                    for (int i = 0; i < docs.size(); i++) {
                        DataItem doc = docs.get(i);
                        if (!includeHidden && doc.name.startsWith(".")) continue;
                        out.add(new Entry(doc.name, doc.id, doc.type, doc.size, doc.mtime));
                    }
                } catch (Exception failure) {
                    out.add(new Entry("Cannot read SD card: " + failure.getMessage(),
                            "", "other", 0, 0));
                }
                sortEntries(out);
                return out;
            }
            SafDataStore store = safStore();
            if (store == null) {
                out.add(new Entry("SD card access is not granted", "", "other", 0, 0));
                return out;
            }
            try {
                List<DataItem> docs = store.list(directoryPath);
                for (int i = 0; i < docs.size(); i++) {
                    DataItem doc = docs.get(i);
                    if (!includeHidden && doc.name.startsWith(".")) continue;
                    out.add(new Entry(doc.name, doc.id, doc.type, doc.size, doc.mtime));
                }
            } catch (Exception failure) {
                out.add(new Entry("Cannot read SD card: " + failure.getMessage(),
                        "", "other", 0, 0));
            }
            sortEntries(out);
            return out;
        }
        File directory = new File(directoryPath);
        File[] children = directory.listFiles();
        if (children == null) {
            out.add(new Entry("Cannot list this folder; check All-files access",
                    "", "other", 0, 0));
            return out;
        }
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            if (!includeHidden && child.getName().startsWith(".")) continue;
            String type = FileOps.entryType(child);
            out.add(new Entry(child.getName(), child.getAbsolutePath(),
                    type, child.length(), child.lastModified()));
        }
        sortEntries(out);
        return out;
    }

    private boolean canOpen(Location location, String directoryPath) {
        if (location == null || directoryPath == null) return false;
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(directoryPath))) {
            return !"saf:grant".equals(directoryPath);
        }
        if (DataRegistry.ARCHIVE.equals(DataRegistry.backendFor(directoryPath))) {
            return true;
        }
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
        List<String> labels = new ArrayList<String>();
        List<String> targets = new ArrayList<String>();
        if (isArchive()) {
            labels.add(archiveRoot == null ? "Archive" : archiveRoot.name);
            targets.add(archivePrefix);
            String relative = path().startsWith(archivePrefix)
                    ? path().substring(archivePrefix.length()) : "";
            String[] archiveParts = relative.split("/");
            StringBuilder built = new StringBuilder(archivePrefix);
            for (int i = 0; i < archiveParts.length; i++) {
                String part = archiveParts[i];
                if (part.length() == 0) continue;
                built.append(part).append("/");
                labels.add(part);
                targets.add(built.toString());
            }
            renderCrumbChips(labels, targets);
            return;
        }
        labels.add("/");
        targets.add("/");
        String[] parts = path().split("/");
        StringBuilder built = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.length() == 0) continue;
            built.append("/").append(part);
            labels.add(part);
            targets.add(built.toString());
        }
        renderCrumbChips(labels, targets);
    }

    private void renderCrumbChips(List<String> labels, List<String> targets) {
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                breadcrumbs.addView(Ui.text(activity, "›", 10f, Ui.FAINT, Ui.sans()));
            }
            breadcrumbs.addView(crumb(labels.get(i), targets.get(i)));
        }
        crumbScroll.post(new Runnable() {
            public void run() {
                crumbScroll.fullScroll(View.FOCUS_RIGHT);
            }
        });
    }

    private Button crumb(String label, final String target) {
        final Location location = current;
        boolean openable = canOpen(location, target);
        Button button = Ui.button(activity, label,
                openable ? Ui.KIND_SECONDARY : Ui.KIND_DANGER,
                openable ? Ui.ACCENT : Ui.RED, true);
        button.setTextSize(10.5f);
        button.setSingleLine(true);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(Ui.dp(activity, 6), 0, Ui.dp(activity, 6), 0);
        button.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(activity, 28)));
        button.setEnabled(openable);
        button.setAlpha(1f);
        if (openable) {
            button.setOnClickListener(new View.OnClickListener() {
                public void onClick(View view) {
                    AppLogStore.log(activity, "nav", "breadcrumb", target);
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
        String backend = DataRegistry.backendFor(selected);
        if (!DataRegistry.LOCAL.equals(backend) && !DataRegistry.SAF.equals(backend)) {
            Toast.makeText(activity, "This item cannot be copied yet", Toast.LENGTH_SHORT).show();
            return;
        }
        DataItem dataItem = findDataItem(selected);
        if (!storeFor(selected).exists(selected)) {
            Toast.makeText(activity, "That item no longer exists", Toast.LENGTH_SHORT).show();
            return;
        }
        String name = dataItem == null ? new File(selected).getName() : dataItem.name;
        String sourceKey = DataRegistry.SAF.equals(backend) ? selected : current.key();
        ClipboardItem item = new ClipboardItem(sourceKey, selected, name, selectedType);
        ClipboardStore.set(item);
        updateClipboardText();
        AppLogStore.log(activity, "clipboard", "copy", item.name);
        setStatus("Copied " + item.name + " to clipboard");
    }

    private Location sourceLocation(String key) {
        String backend = DataRegistry.backendFor(key);
        if (DataRegistry.SAF.equals(backend)) {
            return new Location("sdcard", key, "SDCard", key, R.drawable.ic_folder);
        }
        return new Location("local", key, key, "", R.drawable.ic_folder);
    }

    private TextView dialogTitle(String title, String detail) {
        TextView view = Ui.text(activity, title + "\n\n" + detail, 15f,
                Ui.TEXT, Ui.sansMedium());
        view.setPadding(Ui.dp(activity, 24), Ui.dp(activity, 20),
                Ui.dp(activity, 24), Ui.dp(activity, 8));
        return view;
    }

    private void pasteClipboard() {
        if (isTrash()) {
            Toast.makeText(activity, "Cannot paste into Trash", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<ClipboardItem> batch = ClipboardStore.getAll();
        if (batch.isEmpty()) {
            Toast.makeText(activity, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            return;
        }
        if (current == null) return;
        if (batch.size() > 1) {
            pasteBatch(batch);
            return;
        }
        final ClipboardItem item = batch.get(0);
        final Location source = sourceLocation(item.source);
        final String from = item.path;
        final Location target = current;
        final String toPath;
        try {
            toPath = childId(target.path, item.name);
        } catch (IOException failure) {
            Toast.makeText(activity, "Cannot resolve destination", Toast.LENGTH_SHORT).show();
            return;
        }
        final String type = item.type;
        if (!exists(target, toPath)) {
            startPaste(source, from, target, toPath, type, item.name);
            return;
        }
        String message = "dir".equals(type)
                ? "A folder named " + item.name + " already exists here.\n\n"
                        + "Rename creates a new folder. Replace merges and overwrites matching files."
                : "A file named " + item.name + " already exists here.\n\n"
                        + "Rename creates a copy under a new name. Replace overwrites it.";
        new AlertDialog.Builder(activity)
                .setCustomTitle(dialogTitle("Name already exists", message))
                .setItems(new CharSequence[] { "Rename", "Replace", "Skip", "Cancel" },
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                if (which == 0) {
                                    String name = uniqueName(target, target.path, item.name);
                                    String renamed;
                                    try {
                                        renamed = childId(target.path, name);
                                    } catch (IOException failure) {
                                        renamed = join(target.path, name);
                                    }
                                    startPaste(source, from, target, renamed, type, name);
                                } else if (which == 1) {
                                    startPaste(source, from, target, toPath, type, item.name);
                                } else if (which == 2) {
                                    setStatus("Skipped " + item.name);
                                } else {
                                    setStatus("Paste cancelled");
                                }
                            }
                        })
                .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                    public void onCancel(android.content.DialogInterface dialog) {
                        setStatus("Paste cancelled");
                    }
                })
                .show();
    }

    private void pasteBatch(final List<ClipboardItem> batch) {
        final Location target = current;
        final boolean move = clipboardMove;
        copyBytes = 0L;
        copyFiles = 0;
        copyFileCount = batch.size();
        copyTotal = 0L;
        for (int i = 0; i < batch.size(); i++) {
            copyTotal += batch.get(i).sizeEstimate;
        }
        AppLogStore.log(activity, "clipboard", "paste_bulk", batch.size() + " items");
        runTransfer("Copying " + batch.size() + " items", new Runnable() {
            public void run() {
                int copied = 0;
                int skipped = 0;
                for (int i = 0; i < batch.size(); i++) {
                    ClipboardItem item = batch.get(i);
                    try {
                        String destination = childId(target.path, item.name);
                        if (exists(target, destination)) {
                            skipped++;
                            continue;
                        }
                        Location source = sourceLocation(item.source);
                        if ("dir".equals(item.type)) {
                            copyTree(source, item.path, target, destination);
                        } else {
                            transfer(source, item.path, target, destination);
                        }
                        copied++;
                        if (move) storeFor(item.path).delete(item.path);
                    } catch (Exception failure) {
                        AppLogStore.log(activity, "copy", "fail", item.name);
                        skipped++;
                    }
                }
                finish("Copied " + copied + " item(s), skipped " + skipped);
                refresh();
            }
        });
    }

    private String uniqueName(Location location, String directory, String original) {
        int dot = original.lastIndexOf('.');
        String base = dot > 0 ? original.substring(0, dot) : original;
        String extension = dot > 0 ? original.substring(dot) : "";
        for (int i = 2; i < 1000; i++) {
            String candidate = base + " (" + i + ")" + extension;
            try {
                if (!exists(location, childId(directory, candidate))) return candidate;
            } catch (IOException failure) {
                return candidate;
            }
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
            copyTotal = treeSize(source, from, type);
        } catch (Exception failure) {
            copyTotal = 0L;
        }
        AppLogStore.log(activity, "copy", "start", displayName);
        AppLogStore.log(activity, "clipboard", "paste", displayName);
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
        DataStore store = storeFor(path);
        if (store == null) return false;
        return store.exists(path);
    }

    private long treeSize(Location location, String path, String type) throws Exception {
        if (!"dir".equals(type)) {
            DataItem item = findDataItem(path);
            if (item != null) return item.size;
            return new File(path).length();
        }
        List<Entry> children = listEntries(location, path, true);
        long total = 0L;
        for (int i = 0; i < children.size(); i++) {
            Entry child = children.get(i);
            if (child.path.length() == 0 || "other".equals(child.type)
                    || "link".equals(child.type)) continue;
            total += treeSize(location, child.path, child.type);
        }
        return total;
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
            String destination = childId(toDir, child.name);
            if ("dir".equals(child.type)) {
                copyTree(source, child.path, target, destination);
            } else {
                transfer(source, child.path, target, destination);
            }
        }
    }

    private void ensureDirectory(Location location, String path) throws Exception {
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(path))) {
            String parent = safStore().parentId(path);
            String name = nameFromId(path);
            if (!safStore().exists(path)) safStore().mkdir(parent, name);
            return;
        }
        File directory = new File(path);
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new Exception("could not create " + path);
        }
    }

    private String nameFromId(String id) {
        String value = id;
        int slash = value.lastIndexOf('/');
        if (slash >= 0 && slash < value.length() - 1) value = value.substring(slash + 1);
        return android.net.Uri.decode(value);
    }

    private void transfer(Location source, String from, Location target, String to)
            throws Exception {
        if (DataRegistry.LOCAL.equals(DataRegistry.backendFor(from))
                && DataRegistry.LOCAL.equals(DataRegistry.backendFor(to))
                && FileOps.isSame(from, to)) {
            throw new Exception("source and destination are the same file");
        }
        InputStream in = storeFor(from).open(from);
        try {
            byte[] buffer = new byte[CHUNK];
            boolean first = true;
            int count;
            while ((count = in.read(buffer)) > 0) {
                writeChunk(target, to, buffer, count, first);
                copyBytes += count;
                first = false;
                progress(copyBytes, copyTotal);
            }
            if (first) writeChunk(target, to, new byte[0], 0, true);
        } finally {
            in.close();
        }
        copyFiles++;
        progress(copyBytes, copyTotal);
    }

    private void writeChunk(Location location, String path, byte[] data, int length,
                            boolean truncate) throws Exception {
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(path))) {
            String parent = safStore().parentId(path);
            OutputStream out = safStore().create(parent, nameFromId(path), truncate);
            try {
                out.write(data, 0, length);
            } finally {
                out.close();
            }
            return;
        }
        File file = new File(path);
        File parent = file.getParentFile();
        OutputStream out = localStore.create(parent == null ? "/" : parent.getAbsolutePath(),
                file.getName(), truncate);
        try {
            out.write(data, 0, length);
        } finally {
            out.close();
        }
    }

    private boolean protectedPath(String target) {
        try {
            String canonical = FileOps.canonical(target);
            String[] roots = {
                    "/", "/sdcard", "/storage", "/storage/emulated",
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
            AppLogStore.log(activity, "trash", "move", target);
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
        if (isDeviceTrashEntry(selected)) {
            Toast.makeText(activity, "Device trash is read-only", Toast.LENGTH_SHORT).show();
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
        new AlertDialog.Builder(activity)
                .setCustomTitle(dialogTitle("Restore conflict",
                        "An item already exists at the original location.\n\n"
                                + destination + "\n\nChoose how to restore " + record.name + "."))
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
                .setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
                    public void onCancel(android.content.DialogInterface dialog) {
                        setStatus("Restore cancelled");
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
            AppLogStore.log(activity, "trash", "restore", displayName);
            refresh();
            setStatus("Restored " + displayName);
        } catch (Exception failure) {
            setStatus("Restore failed: " + failure.getMessage());
        }
    }

    private void deleteForeverSelected() {
        if (selected == null || trashIndexError) return;
        if (isDeviceTrashEntry(selected)) {
            Toast.makeText(activity, "Device trash is read-only", Toast.LENGTH_SHORT).show();
            return;
        }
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
                                    AppLogStore.log(activity, "trash", "delete_forever",
                                            record.name);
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
                            + ".\n\nSojourner Trash only; device trash is read-only.")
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
                                        AppLogStore.log(activity, "trash", "empty",
                                                records.size() + " item(s)");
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
        String backend = DataRegistry.backendFor(selected);
        if (DataRegistry.SAF.equals(backend)) {
            confirmPermanentSafDelete(selected);
            return;
        }
        if (!DataRegistry.LOCAL.equals(backend)) {
            Toast.makeText(activity, "This item cannot be deleted yet", Toast.LENGTH_SHORT).show();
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

    private void confirmPermanentSafDelete(final String id) {
        String name = nameFromId(id);
        new AlertDialog.Builder(activity).setTitle("Delete from SD card?")
                .setMessage(name + "\n\nThis is permanent. Items on removable storage are not "
                        + "moved to Trash.")
                .setCancelable(false)
                .setPositiveButton("Delete forever",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                try {
                                    if (!storeFor(id).delete(id)) {
                                        throw new IOException("could not delete " + id);
                                    }
                                    AppLogStore.log(activity, "sd", "delete", nameFromId(id));
                                    refresh();
                                    setStatus("Deleted " + nameFromId(id));
                                } catch (Exception failure) {
                                    setStatus("Delete failed: " + failure.getMessage());
                                }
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
        String backend = selected == null ? "none" : DataRegistry.backendFor(selected);
        String text = "Location: " + (current == null ? "none" : current.label)
                + "\nPath: " + (current == null ? "-" : current.path)
                + "\nSelected: " + (selected == null ? "none" : selected)
                + "\nBackend: " + backend
                + "\nType: " + (selectedType == null ? "none" : selectedType)
                + "\nClipboard: " + (ClipboardStore.get() == null
                        ? "empty" : ClipboardStore.get().path)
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
                ClipboardStore.clear();
                updateClipboardText();
                AppLogStore.log(activity, "copy", "done", message);
                setStatus(message);
                refresh();
            }
        });
    }

    private void fail(final Exception failure) {
        activity.runOnUiThread(new Runnable() {
            public void run() {
                dismissProgress();
                AppLogStore.log(activity, "copy", "fail", failure.getMessage());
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
        ClipboardItem item = ClipboardStore.get();
        clipboardText.setText(item == null
                ? "Clipboard: empty"
                : "Clipboard: " + item.name + "  (" + item.source + ")");
    }

    private static String join(String dir, String name) {
        if (dir.endsWith("/")) return dir + name;
        return dir + "/" + name;
    }

    static String formatSize(long size) {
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
                row.setBackground(Ui.card(activity, Ui.CARD_DEEP, Ui.ACCENT, 10));
            }
            int iconRes = "dir".equals(entry.type)
                    ? R.drawable.ic_folder
                    : android.R.drawable.ic_menu_save;
            ImageView icon = Ui.icon(activity, iconRes,
                    "dir".equals(entry.type) ? Ui.ACCENT : Ui.MUTED, 20);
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

    static final class Entry {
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

        Location copy() {
            Location out = new Location(type, id, label, defaultPath, icon);
            out.path = path;
            return out;
        }
    }

}
