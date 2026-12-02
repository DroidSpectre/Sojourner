import com.aetherix.explorer.ClipboardItem;
import com.aetherix.explorer.ClipboardStore;
import com.aetherix.explorer.ExplorerState;

public final class StateTest {
    public static void main(String[] args) throws Exception {
        ExplorerState.showSettings = true;
        ExplorerState.currentLocationKey = "downloads";
        ExplorerState.currentPath = "/sdcard/Download";
        check(ExplorerState.showSettings, "showSettings set");
        check("downloads".equals(ExplorerState.currentLocationKey), "location key set");
        check("/sdcard/Download".equals(ExplorerState.currentPath), "path set");

        ClipboardItem item = new ClipboardItem("downloads",
                "/sdcard/Download/note.txt", "note.txt", "file");
        ClipboardStore.set(item);
        check(ClipboardStore.get() != null, "clipboard set");
        check("note.txt".equals(ClipboardStore.get().name), "clipboard name");
        check("file".equals(ClipboardStore.get().type), "clipboard type");
        ClipboardStore.clear();
        check(ClipboardStore.get() == null, "clipboard cleared");

        java.util.List<ClipboardItem> batch = new java.util.ArrayList<ClipboardItem>();
        batch.add(item);
        batch.add(new ClipboardItem("downloads", "/sdcard/Download/b.txt", "b.txt", "file"));
        ClipboardStore.setAll(batch);
        check(ClipboardStore.getAll().size() == 2, "clipboard batch size");
        ClipboardStore.clear();

        System.out.println("StateTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
