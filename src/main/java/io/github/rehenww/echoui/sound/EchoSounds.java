package io.github.rehenww.echoui.sound;

import io.github.rehenww.echoui.config.EchoConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Mesin suara EchoUI.
 *
 * <ul>
 *   <li><b>Anti-bertumpuk</b>: satu suara aktif per channel, jeda minimum per jenis suara,
 *       suara berprioritas rendah (hover/slider) dibuang jika ada suara penting barusan,
 *       dan suara hover ditahan sesaat setelah menu berganti.</li>
 *   <li><b>Tidak mengganggu vanilla</b>: suara vanilla hanya diganti jika EchoUI aktif untuk
 *       jenis suara + menu tersebut. Selain itu suara vanilla lewat apa adanya.</li>
 *   <li><b>Ringan</b>: tanpa alokasi besar, tanpa thread tambahan, event suara di-cache.</li>
 * </ul>
 */
public final class EchoSounds {
    public enum Result {
        /** EchoUI tidak menangani; biarkan suara vanilla berbunyi. */
        PASS,
        /** EchoUI memainkan suaranya sendiri. */
        PLAYED,
        /** EchoUI menangani tetapi sengaja tidak memainkan (anti-bertumpuk / volume 0). */
        DROPPED
    }

    private enum Mode { DIRECT, INTERCEPT, PREVIEW }

    public static final float TOGGLE_ON_PITCH = 1.0f;
    public static final float TOGGLE_OFF_PITCH = 0.82f;

    private static final Identifier VANILLA_CLICK = Identifier.of("minecraft", "ui.button.click");
    private static final Identifier VANILLA_TOAST = Identifier.of("minecraft", "ui.toast.in");

    private record VanillaSound(Identifier id, float pitch, float volume) {
    }

    private static final EnumMap<SoundType, VanillaSound> VANILLA_MAP = new EnumMap<>(SoundType.class);

    static {
        VANILLA_MAP.put(SoundType.CLICK, new VanillaSound(VANILLA_CLICK, 1.00f, 1.00f));
        VANILLA_MAP.put(SoundType.TOGGLE, new VanillaSound(VANILLA_CLICK, 1.10f, 0.90f));
        VANILLA_MAP.put(SoundType.HOVER, new VanillaSound(VANILLA_CLICK, 1.95f, 0.30f));
        VANILLA_MAP.put(SoundType.SLIDER, new VanillaSound(VANILLA_CLICK, 1.55f, 0.50f));
        VANILLA_MAP.put(SoundType.MENU_OPEN, new VanillaSound(VANILLA_CLICK, 1.35f, 0.75f));
        VANILLA_MAP.put(SoundType.MENU_CLOSE, new VanillaSound(VANILLA_CLICK, 0.75f, 0.75f));
        VANILLA_MAP.put(SoundType.NOTIFICATION, new VanillaSound(VANILLA_TOAST, 1.00f, 1.00f));
    }

    private static final Map<String, SoundEvent> EVENT_CACHE = new HashMap<>();
    private static final long[] LAST_PLAYED = new long[SoundType.values().length];
    private static final SoundInstance[] CHANNEL = new SoundInstance[SoundType.Channel.values().length];

    private static long lastMenuChangeMs;
    private static long lastAnyPlayedMs;
    private static int lastAnyPriority;
    private static long lastChatSoundMs;
    /** true saat EchoUI sendiri memanggil SoundManager.play, agar mixin tidak mencegat suara kita. */
    private static boolean selfPlaying;

    // statistik untuk Dashboard
    public static long playedCount;
    public static long droppedCount;
    public static String lastSound = "-";

    private EchoSounds() {
    }

    // ------------------------------------------------------------------ API

    public static Result play(SoundType type, MenuCategory ctx) {
        return dispatch(type, ctx, 1.0f, Mode.DIRECT, null);
    }

    public static Result play(SoundType type, MenuCategory ctx, float pitch) {
        return dispatch(type, ctx, pitch, Mode.DIRECT, null);
    }

    public static Result playToggle(boolean newState, MenuCategory ctx) {
        return dispatch(SoundType.TOGGLE, ctx, newState ? TOGGLE_ON_PITCH : TOGGLE_OFF_PITCH, Mode.DIRECT, null);
    }

    /** Pratinjau suara untuk profil tertentu (mengabaikan toggle per-suara & per-menu, tetap memakai volume). */
    public static Result preview(SoundType type, SoundProfile profile, float pitch) {
        return dispatch(type, MenuCategory.ECHOUI, pitch, Mode.PREVIEW, profile);
    }

    public static void markMenuChange() {
        lastMenuChangeMs = System.currentTimeMillis();
    }

