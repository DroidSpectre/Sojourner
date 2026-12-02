package com.aetherix.explorer;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class RemovableStore {
    private RemovableStore() {
    }

    public static boolean hasDirect(Context context) {
        if (Build.VERSION.SDK_INT >= 30) return Environment.isExternalStorageManager();
        return context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasSaf(Context context) {
        return SafTreeStore.hasGrant(context);
    }

    public static List<DataItem> volumes(Context context) {
        List<DataItem> out = new ArrayList<DataItem>();
        List<String> paths = new ArrayList<String>();
        File[] externalDirs = context.getExternalFilesDirs(null);
        if (externalDirs != null) {
            for (int i = 1; i < externalDirs.length; i++) {
                if (externalDirs[i] == null) continue;
                try {
                    String root = RemovablePaths.rootFromExternalFilesDir(
                            externalDirs[i].getAbsolutePath(), context.getPackageName());
                    add(out, paths, root, "SDCard" + (out.size() == 0 ? "" : " " + (out.size() + 1)),
                            "external files directory");
                } catch (IOException ignored) {
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            StorageManager manager = (StorageManager) context.getSystemService(
                    Context.STORAGE_SERVICE);
            if (manager != null) {
                List<StorageVolume> storageVolumes = manager.getStorageVolumes();
                for (int i = 0; i < storageVolumes.size(); i++) {
                    StorageVolume volume = storageVolumes.get(i);
                    if (!volume.isRemovable()) continue;
                    String state = volume.getState();
                    if (!Environment.MEDIA_MOUNTED.equals(state)
                            && !Environment.MEDIA_MOUNTED_READ_ONLY.equals(state)) continue;
                    File directory = volume.getDirectory();
                    if (directory == null) continue;
                    String description = volume.getDescription(context);
                    if (description == null) description = "Removable storage";
                    add(out, paths, directory.getAbsolutePath(),
                            "SDCard" + (out.size() == 0 ? "" : " " + (out.size() + 1)),
                            description);
                }
            }
        }
        return out;
    }

    public static Intent safIntent(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            StorageManager manager = (StorageManager) context.getSystemService(
                    Context.STORAGE_SERVICE);
            if (manager != null) {
                List<StorageVolume> storageVolumes = manager.getStorageVolumes();
                for (int i = 0; i < storageVolumes.size(); i++) {
                    StorageVolume volume = storageVolumes.get(i);
                    if (!volume.isRemovable()) continue;
                    return volume.createOpenDocumentTreeIntent();
                }
            }
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        return intent;
    }

    private static void add(List<DataItem> out, List<String> paths, String path,
                            String label, String meta) {
        try {
            String canonical = new File(path).getCanonicalPath();
            if (paths.contains(canonical)) return;
            paths.add(canonical);
            out.add(new DataItem(canonical, label, "dir", 0L, 0L,
                    DataRegistry.LOCAL, meta));
        } catch (IOException ignored) {
        }
    }
}
