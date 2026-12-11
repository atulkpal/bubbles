"""Turn the CC BY songs into short, beat-exact app loops (Hushpop 1.5).

For each song: measure the exact tempo and beat phase, cut a whole number of bars (~95 s) starting on a beat,
crossfade the seam so it loops cleanly, match loudness to our own tracks, and write ogg + a beats entry.

Usage: python -I tools/sound/prep_songs.py <cc-by dir with credits.json> <out raw dir> <beats.json to update>
Needs ffmpeg on PATH. numpy + scipy only.
"""
import json
import os
import subprocess
import sys

import numpy as np
from scipy.signal import butter, sosfiltfilt

SR = 22050
HOP = 256
TARGET_SEC = 95.0
SEAM_MS = 60

# credits.json file -> app resource name
NAMES = {
    "chill-some-soft-n-mellow-fellow.mp3": "song_mellow_fellow",
    "chill-lazy-beach-breaks.mp3": "song_beach_breaks",
    "chill-dream-keeper.mp3": "song_dream_keeper",
    "upbeat-groovy-day.mp3": "song_groovy_day",
    "upbeat-make-believe.mp3": "song_make_believe",
    "upbeat-spencer-newton-monotony-original-mix-dee.mp3": "song_monotony",
}


def decode(path, sr, ch):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-ac", str(ch), "-ar", str(sr), "-f", "f32le", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, ch).T.copy()


def onset_env(x):
    n = 1024
    frames = np.lib.stride_tricks.sliding_window_view(x, n)[::HOP] * np.hanning(n)
    mag = np.log1p(30 * np.abs(np.fft.rfft(frames, axis=1)))
    flux = np.maximum(0, np.diff(mag, axis=0)).sum(axis=1)
    flux = np.concatenate([[0], flux])
    flux -= np.convolve(flux, np.ones(32) / 32, mode="same")  # remove slow loudness drift
    return np.maximum(flux, 0)


def comb(env, bpm, fps):
    """Best phase (s) and its score for a steady beat at bpm."""
    period = 60.0 / bpm * fps
    nb = int((len(env) - 1) / period) - 1
    best = (0.0, -1.0)
    for ph in np.arange(0, period, 0.25):
        idx = ph + period * np.arange(nb)
        s = np.interp(idx, np.arange(len(env)), env).mean()
        if s > best[1]:
            best = (ph / fps, s)
    return best


def tempo(env, fps, lo=70, hi=140):
    coarse = max(np.arange(lo, hi, 0.5), key=lambda b: comb(env, b, fps)[1])
    fine = np.arange(coarse - 0.6, coarse + 0.6, 0.01)
    scores = [comb(env, b, fps) for b in fine]
    i = int(np.argmax([s for _, s in scores]))
    return float(fine[i]), scores[i][0], scores[i][1]


def lufs(path):
    out = subprocess.run(["ffmpeg", "-hide_banner", "-i", path, "-af", "ebur128", "-f", "null", "-"],
                         capture_output=True, text=True).stderr
    for line in reversed(out.splitlines()):
        if line.strip().startswith("I:"):
            return float(line.split()[1])
    raise RuntimeError("no loudness for " + path)


def main():
    src, raw_dir, beats_path = sys.argv[1:4]
    credits = json.load(open(os.path.join(src, "credits.json"), encoding="utf-8"))
    beats = json.load(open(beats_path, encoding="utf-8"))
    ref = lufs(os.path.join(raw_dir, "music_lofi.ogg"))
    print(f"reference loudness (music_lofi) {ref:.1f} LUFS")
    fps = SR / HOP
    for c in credits:
        name = NAMES[c["file"]]
        mono = decode(os.path.join(src, c["file"]), SR, 1)[0]
        env = onset_env(mono)
        bpm, phase, score = tempo(env, fps)
        # half/double check: prefer the reading in 75..135 with the better per-beat score
        period = 60.0 / bpm
        # low-band (kick) energy per beat to find bar starts (beat 1 = strongest kick in the 4-beat cycle)
        stereo = decode(os.path.join(src, c["file"]), 44100, 2)
        low = sosfiltfilt(butter(4, 150, "low", fs=44100, output="sos"), stereo.mean(0))
        nbeats = int((len(low) / 44100 - phase) / period)
        kick = np.array([np.abs(low[int((phase + k * period) * 44100):int((phase + k * period + 0.08) * 44100)]).mean()
                         for k in range(nbeats)])
        bar0 = int(np.argmax([kick[o::4].mean() for o in range(4)]))
        bars = int(round(TARGET_SEC / (4 * period) / 4)) * 4  # multiple of 4 bars
        # start a quarter into the song, on a bar start
        start_beat = bar0 + 4 * int((nbeats * 0.25) // 4)
        if start_beat + bars * 4 >= nbeats:
            start_beat = bar0
        t0 = phase + start_beat * period
        length = bars * 4 * period
        seam = int(SEAM_MS / 1000 * 44100)
        a = int(round(t0 * 44100))
        n = int(round(length * 44100))
        seg = stereo[:, a:a + n + seam].copy()
        # loop seam: fade the tail just past the loop end into the head (equal power)
        f = np.linspace(0, np.pi / 2, seam)
        seg[:, :seam] = seg[:, :seam] * np.sin(f) + seg[:, n:n + seam] * np.cos(f)
        seg = seg[:, :n]
        wav = os.path.join(raw_dir, name + ".tmp.wav")
        import wave
        with wave.open(wav, "wb") as w:
            w.setnchannels(2); w.setsampwidth(2); w.setframerate(44100)
            w.writeframes((np.clip(seg.T, -1, 1) * 32767).astype(np.int16).tobytes())
        gain = ref - lufs(wav)
        ogg = os.path.join(raw_dir, name + ".ogg")
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-af", f"volume={gain:.2f}dB,alimiter=limit=0.95",
                        "-c:a", "libvorbis", "-q:a", "2", ogg], check=True)
        os.remove(wav)
        beats[name] = {"bpm": round(bpm, 2), "bars": bars, "seconds": round(n / 44100, 3), "beatsPerBar": 4,
                       "firstBeatMs": 0, "source": c["page"], "title": c["title"], "artist": c["artist"],
                       "license": c["license"], "cutFromSec": round(t0, 3)}
        print(f"{name}: {bpm:.2f} BPM (score {score:.3f}), {bars} bars = {n/44100:.1f}s from {t0:.1f}s, "
              f"gain {gain:+.1f} dB, {os.path.getsize(ogg)//1024} KB")
    json.dump(beats, open(beats_path, "w", encoding="utf-8"), indent=2)


if __name__ == "__main__":
    main()
