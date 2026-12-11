"""Short Hushpop game trailers (9:16) from Director scenes, in the @ashwathai look of reel v2.

The scene clip comes from `tools/video/make_short.py --script <scene.txt>` (the real game performing a written
scene, docs/DIRECTOR_MODE.md), with the game's own sounds on its audio track. This adds the teal caption pills,
one of the app's own songs as the bed, an optional voice, and the reel v2 end card.

    python -I tools/video/make_trailer.py <name> <clips_dir> <out.mp4> [--voice <dir with v1.mp3..>]

Names and their text live in TRAILERS below.
"""
import os
import subprocess
import sys
import wave

import numpy as np
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_reel_v2 as R  # noqa: E402  (pills, end card, fonts, colours, decode)

W, H, FPS, SR = R.W, R.H, R.FPS, R.SR
RAW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "app", "src", "main", "res", "raw")
END_LEN = 2.6

# scene: seconds of game used; text: (start, end, lines, accent words, y); voice: start times of v1..vN
TRAILERS = {
    "t1-boss": dict(
        clip="t1-boss.mp4", scene=8.4, song="song_make_believe.ogg", bed_db=-9,
        text=[(0.15, 2.6, ["Meet the boss."], ["boss."], 1560),
              (2.6, 5.4, ["Five hits to pop it."], ["Five"], 1560),
              (5.5, 8.4, ["Boss down."], ["down."], 1560)],
        voice=[0.2, 2.7, 5.6, 8.6], cover=3.3),
    "t2-chain": dict(
        clip="t2-chain.mp4", scene=6.0, song="song_monotony.ogg", bed_db=-8,
        text=[(0.3, 2.4, ["Tap one..."], [], 250),
              (2.45, 6.0, ["...pop them all."], ["all."], 250)],
        voice=[], cover=2.0),
    "t3-calm": dict(
        clip="t3-calm.mp4", scene=8.8, song="music_lofi.ogg", bed_db=-6,
        text=[(0.3, 3.0, ["A quiet minute."], ["quiet"], 420),
              (3.0, 5.9, ["Hold. Blow your own."], ["own."], 420),
              (6.0, 8.8, ["Pop. Breathe."], ["Breathe."], 420)],
        voice=[], cover=4.0),
}


def loudnorm2(src, dst, sr):
    """Two-pass EBU R128 to -14 LUFS / -1.5 dBTP (one pass undershoots on soft, gappy audio)."""
    import json as _json
    m = subprocess.run(["ffmpeg", "-hide_banner", "-i", src, "-af", "loudnorm=I=-14:TP=-1.5:LRA=11:print_format=json",
                        "-f", "null", "-"], capture_output=True, text=True).stderr
    j = _json.loads(m[m.rindex("{"):m.rindex("}") + 1])
    af = (f"loudnorm=I=-14:TP=-1.5:LRA=11:measured_I={j['input_i']}:measured_TP={j['input_tp']}:"
          f"measured_LRA={j['input_lra']}:measured_thresh={j['input_thresh']}:offset={j['target_offset']}:linear=true")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", src, "-af", af, "-ar", str(sr), dst], check=True)


def render(name, clips_dir, out, voice_dir=None):
    T = TRAILERS[name]
    clip = os.path.join(clips_dir, T["clip"])
    scene, total = T["scene"], T["scene"] + END_LEN
    R.TEXT = T["text"]  # text_layer() reads this list
    n = int(round(total * FPS))

    # ---- picture
    tmp_v, tmp_a = out + ".v.mp4", out + ".a.wav"
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", clip, "-frames:v", str(int(scene * FPS) + 1), "-vf",
                          f"fps={FPS},scale={W}:{H}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                         capture_output=True, check=True).stdout
    frames = np.frombuffer(raw, np.uint8).reshape(-1, H, W, 3)
    enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
                            "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-crf", "16", "-preset", "medium",
                            "-pix_fmt", "yuv420p", tmp_v], stdin=subprocess.PIPE)
    label = Image.new("RGBA", (W, H))
    if T["voice"]:
        ImageDraw.Draw(label).rectangle((0, H - 56, W, H), fill=R.TEAL + (215,))
        ImageDraw.Draw(label).text((W / 2, H - 28), "AI voice", font=R.F_LABEL, fill=R.CREAM + (235,), anchor="mm")
    last = None
    for i in range(n):
        t = i / FPS
        if t < scene:
            last = Image.fromarray(frames[min(i, len(frames) - 1)]).convert("RGBA")
        img = last.copy()
        tl = R.text_layer(t)
        if tl is not None:
            img = Image.alpha_composite(img, tl)
        img = R.end_card(img, 27 + (t - scene)) if t >= scene else img
        img = Image.alpha_composite(img, label)
        rgb = img.convert("RGB")
        if abs(t - T["cover"]) < 0.5 / FPS:
            rgb.save(os.path.join(os.path.dirname(out), f"cover-{name}.jpg"), quality=92)
        enc.stdin.write(rgb.tobytes())
    enc.stdin.close()
    enc.wait()

    # ---- sound: the game's own sounds + one of the app's songs + optional voice
    N = int(total * SR)
    game = np.zeros((2, N), np.float32)
    g = R.decode(clip, t=scene)
    game[:, :min(N, g.shape[1])] = g[:, :N]
    song = R.decode(os.path.join(RAW, T["song"]))
    bed = np.tile(song, (1, N // song.shape[1] + 1))[:, :N] * 10 ** (T["bed_db"] / 20)
    voice = np.zeros((2, N), np.float32)
    active = np.zeros(N, np.float32)
    for k, at in enumerate(T["voice"], 1):
        v = R.decode(os.path.join(voice_dir, f"v{k}.mp3"))
        v = v * 10 ** ((-20 - R.rms_db(v)) / 20)
        a = int(at * SR)
        m = min(v.shape[1], N - a)
        voice[:, a:a + m] += v[:, :m]
        active[a:a + m] = 1
    if T["voice"]:
        duck = np.convolve(active, np.ones(4800) / 4800, "same")
        bed *= 10 ** (-8 * duck / 20)
    fade = int(0.8 * SR)
    bed[:, -fade:] *= np.linspace(1, 0, fade)
    bed[:, :int(0.15 * SR)] *= np.linspace(0, 1, int(0.15 * SR))
    mix = game * 0.9 + bed + voice
    pre = tmp_a + ".pre.wav"
    with wave.open(pre, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(mix.T, -1, 1) * 32767).astype(np.int16).tobytes())
    loudnorm2(pre, tmp_a, SR)
    os.remove(pre)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tmp_v, "-i", tmp_a, "-c:v", "copy", "-c:a", "aac",
                    "-b:a", "192k", "-shortest", "-movflags", "+faststart", out], check=True)
    os.remove(tmp_v); os.remove(tmp_a)
    print("wrote", out, f"({total:.1f}s)")


if __name__ == "__main__":
    a = sys.argv[1:]
    vd = a[a.index("--voice") + 1] if "--voice" in a else None
    render(a[0], a[1], a[2], vd)
