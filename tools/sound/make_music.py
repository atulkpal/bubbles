"""Hushpop music, composed and synthesised in code (no samples, no licences, no hiss).

Three seamless loops, all in C major / A minor so the pentatonic pops always fit:
  music_lofi   80 BPM, 16 bars (48 s)  soft electric piano, warm bass, swung drums
  music_house 118 BPM, 32 bars (65 s)  four-on-the-floor, offbeat bass, piano stabs, a hook
  music_calm   no beat,      64 s      slow pads and a few soft bells (Breathe / quiet)
Every beat time is known exactly (BPM x bar), so the game can put bubbles on the beat.

Run: python -I tools/sound/make_music.py <out_dir> [--ogg]
  writes <name>.wav (+ .ogg q4 with --ogg) and beats.json (bpm, bars, seconds per track).
"""
import json
import os
import subprocess
import sys

import numpy as np
import scipy.signal as sg
from scipy.io import wavfile

SR = 44100
RNG = np.random.default_rng(11)


# ───────────────────────── helpers ─────────────────────────

def hz(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def tvec(sec):
    return np.arange(int(sec * SR)) / SR


def lp(x, f, order=2):
    return sg.sosfilt(sg.butter(order, min(f, SR * 0.45), "low", fs=SR, output="sos"), x)


def hp(x, f, order=2):
    return sg.sosfilt(sg.butter(order, f, "high", fs=SR, output="sos"), x)


def bp(x, lo, hi, order=2):
    return sg.sosfilt(sg.butter(order, [lo, hi], "band", fs=SR, output="sos"), x)


def release(x, start, rel):
    """Fade x to zero over `rel` s starting at `start` s."""
    i0, i1 = int(start * SR), int((start + rel) * SR)
    e = np.ones(len(x))
    if i0 < len(x):
        e[i0:min(i1, len(x))] = np.linspace(1, 0, i1 - i0)[: max(0, min(i1, len(x)) - i0)]
        e[min(i1, len(x)):] = 0
    return x * e


class Bus:
    def __init__(self, seconds):
        self.n = int(seconds * SR)
        self.x = np.zeros((2, self.n))

    def add(self, sig, at, gain=1.0, pan=0.0):
        i = int(round(at * SR))
        if i >= self.n or i + len(sig) <= 0:
            return
        s = sig * gain
        if i < 0:
            s, i = s[-i:], 0
        s = s[: self.n - i]
        l, r = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)
        self.x[0, i:i + len(s)] += s * l * 1.414
        self.x[1, i:i + len(s)] += s * r * 1.414


def reverb(x, seconds=2.2, tone=5000, seed=3):
    rng = np.random.default_rng(seed)
    t = tvec(seconds)
    out = np.zeros((2, x.shape[1] + len(t) - 1))
    for ch in range(2):
        ir = lp(rng.standard_normal(len(t)), tone) * np.exp(-t * 6.9 / seconds)
        ir[: int(0.012 * SR)] = 0  # small pre-delay
        ir /= np.sqrt(np.sum(ir ** 2))
        out[ch] = sg.fftconvolve(x[ch], ir)
    return out


def wrap(x, n):
    """Fold anything past the loop end back onto the start (seamless loop)."""
    y = x[:, :n].copy()
    tail = x[:, n:]
    while tail.shape[1]:
        k = min(n, tail.shape[1])
        y[:, :k] += tail[:, :k]
        tail = tail[:, k:]
    return y


def finish(x, target_rms_db=-19.0):
    x = hp(x, 28)
    rms = np.sqrt(np.mean(x ** 2)) + 1e-9
    x = x * (10 ** (target_rms_db / 20) / rms)
    return np.tanh(x * 1.1) / np.tanh(1.1)  # gentle glue, never clips


# ───────────────────────── instruments ─────────────────────────

def epiano(m, dur, vel=0.8, bright=1.0):
    """Rhodes-like FM tine: warm body, soft bell on the attack."""
    f = hz(m)
    t = tvec(dur + 1.8)
    idx = (1.3 * np.exp(-t * 7) + 0.25) * bright * (0.6 + 0.6 * vel)
    body = np.sin(2 * np.pi * f * t + idx * np.sin(2 * np.pi * f * t))
    tine = 0.06 * np.sin(2 * np.pi * f * 7.0 * t) * np.exp(-t * 40) * bright
    a = np.minimum(1, t / 0.004) * np.exp(-t * (1.1 + m / 120))
    return release((body + tine) * a * vel, dur, 0.35)


