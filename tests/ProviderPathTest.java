import com.aetherix.explorer.FileOps;

public final class ProviderPathTest {
    public static void main(String[] args) throws Exception {
        check(FileOps.isAllowedContentPath("/sdcard/Download/a.txt"),
                "shared storage allowed");
        check(FileOps.isAllowedContentPath("/sdcard/Android/.Trash/com.aetherix.explorer/x"),
                "trash root allowed");
        check(!FileOps.isAllowedContentPath("/data/data/app/a.txt"),
                "private app data rejected");
        check(!FileOps.isAllowedContentPath("/sdcard/../../data/data/app/a.txt"),
                "traversal rejected");
        System.out.println("ProviderPathTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
