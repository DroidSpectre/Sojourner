package com.aetherix.explorer;

import com.github.junrar.Archive;
import com.github.junrar.rarfile.FileHeader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class RarArchive implements ArchiveHandle {
    private final Archive archive;
    private final List<FileHeader> headers;
    private final File materializedFile;
    private final boolean deleteOnClose;

    public RarArchive(File file, char[] password) throws IOException {
        this(file, password, false);
    }

    public RarArchive(File file, char[] password, boolean deleteOnClose) throws IOException {
        this.materializedFile = file;
        this.deleteOnClose = deleteOnClose;
        try {
            this.archive = password == null
                    ? new Archive(file)
                    : new Archive(file, new String(password));
            this.headers = archive.getFileHeaders();
        } catch (Exception failure) {
            throw new IOException("could not open RAR archive", failure);
        }
    }

    public List<ArchiveEntryItem> list() throws IOException {
        List<ArchiveEntryItem> out = new ArrayList<ArchiveEntryItem>();
        long total = 0L;
        for (int i = 0; i < headers.size(); i++) {
            FileHeader header = headers.get(i);
            long size = header.isDirectory() ? 0L : header.getUnpSize();
            total += size;
            ArchiveService.checkLimits(out.size() + 1, total, header.getFullPackSize());
            String name = header.getFileNameString();
            out.add(new ArchiveEntryItem(name, name,
                    header.isDirectory() ? "dir" : "file", size,
                    header.getMTime() == null ? 0L : header.getMTime().getTime(),
                    header.isDirectory(), header.isEncrypted() ? "encrypted" : ""));
        }
        return out;
    }

    public InputStream open(String entryId) throws IOException {
        FileHeader header = find(entryId);
        if (header == null) throw new IOException("archive entry not found");
        InputStream in = archive.getInputStream(header);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        int count;
        while ((count = in.read(buffer)) > 0) out.write(buffer, 0, count);
        in.close();
        return new ByteArrayInputStream(out.toByteArray());
    }

    public void extract(String entryId, DataStore target, String targetParent,
                        ArchiveProgress progress) throws IOException {
        FileHeader header = find(entryId);
        if (header == null) throw new IOException("archive entry not found");
        String relative = ArchivePaths.safeRelative(header.getFileNameString());
        String parent = ArchiveUtil.ensureDirChain(target, targetParent, relative);
        OutputStream out = target.create(parent, ArchiveUtil.lastSegment(relative), true);
        InputStream in = archive.getInputStream(header);
        try {
            ArchiveService.copy(in, out, progress, header.getUnpSize());
        } finally {
            out.close();
            in.close();
        }
    }

    public void close() throws IOException {
        archive.close();
        if (deleteOnClose && materializedFile != null) materializedFile.delete();
    }

    private FileHeader find(String entryId) {
        for (int i = 0; i < headers.size(); i++) {
            if (entryId.equals(headers.get(i).getFileNameString())) return headers.get(i);
        }
        return null;
    }
}
