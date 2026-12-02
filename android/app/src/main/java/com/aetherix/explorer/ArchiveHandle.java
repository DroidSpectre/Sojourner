package com.aetherix.explorer;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public interface ArchiveHandle {
    List<ArchiveEntryItem> list() throws IOException;

    InputStream open(String entryId) throws IOException;

    void extract(String entryId, DataStore target, String targetParent,
                 ArchiveProgress progress) throws IOException;

    void close() throws IOException;
}
