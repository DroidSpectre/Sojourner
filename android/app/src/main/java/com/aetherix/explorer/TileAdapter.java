package com.aetherix.explorer;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

final class TileAdapter extends BaseAdapter {
    private final Activity activity;
    private final List<FilesPage.Entry> rows;
    private final ThumbnailCache thumbnails;
    private String selected;
    private java.util.List<String> selectedIds = new java.util.ArrayList<String>();

    TileAdapter(Activity activity, List<FilesPage.Entry> rows, ThumbnailCache thumbnails) {
        this.activity = activity;
        this.rows = rows;
        this.thumbnails = thumbnails;
    }

    void setSelected(String value) {
        selected = value;
        notifyDataSetChanged();
    }

    void setSelectedIds(java.util.List<String> values) {
        selectedIds = values;
        notifyDataSetChanged();
    }

    public int getCount() { return rows.size(); }
    public Object getItem(int position) { return rows.get(position); }
    public long getItemId(int position) { return position; }

    public View getView(int position, View convertView, ViewGroup parent) {
        FilesPage.Entry entry = rows.get(position);
        LinearLayout tile = new LinearLayout(activity);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(android.view.Gravity.CENTER);
        int pad = Ui.dp(activity, 6);
        tile.setPadding(pad, pad, pad, pad);
        boolean selectedNow = entry.path.equals(selected)
                || selectedIds.contains(entry.path);
        if (selectedNow) {
            tile.setBackground(Ui.card(activity, Ui.CARD_DEEP, Ui.ACCENT, 10));
        }
        ImageView image = new ImageView(activity);
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        image.setLayoutParams(new LinearLayout.LayoutParams(
                Ui.dp(activity, 64), Ui.dp(activity, 64)));
        tile.addView(image);
        if (entry.path.length() > 0 && (entry.type.equals("dir")
                || entry.type.equals("file"))) {
            thumbnails.get(new File(entry.path), 64, image);
        } else {
            image.setImageResource("dir".equals(entry.type)
                    ? R.drawable.ic_folder : android.R.drawable.ic_menu_save);
        }
        TextView name = Ui.text(activity, entry.name, 10.5f, Ui.TEXT, Ui.sansMedium());
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(name);
        String meta = entry.meta != null ? entry.meta
                : ("dir".equals(entry.type) ? "folder" : FilesPage.formatSize(entry.size));
        TextView detail = Ui.text(activity, meta, 9f, Ui.FAINT, Ui.mono());
        detail.setSingleLine(true);
        detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(detail);
        return tile;
    }
}
