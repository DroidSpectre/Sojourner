package com.aetherix.explorer;

import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class SingleStreamArchive implements ArchiveHandle {
    private final DataItem archive;
    private final String format;
    private final String entryName;

    public SingleStreamArchive(DataItem archive, String format) {
        this.archive = archive;
        this.format = format;
        this.entryName = stripSuffix(archive.name);
    }

    public List<ArchiveEntryItem> list() throws IOException {
        List<ArchiveEntryItem> out = new ArrayList<ArchiveEntryItem>();
        out.add(new ArchiveEntryItem(entryName, entryName, "file", 0L,
                archive.mtime, false, "compressed stream"));
        return out;
    }

    public InputStream open(String entryId) throws IOException {
        if (!entryName.equals(entryId)) throw new IOException("archive entry not found");
        return openStream();
    }

    public void extract(String entryId, DataStore target, String targetParent,
                        ArchiveProgress progress) throws IOException {
        if (!entryName.equals(entryId)) throw new IOException("archive entry not found");
        String relative = ArchivePaths.safeRelative(entryName);
        String parent = ArchiveUtil.ensureDirChain(target, targetParent, relative);
        OutputStream out = target.create(parent, ArchiveUtil.lastSegment(relative), true);
        InputStream in = openStream();
        try {
            ArchiveService.copy(in, out, progress, 0L);
        } finally {
            out.close();
            in.close();
        }
    }

    public void close() throws IOException {
    }

    private InputStream openStream() throws IOException {
        InputStream base = ArchiveService.storeFor(archive.id).open(archive.id);
        if ("gz".equals(format)) return new GzipCompressorInputStream(base);
        if ("bz2".equals(format)) return new BZip2CompressorInputStream(base);
        if ("xz".equals(format)) return new XZCompressorInputStream(base);
        return base;
    }

    private String stripSuffix(String name) {
        String[] suffixes = new String[] { ".tar.gz", ".tar.bz2", ".tar.xz", ".gz", ".bz2", ".xz" };
        for (int i = 0; i < suffixes.length; i++) {
            if (name.endsWith(suffixes[i])) {
                return name.substring(0, name.length() - suffixes[i].length());
            }
        }
        return name;
    }
}
