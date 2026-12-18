package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Baris slider (mis. volume 0-100%). Drag mouse atau panah kiri/kanan saat fokus. */
public class EchoSliderRow extends EchoWidget {
    private final int min;
    private final int max;
    private final IntSupplier getter;
    private final Consumer<Integer> setter;
    private boolean dragging;
    private int lastSoundValue = Integer.MIN_VALUE;

    public EchoSliderRow(Text label, int min, int max, IntSupplier getter, Consumer<Integer> setter) {
        super(0, 0, 100, 22, label);
        this.min = min;
        this.max = max;
        this.getter = getter;
        this.setter = setter;
    }

    private int trackLeft() {
        return getX() + Math.round(getWidth() * 0.44f);
    }

    private int trackRight() {
        return getX() + getWidth() - 42;
    }

    private float fraction() {
        int v = getter.getAsInt();
        return max == min ? 0f : EchoTheme.clamp01((v - min) / (float) (max - min));
    }

    private void applyValue(int value, boolean withSound) {
        value = Math.max(min, Math.min(max, value));
        if (value == getter.getAsInt()) {
            return;
        }
        setter.accept(value);
        if (withSound && (lastSoundValue == Integer.MIN_VALUE || Math.abs(value - lastSoundValue) >= 4
                || value == min || value == max)) {
            lastSoundValue = value;
            float f = (value - min) / (float) Math.max(1, max - min);
            EchoSounds.play(SoundType.SLIDER, category(), 0.75f + 0.75f * f);
        }
    }

    private void setFromMouse(double mouseX) {
        int left = trackLeft();
        int right = trackRight();
        float f = EchoTheme.clamp01((float) ((mouseX - left) / Math.max(1, right - left)));
        applyValue(min + Math.round(f * (max - min)), true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible || button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        if (mouseX < trackLeft() - 8 || mouseX > trackRight() + 8) {
            return false; // klik di label tidak mengubah nilai
        }
        dragging = true;
        press = 1f;
        lastSoundValue = Integer.MIN_VALUE;
        setFromMouse(mouseX);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging) {
            setFromMouse(mouseX);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && visible && isFocused()) {
            int step = Math.max(1, (max - min) / 20);
            if (keyCode == GLFW.GLFW_KEY_LEFT) {
                applyValue(getter.getAsInt() - step, true);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) {
                applyValue(getter.getAsInt() + step, true);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void drawWidget(DrawContext ctx, int mouseX, int mouseY, float dt) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        float highlight = Math.max(hover, dragging ? 1f : 0f);
        EchoDraw.frame(ctx, x, y, w, h, 3, EchoTheme.lerp(0xFF2A1F52, EchoTheme.ACCENT, highlight * 0.8f),
                EchoTheme.lerp(EchoTheme.ROW, EchoTheme.WIDGET_HOVER, highlight * 0.6f));

        int left = trackLeft();
        int right = trackRight();
        int cy = y + h / 2;
        float f = fraction();

        EchoDraw.rounded(ctx, left, cy - 2, right - left, 4, 2, EchoTheme.TRACK);
        int fillW = Math.round((right - left) * f);
        if (fillW > 0) {
            EchoDraw.rounded(ctx, left, cy - 2, fillW, 4, 2, EchoTheme.lerp(EchoTheme.ACCENT, EchoTheme.ACCENT_LIGHT, highlight));
        }
        int size = 8 + Math.round(highlight * 2f);
        EchoDraw.rounded(ctx, left + fillW - size / 2, cy - size / 2, size, size, 3,
                EchoTheme.lerp(0xFFE5D9FF, 0xFFFFFFFF, highlight));

        Text value = Text.literal(getter.getAsInt() + "%");
        EchoDraw.textRight(ctx, font(), value, x + w - 8, y + (h - 8) / 2, EchoTheme.ACCENT_LIGHT, true);
        EchoDraw.text(ctx, font(), EchoDraw.fit(font(), getMessage(), left - x - 14), x + 8, y + (h - 8) / 2,
                EchoTheme.lerp(EchoTheme.TEXT, 0xFFFFFFFF, hover), false);
    }
}
