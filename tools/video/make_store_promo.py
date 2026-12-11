"""Hushpop Play Store promo video for 1.5 (16:9, ~35 s), in the @ashwathai caption look.

Each section shows a real-game clip (mostly Director scenes, docs/DIRECTOR_MODE.md) in a phone-shaped window over a
soft blurred copy of itself, with a short caption on the left. Sound: the game's own sounds from the Director clips,
the app's own Lo-fi track as the bed (code-made, no licence), lined up so the beat demo's music continues it.

    python -I tools/video/make_store_promo.py <out.mp4>
"""
import os
import subprocess
import sys
import wave

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_reel_v2 as R  # noqa: E402  (fonts, colours, ease, decode, brand mark)

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
TR = os.path.join(ROOT, "play-listing-assets/hushpop/trailers/clips")
PV = os.path.join(ROOT, "play-listing-assets/hushpop/promo-video/clips")
DEMO = os.path.join(ROOT, "play-listing-assets/hushpop/music-demo/demo-lofi-beat.mp4")
RAW = os.path.join(ROOT, "app/src/main/res/raw")
W, H, FPS, SR = 1920, 1080, 30, 48000
CW, CH = 1080, 1920                     # clip size
PH = 960                                # phone window height
PW = int(PH * CW / CH)
PX, PY = 1330 - PW // 2, (H - PH) // 2  # phone window top-left
TX = 600                                # caption centre x
XF = 0.25                               # crossfade between sections

# (start, end, clip, in-point, caption lines, accent words, use the clip's own sound)
SECTIONS = [
    (0.0, 4.4, os.path.join(TR, "p1-float-lavender.mp4"), 0.6, ["Real soap", "bubbles."], ["soap"], True),
    (4.4, 8.6, os.path.join(TR, "p2-float-marigold.mp4"), 1.0, ["Soft pops.", "No timer. No score."], ["Soft"], True),
    (8.6, 13.6, os.path.join(TR, "t3-calm.mp4"), 1.2, ["Hold to blow", "your own."], ["own."], True),
    (13.6, 18.6, DEMO, 0.914, ["Your music.", "Bubbles on the beat."], ["beat."], False),
    (18.6, 23.6, os.path.join(PV, "d-seaglass-breathe.mp4"), 0.0, ["Breathe.", "1 · 3 · 5 minutes"], ["Breathe."], False),
    (23.6, 28.4, os.path.join(TR, "t1-boss.mp4"), 1.2, ["Want a challenge?", "Beat the boss."], ["boss."], True),
    (28.4, 31.4, os.path.join(TR, "t2-chain.mp4"), 2.2, ["One tap.", "The whole chain."], ["chain."], True),
]
END0 = 31.4
TOTAL = END0 + 4.0
BEAT_SECTION = 3
BED_GAIN = 0.32


def loudnorm2(src, dst, sr):
    """Two-pass EBU R128 to -14 LUFS / -1.5 dBTP (one pass undershoots on soft, gappy audio)."""
    import json as _json
    m = subprocess.run(["ffmpeg", "-hide_banner", "-i", src, "-af", "loudnorm=I=-14:TP=-1.5:LRA=11:print_format=json",
                        "-f", "null", "-"], capture_output=True, text=True).stderr
    j = _json.loads(m[m.rindex("{"):m.rindex("}") + 1])
    af = (f"loudnorm=I=-14:TP=-1.5:LRA=11:measured_I={j['input_i']}:measured_TP={j['input_tp']}:"
          f"measured_LRA={j['input_lra']}:measured_thresh={j['input_thresh']}:offset={j['target_offset']}:linear=true")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", src, "-af", af, "-ar", str(sr), dst], check=True)


def pill(lay, cx, y, words, accent, font, reveal):
    space = font.getlength(" ")
    widths = [font.getlength(w) for w in words]
    tw = sum(widths) + space * (len(words) - 1)
    padx, h = 40, 104
    x0, x1 = cx - tw / 2 - padx, cx + tw / 2 + padx
    sh = Image.new("RGBA", (W, H))
    ImageDraw.Draw(sh).rounded_rectangle((x0, y - h / 2 + 16, x1, y + h / 2 + 16), radius=h / 2, fill=R.INK + (70,))
    lay.alpha_composite(sh.filter(ImageFilter.GaussianBlur(20)))
    d = ImageDraw.Draw(lay)
    if reveal > 0.02:
        d.rounded_rectangle((x0, y - h / 2, x0 + max(h, (x1 - x0) * reveal), y + h / 2), radius=h / 2, fill=R.TEAL + (242,))
    x = cx - tw / 2
    for w, wd in zip(words, widths):
        d.text((x, y), w, font=font, fill=(R.MUSTARD if w in accent else R.CREAM) + (int(255 * reveal),), anchor="lm")
        x += wd + space


