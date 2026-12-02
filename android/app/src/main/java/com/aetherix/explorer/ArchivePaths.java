package com.aetherix.explorer;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class ArchivePaths {
    private ArchivePaths() {
    }

    public static String safeRelative(String entryName) throws IOException {
        if (entryName == null || entryName.length() == 0) {
            throw new IOException("empty archive entry name");
        }
        String normalized = entryName.replace('\\', '/');
        if (normalized.startsWith("/")) {
            throw new IOException("absolute archive entry path");
        }
        String[] segments = normalized.split("/");
        List<String> kept = new ArrayList<String>();
        for (int i = 0; i < segments.length; i++) {
            String segment = segments[i];
            if (segment.length() == 0 || ".".equals(segment)) continue;
            if ("..".equals(segment)) {
                if (kept.isEmpty()) throw new IOException("archive entry escapes destination");
                kept.remove(kept.size() - 1);
                continue;
            }
            kept.add(segment);
        }
        if (kept.isEmpty()) throw new IOException("archive entry has no file name");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < kept.size(); i++) {
            if (i > 0) out.append('/');
            out.append(kept.get(i));
        }
        return out.toString();
    }

    public static String safeDestination(String base, String entryName) throws IOException {
        File root = new File(base).getCanonicalFile();
        File target = new File(root, safeRelative(entryName)).getCanonicalFile();
        String rootPath = root.getAbsolutePath();
        String targetPath = target.getAbsolutePath();
        if (!targetPath.startsWith(rootPath + File.separator)) {
            throw new IOException("archive entry escapes destination");
        }
        return targetPath;
    }
}
