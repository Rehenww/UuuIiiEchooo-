package io.github.rehenww.echoui.gui.widget;

import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.EchoDraw;
import io.github.rehenww.echoui.gui.EchoTheme;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Dasar semua widget EchoUI. Mengelola animasi hover/press yang halus (berbasis waktu nyata,
 * bukan tick) dan suara hover. Widget EchoUI mengatur suaranya sendiri sehingga
 * {@code playDownSound} vanilla dikosongkan agar tidak ada suara ganda.
 */
public abstract class EchoWidget extends ClickableWidget {
    /** 0..1 progres hover (dianimasikan). */
    protected float hover;
    /** 1..0 efek tekan (meluruh cepat). */
    protected float press;
    /** true saat pemain memakai keyboard (Tab/panah): hanya saat itu cincin fokus digambar. */
    public static boolean keyboardNav;

    private boolean wasOver;
    private long lastNanos;

    protected EchoWidget(int x, int y, int width, int height, Text message) {
        super(x, y, width, height, message);
    }

    // ---------------------------------------------------------------- render

    @Override
    protected final void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = lastNanos == 0L ? 0.016f : Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;

        boolean over = active && isMouseOver(mouseX, mouseY);
        if (EchoConfig.get().smoothAnimations) {
            hover += ((over ? 1f : 0f) - hover) * (1f - (float) Math.exp(-dt * 16f));
            press = Math.max(0f, press - dt * 6f);
        } else {
            hover = over ? 1f : 0f;
            press = 0f;
        }
        if (over && !wasOver && hoverSound()) {
            EchoSounds.play(SoundType.HOVER, category());
        }
        wasOver = over;

        drawWidget(context, mouseX, mouseY, dt);
        if (keyboardNav && showFocusRing() && isFocused() && active) {
            EchoDraw.outline(context, getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2,
                    EchoTheme.withAlpha(EchoTheme.ACCENT_LIGHT, 0.9f));
        }
    }

    protected abstract void drawWidget(DrawContext context, int mouseX, int mouseY, float dt);

    // ----------------------------------------------------------------- input

    /** Dipanggil saat widget diaktifkan lewat mouse atau keyboard. */
    protected void activate() {
    }

    protected boolean hoverSound() {
        return true;
    }

    protected boolean showFocusRing() {
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible || button != 0 || !isMouseOver(mouseX, mouseY)) {
            return false;
        }
        press = 1f;
        activate();
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (active && visible && isFocused()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE)) {
            press = 1f;
            activate();
            return true;
        }
        return false;
    }

    /** Kosongkan bunyi klik vanilla: EchoUI memainkan suaranya sendiri. */
    @Override
    public void playDownSound(SoundManager soundManager) {
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }

    // ---------------------------------------------------------------- helper

    protected static MenuCategory category() {
        return MenuCategory.of(MinecraftClient.getInstance().currentScreen);
    }

    protected static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    protected static EchoConfig cfg() {
        return EchoConfig.get();
    }
}
