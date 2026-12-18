package io.github.rehenww.echoui.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import io.github.rehenww.echoui.sound.MenuCategory;
import io.github.rehenww.echoui.sound.SoundProfile;
import io.github.rehenww.echoui.sound.SoundType;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Konfigurasi EchoUI (config/echoui.json) dengan Auto Save.
 * Setiap perubahan cukup memanggil {@link #markDirty()}; file ditulis otomatis
 * sekitar 0,6 detik setelah perubahan terakhir (aman untuk slider yang di-drag).
 */
public final class EchoConfig {
    private static final Logger LOG = LoggerFactory.getLogger("EchoUI/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final long SAVE_DELAY_MS = 600L;
    public static final String GLOBAL = "GLOBAL";

    /** Pengaturan satu kategori menu. */
    public static final class MenuSetting {
        public boolean enabled = true;
        public int volume = 100;
        /** "GLOBAL" atau nama {@link SoundProfile}. */
        public String profile = GLOBAL;
    }

    // ---- data yang disimpan ke file ----
    public int configVersion = 1;
    public boolean masterEnabled = true;
    public int volume = 80;
    public String profile = SoundProfile.MODERN.name();
    public boolean smoothAnimations = true;
    public boolean chatNotifications = true;

    public boolean soundClick = true;
    public boolean soundHover = true;
    public boolean soundMenuOpen = true;
    public boolean soundMenuClose = true;
    public boolean soundSlider = true;
    public boolean soundToggle = true;
    public boolean soundNotification = true;

    public Map<String, MenuSetting> menus = new LinkedHashMap<>();

    // ---- runtime (tidak disimpan) ----
    private transient boolean dirty;
    private transient long dirtyAt;
    private transient long lastSavedAt;

    private static EchoConfig instance = new EchoConfig();

    private EchoConfig() {
        sanitize();
    }

    public static EchoConfig get() {
        return instance;
    }

    // ------------------------------------------------------------------ akses

    public SoundProfile globalProfile() {
        return SoundProfile.byName(profile, SoundProfile.MODERN);
    }

    public void setGlobalProfile(SoundProfile p) {
        this.profile = p.name();
        markDirty();
    }

    public MenuSetting menu(MenuCategory c) {
        return menus.computeIfAbsent(c.name(), k -> new MenuSetting());
    }

    /** Profil efektif untuk sebuah menu (override per-menu atau global). */
    public SoundProfile profileFor(MenuCategory c) {
        MenuSetting m = menu(c);
        if (m.profile == null || GLOBAL.equalsIgnoreCase(m.profile)) {
            return globalProfile();
        }
        return SoundProfile.byName(m.profile, globalProfile());
    }

    public boolean isEnabled(SoundType t) {
        return switch (t) {
            case CLICK -> soundClick;
            case HOVER -> soundHover;
            case MENU_OPEN -> soundMenuOpen;
            case MENU_CLOSE -> soundMenuClose;
            case SLIDER -> soundSlider;
            case TOGGLE -> soundToggle;
            case NOTIFICATION -> soundNotification;
        };
    }

    public void setEnabled(SoundType t, boolean v) {
        switch (t) {
            case CLICK -> soundClick = v;
            case HOVER -> soundHover = v;
            case MENU_OPEN -> soundMenuOpen = v;
            case MENU_CLOSE -> soundMenuClose = v;
            case SLIDER -> soundSlider = v;
            case TOGGLE -> soundToggle = v;
            case NOTIFICATION -> soundNotification = v;
        }
        markDirty();
    }

    public int enabledMenuCount() {
        int n = 0;
        for (MenuCategory c : MenuCategory.values()) {
            if (menu(c).enabled) {
                n++;
            }
        }
        return n;
    }

    // ------------------------------------------------------------ auto save

    public void markDirty() {
        dirty = true;
        dirtyAt = System.currentTimeMillis();
    }

    /** Dipanggil tiap tick klien; menulis file jika ada perubahan yang sudah "tenang". */
    public void tickAutoSave() {
        if (dirty && System.currentTimeMillis() - dirtyAt >= SAVE_DELAY_MS) {
            save();
        }
    }

    public boolean recentlySaved() {
        return System.currentTimeMillis() - lastSavedAt < 2500L && lastSavedAt > 0L;
    }

    public boolean hasPendingChanges() {
        return dirty;
    }

    public void flush() {
        if (dirty) {
            save();
        }
    }

    // --------------------------------------------------------- load / save

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("echoui.json");
    }

    public static void load() {
        Path path = file();
        EchoConfig loaded = null;
        if (Files.isRegularFile(path)) {
            try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(r, EchoConfig.class);
            } catch (Exception e) {
                LOG.warn("Config rusak, memakai pengaturan default ({})", e.toString());
            }
        }
        if (loaded == null) {
            loaded = new EchoConfig();
            instance = loaded;
            loaded.save(); // buat file default
            return;
        }
        loaded.sanitize();
        instance = loaded;
    }

    public void save() {
        Path path = file();
        Path tmp = path.resolveSibling("echoui.json.tmp");
        try {
            Files.createDirectories(path.getParent());
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(this, w);
            }
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
            lastSavedAt = System.currentTimeMillis();
        } catch (IOException e) {
            LOG.error("Gagal menyimpan config: {}", e.toString());
            dirty = false; // jangan mencoba menyimpan tiap tick
        }
    }

    /** Kembalikan semua pengaturan ke default dan simpan. */
    public static void reset() {
        EchoConfig fresh = new EchoConfig();
        instance = fresh;
        fresh.markDirty();
        fresh.save();
    }

    private void sanitize() {
        volume = clamp(volume, 0, 100);
        profile = SoundProfile.byName(profile, SoundProfile.MODERN).name();
        if (menus == null) {
            menus = new LinkedHashMap<>();
        }
        for (MenuCategory c : MenuCategory.values()) {
            MenuSetting m = menus.get(c.name());
            if (m == null) {
                m = new MenuSetting();
                menus.put(c.name(), m);
            }
            m.volume = clamp(m.volume, 0, 100);
            if (m.profile == null || GLOBAL.equalsIgnoreCase(m.profile)) {
                m.profile = GLOBAL;
            } else {
                m.profile = SoundProfile.byName(m.profile, null) == null
                        ? GLOBAL : SoundProfile.byName(m.profile, null).name();
            }
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
