package com.aetherix.explorer;

import java.util.ArrayList;
import java.util.List;

public final class ClipboardStore {
    private static final List<ClipboardItem> items = new ArrayList<ClipboardItem>();

    private ClipboardStore() {
    }

    public static ClipboardItem get() {
        if (items.isEmpty()) return null;
        return items.get(0);
    }

    public static List<ClipboardItem> getAll() {
        return new ArrayList<ClipboardItem>(items);
    }

    public static void set(ClipboardItem value) {
        items.clear();
        if (value != null) items.add(value);
    }

    public static void setAll(List<ClipboardItem> values) {
        items.clear();
        if (values == null) return;
        for (int i = 0; i < values.size(); i++) {
            if (values.get(i) != null) items.add(values.get(i));
        }
    }

    public static void clear() {
        items.clear();
    }
}
