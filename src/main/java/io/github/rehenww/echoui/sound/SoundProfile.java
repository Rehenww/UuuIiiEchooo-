package io.github.rehenww.echoui.sound;

/** Profil suara. VANILLA memakai suara bawaan Minecraft (tanpa file OGG EchoUI). */
public enum SoundProfile {
    MODERN("modern", 1.00f),
    SOFT("soft", 1.00f),
    FUTURISTIC("futuristic", 0.92f),
    VANILLA("vanilla", 1.00f);

    public final String id;
    /** Penyeimbang loudness antar profil. */
    public final float gain;

    SoundProfile(String id, float gain) {
        this.id = id;
        this.gain = gain;
    }

    public String langKey() {
        return "echoui.profile." + id;
    }

    public boolean isVanilla() {
        return this == VANILLA;
    }

    public static SoundProfile byName(String name, SoundProfile fallback) {
        if (name != null) {
            for (SoundProfile p : values()) {
                if (p.name().equalsIgnoreCase(name)) {
                    return p;
                }
            }
        }
        return fallback;
    }

    public SoundProfile next() {
        SoundProfile[] v = values();
        return v[(ordinal() + 1) % v.length];
    }

    public SoundProfile prev() {
        SoundProfile[] v = values();
        return v[(ordinal() + v.length - 1) % v.length];
    }
}
