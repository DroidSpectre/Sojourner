package com.aetherix.explorer;

public final class ClipboardItem {
    public final String source;
    public final String path;
    public final String name;
    public final String type;
    public final long sizeEstimate;

    public ClipboardItem(String source, String path, String name, String type) {
        this(source, path, name, type, 0L);
    }

    public ClipboardItem(String source, String path, String name, String type,
                         long sizeEstimate) {
        this.source = source;
        this.path = path;
        this.name = name;
        this.type = type;
        this.sizeEstimate = sizeEstimate;
    }
}
