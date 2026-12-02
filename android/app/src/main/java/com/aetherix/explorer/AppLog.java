package com.aetherix.explorer;

public final class AppLog {
    private static final int MAX_MESSAGE = 500;

    private AppLog() {
    }

    public static String sanitize(String value) {
        if (value == null) return "";
        String cleaned = value.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
        if (cleaned.length() > MAX_MESSAGE) return cleaned.substring(0, MAX_MESSAGE);
        return cleaned;
    }

    public static String format(long timestamp, String category, String event, String message) {
        return timestamp + "\t" + sanitize(category) + "\t" + sanitize(event)
                + "\t" + sanitize(message);
    }
}
