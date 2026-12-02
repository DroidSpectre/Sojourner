package com.aetherix.explorer;

public final class DataItem {
    public final String id;
    public final String name;
    public final String type;
    public final long size;
    public final long mtime;
    public final String backend;
    public final String meta;

    public DataItem(String id, String name, String type, long size, long mtime,
                    String backend, String meta) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.size = size;
        this.mtime = mtime;
        this.backend = backend;
        this.meta = meta;
    }
}
