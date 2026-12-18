package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.sound.EchoSounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Baris pengaturan ON/OFF dengan saklar animasi. */
public class EchoToggleRow extends EchoWidget {
    private final BooleanSupplier getter;
    private final Consumer<Boolean> setter;
    private float knob = -1f;

    public EchoToggleRow(Text label, BooleanSupplier getter, Consumer<Boolean> setter) {
        super(0, 0, 100, 22, label);
        this.getter = getter;
        this.setter = setter;
    }

    @Override
    protected void activate() {
        boolean next = !getter.getAsBoolean();
        if (next) {
            setter.accept(true);
            EchoSounds.playToggle(true, category());
        } else {
            EchoSounds.playToggle(false, category());
            setter.accept(false);
        }
    }

    @Override
    protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean on = getter.getAsBoolean();
        float target = on ? 1f : 0f;
        if (knob < 0f || !cfg().smoothAnimations) {
            knob = target;
        } else {
            knob += (target - knob) * (1f - (float) Math.exp(-dt * 18f));
        }

        EchoDraw.frame(ctx, x, y, w, h, 3, EchoTheme.lerp(0xFF2A1F52, EchoTheme.ACCENT, hover * 0.8f),
                EchoTheme.lerp(EchoTheme.ROW, EchoTheme.WIDGET_HOVER, hover));

        int swW = 26;
        int swH = 12;
        int swX = x + w - swW - 8;
        int swY = y + (h - swH) / 2;
        EchoDraw.rounded(ctx, swX, swY, swW, swH, 6, EchoTheme.lerp(EchoTheme.TRACK, EchoTheme.ACCENT, knob));
        int kx = swX + 2 + Math.round(knob * (swW - 12));
        EchoDraw.rounded(ctx, kx, swY + 2, 8, 8, 3, EchoTheme.lerp(0xFFBFB4E0, 0xFFFFFFFF, knob));

        Text state = Text.translatable(on ? "echoui.on" : "echoui.off");
        int stateColor = on ? EchoTheme.OK : EchoTheme.MUTED;
        EchoDraw.textRight(ctx, font(), state, swX - 6, y + (h - 8) / 2, stateColor, false);

        int labelMax = w - swW - 8 - 8 - font().getWidth(state) - 14;
        EchoDraw.text(ctx, font(), EchoDraw.fit(font(), getMessage(), labelMax), x + 8, y + (h - 8) / 2,
                EchoTheme.lerp(EchoTheme.TEXT, 0xFFFFFFFF, hover), false);
    }
}
