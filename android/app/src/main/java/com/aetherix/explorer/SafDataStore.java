package com.aetherix.explorer;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class SafDataStore implements DataStore {
    private final Context context;
    private final Uri treeUri;
    private final String rootId;

    public SafDataStore(Context context, String treeUriString) {
        this.context = context;
        this.treeUri = Uri.parse(strip(treeUriString));
        this.rootId = DocumentsContract.getTreeDocumentId(this.treeUri);
    }

    public List<DataItem> list(String parentId) throws IOException {
        List<DataItem> out = new ArrayList<DataItem>();
        Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                treeUri, documentId(parentId));
        String[] projection = new String[] {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
        };
        Cursor cursor = context.getContentResolver().query(childrenUri, projection,
                null, null, DocumentsContract.Document.COLUMN_DISPLAY_NAME);
        if (cursor == null) return out;
        try {
            while (cursor.moveToNext()) {
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                long size = cursor.getLong(3);
                long modified = cursor.getLong(4);
                Uri documentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id);
                String type = DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)
                        ? "dir" : "file";
                out.add(new DataItem("saf:" + documentUri.toString(), name, type,
                        size, modified, DataRegistry.SAF, mime));
            }
        } finally {
            cursor.close();
        }
        return out;
    }

    public InputStream open(String id) throws IOException {
        return context.getContentResolver().openInputStream(uriFor(id));
    }

    public OutputStream create(String parentId, String name, boolean truncate) throws IOException {
        String child = childId(parentId, name);
        Uri target;
        if (child == null) {
            String mime = name.toLowerCase().endsWith(".zip") ? "application/zip" : "*/*";
            target = DocumentsContract.createDocument(context.getContentResolver(),
                    DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId(parentId)),
                    mime, name);
            if (target == null) throw new IOException("could not create " + name);
        } else {
            target = Uri.parse(strip(child));
        }
        return context.getContentResolver().openOutputStream(target, truncate ? "wt" : "wa");
    }

    public boolean mkdir(String parentId, String name) throws IOException {
        Uri created = DocumentsContract.createDocument(context.getContentResolver(),
                DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId(parentId)),
                DocumentsContract.Document.MIME_TYPE_DIR, name);
        return created != null;
    }

    public boolean delete(String id) throws IOException {
        return DocumentsContract.deleteDocument(context.getContentResolver(), uriFor(id));
    }

    public boolean exists(String id) {
        try {
            Cursor cursor = context.getContentResolver().query(uriFor(id),
                    new String[] { DocumentsContract.Document.COLUMN_DOCUMENT_ID },
                    null, null, null);
            if (cursor == null) return false;
            try {
                return cursor.moveToFirst();
            } finally {
                cursor.close();
            }
        } catch (Exception failure) {
            return false;
        }
    }

    public String displayPath(String id) {
        return uriFor(id).toString();
    }

    public String childId(String parentId, String name) throws IOException {
        List<DataItem> children = list(parentId);
        for (int i = 0; i < children.size(); i++) {
            if (name.equals(children.get(i).name)) return children.get(i).id;
        }
        String candidateId = documentId(parentId) + "/" + name;
        Uri candidate = DocumentsContract.buildDocumentUriUsingTree(treeUri, candidateId);
        return "saf:" + candidate.toString();
    }

    public String parentId(String id) throws IOException {
        String documentId = DocumentsContract.getDocumentId(uriFor(id));
        int slash = documentId.lastIndexOf('/');
        if (slash <= 0) return "saf:" + treeUri.toString();
        String parent = documentId.substring(0, slash);
        return "saf:" + DocumentsContract.buildDocumentUriUsingTree(treeUri, parent).toString();
    }

    private Uri uriFor(String id) {
        return Uri.parse(strip(id));
    }

    private String documentId(String id) {
        String stripped = strip(id);
        Uri uri = Uri.parse(stripped);
        if (stripped.equals(treeUri.toString())) return rootId;
        return DocumentsContract.getDocumentId(uri);
    }

    private static String strip(String id) {
        if (id != null && id.startsWith("saf:")) return id.substring(4);
        return id;
    }
}
