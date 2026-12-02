package com.aetherix.explorer;

public final class DataRegistry {
    public static final String LOCAL = "local";
    public static final String SAF = "saf";
    public static final String ARCHIVE = "archive";
    public static final String UNKNOWN = "unknown";

    private DataRegistry() {
    }

    public static String backendFor(String id) {
        if (id == null) return UNKNOWN;
        if (id.startsWith("/")) return LOCAL;
        if (id.startsWith("saf:")) return SAF;
        if (id.startsWith("archive:")) return ARCHIVE;
        return UNKNOWN;
    }
}
