package io.github.rehenww.echoui.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** Primitif gambar (kotak membulat, lingkaran, segitiga, teks) yang menghormati alpha global. */
public final class EchoDraw {
    private EchoDraw() {
    }

    public static void rect(DrawContext c, int x, int y, int w, int h, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0 || w <= 0 || h <= 0) {
            return;
        }
        c.fill(x, y, x + w, y + h, col);
    }

    public static void gradientV(DrawContext c, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 0 || h <= 0) {
            return;
        }
        c.fillGradient(x, y, x + w, y + h, EchoTheme.a(top), EchoTheme.a(bottom));
    }

    /** Kotak dengan sudut membulat (radius kecil, hanya memakai fill sehingga ringan). */
    public static void rounded(DrawContext c, int x, int y, int w, int h, int r, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0 || w <= 0 || h <= 0) {
            return;
        }
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            c.fill(x, y, x + w, y + h, col);
            return;
        }
        c.fill(x, y + r, x + w, y + h - r, col);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, col);
            c.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, col);
        }
    }

    /** Kotak membulat dengan border 1px. */
    public static void frame(DrawContext c, int x, int y, int w, int h, int r, int border, int fill) {
        rounded(c, x, y, w, h, r, border);
        rounded(c, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), fill);
    }

    /** Garis tepi persegi 1px (tidak mengisi bagian dalam). */
    public static void outline(DrawContext c, int x, int y, int w, int h, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0 || w <= 1 || h <= 1) {
            return;
        }
        c.fill(x, y, x + w, y + 1, col);
        c.fill(x, y + h - 1, x + w, y + h, col);
        c.fill(x, y + 1, x + 1, y + h - 1, col);
        c.fill(x + w - 1, y + 1, x + w, y + h - 1, col);
    }

    public static void disc(DrawContext c, int cx, int cy, float radius, int color) {
        ring(c, cx, cy, radius, 0f, color);
    }

    public static void ring(DrawContext c, int cx, int cy, float outer, float inner, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0) {
            return;
        }
        int ro = (int) Math.ceil(outer);
        for (int dy = -ro; dy <= ro; dy++) {
            double xo2 = outer * outer - dy * dy;
            if (xo2 < 0) {
                continue;
            }
            int xo = (int) Math.round(Math.sqrt(xo2));
            double xi2 = inner * inner - dy * dy;
            if (xi2 <= 0) {
                c.fill(cx - xo, cy + dy, cx + xo + 1, cy + dy + 1, col);
            } else {
                int xi = (int) Math.round(Math.sqrt(xi2));
                if (xo > xi) {
                    c.fill(cx - xo, cy + dy, cx - xi, cy + dy + 1, col);
                    c.fill(cx + xi + 1, cy + dy, cx + xo + 1, cy + dy + 1, col);
                }
            }
        }
    }

    /** Segitiga menunjuk ke kanan; (x,y) = ujung kiri-tengah. */
    public static void triangleRight(DrawContext c, int x, int y, int size, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0) {
            return;
        }
        for (int i = 0; i < size; i++) {
            int half = size - 1 - i;
            c.fill(x + i, y - half, x + i + 1, y + half + 1, col);
        }
    }

    /** Segitiga menunjuk ke kiri; (x,y) = ujung kanan-tengah. */
    public static void triangleLeft(DrawContext c, int x, int y, int size, int color) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) == 0) {
            return;
        }
        for (int i = 0; i < size; i++) {
            int half = size - 1 - i;
            c.fill(x - i - 1, y - half, x - i, y + half + 1, col);
        }
    }

    public static void text(DrawContext c, TextRenderer tr, Text text, int x, int y, int color, boolean shadow) {
        int col = EchoTheme.a(color);
        if ((col >>> 24) < 8) {
            return;
        }
        c.drawText(tr, text, x, y, col, shadow);
    }

    public static void textRight(DrawContext c, TextRenderer tr, Text text, int rightX, int y, int color, boolean shadow) {
        text(c, tr, text, rightX - tr.getWidth(text), y, color, shadow);
    }

    public static void textCentered(DrawContext c, TextRenderer tr, Text text, int centerX, int y, int color, boolean shadow) {
        text(c, tr, text, centerX - tr.getWidth(text) / 2, y, color, shadow);
    }

    /** Potong teks agar muat dalam lebar tertentu. */
    public static Text fit(TextRenderer tr, Text text, int maxWidth) {
        if (maxWidth <= 0) {
            return Text.empty();
        }
        if (tr.getWidth(text) <= maxWidth) {
            return text;
        }
        String s = text.getString();
        return Text.literal(tr.trimToWidth(s, Math.max(0, maxWidth - tr.getWidth("..."))) + "...");
    }
}
