#!/usr/bin/env python3
"""
EchoUI - generator suara original.

Semua suara disintesis dari nol (sine/FM/saw + envelope) sehingga 100% original
dan bebas hak cipta. Output: mono 44.1 kHz OGG Vorbis di
src/main/resources/assets/echoui/sounds/<profile>/<type>.ogg

Butuh: python3, numpy, scipy, ffmpeg (dengan libvorbis).
Jalankan dari root proyek:  python3 tools/generate_sounds.py
"""
import os
import subprocess
import tempfile
import numpy as np
from scipy import signal
from scipy.io import wavfile

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources",
                   "assets", "echoui", "sounds")
rng = np.random.default_rng(1337)  # deterministik


def t_axis(ms):
    return np.arange(int(SR * ms / 1000.0)) / SR


def env(n, attack_ms, tau_ms):
    """Attack linear + decay eksponensial."""
    t = np.arange(n) / SR
    a = np.minimum(1.0, t / max(attack_ms / 1000.0, 1e-4))
    d = np.exp(-t / (tau_ms / 1000.0))
    return a * d


def sweep(f0, f1, ms, curve="exp"):
    """Sinus dengan frekuensi meluncur f0 -> f1."""
    t = t_axis(ms)
    k = t / t[-1] if len(t) > 1 else t
    if curve == "exp":
        f = f0 * (f1 / f0) ** k
    else:
        f = f0 + (f1 - f0) * k
    phase = 2 * np.pi * np.cumsum(f) / SR
    return np.sin(phase)


def tone(f, ms, harmonics=((1, 1.0),)):
    t = t_axis(ms)
    y = np.zeros_like(t)
    for mult, amp in harmonics:
        y += amp * np.sin(2 * np.pi * f * mult * t)
    return y


def fm(fc, fm_ratio, index, ms, index_tau_ms=25):
    t = t_axis(ms)
    idx = index * np.exp(-t / (index_tau_ms / 1000.0))
    return np.sin(2 * np.pi * fc * t + idx * np.sin(2 * np.pi * fc * fm_ratio * t))


def lowpass(x, fc, order=2):
    sos = signal.butter(order, fc / (SR / 2), btype="low", output="sos")
    return signal.sosfilt(sos, x)


def highpass(x, fc, order=2):
    sos = signal.butter(order, fc / (SR / 2), btype="high", output="sos")
    return signal.sosfilt(sos, x)


def noise_burst(ms, tau_ms, hp=2000):
    n = int(SR * ms / 1000.0)
    x = rng.standard_normal(n)
    x = highpass(x, hp)
    return x * np.exp(-(np.arange(n) / SR) / (tau_ms / 1000.0))


def place(canvas, x, at_ms, gain=1.0):
    i = int(SR * at_ms / 1000.0)
    end = min(len(canvas), i + len(x))
    if i < len(canvas):
        canvas[i:end] += x[: end - i] * gain


def bitcrush(x, bits):
    q = 2 ** (bits - 1)
    return np.round(x * q) / q


def finish(x, peak=0.7, fade_ms=4):
    x = np.asarray(x, dtype=np.float64)
    x = x - np.mean(x)  # buang DC offset
    m = np.max(np.abs(x))
    if m > 0:
        x = x / m * peak
    f = int(SR * fade_ms / 1000.0)
    if f > 0 and len(x) > f:
        x[-f:] *= np.linspace(1, 0, f)
    return x


# --------------------------------------------------------------------------
# MODERN - bersih, kristal, modern
# --------------------------------------------------------------------------
def modern():
    s = {}
    n = int(SR * 0.09)
    click = sweep(1500, 950, 90) * env(n, 0.8, 14)
    click += 0.5 * tone(3000, 90) * env(n, 0.5, 6)
    click = np.pad(click, (0, 0)) + 0.25 * np.pad(noise_burst(4, 1.2), (0, n - int(SR * 0.004)))
    s["click"] = finish(click, 0.72)

    n = int(SR * 0.04)
    s["hover"] = finish(tone(2600, 40, ((1, 1), (2, 0.2))) * env(n, 1.0, 7), 0.34)

    n = int(SR * 0.22)
    o = sweep(420, 820, 220) * env(n, 10, 70) + 0.3 * sweep(840, 1640, 220) * env(n, 10, 50)
    s["menu_open"] = finish(o, 0.62, 8)
    n = int(SR * 0.2)
    c = sweep(820, 380, 200) * env(n, 6, 60) + 0.3 * sweep(1640, 760, 200) * env(n, 6, 40)
    s["menu_close"] = finish(c, 0.6, 8)

    n = int(SR * 0.03)
    s["slider"] = finish(tone(1900, 30, ((1, 1), (2, 0.15))) * env(n, 0.8, 6), 0.4)

    canvas = np.zeros(int(SR * 0.16))
    b1 = tone(880, 80, ((1, 1), (2, 0.2))); b1 *= env(len(b1), 1, 16)
    b2 = tone(1320, 100, ((1, 1), (2, 0.2))); b2 *= env(len(b2), 1, 22)
    place(canvas, b1, 0)
    place(canvas, b2, 48)
    s["toggle"] = finish(canvas, 0.66)

    canvas = np.zeros(int(SR * 0.6))
    for f, at, g in ((988, 0, 1.0), (1319, 120, 0.9)):
        x = tone(f, 460, ((1, 1), (2, 0.35), (3, 0.12))); x *= env(len(x), 2, 95)
        place(canvas, x, at, g)
    s["notification"] = finish(canvas, 0.66, 12)
    return s


