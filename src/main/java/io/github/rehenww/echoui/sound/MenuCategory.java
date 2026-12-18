package io.github.rehenww.echoui.sound;

import io.github.rehenww.echoui.gui.EchoScreen;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;

/** Kategori menu untuk fitur Per-Menu Sound. */
public enum MenuCategory {
    OPTIONS("options"),
    PAUSE("pause"),
    INVENTORY("inventory"),
    CHAT("chat"),
    ECHOUI("echoui"),
    OTHER("other");

    public final String id;

    MenuCategory(String id) {
        this.id = id;
    }

    public String langKey() {
        return "echoui.menu." + id;
    }

    /** Menentukan kategori dari layar yang sedang terbuka (null = HUD/in-game). */
    public static MenuCategory of(Screen screen) {
        if (screen == null) {
            return OTHER;
        }
        if (screen instanceof EchoScreen) {
            return ECHOUI;
        }
        if (screen instanceof GameMenuScreen) {
            return PAUSE;
        }
        if (screen instanceof ChatScreen) {
            return CHAT;
        }
        if (screen instanceof HandledScreen<?>) {
            return INVENTORY;
        }
        if (screen instanceof OptionsScreen || screen instanceof GameOptionsScreen) {
            return OPTIONS;
        }
        return OTHER;
    }
}
