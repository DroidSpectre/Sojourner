package com.aetherix.explorer;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.util.List;

public final class SafTreeStore {
    public static final int REQUEST_SD = 3108;
    private static final String PREFS = "sojourner_prefs";
    private static final String KEY = "saf_tree_uri";

    private SafTreeStore() {
    }

    public static boolean hasGrant(Context context) {
        String value = treeUri(context);
        if (value == null) return false;
        Uri uri = Uri.parse(value);
        if (isRootTree(uri)) return false;
        List<UriPermission> permissions = context.getContentResolver().getPersistedUriPermissions();
        for (int i = 0; i < permissions.size(); i++) {
            UriPermission permission = permissions.get(i);
            if (uri.equals(permission.getUri()) && permission.isReadPermission()) return true;
        }
        return false;
    }

    public static String treeUri(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, 0);
        String value = prefs.getString(KEY, null);
        if (value == null || value.length() == 0) return null;
        return value;
    }

    public static boolean isRootTree(Uri uri) {
        if (uri == null) return true;
        String documentId;
        try {
            documentId = DocumentsContract.getTreeDocumentId(uri);
        } catch (Exception failure) {
            return true;
        }
        if (documentId == null) return true;
        String value = documentId.trim();
        int colon = value.indexOf(':');
        return colon < 0 || colon == value.length() - 1;
    }

    public static void requestGrant(Activity activity) {
        new android.app.AlertDialog.Builder(activity)
                .setTitle("Grant SD card access")
                .setMessage("Choose a folder inside the SD card, not the card root. "
                        + "Android won't allow the root folder; create a folder such as "
                        + "Sojourner and select that folder.")
                .setPositiveButton("Choose folder",
                        new android.content.DialogInterface.OnClickListener() {
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                activity.startActivityForResult(
                                        RemovableStore.safIntent(activity), REQUEST_SD);
                            }
                        })
                .setNegativeButton("Cancel", null)
                .show();
    }

    public static boolean store(Activity activity, Intent data) {
        if (data == null || data.getData() == null) return false;
        Uri uri = data.getData();
        if (isRootTree(uri)) {
            AppLogStore.log(activity, "sd", "root_rejected", uri.toString());
            return false;
        }
        int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        activity.getContentResolver().takePersistableUriPermission(uri, flags);
        activity.getSharedPreferences(PREFS, 0).edit().putString(KEY, uri.toString()).apply();
        AppLogStore.log(activity, "sd", "grant", uri.toString());
        return true;
    }

    public static void clear(Context context) {
        String value = treeUri(context);
        if (value != null) {
            try {
                context.getContentResolver().releasePersistableUriPermission(
                        Uri.parse(value), Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception ignored) {
            }
        }
        context.getSharedPreferences(PREFS, 0).edit().remove(KEY).apply();
        AppLogStore.log(context, "sd", "revoke", "done");
    }
}
