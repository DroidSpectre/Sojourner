package com.aetherix.explorer;

import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ArchiveCreator {
    private ArchiveCreator() {
    }

    public static DataItem create(List<DataItem> sources, String format, String outputName,
                                  String destinationId, ArchiveProgress progress)
            throws IOException {
        if (!"zip".equals(format) && !"tar".equals(format) && !"tgz".equals(format)) {
            throw new IOException("unsupported archive format: " + format);
        }
        if (sources == null || sources.isEmpty()) throw new IOException("no items selected");
        checkDestination(sources, destinationId);

        File temp = File.createTempFile("sojourner-archive", "." + format);
        State state = new State();
        OutputStream fileOut = new FileOutputStream(temp);
        try {
            if ("zip".equals(format)) {
                ZipOutputStream zip = new ZipOutputStream(fileOut);
                try {
                    for (int i = 0; i < sources.size(); i++) {
                        addZip(zip, sources.get(i), sources.get(i).name, state, progress);
                    }
                } finally {
                    zip.close();
                }
            } else {
                OutputStream tarOut = fileOut;
                GzipCompressorOutputStream gzip = null;
                if ("tgz".equals(format)) {
                    gzip = new GzipCompressorOutputStream(fileOut);
                    tarOut = gzip;
                }
                TarArchiveOutputStream tar = new TarArchiveOutputStream(tarOut);
                tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
                try {
                    for (int i = 0; i < sources.size(); i++) {
                        addTar(tar, sources.get(i), sources.get(i).name, state, progress);
                    }
                } finally {
                    tar.close();
                }
            }
        } finally {
            fileOut.close();
        }
        return publish(temp, destinationId, outputName, format);
    }

    private static void addZip(ZipOutputStream out, DataItem item, String entryName,
                               State state, ArchiveProgress progress) throws IOException {
        if (progress != null && progress.cancelled()) throw new IOException("cancelled");
        if ("link".equals(item.type) || "other".equals(item.type)) return;
        String name = ArchivePaths.safeRelative(entryName);
        state.entries++;
        state.uncompressed += item.size;
        ArchiveService.checkLimits(state.entries, state.uncompressed, 0L);
        if ("dir".equals(item.type)) {
            out.putNextEntry(new ZipEntry(name + "/"));
            out.closeEntry();
            List<DataItem> children = ArchiveService.storeFor(item.id).list(item.id);
            for (int i = 0; i < children.size(); i++) {
                addZip(out, children.get(i), name + "/" + children.get(i).name, state, progress);
            }
            return;
        }
        ZipEntry entry = new ZipEntry(name);
        entry.setSize(item.size);
        out.putNextEntry(entry);
        InputStream in = ArchiveService.storeFor(item.id).open(item.id);
        try {
            ArchiveService.copy(in, out, progress, item.size);
        } finally {
            in.close();
        }
        out.closeEntry();
    }

    private static void addTar(TarArchiveOutputStream out, DataItem item, String entryName,
                               State state, ArchiveProgress progress) throws IOException {
        if (progress != null && progress.cancelled()) throw new IOException("cancelled");
        if ("link".equals(item.type) || "other".equals(item.type)) return;
        String name = ArchivePaths.safeRelative(entryName);
        state.entries++;
        state.uncompressed += item.size;
        ArchiveService.checkLimits(state.entries, state.uncompressed, 0L);
        if ("dir".equals(item.type)) {
            TarArchiveEntry entry = new TarArchiveEntry(name + "/");
            out.putArchiveEntry(entry);
            out.closeArchiveEntry();
            List<DataItem> children = ArchiveService.storeFor(item.id).list(item.id);
            for (int i = 0; i < children.size(); i++) {
                addTar(out, children.get(i), name + "/" + children.get(i).name,
                        state, progress);
            }
            return;
        }
        TarArchiveEntry entry = new TarArchiveEntry(name);
        entry.setSize(item.size);
        out.putArchiveEntry(entry);
        InputStream in = ArchiveService.storeFor(item.id).open(item.id);
        try {
            ArchiveService.copy(in, out, progress, item.size);
        } finally {
            in.close();
        }
        out.closeArchiveEntry();
    }

    private static void checkDestination(List<DataItem> sources, String destinationId)
            throws IOException {
        if (!DataRegistry.LOCAL.equals(DataRegistry.backendFor(destinationId))) return;
        String canonicalDestination = FileOps.canonical(destinationId);
        for (int i = 0; i < sources.size(); i++) {
            String source = FileOps.canonical(sources.get(i).id);
            if (canonicalDestination.equals(source)
                    || canonicalDestination.startsWith(source + File.separator)) {
                throw new IOException("archive destination is inside the source");
            }
        }
    }

    private static DataItem publish(File temp, String destinationId, String outputName,
                                    String format) throws IOException {
        if (DataRegistry.LOCAL.equals(DataRegistry.backendFor(destinationId))) {
            File parent = new File(destinationId);
            if (!parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("could not create " + destinationId);
            }
            File target = new File(parent, outputName);
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return new DataItem(target.getAbsolutePath(), outputName, format,
                    target.length(), target.lastModified(), DataRegistry.LOCAL, format);
        }
        DataStore store = ArchiveService.storeFor(destinationId);
        if (store == null) throw new IOException("archive destination is unavailable");
        InputStream in = Files.newInputStream(temp.toPath());
        OutputStream out = store.create(destinationId, outputName, true);
        try {
            ArchiveService.copy(in, out, null, temp.length());
        } finally {
            out.close();
            in.close();
        }
        String id = destinationId + "/" + outputName;
        return new DataItem(id, outputName, format, temp.length(),
                System.currentTimeMillis(), DataRegistry.SAF, format);
    }

    private static final class State {
        int entries;
        long uncompressed;
    }
}
