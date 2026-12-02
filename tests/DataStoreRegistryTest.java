import com.aetherix.explorer.DataRegistry;

public final class DataStoreRegistryTest {
    public static void main(String[] args) throws Exception {
        check("local".equals(DataRegistry.backendFor("/sdcard/a.txt")), "local id");
        check("saf".equals(DataRegistry.backendFor("saf:content://tree/document")), "saf id");
        check("archive".equals(DataRegistry.backendFor("archive:z1!folder/a.txt")), "archive id");
        check("unknown".equals(DataRegistry.backendFor("relative/path")), "unknown id");
        System.out.println("DataStoreRegistryTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
