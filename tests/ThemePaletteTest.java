import com.aetherix.explorer.ThemePalette;

public final class ThemePaletteTest {
    public static void main(String[] args) throws Exception {
        check("Teal".equals(ThemePalette.name(ThemePalette.THEME_TEAL)), "teal name");
        check("Purple".equals(ThemePalette.name(ThemePalette.THEME_PURPLE)), "purple name");
        check("Amber".equals(ThemePalette.name(ThemePalette.THEME_AMBER)), "amber name");
        check("2dd4bf".equals(Integer.toHexString(
                ThemePalette.accent(ThemePalette.THEME_TEAL))), "teal accent");
        check("9b7cff".equals(Integer.toHexString(
                ThemePalette.accent(ThemePalette.THEME_PURPLE))), "purple accent");
        check("ffb020".equals(Integer.toHexString(
                ThemePalette.accent(ThemePalette.THEME_AMBER))), "amber accent");
        System.out.println("ThemePaletteTest OK");
    }

    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError("FAILED: " + label);
    }
}
