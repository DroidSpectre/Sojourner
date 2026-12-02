package com.aetherix.explorer;

public interface ArchiveProgress {
    void onProgress(long done, long total);

    boolean cancelled();
}
