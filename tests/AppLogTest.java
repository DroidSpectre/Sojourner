import com.aetherix.explorer.AppLog;

public final class AppLogTest {
    public static void main(String[] args) throws Exception {
        check("a b c".equals(AppLog.sanitize("a\tb\nc")), "control chars replaced");
        StringBuilder longValue = new StringBuilder();
        for (int i = 0; i < 600; i++) longValue.append('x');
        check(AppLog.sanitize(longValue.toString()).length() == 500, "truncated at 500");
        String line = AppLog.format(1700000000000L, "copy", "done", "a\tb");
        String[] fields = line.split("\t", -1);
        check(fields.length == 4, "four tab-separated fields");
        check("1700000000000".equals(fields[0]), "timestamp field");
        check("copy".equals(fields[1]), "category field");
        check("done".equals(fields[2]), "event field");
        check("a b".equals(fields[3]), "sanitized message");
        System.out.println("AppLogTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
