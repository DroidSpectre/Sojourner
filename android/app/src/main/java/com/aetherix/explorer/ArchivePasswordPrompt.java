package com.aetherix.explorer;

public final class ArchivePasswordPrompt {
    private static char[] password;

    private ArchivePasswordPrompt() {
    }

    public static void set(char[] value) {
        password = value;
    }

    public static char[] get() {
        return password;
    }

    public static boolean hasPassword() {
        return password != null && password.length > 0;
    }

    public static void clear() {
        password = null;
    }
}
