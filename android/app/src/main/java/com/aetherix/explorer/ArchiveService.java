package com.aetherix.explorer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

public final class ArchiveService {
    public static final int MAX_ENTRIES = 10000;
    public static final long MAX_UNCOMPRESSED = 2L * 1024L * 1024L * 1024L;
    public static final int MAX_RATIO = 200;

    private static final Map<String, DataStore> STORES = new HashMap<String, DataStore>();
    private static final LocalDataStore LOCAL = new LocalDataStore();

    private ArchiveService() {
    }

    public static void register(String backend, DataStore store) {
        STORES.put(backend, store);
    }

    public static DataStore storeFor(String id) {
        String backend = DataRegistry.backendFor(id);
        if (DataRegistry.SAF.equals(backend)) return STORES.get(DataRegistry.SAF);
        return LOCAL;
    }

    public static ArchiveHandle open(DataItem archive) throws IOException {
        String format = formatOf(archive);
        boolean temporary = !DataRegistry.LOCAL.equals(DataRegistry.backendFor(archive.id));
        if ("zip".equals(format)) {
            return new ZipArchive(materialize(archive), ArchivePasswordPrompt.get(), temporary);
        }
        if ("rar".equals(format)) {
            return new RarArchive(materialize(archive), ArchivePasswordPrompt.get(), temporary);
        }
        if ("tar".equals(format)) return new TarArchive(archive, format);
        if ("gz".equals(format) || "bz2".equals(format) || "xz".equals(format)) {
            if (isTarCompressedName(archive.name)) return new TarArchive(archive, format);
            return new SingleStreamArchive(archive, format);
        }
        throw new IOException("unsupported archive format");
    }

    private static boolean isTarCompressedName(String name) {
        if (name == null) return false;
        String lower = name.toLowerCase();
        return lower.endsWith(".tar.gz") || lower.endsWith(".tgz")
                || lower.endsWith(".tar.bz2") || lower.endsWith(".tbz2")
                || lower.endsWith(".tar.xz") || lower.endsWith(".txz");
    }

    public static String formatOf(DataItem archive) throws IOException {
        byte[] head = new byte[8];
        InputStream in = storeFor(archive.id).open(archive.id);
        try {
            int count = in.read(head);
            if (count < 0) count = 0;
            byte[] actual = new byte[count];
            System.arraycopy(head, 0, actual, 0, count);
            return ArchiveFormatDetector.detect(archive.name, actual);
        } finally {
            in.close();
        }
    }

    public static File materialize(DataItem archive) throws IOException {
        if (DataRegistry.LOCAL.equals(DataRegistry.backendFor(archive.id))) {
            return new File(archive.id);
        }
        File temp = File.createTempFile("sojourner-archive", ".bin");
        InputStream in = storeFor(archive.id).open(archive.id);
        OutputStream out = Files.newOutputStream(temp.toPath());
        try {
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = in.read(buffer)) > 0) out.write(buffer, 0, count);
        } finally {
            out.close();
            in.close();
        }
        return temp;
    }

    public static void checkLimits(int entries, long uncompressed, long compressed)
            throws IOException {
        if (entries > MAX_ENTRIES) throw new IOException("archive has too many entries");
        if (uncompressed > MAX_UNCOMPRESSED) throw new IOException("archive is too large");
        if (compressed > 0 && uncompressed > compressed * MAX_RATIO) {
            throw new IOException("archive compression ratio is too high");
        }
    }

    public static void copy(InputStream in, OutputStream out, ArchiveProgress progress,
                            long total) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long done = 0L;
        int count;
        while ((count = in.read(buffer)) > 0) {
            if (progress != null && progress.cancelled()) {
                throw new IOException("cancelled");
            }
            out.write(buffer, 0, count);
            done += count;
            if (progress != null) progress.onProgress(done, total);
        }
    }
}
