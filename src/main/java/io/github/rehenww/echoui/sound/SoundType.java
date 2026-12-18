package io.github.rehenww.echoui.sound;

/** Jenis suara UI yang dikelola EchoUI. */
public enum SoundType {
    //          file         channel          prioritas  gain   jeda-min(ms)
    CLICK       ("click",        Channel.ACTION, 5, 1.00f, 30),
    TOGGLE      ("toggle",       Channel.ACTION, 5, 1.00f, 60),
    MENU_OPEN   ("menu_open",    Channel.MENU,   4, 0.85f, 120),
    MENU_CLOSE  ("menu_close",   Channel.MENU,   4, 0.85f, 120),
    NOTIFICATION("notification", Channel.NOTIFY, 3, 0.90f, 400),
    SLIDER      ("slider",       Channel.SLIDER, 2, 0.55f, 45),
    HOVER       ("hover",        Channel.HOVER,  1, 0.45f, 60);

    /** Urutan tampil di UI. */
    public static final SoundType[] DISPLAY_ORDER = {
            CLICK, HOVER, MENU_OPEN, MENU_CLOSE, SLIDER, TOGGLE, NOTIFICATION
    };

    /** Satu channel = satu suara aktif. Suara baru menghentikan yang lama di channel yang sama. */
    public enum Channel { ACTION, MENU, NOTIFY, SLIDER, HOVER }

    public final String id;
    public final Channel channel;
    public final int priority;
    public final float baseGain;
    public final long minIntervalMs;

    SoundType(String id, Channel channel, int priority, float baseGain, long minIntervalMs) {
        this.id = id;
        this.channel = channel;
        this.priority = priority;
        this.baseGain = baseGain;
        this.minIntervalMs = minIntervalMs;
    }

    public String langKey() {
        return "echoui.sound." + id;
    }
}
