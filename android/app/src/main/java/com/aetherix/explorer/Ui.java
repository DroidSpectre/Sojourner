package com.aetherix.explorer;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int BG = Color.rgb(7, 11, 18);
    static final int CARD = Color.rgb(15, 23, 36);
    static final int CARD_DEEP = Color.rgb(10, 16, 27);
    static final int BORDER = Color.rgb(31, 45, 63);
    static final int TEXT = Color.rgb(242, 247, 252);
    static final int MUTED = Color.rgb(139, 156, 177);
    static final int FAINT = Color.rgb(95, 112, 133);
    static final int TEAL = Color.rgb(45, 212, 191);
    static final int RED = Color.rgb(248, 113, 113);
    static int ACCENT = TEAL;
    static int ACCENT_DEEP = Color.rgb(13, 148, 136);

    static final int KIND_PRIMARY = 0;
    static final int KIND_SECONDARY = 1;
    static final int KIND_DANGER = 2;
    static final int KIND_MUTED = 3;

    private Ui() {
    }

    static void applyTheme(int theme) {
        int value = ThemePalette.accent(theme);
        int deep = ThemePalette.accentDeep(theme);
        ACCENT = Color.rgb((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF);
        ACCENT_DEEP = Color.rgb((deep >> 16) & 0xFF, (deep >> 8) & 0xFF, deep & 0xFF);
    }

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static Typeface sans() {
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    static Typeface sansMedium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Typeface sansBold() {
        return Typeface.create("sans-serif", Typeface.BOLD);
    }

    static Typeface mono() {
        return Typeface.MONOSPACE;
    }

    static TextView text(Context context, CharSequence value, float size, int color, Typeface face) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(face);
        view.setIncludeFontPadding(false);
        return view;
    }

    static GradientDrawable card(Context context, int fill, int stroke, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, radiusDp));
        if (Color.alpha(stroke) != 0) drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    static Button button(Context context, String label, int kind, int accent, boolean compact) {
        Button button = new Button(context);
        applyButton(context, button, label, kind, accent, compact);
        return button;
    }

    private static void applyButton(Context context, Button button, String label,
                                    int kind, int accent, boolean compact) {
        int fill;
        int stroke;
        int foreground;
        if (kind == KIND_PRIMARY) {
            fill = accent;
            stroke = accent;
            foreground = Color.rgb(4, 13, 16);
        } else if (kind == KIND_DANGER) {
            fill = Color.TRANSPARENT;
            stroke = RED;
            foreground = RED;
        } else if (kind == KIND_MUTED) {
            fill = Color.TRANSPARENT;
            stroke = BORDER;
            foreground = FAINT;
        } else {
            fill = Color.TRANSPARENT;
            stroke = accent;
            foreground = accent;
        }
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(compact ? 12.5f : 14.5f);
        button.setTextColor(foreground);
        button.setTypeface(compact ? sansMedium() : sansBold());
        button.setGravity(Gravity.CENTER);
        button.setIncludeFontPadding(false);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(dp(context, compact ? 38 : 48));
        button.setMinimumHeight(dp(context, compact ? 38 : 48));
        button.setPadding(dp(context, compact ? 12 : 16), 0,
                dp(context, compact ? 12 : 16), 0);
        button.setStateListAnimator(null);
        GradientDrawable content = card(context, fill, stroke, compact ? 11 : 14);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(withAlpha(accent, 54)), content, null));
    }

    static ImageView icon(Context context, int iconRes, int tint, int sizeDp) {
        ImageView view = new ImageView(context);
        view.setImageResource(iconRes);
        view.setColorFilter(tint);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        view.setLayoutParams(new LinearLayout.LayoutParams(
                dp(context, sizeDp), dp(context, sizeDp)));
        return view;
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }
}
