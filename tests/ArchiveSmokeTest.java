import com.aetherix.explorer.ArchiveCreator;
import com.aetherix.explorer.ArchiveEntryItem;
import com.aetherix.explorer.ArchiveHandle;
import com.aetherix.explorer.ArchiveProgress;
import com.aetherix.explorer.ArchiveService;
import com.aetherix.explorer.DataItem;
import com.aetherix.explorer.LocalDataStore;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ArchiveSmokeTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("archive-smoke");
        Path source = root.resolve("hello.txt");
        Files.write(source, "hello archive".getBytes(StandardCharsets.UTF_8));

        List<DataItem> sources = new ArrayList<DataItem>();
        sources.add(new DataItem(source.toAbsolutePath().toString(), "hello.txt",
                "file", Files.size(source), 0L, "local", ""));

        ArchiveProgress progress = new ArchiveProgress() {
            public void onProgress(long done, long total) {
            }

            public boolean cancelled() {
                return false;
            }
        };

        checkRoundTrip(sources, root, "zip", "out.zip", progress);
        checkRoundTrip(sources, root, "tar", "out.tar", progress);
        checkSingleGzip(root, progress);

        Files.deleteIfExists(source);
        System.out.println("ArchiveSmokeTest OK");
    }

    private static void checkRoundTrip(List<DataItem> sources, Path root, String format,
                                       String archiveName, ArchiveProgress progress)
            throws Exception {
        DataItem archive = ArchiveCreator.create(sources, format, archiveName,
                root.toAbsolutePath().toString(), progress);
        check(new File(archive.id).isFile(), "archive created: " + format);

        ArchiveHandle handle = ArchiveService.open(archive);
        List<ArchiveEntryItem> entries = handle.list();
        check(entries.size() >= 1, "archive has entries: " + format);
        handle.extract(entries.get(0).id, new LocalDataStore(),
                root.toAbsolutePath().toString(), progress);
        handle.close();

        File extracted = new File(root.toFile(), entries.get(0).name);
        check(extracted.isFile(), "entry extracted: " + format);
        String value = new String(Files.readAllBytes(extracted.toPath()),
                StandardCharsets.UTF_8);
        check("hello archive".equals(value), "entry content: " + format);
    }

    private static void checkSingleGzip(Path root, ArchiveProgress progress) throws Exception {
        Path gz = root.resolve("single.txt.gz");
        java.io.OutputStream gzOut = new java.util.zip.GZIPOutputStream(
                Files.newOutputStream(gz));
        gzOut.write("single stream".getBytes(StandardCharsets.UTF_8));
        gzOut.close();
        DataItem archive = new DataItem(gz.toAbsolutePath().toString(), "single.txt.gz",
                "file", Files.size(gz), 0L, "local", "");
        ArchiveHandle handle = ArchiveService.open(archive);
        List<ArchiveEntryItem> entries = handle.list();
        check(entries.size() == 1, "single gz entry count");
        check("single.txt".equals(entries.get(0).name), "single gz entry name");
        handle.extract(entries.get(0).id, new LocalDataStore(),
                root.toAbsolutePath().toString(), progress);
        handle.close();
        File extracted = new File(root.toFile(), "single.txt");
        check(extracted.isFile(), "single gz extracted");
        String value = new String(Files.readAllBytes(extracted.toPath()),
                StandardCharsets.UTF_8);
        check("single stream".equals(value), "single gz content");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
