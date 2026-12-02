import com.aetherix.explorer.DataItem;

public final class DataItemTest {
    public static void main(String[] args) throws Exception {
        DataItem item = new DataItem("/sdcard/a.txt", "a.txt", "file",
                12L, 99L, "local", "meta");
        check("/sdcard/a.txt".equals(item.id), "id");
        check("a.txt".equals(item.name), "name");
        check("file".equals(item.type), "type");
        check(item.size == 12L, "size");
        check(item.mtime == 99L, "mtime");
        check("local".equals(item.backend), "backend");
        check("meta".equals(item.meta), "meta");
        System.out.println("DataItemTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
