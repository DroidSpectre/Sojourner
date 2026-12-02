package com.aetherix.explorer;

import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.FileHeader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class ZipArchive implements ArchiveHandle {
    private final ZipFile zip;
    private final List<FileHeader> headers;
    private final File materializedFile;
    private final boolean deleteOnClose;

    public ZipArchive(File file, char[] password) throws IOException {
        this(file, password, false);
    }

    public ZipArchive(File file, char[] password, boolean deleteOnClose) throws IOException {
        this.materializedFile = file;
        this.deleteOnClose = deleteOnClose;
        this.zip = password == null ? new ZipFile(file) : new ZipFile(file, password);
        this.headers = zip.getFileHeaders();
        if (zip.isSplitArchive()) {
            throw new IOException("split ZIP archives are not fully supported");
        }
    }

    public List<ArchiveEntryItem> list() throws IOException {
        List<ArchiveEntryItem> out = new ArrayList<ArchiveEntryItem>();
        long total = 0L;
        for (int i = 0; i < headers.size(); i++) {
            FileHeader header = headers.get(i);
            total += header.getUncompressedSize();
            ArchiveService.checkLimits(headers.size(), total, 0L);
            String name = header.getFileName();
            out.add(new ArchiveEntryItem(name, name,
                    header.isDirectory() ? "dir" : "file", header.getUncompressedSize(),
                    0L, header.isDirectory(), header.isEncrypted() ? "encrypted" : ""));
        }
        return out;
    }

    public InputStream open(String entryId) throws IOException {
        FileHeader header = find(entryId);
        if (header == null) throw new IOException("archive entry not found");
        return zip.getInputStream(header);
    }

    public void extract(String entryId, DataStore target, String targetParent,
                        ArchiveProgress progress) throws IOException {
        FileHeader header = find(entryId);
        if (header == null) throw new IOException("archive entry not found");
        String relative = ArchivePaths.safeRelative(header.getFileName());
        String parent = ArchiveUtil.ensureDirChain(target, targetParent, relative);
        String name = ArchiveUtil.lastSegment(relative);
        InputStream in = zip.getInputStream(header);
        OutputStream out = target.create(parent, name, true);
        try {
            ArchiveService.copy(in, out, progress, header.getUncompressedSize());
        } finally {
            out.close();
            in.close();
        }
    }

    public void close() throws IOException {
        zip.close();
        if (deleteOnClose && materializedFile != null) materializedFile.delete();
    }

    private FileHeader find(String entryId) {
        for (int i = 0; i < headers.size(); i++) {
            if (entryId.equals(headers.get(i).getFileName())) return headers.get(i);
        }
        return null;
    }
}