def load(src, inp, dur):
    n = int(round(dur * FPS)) + int(XF * FPS) + 2
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(inp), "-i", src, "-frames:v", str(n), "-vf",
                          f"fps={FPS},scale={CW}:{CH}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                         capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.uint8).reshape(-1, CH, CW, 3)


_mask = None


def composite(frame):
    """Blurred, darkened copy filling 16:9, the clip in a rounded phone window on the right."""
    global _mask
    im = Image.fromarray(frame)
    bgw = W // 4
    bg = im.resize((bgw, int(bgw * CH / CW)), Image.BILINEAR)
    top = (bg.height - H // 4) // 2
    bg = bg.crop((0, top, bgw, top + H // 4)).filter(ImageFilter.GaussianBlur(6)).resize((W, H), Image.BILINEAR)
    bg = Image.blend(bg, Image.new("RGB", (W, H), (8, 10, 20)), 0.45).convert("RGBA")
    if _mask is None:
        _mask = Image.new("L", (PW, PH), 0)
        ImageDraw.Draw(_mask).rounded_rectangle((0, 0, PW - 1, PH - 1), radius=44, fill=255)
    ph = im.resize((PW, PH), Image.LANCZOS).convert("RGBA")
    ph.putalpha(_mask)
    sh = Image.new("RGBA", (W, H))
    ImageDraw.Draw(sh).rounded_rectangle((PX, PY + 20, PX + PW, PY + PH + 20), radius=44, fill=(0, 0, 0, 120))
    bg.alpha_composite(sh.filter(ImageFilter.GaussianBlur(28)))
    bg.alpha_composite(ph, (PX, PY))
    ImageDraw.Draw(bg).rounded_rectangle((PX - 2, PY - 2, PX + PW + 1, PY + PH + 1), radius=46,
                                         outline=R.CREAM + (70,), width=3)
    return bg


def caption(t):
    for s, e, _, _, lines, accent, _ in SECTIONS:
        if s <= t < e:
            a_in = R.ease((t - s - 0.15) / 0.35)
            alpha = min(a_in, R.ease((e - t - 0.05) / 0.25))
            if alpha <= 0:
                return None
            lay = Image.new("RGBA", (W, H))
            lh = 122
            y0 = H / 2 - lh * (len(lines) - 1) / 2 + 14 * (1 - a_in)
            for i, ln in enumerate(lines):
                pill(lay, TX, y0 + i * lh, ln.split(" "), accent, F_CAP, R.ease((t - s - 0.15 - 0.08 * i) / 0.4))
            if alpha < 1:
                lay.putalpha(lay.getchannel("A").point(lambda v: int(v * alpha)))
            return lay
    return None


F_CAP = R.ImageFont.truetype(os.path.join(R.FONTS, "Bricolage-800.ttf"), 64)
F_T = R.ImageFont.truetype(os.path.join(R.FONTS, "Bricolage-800.ttf"), 150)
F_S = R.ImageFont.truetype(os.path.join(R.FONTS, "Bricolage-800.ttf"), 64)
F_M = R.ImageFont.truetype(os.path.join(R.FONTS, "Bricolage-500.ttf"), 42)
F_F = R.ImageFont.truetype(os.path.join(R.FONTS, "Bricolage-800.ttf"), 36)


def end_card(img, t):
    if t < END0:
        return img
    k = R.ease((t - END0) / 0.35)
    card = Image.new("RGBA", (W, H), R.CREAM + (255,))
    d = ImageDraw.Draw(card)
    sr = 230
    d.ellipse((W / 2 - sr - 24, -sr - 24, W / 2 + sr + 24, sr + 24), outline=R.MUSTARD + (255,), width=4)
    d.ellipse((W / 2 - sr, -sr, W / 2 + sr, sr), fill=R.MUSTARD + (255,))
    mark = Image.open(R.MARK).convert("RGBA").resize((130, 130), Image.LANCZOS)
    card.alpha_composite(mark, (int(W / 2 - 65), 50))
    d.text((W / 2, 455), "Hushpop", font=F_T, fill=R.INK + (255,), anchor="mm")
    sub = "Free on Google "
    sw = F_S.getlength(sub + "Play")
    d.text((W / 2 - sw / 2, 590), sub, font=F_S, fill=R.INK + (255,), anchor="lm")
    d.text((W / 2 - sw / 2 + F_S.getlength(sub), 590), "Play", font=F_S, fill=R.MUSTARD + (255,), anchor="lm")
    d.text((W / 2, 680), "Speaks Hindi · works offline", font=F_M, fill=R.INK + (200,), anchor="mm")
    w = R.ease((t - END0 - 0.6) / 0.5)
    if w > 0:
        d.rectangle((0, H - 190, W * w, H), fill=R.TEAL + (255,))
        if w > 0.6:
            d.text((W / 2, H - 95), "Ashwath AI · built in India", font=F_F,
                   fill=R.CREAM + (int(255 * R.ease((w - 0.6) / 0.4)),), anchor="mm")
    card.putalpha(card.getchannel("A").point(lambda v: int(v * k)))
    return Image.alpha_composite(img, card)


def video(tmp):
    enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
                            "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-crf", "17", "-preset", "medium",
                            "-pix_fmt", "yuv420p", tmp], stdin=subprocess.PIPE)
    clips = [load(src, inp, e - s) for s, e, src, inp, *_ in SECTIONS]
    last = None
    for i in range(int(TOTAL * FPS)):
        t = i / FPS
        if t < END0:
            idx = max(j for j, sec in enumerate(SECTIONS) if sec[0] <= t)
            s = SECTIONS[idx][0]
            fr = clips[idx][min(int((t - s) * FPS), len(clips[idx]) - 1)]
            img = composite(fr)
            if idx > 0 and t - s < XF:  # crossfade from the previous section's continuation
                p = clips[idx - 1]
                pf = p[min(int((t - SECTIONS[idx - 1][0]) * FPS), len(p) - 1)]
                img = Image.blend(composite(pf), img, R.ease((t - s) / XF))
            last = img
        img = last.copy()
        c = caption(t)
        if c is not None:
            img = Image.alpha_composite(img, c)
        img = end_card(img, t)
        enc.stdin.write(img.convert("RGB").tobytes())
        if abs(t - 6.0) < 0.5 / FPS:
            img.convert("RGB").save(os.path.join(os.path.dirname(tmp), "promo-thumb.jpg"), quality=92)
    enc.stdin.close()
    enc.wait()


def audio(wav_out):
    N = int(TOTAL * SR)
    lofi = R.decode(os.path.join(RAW, "music_lofi.ogg"))
    L = lofi.shape[1]
    # line the bed up with the beat demo: reel v2 found lofi position 9.0 s at the demo's in-point 0.914
    s_beat = SECTIONS[BEAT_SECTION][0]
    bed_start = (9.0 - s_beat) % (L / SR)
    idx = (np.arange(N) + int(bed_start * SR)) % L
    bed = lofi[:, idx] * BED_GAIN
    sfx = np.zeros((2, N), np.float32)
    env_bed = np.ones(N, np.float32)
    for s, e, src, inp, _, _, own in SECTIONS:
        a, b = int(s * SR), int(e * SR)
        if own:
            g = R.decode(src, ss=inp, t=e - s)
            m = min(g.shape[1], b - a)
            fade = np.ones(m, np.float32)
            f = int(0.05 * SR)
            fade[:f] = np.linspace(0, 1, f); fade[-f:] = np.linspace(1, 0, f)
            sfx[:, a:a + m] += g[:, :m] * fade * 0.85
    # the beat section: the demo's own audio (its music continues the bed + its real pops)
    s, e, src, inp, *_ = SECTIONS[BEAT_SECTION]
    demo = R.decode(src, ss=inp, t=e - s)
    a = int(s * SR)
    m = min(demo.shape[1], int((e - s) * SR))
    ref = bed[:, a:a + m] / BED_GAIN
    gfit = float((demo[:, :m] * ref).sum() / ((ref * ref).sum() + 1e-9))
    xf = int(0.2 * SR)
    ramp = np.ones(m, np.float32); ramp[:xf] = np.linspace(0, 1, xf); ramp[-xf:] = np.linspace(1, 0, xf)
    sfx[:, a:a + m] += demo[:, :m] * (BED_GAIN / max(gfit, 0.05)) * ramp
    env_bed[a:a + m] = 1 - ramp
    bed *= env_bed
    end = int(END0 * SR)
    tail = N - end
    bed[:, end:] *= np.linspace(1, 0, tail)
    mix = bed + sfx
    pre = wav_out + ".pre.wav"
    with wave.open(pre, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(mix.T, -1, 1) * 32767).astype(np.int16).tobytes())
    loudnorm2(pre, wav_out, SR)
    os.remove(pre)
    print(f"beat demo music fit {gfit:.2f}")


def main():
    out = sys.argv[1]
    tv, ta = out + ".v.mp4", out + ".a.wav"
    audio(ta)
    video(tv)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tv, "-i", ta, "-c:v", "copy", "-c:a", "aac", "-b:a", "192k",
                    "-shortest", "-movflags", "+faststart", out], check=True)
    os.remove(tv); os.remove(ta)
    print("wrote", out)


if __name__ == "__main__":
    main()
