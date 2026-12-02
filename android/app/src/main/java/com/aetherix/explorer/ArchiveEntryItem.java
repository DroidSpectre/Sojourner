package com.aetherix.explorer;

public final class ArchiveEntryItem {
    public final String id;
    public final String name;
    public final String type;
    public final long size;
    public final long mtime;
    public final boolean directory;
    public final String meta;

    public ArchiveEntryItem(String id, String name, String type, long size,
                            long mtime, boolean directory, String meta) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.size = size;
        this.mtime = mtime;
        this.directory = directory;
        this.meta = meta;
    }
}
