package com.aetherix.explorer;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class TarArchive implements ArchiveHandle {
    private final DataItem archive;
    private final String format;

    public TarArchive(DataItem archive, String format) {
        this.archive = archive;
        this.format = format;
    }

    public List<ArchiveEntryItem> list() throws IOException {
        List<ArchiveEntryItem> out = new ArrayList<ArchiveEntryItem>();
        TarArchiveInputStream in = openStream();
        try {
            TarArchiveEntry entry;
            long total = 0L;
            while ((entry = in.getNextTarEntry()) != null) {
                if (entry.isSymbolicLink()) {
                    throw new IOException("symbolic links in archives are not supported");
                }
                String name = entry.getName();
                long size = entry.isDirectory() ? 0L : entry.getSize();
                total += size < 0L ? 0L : size;
                ArchiveService.checkLimits(out.size() + 1, total, archive.size);
                out.add(new ArchiveEntryItem(name, name,
                        entry.isDirectory() ? "dir" : "file", size,
                        entry.getModTime() == null ? 0L : entry.getModTime().getTime(),
                        entry.isDirectory(), ""));
            }
        } finally {
            in.close();
        }
        return out;
    }

    public InputStream open(String entryId) throws IOException {
        TarArchiveInputStream in = openStream();
        try {
            TarArchiveEntry entry;
            while ((entry = in.getNextTarEntry()) != null) {
                if (entry.isSymbolicLink()) continue;
                if (entryId.equals(entry.getName())) return copyEntry(in, entry.getSize());
            }
        } finally {
            in.close();
        }
        throw new IOException("archive entry not found");
    }

    public void extract(String entryId, DataStore target, String targetParent,
                        ArchiveProgress progress) throws IOException {
        TarArchiveInputStream in = openStream();
        try {
            TarArchiveEntry entry;
            while ((entry = in.getNextTarEntry()) != null) {
                if (entry.isSymbolicLink()) {
                    throw new IOException("symbolic links in archives are not supported");
                }
                if (!entryId.equals(entry.getName())) continue;
                if (entry.isDirectory()) {
                    String relative = ArchivePaths.safeRelative(entry.getName());
                    ArchiveUtil.ensureDirChain(target, targetParent, relative + "/.");
                    return;
                }
                String relative = ArchivePaths.safeRelative(entry.getName());
                String parent = ArchiveUtil.ensureDirChain(target, targetParent, relative);
                OutputStream out = target.create(parent, ArchiveUtil.lastSegment(relative), true);
                try {
                    ArchiveService.copy(in, out, progress, entry.getSize());
                } finally {
                    out.close();
                }
                return;
            }
        } finally {
            in.close();
        }
        throw new IOException("archive entry not found");
    }

    public void close() throws IOException {
    }

    private TarArchiveInputStream openStream() throws IOException {
        InputStream base = ArchiveService.storeFor(archive.id).open(archive.id);
        if ("gz".equals(format)) base = new GzipCompressorInputStream(base);
        if ("bz2".equals(format)) base = new BZip2CompressorInputStream(base);
        if ("xz".equals(format)) base = new XZCompressorInputStream(base);
        return new TarArchiveInputStream(base);
    }

    private InputStream copyEntry(InputStream in, long size) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        long total = 0L;
        int count;
        while (total < size && (count = in.read(buffer)) > 0) {
            out.write(buffer, 0, count);
            total += count;
        }
        return new java.io.ByteArrayInputStream(out.toByteArray());
    }
}
