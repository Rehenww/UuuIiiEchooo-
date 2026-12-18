package io.github.rehenww.echoui.client;

import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.EchoScreen;
import io.github.rehenww.echoui.gui.widget.EchoWidget;
import io.github.rehenww.echoui.sound.EchoSounds;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ParentElement;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Pelacak UI ringan yang berjalan sekali per tick klien (20x/detik, tanpa alokasi berarti):
 * <ul>
 *   <li>Menu Open / Menu Close (Options, Pause, Inventory, Chat, dll) dengan deteksi navigasi "kembali".</li>
 *   <li>Hover pada tombol vanilla.</li>
 *   <li>Suara slider saat menggeser slider vanilla.</li>
 * </ul>
 */
public final class UiTracker {
    private static final int SLIDER_STEPS = 20;
    private static final int HISTORY_LIMIT = 8;
    /** Setelah masuk/keluar dunia, menu tidak berbunyi selama ~1,5 detik (layar loading). */
    private static final int WORLD_CHANGE_QUIET_TICKS = 30;

    private static Screen lastScreen;
    private static final ArrayDeque<Screen> HISTORY = new ArrayDeque<>();
    private static boolean wasInWorld;
    private static long tickCounter;
    private static long quietUntilTick;

    private static ClickableWidget lastHoverForSound;
    private static ClickableWidget hoveredNow;
    private static boolean mouseWasDown;
    private static SliderWidget dragSlider;
    private static int lastSliderStep;

    private UiTracker() {
    }

    public static void tick(MinecraftClient client) {
        tickCounter++;
        EchoConfig cfg = EchoConfig.get();
        cfg.tickAutoSave();

        trackMenus(client);
        if (!cfg.masterEnabled) {
            lastHoverForSound = null;
            hoveredNow = null;
            dragSlider = null;
            mouseWasDown = false;
            return;
        }
        trackHover(client, cfg);
        trackSlider(client, cfg);
    }

    // ------------------------------------------------------------- menu

    private static void trackMenus(MinecraftClient client) {
        Screen current = client.currentScreen;
        boolean inWorld = client.world != null;
        if (inWorld != wasInWorld) {
            wasInWorld = inWorld;
            quietUntilTick = tickCounter + WORLD_CHANGE_QUIET_TICKS;
        }
        if (client.getOverlay() != null) { // layar loading awal / reload resource
            lastScreen = current;
            return;
        }
        if (current == lastScreen) {
            return;
        }
        Screen previous = lastScreen;
        lastScreen = current;
        EchoSounds.markMenuChange();

        boolean back = false;
        if (current == null) {
            HISTORY.clear();
        } else if (HISTORY.contains(current)) {
            back = true; // kembali ke layar sebelumnya
            while (!HISTORY.isEmpty() && HISTORY.peekLast() != current) {
                HISTORY.pollLast();
            }
        } else {
            HISTORY.addLast(current);
            while (HISTORY.size() > HISTORY_LIMIT) {
                HISTORY.pollFirst();
            }
        }

        if (tickCounter < quietUntilTick) {
            return;
        }
        if (previous instanceof EchoScreen && current instanceof EchoScreen) {
            return; // perpindahan antar layar EchoUI sudah punya suara klik sendiri
        }
        if (current == null) {
            if (previous != null) {
                EchoSounds.play(SoundType.MENU_CLOSE, MenuCategory.of(previous));
            }
        } else if (back && previous != null) {
            EchoSounds.play(SoundType.MENU_CLOSE, MenuCategory.of(previous));
        } else {
            EchoSounds.play(SoundType.MENU_OPEN, MenuCategory.of(current));
        }
    }

    // ------------------------------------------------------------ hover

    private static void trackHover(MinecraftClient client, EchoConfig cfg) {
        Screen screen = client.currentScreen;
        if (screen == null) {
            hoveredNow = null;
            lastHoverForSound = null;
            return;
        }
        hoveredNow = findHovered(screen.children(), 0);
        if (!cfg.soundHover) {
            lastHoverForSound = null;
            return;
        }
        if (hoveredNow != lastHoverForSound) {
            lastHoverForSound = hoveredNow;
            if (hoveredNow != null) {
                EchoSounds.play(SoundType.HOVER, MenuCategory.of(screen));
            }
        }
    }

    private static ClickableWidget findHovered(List<? extends Element> children, int depth) {
        for (Element element : children) {
            if (element instanceof EchoWidget) {
                continue; // widget EchoUI mengatur hover-nya sendiri
            }
            if (element instanceof ParentElement parent) {
                if (depth < 3) {
                    ClickableWidget found = findHovered(parent.children(), depth + 1);
                    if (found != null) {
                        return found;
                    }
                }
            } else if (element instanceof ClickableWidget widget
                    && widget.visible && widget.active && widget.isHovered()) {
                return widget;
            }
        }
        return null;
    }

    // ----------------------------------------------------------- slider

    private static void trackSlider(MinecraftClient client, EchoConfig cfg) {
        Screen screen = client.currentScreen;
        boolean down = screen != null && GLFW.glfwGetMouseButton(client.getWindow().getHandle(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        if (down && !mouseWasDown) {
            dragSlider = hoveredNow instanceof SliderWidget slider ? slider : null;
            lastSliderStep = dragSlider == null ? -1 : stepOf(client, dragSlider);
        } else if (!down) {
            dragSlider = null;
        } else if (dragSlider != null && cfg.soundSlider) {
            int step = stepOf(client, dragSlider);
            if (step != lastSliderStep) {
                lastSliderStep = step;
                float fraction = step / (float) SLIDER_STEPS;
                EchoSounds.play(SoundType.SLIDER, MenuCategory.of(screen), 0.75f + 0.75f * fraction);
            }
        }
        mouseWasDown = down;
    }

    private static int stepOf(MinecraftClient client, SliderWidget slider) {
        Window window = client.getWindow();
        double mouseX = client.mouse.getX() * window.getScaledWidth() / (double) window.getWidth();
        double t = (mouseX - (slider.getX() + 4)) / Math.max(1, slider.getWidth() - 8);
        t = Math.max(0.0, Math.min(1.0, t));
        return (int) Math.round(t * SLIDER_STEPS);
    }
}