    /** Notifikasi pesan chat dari pemain lain (dibatasi 1 suara per 1,5 detik). */
    public static void onChatMessage(boolean ownMessage) {
        EchoConfig cfg = EchoConfig.get();
        if (ownMessage || !cfg.chatNotifications) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastChatSoundMs < 1500L) {
            return;
        }
        if (dispatch(SoundType.NOTIFICATION, MenuCategory.CHAT, 1.0f, Mode.DIRECT, null) == Result.PLAYED) {
            lastChatSoundMs = now;
        }
    }

    /** Hentikan semua suara EchoUI yang sedang berbunyi (dipanggil saat Master dimatikan). */
    public static void silenceAll() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSoundManager() == null) {
            return;
        }
        for (SoundType.Channel ch : SoundType.Channel.values()) {
            stopChannel(mc.getSoundManager(), ch);
        }
    }

    // ------------------------------------------------- dipanggil oleh mixin

    /** @return true bila klik vanilla pada widget ini harus dibatalkan (EchoUI menggantinya). */
    public static boolean interceptWidgetClick(ClickableWidget widget) {
        if (selfPlaying) {
            return false;
        }
        SoundType type = SoundType.CLICK;
        float pitch = 1.0f;
        if (widget instanceof CyclingButtonWidget<?> cycling) {
            Object value = cycling.getValue();
            if (value instanceof Boolean current) {
                type = SoundType.TOGGLE;
                pitch = current ? TOGGLE_OFF_PITCH : TOGGLE_ON_PITCH; // nilai lama -> akan dibalik
            }
        } else if (widget instanceof CheckboxWidget checkbox) {
            type = SoundType.TOGGLE;
            pitch = checkbox.isChecked() ? TOGGLE_OFF_PITCH : TOGGLE_ON_PITCH;
        }
        MenuCategory ctx = MenuCategory.of(MinecraftClient.getInstance().currentScreen);
        return dispatch(type, ctx, pitch, Mode.INTERCEPT, null) != Result.PASS;
    }

    /** @return true bila suara vanilla dengan id ini harus dibatalkan. */
    public static boolean interceptVanillaSound(Identifier id) {
        if (selfPlaying || id == null) {
            return false;
        }
        if (id.equals(VANILLA_CLICK)) {
            MenuCategory ctx = MenuCategory.of(MinecraftClient.getInstance().currentScreen);
            return dispatch(SoundType.CLICK, ctx, 1.0f, Mode.INTERCEPT, null) != Result.PASS;
        }
        if (id.equals(VANILLA_TOAST)) {
            return dispatch(SoundType.NOTIFICATION, MenuCategory.OTHER, 1.0f, Mode.INTERCEPT, null) != Result.PASS;
        }
        return false;
    }

    // ------------------------------------------------------------------ inti

    private static Result dispatch(SoundType type, MenuCategory ctx, float pitch, Mode mode, SoundProfile forced) {
        EchoConfig cfg = EchoConfig.get();
        if (!cfg.masterEnabled) {
            return Result.PASS;
        }
        boolean preview = mode == Mode.PREVIEW;
        EchoConfig.MenuSetting menu = cfg.menu(ctx);
        if (!preview && (!cfg.isEnabled(type) || !menu.enabled)) {
            return Result.PASS;
        }
        SoundProfile profile = preview && forced != null ? forced : cfg.profileFor(ctx);
        if (mode == Mode.INTERCEPT && profile.isVanilla()) {
            return Result.PASS; // profil Vanilla: biarkan suara bawaan Minecraft
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        SoundManager sm = mc == null ? null : mc.getSoundManager();
        if (sm == null) {
            return Result.PASS;
        }

        long now = System.currentTimeMillis();
        if (!preview) {
            int idx = type.ordinal();
            if (now - LAST_PLAYED[idx] < type.minIntervalMs) {
                return drop(true);
            }
            if (type == SoundType.HOVER && now - lastMenuChangeMs < 250L) {
                return drop(false);
            }
            boolean low = type == SoundType.HOVER || type == SoundType.SLIDER;
            if (low && type.priority < lastAnyPriority && now - lastAnyPlayedMs < 70L) {
                return drop(true);
            }
        }

        float volume = cfg.volume / 100f * type.baseGain * profile.gain;
        if (!preview) {
            volume *= menu.volume / 100f;
        }
        if (volume <= 0.001f) {
            return drop(false);
        }
        if (volume > 1f) {
            volume = 1f;
        }

        SoundEvent event;
        float finalPitch = pitch;
        if (profile.isVanilla()) {
            VanillaSound v = VANILLA_MAP.get(type);
            event = eventFor(v.id());
            finalPitch *= v.pitch();
            volume = Math.min(1f, volume * v.volume());
        } else {
            event = eventFor(Identifier.of("echoui", profile.id + "." + type.id));
        }
        finalPitch = Math.max(0.5f, Math.min(2.0f, finalPitch));

        // anti-bertumpuk: hentikan suara lama di channel yang sama; aksi/menu juga memotong hover
        stopChannel(sm, type.channel);
        if (type.priority >= 4) {
            stopChannel(sm, SoundType.Channel.HOVER);
        }

        SoundInstance instance = PositionedSoundInstance.master(event, finalPitch, volume);
        selfPlaying = true;
        try {
            sm.play(instance);
        } finally {
            selfPlaying = false;
        }
        CHANNEL[type.channel.ordinal()] = instance;
        LAST_PLAYED[type.ordinal()] = now;
        lastAnyPlayedMs = now;
        lastAnyPriority = type.priority;
        playedCount++;
        lastSound = profile.id + "/" + type.id;
        return Result.PLAYED;
    }

    private static Result drop(boolean countAsStackPrevented) {
        if (countAsStackPrevented) {
            droppedCount++;
        }
        return Result.DROPPED;
    }

    private static void stopChannel(SoundManager sm, SoundType.Channel channel) {
        SoundInstance previous = CHANNEL[channel.ordinal()];
        if (previous != null) {
            sm.stop(previous);
            CHANNEL[channel.ordinal()] = null;
        }
    }

    private static SoundEvent eventFor(Identifier id) {
        return EVENT_CACHE.computeIfAbsent(id.toString(), k -> SoundEvent.of(id));
    }
}
