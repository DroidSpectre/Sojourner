package com.aetherix.explorer;

import android.content.Context;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

final class AppLogStore {
    private static final String FILE_NAME = "sojourner-log.tsv";
    private static final int MAX_ENTRIES = 1000;

    private AppLogStore() {
    }

    private static File file(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), FILE_NAME);
    }

    static synchronized void log(Context context, String category, String event, String message) {
        try {
            File target = file(context);
            String line = AppLog.format(System.currentTimeMillis(), category, event, message)
                    + "\n";
            Files.write(target.toPath(), line.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            trim(target);
        } catch (IOException ignored) {
        }
    }

    static synchronized List<String> read(Context context, int limit) {
        List<String> out = new ArrayList<String>();
        File target = file(context);
        if (!target.exists()) return out;
        try {
            BufferedReader reader = Files.newBufferedReader(target.toPath(), StandardCharsets.UTF_8);
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.length() > 0) out.add(line);
                }
            } finally {
                reader.close();
            }
        } catch (IOException ignored) {
            return out;
        }
        List<String> reversed = new ArrayList<String>();
        for (int i = out.size() - 1; i >= 0 && reversed.size() < limit; i--) {
            reversed.add(out.get(i));
        }
        return reversed;
    }

    static synchronized void clear(Context context) {
        File target = file(context);
        if (target.exists()) target.delete();
    }

    private static void trim(File target) throws IOException {
        List<String> lines = new ArrayList<String>();
        BufferedReader reader = Files.newBufferedReader(target.toPath(), StandardCharsets.UTF_8);
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.length() > 0) lines.add(line);
            }
        } finally {
            reader.close();
        }
        if (lines.size() <= MAX_ENTRIES) return;
        BufferedWriter writer = Files.newBufferedWriter(target.toPath(), StandardCharsets.UTF_8);
        try {
            for (int i = lines.size() - MAX_ENTRIES; i < lines.size(); i++) {
                writer.write(lines.get(i));
                writer.newLine();
            }
        } finally {
            writer.close();
        }
    }
}
