package io.github.rehenww.echoui.gui;

/** Palet warna Dark Purple + utilitas warna/animasi. */
public final class EchoTheme {
    /** Alpha global (untuk Fade In / Fade Out). Diatur oleh {@link EchoScreen} tiap frame. */
    public static float alpha = 1f;

    public static final int BG_TOP = 0xC00A0614;
    public static final int BG_BOTTOM = 0xD01B0C3A;

    public static final int PANEL = 0xF2150F26;
    public static final int PANEL_BORDER = 0xFF3B2577;
    public static final int HEADER_TOP = 0xFF30196B;
    public static final int HEADER_BOTTOM = 0xFF1B1040;

    public static final int ACCENT = 0xFF9D5CFF;
    public static final int ACCENT_LIGHT = 0xFFCBA6FF;
    public static final int TEXT = 0xFFEFE9FF;
    public static final int MUTED = 0xFF9C91C4;
    public static final int OK = 0xFF7DF0B4;
    public static final int BAD = 0xFFFF6E8E;
    public static final int WARN = 0xFFFFC857;

    public static final int ROW = 0xFF1D1438;
    public static final int WIDGET = 0xFF261A4D;
    public static final int WIDGET_HOVER = 0xFF39257A;
    public static final int WIDGET_PRESS = 0xFF5B35B0;
    public static final int TRACK = 0xFF3A2F5C;

    private EchoTheme() {
    }

    /** Kalikan alpha warna dengan alpha global. */
    public static int a(int argb) {
        int al = Math.round(((argb >>> 24) & 0xFF) * alpha);
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int withAlpha(int argb, float factor) {
        int al = Math.round(((argb >>> 24) & 0xFF) * clamp01(factor));
        return (al << 24) | (argb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = clamp01(t);
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    /** Ease-out cubic. */
    public static float ease(float t) {
        float u = 1f - clamp01(t);
        return 1f - u * u * u;
    }
}
