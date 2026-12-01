import com.aetherix.explorer.TrashIndex;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class TrashIndexTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("trash-index-test");
        File index = root.resolve("index.tsv").toFile();
        List<TrashIndex.TrashRecord> records = new ArrayList<TrashIndex.TrashRecord>();
        records.add(new TrashIndex.TrashRecord("id-1", "note.txt", "file",
                "/sdcard/Download/note.txt", 1700000000000L, 1234L, "internal"));
        records.add(new TrashIndex.TrashRecord("id-2", "proje\tct", "dir",
                "/sdcard/Download/proje\tct", 1700000000001L, 5678L, "sdcard"));

        TrashIndex.write(index, records);
        List<TrashIndex.TrashRecord> loaded = TrashIndex.read(index);
        check(loaded.size() == 2, "record count");
        assertRecord(records.get(0), loaded.get(0));
        assertRecord(records.get(1), loaded.get(1));
        check(!new File(root.toFile(), "index.tsv.tmp").exists(), "temp index removed");

        Files.write(index.toPath(), "corrupt\n".getBytes(StandardCharsets.UTF_8));
        boolean threw = false;
        try {
            TrashIndex.read(index);
        } catch (java.io.IOException expected) {
            threw = true;
        }
        check(threw, "corrupt index throws IOException");

        Files.delete(index.toPath());
        Files.delete(root);
        System.out.println("TrashIndexTest OK");
    }

    private static void assertRecord(TrashIndex.TrashRecord expected,
                                     TrashIndex.TrashRecord actual) {
        check(expected.id.equals(actual.id), "id");
        check(expected.name.equals(actual.name), "name");
        check(expected.type.equals(actual.type), "type");
        check(expected.originalPath.equals(actual.originalPath), "originalPath");
        check(expected.trashedAt == actual.trashedAt, "trashedAt");
        check(expected.size == actual.size, "size");
        check(expected.storageId.equals(actual.storageId), "storageId");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
