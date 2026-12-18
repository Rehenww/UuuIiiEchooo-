package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Baris pilihan siklus: klik kiri = berikutnya, klik kanan = sebelumnya. */
public class EchoCycleRow<T> extends EchoWidget {
    private final List<T> values;
    private final Supplier<T> getter;
    private final Consumer<T> setter;
    private final Function<T, Text> namer;

    public EchoCycleRow(Text label, List<T> values, Supplier<T> getter, Consumer<T> setter, Function<T, Text> namer) {
        super(0, 0, 100, 22, label);
        this.values = values;
        this.getter = getter;
        this.setter = setter;
        this.namer = namer;
    }

    private void cycle(int direction) {
        if (values.isEmpty()) {
            return;
        }
        int index = values.indexOf(getter.get());
        if (index < 0) {
            index = 0;
        }
        int next = Math.floorMod(index + direction, values.size());
        setter.accept(values.get(next));
        EchoSounds.play(SoundType.CLICK, category(), direction >= 0 ? 1.0f : 0.9f);
    }

    @Override
    protected void activate() {
        cycle(1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (active && visible && button == 1 && isMouseOver(mouseX, mouseY)) {
            press = 1f;
            cycle(-1);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && visible && isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_LEFT) {
                cycle(-1);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) {
                cycle(1);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        EchoDraw.frame(ctx, x, y, w, h, 3, EchoTheme.lerp(0xFF2A1F52, EchoTheme.ACCENT, hover * 0.8f),
                EchoTheme.lerp(EchoTheme.ROW, EchoTheme.WIDGET_HOVER, hover));

        T current = getter.get();
        Text value = current == null ? Text.empty() : namer.apply(current);
        int valueW = font().getWidth(value);
        int right = x + w - 8;
        int cy = y + h / 2;
        int arrowColor = EchoTheme.lerp(EchoTheme.MUTED, EchoTheme.ACCENT_LIGHT, hover);
        float nudge = press * 1.5f;

        EchoDraw.triangleRight(ctx, right - 4 + Math.round(nudge), cy, 4, arrowColor);
        int textRight = right - 11;
        EchoDraw.textRight(ctx, font(), value, textRight, y + (h - 8) / 2, EchoTheme.ACCENT_LIGHT, true);
        EchoDraw.triangleLeft(ctx, textRight - valueW - 5 - Math.round(nudge), cy, 4, arrowColor);

        int labelMax = w - valueW - 16 - 24;
        EchoDraw.text(ctx, font(), EchoDraw.fit(font(), getMessage(), labelMax), x + 8, y + (h - 8) / 2,
                EchoTheme.lerp(EchoTheme.TEXT, 0xFFFFFFFF, hover), false);
    }
}
