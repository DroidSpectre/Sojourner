package com.aetherix.explorer;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class FileOps {
    private FileOps() {
    }

    public static boolean isSame(String left, String right) throws IOException {
        File a = new File(left);
        File b = new File(right);
        if (!a.exists() || !b.exists()) return false;
        return Files.isSameFile(a.toPath(), b.toPath());
    }

    public static boolean isInside(String child, String parent) throws IOException {
        String canonicalChild = canonical(child);
        String canonicalParent = canonical(parent);
        if (canonicalChild.equals(canonicalParent)) return true;
        String prefix = canonicalParent.endsWith(File.separator)
                ? canonicalParent
                : canonicalParent + File.separator;
        return canonicalChild.startsWith(prefix);
    }

    public static boolean isSymbolicLink(String path) {
        return Files.isSymbolicLink(Paths.get(path));
    }

    public static String entryType(File file) {
        if (Files.isSymbolicLink(file.toPath())) return "link";
        if (file.isDirectory()) return "dir";
        if (file.isFile()) return "file";
        return "other";
    }

    public static long directorySize(File directory) throws IOException {
        if (isSymbolicLink(directory.getPath())) return 0L;
        if (directory.isFile()) return directory.length();
        if (!directory.isDirectory()) return 0L;
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        long total = 0L;
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            if (isSymbolicLink(child.getPath())) continue;
            if (child.isDirectory()) {
                total += directorySize(child);
            } else if (child.isFile()) {
                total += child.length();
            }
        }
        return total;
    }

    public static boolean isAllowedContentPath(String path) {
        try {
            String canonical = canonical(path);
            String[] roots = {
                    "/sdcard",
                    "/storage",
                    "/sdcard/Android/.Trash/com.aetherix.explorer"
            };
            for (int i = 0; i < roots.length; i++) {
                String root = canonical(roots[i]);
                if (canonical.equals(root) || canonical.startsWith(root + File.separator)) {
                    return true;
                }
            }
            return false;
        } catch (IOException failure) {
            return false;
        }
    }

    public static boolean canWriteDirectory(File directory) {
        if (directory == null || !directory.isDirectory()) return false;
        try {
            Path probe = directory.toPath().resolve(".write-test-" + System.nanoTime());
            Files.createFile(probe);
            Files.delete(probe);
            return true;
        } catch (IOException failure) {
            return false;
        }
    }

    public static String canonical(String path) throws IOException {
        return new File(path).getCanonicalPath();
    }
}
