package com.aetherix.explorer;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class TrashIndex {
    private TrashIndex() {
    }

    public static List<TrashRecord> read(File file) throws IOException {
        List<TrashRecord> records = new ArrayList<TrashRecord>();
        if (!file.exists()) return records;
        BufferedReader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8);
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.length() == 0) continue;
                String[] fields = line.split("\t", -1);
                if (fields.length != 7) throw new IOException("corrupt trash index line");
                try {
                    records.add(new TrashRecord(
                            fields[0],
                            decode(fields[4]),
                            fields[1],
                            decode(fields[5]),
                            Long.parseLong(fields[2]),
                            Long.parseLong(fields[3]),
                            decode(fields[6])));
                } catch (RuntimeException failure) {
                    throw new IOException("corrupt trash index record", failure);
                }
            }
        } finally {
            reader.close();
        }
        return records;
    }

    public static void write(File file, List<TrashRecord> records) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("could not create " + parent.getAbsolutePath());
        }
        File temp = new File(parent, file.getName() + ".tmp");
        BufferedWriter writer = Files.newBufferedWriter(temp.toPath(), StandardCharsets.UTF_8);
        try {
            for (int i = 0; i < records.size(); i++) {
                TrashRecord record = records.get(i);
                writer.write(record.id);
                writer.write('\t');
                writer.write(record.type);
                writer.write('\t');
                writer.write(Long.toString(record.trashedAt));
                writer.write('\t');
                writer.write(Long.toString(record.size));
                writer.write('\t');
                writer.write(encode(record.name));
                writer.write('\t');
                writer.write(encode(record.originalPath));
                writer.write('\t');
                writer.write(encode(record.storageId));
                writer.newLine();
            }
        } finally {
            writer.close();
        }
        try {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException fallback) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }

    public static final class TrashRecord {
        public final String id;
        public final String name;
        public final String type;
        public final String originalPath;
        public final long trashedAt;
        public final long size;
        public final String storageId;

        public TrashRecord(String id, String name, String type, String originalPath,
                           long trashedAt, long size, String storageId) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.originalPath = originalPath;
            this.trashedAt = trashedAt;
            this.size = size;
            this.storageId = storageId;
        }
    }
}