def saw(f, t, detune_cents=0.0):
    ff = f * 2 ** (detune_cents / 1200)
    return 2 * ((t * ff + RNG.random()) % 1.0) - 1


def pad(notes, dur, cutoff=1400, attack=1.6):
    t = tvec(dur + 2.5)
    x = np.zeros(len(t))
    for m in notes:
        for c in (-7, 0, 7):
            x += saw(hz(m), t, c)
    x = lp(x / (len(notes) * 3), cutoff, 4)
    e = np.minimum(1, t / attack)
    return release(x * e, dur, 2.2)


def sub(m, dur, vel=0.9):
    f = hz(m)
    t = tvec(dur + 0.2)
    x = np.sin(2 * np.pi * f * t) + 0.18 * np.sin(4 * np.pi * f * t)
    a = np.minimum(1, t / 0.006)
    return release(x * a * vel, dur, 0.08)


def pluck_bass(m, dur, vel=0.9, cutoff=700):
    f = hz(m)
    t = tvec(dur + 0.1)
    x = saw(f, t) * 0.6 + np.sin(2 * np.pi * f * t)
    # filter envelope: open on the attack, close fast (done as a blend of two filters)
    bright, dark = lp(x, cutoff * 2.4, 2), lp(x, cutoff * 0.55, 2)
    k = np.exp(-t * 18)
    y = bright * k + dark * (1 - k)
    return release(y * np.minimum(1, t / 0.003) * vel, dur, 0.05)


def lead(m, dur, vel=0.7):
    """Soft square pluck for hooks."""
    f = hz(m)
    t = tvec(dur + 0.6)
    x = np.sign(np.sin(2 * np.pi * f * t)) * 0.5 + np.sin(2 * np.pi * f * t)
    x = lp(x, 2600, 2)
    a = np.minimum(1, t / 0.005) * np.exp(-t * 3.2)
    return release(x * a * vel, dur, 0.25)


def bell(m, vel=0.5):
    f = hz(m)
    t = tvec(4.0)
    x = np.sin(2 * np.pi * f * t + 0.8 * np.exp(-t * 2) * np.sin(2 * np.pi * f * 3.5 * t))
    return x * np.minimum(1, t / 0.01) * np.exp(-t * 0.9) * vel


def kick(vel=1.0, punch=1.0):
    t = tvec(0.5)
    f = 46 + 120 * punch * np.exp(-t * 32)
    body = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 6.5)
    click = lp(RNG.standard_normal(len(t)), 3000) * np.exp(-t * 300) * 0.25
    return (body + click) * vel


def snare(vel=0.8, dark=False):
    t = tvec(0.35)
    tone = np.sin(2 * np.pi * 190 * t) * np.exp(-t * 22) * 0.5
    nz = bp(RNG.standard_normal(len(t)), 900, 4500 if dark else 7500) * np.exp(-t * (16 if dark else 13))
    return (tone + nz) * vel


def clap(vel=0.8):
    t = tvec(0.4)
    n = bp(RNG.standard_normal(len(t)), 900, 3200)
    e = np.zeros(len(t))
    for d in (0.0, 0.011, 0.022):
        tt = np.clip(t - d, 0, None)
        e += (t >= d) * np.exp(-tt * 150)
    e += (t >= 0.03) * np.exp(-np.clip(t - 0.03, 0, None) * 16) * 0.6
    return n * e * vel


def hat(vel=0.4, open_=False):
    t = tvec(0.45 if open_ else 0.08)
    n = hp(RNG.standard_normal(len(t)), 7500, 4)
    return n * np.exp(-t * (16 if open_ else 70)) * vel


def shaker(vel=0.2):
    t = tvec(0.09)
    n = bp(RNG.standard_normal(len(t)), 5000, 11000)
    return n * np.sin(np.pi * np.clip(t / 0.09, 0, 1)) * vel


# ───────────────────────── tracks ─────────────────────────

