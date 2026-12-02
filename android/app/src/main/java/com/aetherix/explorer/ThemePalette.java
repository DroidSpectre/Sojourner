package com.aetherix.explorer;

public final class ThemePalette {
    public static final int THEME_TEAL = 0;
    public static final int THEME_PURPLE = 1;
    public static final int THEME_AMBER = 2;

    private ThemePalette() {
    }

    public static String name(int theme) {
        if (theme == THEME_PURPLE) return "Purple";
        if (theme == THEME_AMBER) return "Amber";
        return "Teal";
    }

    public static int accent(int theme) {
        if (theme == THEME_PURPLE) return 0x9B7CFF;
        if (theme == THEME_AMBER) return 0xFFB020;
        return 0x2DD4BF;
    }

    public static int accentDeep(int theme) {
        if (theme == THEME_PURPLE) return 0x4C3584;
        if (theme == THEME_AMBER) return 0xA86B00;
        return 0x0D9488;
    }
}
