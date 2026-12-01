import com.aetherix.explorer.FileOps;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FileOpsTest {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("fileops-test");
        Path source = root.resolve("source.txt");
        Path copy = root.resolve("copy.txt");
        Path dir = Files.createDirectory(root.resolve("dir"));
        Path nested = Files.createDirectory(dir.resolve("nested"));
        Path link = root.resolve("dir-link");
        Files.write(source, new byte[] { 1, 2, 3 });
        Files.createLink(copy, source);
        Files.createSymbolicLink(link, dir);

        check(FileOps.isSame(source.toString(), copy.toString()), "same file via hard link");
        check(!FileOps.isSame(source.toString(), nested.toString()), "different files");
        check(FileOps.isInside(nested.toString(), dir.toString()), "nested path is inside parent");
        check(!FileOps.isInside(dir.toString(), nested.toString()), "parent is not inside nested path");
        check(FileOps.isSymbolicLink(link.toString()), "symlink detected");
        check("link".equals(FileOps.entryType(link.toFile())), "symlink classified as link");
        check("dir".equals(FileOps.entryType(dir.toFile())), "directory classified as dir");
        check("file".equals(FileOps.entryType(source.toFile())), "file classified as file");

        Path sizedRoot = Files.createDirectory(root.resolve("sized"));
        Path sizedChild = Files.createDirectory(root.resolve("sized-child"));
        Files.write(sizedRoot.resolve("a.bin"), new byte[5]);
        Files.write(sizedChild.resolve("b.bin"), new byte[100]);
        Path sizedLink = sizedRoot.resolve("child-link");
        Files.createSymbolicLink(sizedLink, sizedChild);
        check(FileOps.directorySize(sizedRoot.toFile()) == 5L, "directorySize skips symlink");

        check(FileOps.isAllowedContentPath("/sdcard/Download/a.txt"), "allowed content path");
        check(!FileOps.isAllowedContentPath("/data/data/app/a.txt"), "rejected content path");
        check(FileOps.canWriteDirectory(root.toFile()), "writable directory");
        check(!FileOps.canWriteDirectory(root.resolve("missing").toFile()),
                "missing directory not writable");

        Files.delete(sizedLink);
        Files.delete(sizedChild.resolve("b.bin"));
        Files.delete(sizedChild);
        Files.delete(sizedRoot.resolve("a.bin"));
        Files.delete(sizedRoot);
        Files.delete(copy);
        Files.delete(link);
        Files.delete(nested);
        Files.delete(dir);
        Files.delete(source);
        Files.delete(root);
        System.out.println("FileOpsTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
