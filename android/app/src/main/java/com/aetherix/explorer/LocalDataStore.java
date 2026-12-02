package com.aetherix.explorer;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public final class LocalDataStore implements DataStore {
    public List<DataItem> list(String parentId) throws IOException {
        List<DataItem> out = new ArrayList<DataItem>();
        File directory = new File(parentId);
        File[] children = directory.listFiles();
        if (children == null) return out;
        Arrays.sort(children, new Comparator<File>() {
            public int compare(File a, File b) {
                boolean aDir = "dir".equals(FileOps.entryType(a));
                boolean bDir = "dir".equals(FileOps.entryType(b));
                if (aDir != bDir) return aDir ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            out.add(new DataItem(child.getAbsolutePath(), child.getName(),
                    FileOps.entryType(child), child.length(), child.lastModified(),
                    DataRegistry.LOCAL, child.getAbsolutePath()));
        }
        return out;
    }

    public InputStream open(String id) throws IOException {
        return new FileInputStream(new File(id));
    }

    public OutputStream create(String parentId, String name, boolean truncate) throws IOException {
        File target = new File(new File(parentId), name);
        return new FileOutputStream(target, !truncate);
    }

    public boolean mkdir(String parentId, String name) throws IOException {
        File target = new File(new File(parentId), name);
        if (target.isDirectory()) return true;
        return target.mkdirs();
    }

    public boolean delete(String id) throws IOException {
        File target = new File(id);
        return deleteRecursive(target);
    }

    public boolean exists(String id) {
        return new File(id).exists();
    }

    public String displayPath(String id) {
        return new File(id).getAbsolutePath();
    }

    private boolean deleteRecursive(File file) throws IOException {
        if (java.nio.file.Files.isSymbolicLink(file.toPath())) return file.delete();
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (int i = 0; i < children.length; i++) {
                    deleteRecursive(children[i]);
                }
            }
        }
        return file.delete();
    }
}