def lofi():
    bpm, bars = 80, 16
    b = 60 / bpm
    L = bars * 4 * b
    swing = 0.12 * b  # late offbeat 8ths
    keys, bass, drums = Bus(L + 3), Bus(L + 3), Bus(L + 3)
    prog = [  # (voicing, bass root)
        ([53, 57, 60, 64, 67], 41),  # Fmaj9-ish
        ([52, 55, 59, 62], 40),      # Em7
        ([50, 53, 57, 60, 64], 38),  # Dm9
        ([48, 52, 55, 59, 62], 36),  # Cmaj9
    ]
    for bar in range(bars):
        notes, root = prog[bar % 4]
        t0 = bar * 4 * b
        for k, m in enumerate(notes):  # soft strum
            keys.add(epiano(m, 2.6 * b, 0.55 + 0.05 * RNG.random()), t0 + k * 0.018, 0.5, pan=-0.3 + 0.15 * k)
        for k, m in enumerate(notes[1:4]):
            keys.add(epiano(m + 12 if m < 55 else m, 0.9 * b, 0.35), t0 + 2.5 * b + swing + k * 0.012, 0.35, pan=0.25)
        bass.add(sub(root, 1.4 * b), t0, 0.9)
        bass.add(sub(root + 7, 0.6 * b, 0.7), t0 + 1.5 * b + swing, 0.8)
        bass.add(sub(root, 1.2 * b, 0.8), t0 + 2.5 * b + swing, 0.85)
        fill = bar % 4 == 3
        for beat in range(4):
            tb = t0 + beat * b
            if beat == 0 or (beat == 2 and not fill):
                drums.add(kick(0.8, 0.8), tb, 0.9)
            if beat in (1, 3):
                drums.add(snare(0.45, dark=True), tb + 0.01, 0.75)
            drums.add(hat(0.18 + 0.06 * RNG.random()), tb, 1, pan=0.2)
            drums.add(hat(0.12 + 0.05 * RNG.random()), tb + b / 2 + swing, 1, pan=0.2)
        drums.add(kick(0.55, 0.7), t0 + 1.5 * b + swing, 0.8)
        if fill:
            drums.add(kick(0.6, 0.7), t0 + 3.5 * b + swing, 0.8)
    # a small melody in bars 5-8 and 13-16 (C major pentatonic)
    motif = [(1, 76, 0.9), (2.5, 79, 0.6), (4, 81, 1.4), (5.5, 79, 0.5), (8, 76, 0.9), (9, 74, 0.9),
             (12, 72, 2.5)]
    for start_bar in (4, 12):
        for beat, m, d in motif:
            keys.add(epiano(m, d * b, 0.5, bright=1.3), start_bar * 4 * b + beat * b + (swing if beat % 1 else 0), 0.45, 0.35)
    k = lp(keys.x, 4200)
    k = k * (1 + 0.08 * np.sin(2 * np.pi * 4.2 * np.arange(k.shape[1]) / SR))  # tremolo
    mix = k + lp(bass.x, 300) * 0.9 + lp(drums.x, 7000) * 0.55
    wet = reverb(k * 0.5 + drums.x * 0.12, 2.4, 3800)
    out = wrap(np.pad(mix, ((0, 0), (0, wet.shape[1] - mix.shape[1]))) + wet * 0.35, int(L * SR))
    return finish(out), {"bpm": bpm, "bars": bars, "seconds": L, "beatsPerBar": 4}


