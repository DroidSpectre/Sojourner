import com.aetherix.explorer.ArchivePaths;

public final class ArchivePathsTest {
    public static void main(String[] args) throws Exception {
        check("b.txt".equals(ArchivePaths.safeRelative("a/../b.txt")), "collapse parent segment");
        check("dir/b.txt".equals(ArchivePaths.safeRelative("dir\\b.txt")), "normalize backslash");
        check("dir/b.txt".equals(ArchivePaths.safeRelative("./dir//b.txt")), "normalize dot and slash");

        boolean threw = false;
        try {
            ArchivePaths.safeRelative("../evil");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject parent traversal");

        threw = false;
        try {
            ArchivePaths.safeRelative("/abs/evil");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject absolute entry");

        String base = "/tmp/out";
        String safe = ArchivePaths.safeDestination(base, "dir/b.txt");
        check(safe.startsWith(base), "safe destination inside base");

        threw = false;
        try {
            ArchivePaths.safeDestination(base, "/abs/evil");
        } catch (Exception expected) {
            threw = true;
        }
        check(threw, "reject unsafe destination");

        System.out.println("ArchivePathsTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
