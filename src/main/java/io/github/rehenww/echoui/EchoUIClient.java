package io.github.rehenww.echoui;

import io.github.rehenww.echoui.client.UiTracker;
import io.github.rehenww.echoui.config.EchoConfig;
import io.github.rehenww.echoui.gui.screen.DashboardScreen;
import io.github.rehenww.echoui.gui.widget.EchoButton;
import io.github.rehenww.echoui.sound.EchoSounds;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.option.SoundOptionsScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Titik masuk EchoUI (client-side). */
public final class EchoUIClient implements ClientModInitializer {
    public static final String MOD_ID = "echoui";
    private static final Logger LOG = LoggerFactory.getLogger("EchoUI");

    private static KeyBinding openDashboardKey;

    @Override
    public void onInitializeClient() {
        EchoConfig.load();

        openDashboardKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.echoui.dashboard", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "key.categories.echoui"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            UiTracker.tick(client);
            while (openDashboardKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new DashboardScreen(null));
                }
            }
        });

        // Auto Save: pastikan perubahan terakhir tertulis saat game ditutup.
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> EchoConfig.get().flush());

        // Integrasi Options / Pause / Title: tombol kecil "EchoUI" di pojok kanan atas.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) ->
                addShortcutButton(client, screen, scaledWidth));

        // Notifikasi pesan chat pemain lain.
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, params, receptionTimestamp) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            boolean own = sender != null && mc.player != null && sender.getId().equals(mc.player.getUuid());
            EchoSounds.onChatMessage(own);
        });

        LOG.info("EchoUI siap (profil: {}).", EchoConfig.get().globalProfile());
    }

    private static void addShortcutButton(MinecraftClient client, Screen screen, int scaledWidth) {
        if (!(screen instanceof GameMenuScreen || screen instanceof TitleScreen
                || screen instanceof OptionsScreen || screen instanceof SoundOptionsScreen)) {
            return;
        }
        try {
            // Hindari tombol ganda jika AFTER_INIT dipanggil ulang tanpa membersihkan widget.
            Screens.getButtons(screen).removeIf(w -> w instanceof EchoButton b && b.isInjected());
        } catch (RuntimeException ignored) {
            // daftar tidak mendukung penghapusan: lanjutkan saja
        }
        EchoButton button = new EchoButton(scaledWidth - 62, 6, 56, 18, Text.literal("EchoUI"),
                b -> client.setScreen(new DashboardScreen(screen))).injected();
        Screens.getButtons(screen).add(button);
    }
}
