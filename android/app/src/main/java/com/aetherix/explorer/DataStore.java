package com.aetherix.explorer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

public interface DataStore {
    List<DataItem> list(String parentId) throws IOException;

    InputStream open(String id) throws IOException;

    OutputStream create(String parentId, String name, boolean truncate) throws IOException;

    boolean mkdir(String parentId, String name) throws IOException;

    boolean delete(String id) throws IOException;

    boolean exists(String id);

    String displayPath(String id);
}