# --------------------------------------------------------------------------
# SOFT - hangat, bulat, lembut
# --------------------------------------------------------------------------
def soft():
    s = {}
    n = int(SR * 0.11)
    click = sweep(720, 380, 110) * env(n, 2.0, 20)
    click = lowpass(click + 0.2 * tone(380, 110) * env(n, 2, 30), 1800)
    s["click"] = finish(click, 0.7, 8)

    n = int(SR * 0.05)
    s["hover"] = finish(lowpass(tone(900, 50) * env(n, 4, 9), 1600), 0.3, 8)

    n = int(SR * 0.3)
    o = lowpass(sweep(300, 540, 300) * env(n, 24, 95), 1500)
    o += 0.25 * lowpass(sweep(600, 1080, 300) * env(n, 24, 70), 2200)
    s["menu_open"] = finish(o, 0.6, 14)
    n = int(SR * 0.28)
    c = lowpass(sweep(540, 260, 280) * env(n, 18, 85), 1500)
    c += 0.25 * lowpass(sweep(1080, 520, 280) * env(n, 18, 60), 2200)
    s["menu_close"] = finish(c, 0.58, 14)

    n = int(SR * 0.04)
    s["slider"] = finish(lowpass(tone(700, 40) * env(n, 3, 9), 1400), 0.34, 8)

    canvas = np.zeros(int(SR * 0.22))
    b1 = lowpass(tone(440, 120) * env(int(SR * .12), 3, 28), 1800)
    b2 = lowpass(tone(660, 150) * env(int(SR * .15), 3, 36), 2000)
    place(canvas, b1, 0)
    place(canvas, b2, 70)
    s["toggle"] = finish(canvas, 0.62, 10)

    canvas = np.zeros(int(SR * 0.75))
    for f, at, g in ((659, 0, 1.0), (784, 150, 0.85), (988, 300, 0.7)):
        x = tone(f, 520, ((1, 1), (2, 0.18), (4, 0.06))); x *= env(len(x), 3, 120)
        place(canvas, lowpass(x, 3000), at, g)
    s["notification"] = finish(canvas, 0.6, 20)
    return s


# --------------------------------------------------------------------------
# FUTURISTIC - FM, saw, arpeggio, sedikit bitcrush
# --------------------------------------------------------------------------
def futuristic():
    s = {}
    n = int(SR * 0.09)
    click = fm(1800, 2.0, 3.0, 90, 18) * env(n, 0.5, 16)
    click = bitcrush(click, 7)
    s["click"] = finish(click, 0.7)

    n = int(SR * 0.035)
    h = fm(3400, 1.5, 2.0, 35, 8) * env(n, 0.5, 6)
    s["hover"] = finish(h, 0.33)

    canvas = np.zeros(int(SR * 0.3))
    for f, at in ((600, 0), (900, 55), (1350, 110)):
        x = signal.sawtooth(2 * np.pi * f * t_axis(150)) * 0.8 + 0.2 * np.sin(2 * np.pi * f * 2 * t_axis(150))
        x = lowpass(x, 3800) * env(len(x), 2, 38)
        place(canvas, x, at)
    sw = sweep(300, 1800, 260); sw = sw * env(len(sw), 4, 140) * 0.35
    canvas[: len(sw)] += sw
    s["menu_open"] = finish(bitcrush(canvas, 9), 0.6, 10)

    canvas = np.zeros(int(SR * 0.28))
    for f, at in ((1350, 0), (900, 50), (600, 100)):
        x = signal.sawtooth(2 * np.pi * f * t_axis(140)) * 0.8
        x = lowpass(x, 3200) * env(len(x), 2, 34)
        place(canvas, x, at)
    sw = sweep(1800, 280, 240); sw = sw * env(len(sw), 3, 110) * 0.35
    canvas[: len(sw)] += sw
    s["menu_close"] = finish(bitcrush(canvas, 9), 0.58, 10)

    n = int(SR * 0.025)
    sq = signal.square(2 * np.pi * 1500 * t_axis(25))
    s["slider"] = finish(lowpass(sq, 4200) * env(n, 0.5, 5), 0.34)

    canvas = np.zeros(int(SR * 0.26))
    c1 = sweep(700, 1400, 90) * env(int(SR * .09), 1, 22)
    place(canvas, c1, 0)
    place(canvas, c1, 85, 0.45)
    s["toggle"] = finish(bitcrush(canvas, 8), 0.64)

    canvas = np.zeros(int(SR * 0.9))
    notes = ((880, 0), (1175, 90), (1760, 180))
    base = np.zeros(int(SR * 0.45))
    for f, at in notes:
        x = fm(f, 2.0, 2.2, 260, 60); x *= env(len(x), 1.5, 80)
        place(base, x, at)
    for k, g in enumerate((1.0, 0.42, 0.18)):
        place(canvas, base, k * 130, g)
    s["notification"] = finish(canvas, 0.62, 20)
    return s


PROFILES = {"modern": modern, "soft": soft, "futuristic": futuristic}


def write_ogg(path, x):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with tempfile.TemporaryDirectory() as tmp:
        wav = os.path.join(tmp, "t.wav")
        wavfile.write(wav, SR, pcm)
        subprocess.run(
            ["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-i", wav,
             "-map_metadata", "-1", "-ac", "1", "-c:a", "libvorbis", "-q:a", "5", path],
            check=True)


def main():
    total = 0
    for name, fn in PROFILES.items():
        for sound, data in fn().items():
            path = os.path.abspath(os.path.join(OUT, name, sound + ".ogg"))
            write_ogg(path, data)
            total += 1
            print(f"{name}/{sound}.ogg  {len(data)/SR*1000:.0f} ms  {os.path.getsize(path)} B")
    print("selesai:", total, "file")


if __name__ == "__main__":
    main()
