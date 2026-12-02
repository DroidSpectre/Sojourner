import com.aetherix.explorer.ArchiveFormatDetector;

public final class ArchiveFormatDetectorTest {
    public static void main(String[] args) throws Exception {
        check("zip".equals(ArchiveFormatDetector.detect("a.zip", new byte[] {'P', 'K', 3, 4})),
                "zip magic");
        check("rar".equals(ArchiveFormatDetector.detect("a.rar", new byte[] {'R', 'a', 'r', '!'})) ,
                "rar magic");
        check("gz".equals(ArchiveFormatDetector.detect("a.gz", new byte[] {(byte) 0x1f, (byte) 0x8b, 0, 0})),
                "gz magic");
        check("bz2".equals(ArchiveFormatDetector.detect("a.bz2", new byte[] {'B', 'Z', 'h', '9'})),
                "bz2 magic");
        check("xz".equals(ArchiveFormatDetector.detect("a.xz", new byte[] {(byte) 0xfd, '7', 'z', 'X'})),
                "xz magic");
        check("unknown".equals(ArchiveFormatDetector.detect("a.txt", new byte[] {1, 2, 3, 4})),
                "unknown magic");
        System.out.println("ArchiveFormatDetectorTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
