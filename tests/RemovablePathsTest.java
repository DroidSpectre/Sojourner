import com.aetherix.explorer.RemovablePaths;

public final class RemovablePathsTest {
    public static void main(String[] args) throws Exception {
        String root = RemovablePaths.rootFromExternalFilesDir(
                "/storage/ABCD-1234/Android/data/com.aetherix.explorer/files",
                "com.aetherix.explorer");
        check("/storage/ABCD-1234".equals(root), "derive removable root");

        boolean threw = false;
        try {
            RemovablePaths.rootFromExternalFilesDir(null, "com.aetherix.explorer");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject null path");

        threw = false;
        try {
            RemovablePaths.rootFromExternalFilesDir(
                    "/storage/ABCD-1234/Download", "com.aetherix.explorer");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject unrelated path");

        threw = false;
        try {
            RemovablePaths.rootFromExternalFilesDir(
                    "/storage/ABCD-1234/Android/data/other.package/files",
                    "com.aetherix.explorer");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject wrong package path");

        System.out.println("RemovablePathsTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
