package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.function.Supplier;

/** Tombol modern dengan animasi hover halus, efek tekan, dan glow. */
public class EchoButton extends EchoWidget {
    public interface Action {
        void onPress(EchoButton button);
    }

    public enum Style { NORMAL, PRIMARY, DANGER }

    private final Action action;
    private Style style = Style.NORMAL;
    private Supplier<Text> labelSupplier;
    private boolean playIcon;
    private boolean silent;
    private boolean injected;

    public EchoButton(int x, int y, int width, int height, Text label, Action action) {
        super(x, y, width, height, label);
        this.action = action;
    }

    public EchoButton style(Style style) {
        this.style = style;
        return this;
    }

    /** Label dinamis (dievaluasi tiap frame). */
    public EchoButton label(Supplier<Text> supplier) {
        this.labelSupplier = supplier;
        return this;
    }

    /** Tampilkan ikon play kecil di kiri label (untuk tombol pratinjau suara). */
    public EchoButton playIcon() {
        this.playIcon = true;
        return this;
    }

    /** Tidak memainkan suara klik sendiri (dipakai tombol pratinjau). */
    public EchoButton silent() {
        this.silent = true;
        return this;
    }

    /** Menandai tombol ini disisipkan EchoUI ke layar vanilla. */
    public EchoButton injected() {
        this.injected = true;
        return this;
    }

    public boolean isInjected() {
        return injected;
    }

    @Override
    protected void activate() {
        if (!silent) {
            EchoSounds.play(SoundType.CLICK, category());
        }
        action.onPress(this);
    }

    @Override
    protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
        if (labelSupplier != null) {
            setMessage(labelSupplier.get());
        }
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();

        int base;
        int hi;
        int border;
        int borderHi;
        switch (style) {
            case PRIMARY -> {
                base = 0xFF4B2A99;
                hi = 0xFF6C3FD1;
                border = 0xFF7B4CE0;
                borderHi = EchoTheme.ACCENT_LIGHT;
            }
            case DANGER -> {
                base = 0xFF3A1830;
                hi = 0xFF5B2244;
                border = 0xFF70304F;
                borderHi = EchoTheme.BAD;
            }
            default -> {
                base = EchoTheme.WIDGET;
                hi = EchoTheme.WIDGET_HOVER;
                border = EchoTheme.PANEL_BORDER;
                borderHi = EchoTheme.ACCENT;
            }
        }
        int fill = EchoTheme.lerp(base, hi, hover);
        fill = EchoTheme.lerp(fill, EchoTheme.WIDGET_PRESS, press * 0.7f);
        if (!active) {
            fill = EchoTheme.lerp(fill, EchoTheme.ROW, 0.6f);
        }

        if (hover > 0.02f) { // glow
            EchoDraw.rounded(ctx, x - 1, y - 1, w + 2, h + 2, 4, EchoTheme.withAlpha(EchoTheme.ACCENT, hover * 0.28f));
        }
        int inset = Math.round(press);
        EchoDraw.frame(ctx, x + inset, y + inset, w - inset * 2, h - inset * 2, 3,
                EchoTheme.lerp(border, borderHi, hover), fill);

        int color = active ? EchoTheme.lerp(EchoTheme.TEXT, 0xFFFFFFFF, hover) : EchoTheme.MUTED;
        Text label = EchoDraw.fit(font(), getMessage(), w - 12 - (playIcon ? 10 : 0));
        int textW = font().getWidth(label);
        int ty = y + (h - 8) / 2;
        if (playIcon) {
            int total = textW + 10;
            int startX = x + (w - total) / 2;
            EchoDraw.triangleRight(ctx, startX, y + h / 2, 4, EchoTheme.lerp(EchoTheme.ACCENT, EchoTheme.ACCENT_LIGHT, hover));
            EchoDraw.text(ctx, font(), label, startX + 10, ty, color, true);
        } else {
            EchoDraw.text(ctx, font(), label, x + (w - textW) / 2, ty, color, true);
        }
    }
}
