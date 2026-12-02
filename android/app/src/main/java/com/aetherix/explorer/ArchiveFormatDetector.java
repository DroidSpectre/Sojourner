package com.aetherix.explorer;

public final class ArchiveFormatDetector {
    private ArchiveFormatDetector() {
    }

    public static String detect(String name, byte[] head) {
        if (head != null && head.length >= 4) {
            if (head[0] == 'P' && head[1] == 'K' && head[2] == 3 && head[3] == 4) {
                return "zip";
            }
            if (head[0] == 'R' && head[1] == 'a' && head[2] == 'r' && head[3] == '!') {
                return "rar";
            }
            if ((head[0] & 0xFF) == 0x1F && (head[1] & 0xFF) == 0x8B) {
                return "gz";
            }
            if (head[0] == 'B' && head[1] == 'Z' && head[2] == 'h') {
                return "bz2";
            }
            if ((head[0] & 0xFF) == 0xFD && head[1] == '7' && head[2] == 'z' && head[3] == 'X') {
                return "xz";
            }
        }
        if (name == null) return "unknown";
        String lower = name.toLowerCase();
        if (lower.endsWith(".zip") || lower.endsWith(".apk")) return "zip";
        if (lower.endsWith(".rar")) return "rar";
        if (lower.endsWith(".tar.gz") || lower.endsWith(".tgz") || lower.endsWith(".gz")) return "gz";
        if (lower.endsWith(".tar.bz2") || lower.endsWith(".bz2")) return "bz2";
        if (lower.endsWith(".tar.xz") || lower.endsWith(".txz") || lower.endsWith(".xz")) return "xz";
        if (lower.endsWith(".tar")) return "tar";
        return "unknown";
    }
}
