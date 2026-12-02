package com.aetherix.explorer;

import java.io.IOException;
import java.util.List;

final class ArchiveUtil {
    private ArchiveUtil() {
    }

    static String lastSegment(String relative) throws IOException {
        String safe = ArchivePaths.safeRelative(relative);
        int slash = safe.lastIndexOf('/');
        return slash < 0 ? safe : safe.substring(slash + 1);
    }

    static String ensureDirChain(DataStore target, String parentId, String relative)
            throws IOException {
        String safe = ArchivePaths.safeRelative(relative);
        int slash = safe.lastIndexOf('/');
        if (slash < 0) return parentId;
        String[] parts = safe.substring(0, slash).split("/");
        String current = parentId;
        for (int i = 0; i < parts.length; i++) {
            String id = childByName(target, current, parts[i]);
            if (id == null) {
                target.mkdir(current, parts[i]);
                id = childByName(target, current, parts[i]);
            }
            if (id == null) throw new IOException("could not create directory " + parts[i]);
            current = id;
        }
        return current;
    }

    static String childId(DataStore target, String parentId, String name) throws IOException {
        if (DataRegistry.SAF.equals(DataRegistry.backendFor(parentId))) {
            List<DataItem> children = target.list(parentId);
            for (int i = 0; i < children.size(); i++) {
                if (name.equals(children.get(i).name)) return children.get(i).id;
            }
        }
        if (parentId.endsWith("/")) return parentId + name;
        return parentId + "/" + name;
    }

    static String childByName(DataStore target, String parentId, String name)
            throws IOException {
        List<DataItem> children = target.list(parentId);
        for (int i = 0; i < children.size(); i++) {
            if (name.equals(children.get(i).name)) return children.get(i).id;
        }
        return null;
    }
}