def house():
    bpm, bars = 118, 32
    b = 60 / bpm
    L = bars * 4 * b
    music, bass, drums, hook = Bus(L + 3), Bus(L + 3), Bus(L + 3), Bus(L + 3)
    prog = [([57, 60, 64, 67], 45), ([53, 57, 60, 64], 41), ([55, 60, 64, 67], 48), ([55, 59, 62, 64], 43)]
    stab_beats = [0.5, 1.5, 2.25, 2.75, 3.5]
    hook_notes = [(0, 76, 0.7), (0.75, 74, 0.5), (1.5, 72, 0.7), (2.5, 69, 0.5), (3, 72, 0.9),
                  (4, 74, 1.3), (6, 76, 0.7), (7, 79, 0.9)]
    for bar in range(bars):
        notes, root = prog[bar % 4]
        t0 = bar * 4 * b
        sec = "intro" if bar < 8 else "break" if 16 <= bar < 20 else "full"
        music.add(pad(notes, 4 * b, cutoff=900 if sec == "intro" else 1600, attack=0.4), t0, 0.35)
        if sec != "intro":
            for sb in stab_beats:
                for m in notes:
                    music.add(epiano(m + 12, 0.35 * b, 0.6, bright=1.6), t0 + sb * b, 0.22, pan=0.2)
        if sec != "break":
            for beat in range(4):
                bass.add(pluck_bass(root - 12 if beat < 3 else root, 0.42 * b, 0.9), t0 + (beat + 0.5) * b, 0.8)
        for beat in range(4):
            tb = t0 + beat * b
            if sec != "break":
                drums.add(kick(1.0, 1.0), tb, 1.0)
            if beat in (1, 3):
                drums.add(clap(0.7), tb, 0.6, pan=0.05)
            drums.add(hat(0.22, open_=True), tb + b / 2, 0.4, pan=-0.25)
            if sec == "full":
                drums.add(shaker(0.1), tb + 0.75 * b, 0.35, pan=0.35)
        if sec in ("full", "break") and bar >= 12 and (bar - 12) % 2 == 0:
            for beat, m, d in hook_notes:
                hook.add(lead(m, d * b, 0.55), t0 + beat * b, 0.38, pan=-0.15)
    # sidechain: duck music + bass on every kick (not during the break)
    n = music.n
    duck = np.ones(n)
    tt = np.arange(int(b * SR)) / SR
    shape = 1 - 0.55 * np.exp(-tt * 9)
    for bar in range(bars):
        if 16 <= bar < 20:
            continue
        for beat in range(4):
            i = int((bar * 4 + beat) * b * SR)
            k = min(len(shape), n - i)
            duck[i:i + k] = np.minimum(duck[i:i + k], shape[:k])
    ducked = (music.x + bass.x * 0.0) * duck
    mix = ducked + lp(bass.x, 1800) * duck * 0.85 + lp(drums.x, 9000) * 0.75 + hook.x
    wet = reverb(music.x * 0.4 + hook.x * 0.5 + drums.x * 0.06, 1.8, 5000)
    out = wrap(np.pad(mix, ((0, 0), (0, wet.shape[1] - mix.shape[1]))) + wet * 0.3, int(L * SR))
    return finish(out, -18.0), {"bpm": bpm, "bars": bars, "seconds": L, "beatsPerBar": 4,
                                "noKickBars": [16, 17, 18, 19]}


def calm():
    L = 64.0
    pads, bells = Bus(L + 6), Bus(L + 6)
    chords = [[48, 55, 60, 64, 67, 74], [45, 52, 57, 60, 64, 71], [41, 48, 57, 60, 64, 67], [43, 50, 55, 62, 64, 69]]
    for i, ch in enumerate(chords):
        pads.add(pad(ch, 16.5, cutoff=1100, attack=4.0), i * 16, 0.5)
    for at, m in [(3, 79), (9.5, 76), (14, 84), (21, 81), (27.5, 76), (35, 79), (41, 74), (46.5, 72),
                  (53, 76), (58.5, 81)]:
        bells.add(bell(m, 0.35), at, 0.5, pan=0.4 * np.sin(at))
    x = pads.x
    x = x * (1 + 0.12 * np.sin(2 * np.pi * np.arange(x.shape[1]) / SR / 9.0))  # slow breathing swell
    mix = x + bells.x
    wet = reverb(mix * 0.6, 4.5, 3000)
    out = wrap(np.pad(mix, ((0, 0), (0, wet.shape[1] - mix.shape[1]))) + wet * 0.55, int(L * SR))
    return finish(out, -21.0), {"bpm": 0, "bars": 0, "seconds": L}


def main():
    out = sys.argv[1]
    ogg = "--ogg" in sys.argv
    os.makedirs(out, exist_ok=True)
    meta = {}
    for name, fn in (("music_lofi", lofi), ("music_house", house), ("music_calm", calm)):
        x, info = fn()
        meta[name] = info
        wav = os.path.join(out, name + ".wav")
        wavfile.write(wav, SR, (np.clip(x.T, -1, 1) * 32767).astype(np.int16))
        if ogg:
            subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", "4",
                            os.path.join(out, name + ".ogg")], check=True)
        print(f"{name}: {info['seconds']:.1f}s")
    json.dump(meta, open(os.path.join(out, "beats.json"), "w"), indent=2)


if __name__ == "__main__":
    main()
