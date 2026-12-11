"""Hushpop reel v2 (brief: socials/founder/posts/hushpop-launch/PLAN-v2.md, 11 Dec 2026).

30 s, 1080x1920, cut on the bars of our own music_lofi (80 BPM, 3 s bars). Real gameplay clips, text and motion graphics
drawn in code, en-female voice (lines made with _studio/voices/say.mjs), ONE music bed (no rain), clean pops only on
visible pops.

Usage: python -I tools/video/make_reel_v2.py <voice_dir with v1..v6.mp3> <out.mp4> [--frames <dir>]
"""
import json
import math
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
CLIPS = os.path.join(ROOT, "play-listing-assets/hushpop/promo-video/clips")
DEMO = os.path.join(ROOT, "play-listing-assets/hushpop/music-demo/demo-lofi-beat.mp4")
RAW = os.path.join(ROOT, "app/src/main/res/raw")
FONTS = r"C:\Users\Atul\projects\socials\founder\posts\hushpop-launch\assets\fonts"
W, H, FPS, DUR = 1080, 1920, 30, 30.0
SR = 48000
# @ashwathai look (socials/ashwathai-ig/DESIGN.md): cream words in teal pills, one sun-mustard accent word
CREAM = (245, 238, 223)
TEAL = (14, 124, 140)
TEAL_LIGHT = (31, 163, 181)
MUSTARD = (242, 169, 0)
INK = (21, 40, 42)
MARK = "C:/Users/Atul/projects/HOME/brand/logo/final/png/mark-on-light-512.png"

# (reel start, reel end, source file, source in-point)
SHOTS = [
    (0, 3, os.path.join(CLIPS, "a-lavender-pops.mp4"), 0.0),
    (3, 9, os.path.join(CLIPS, "c-marigold-pops.mp4"), 1.5),
    (9, 15, os.path.join(CLIPS, "e-monsoon-blow-hold.mp4"), 0.0),  # re-recorded 11 Dec: still 2.9 s hold
    (15, 21, DEMO, 0.914),          # demo pos 8.086 + 0.914 = 9.0 s into music_lofi = a bar line
    (21, 30, os.path.join(CLIPS, "d-seaglass-breathe.mp4"), 0.0),
]
BED_START = 42.0  # music_lofi position at reel 0: 42 + 15 = 57 = 9.0 (mod 48) -> the demo's own beat
# pops seen in each clip (source seconds; detected from the clips' own pop transients, doubles merged)
POPS = {
    0: [0.19, 1.95, 2.32],
    1: [1.86, 2.15, 3.83, 5.6, 7.35],
    2: [],  # no pops in this shot's 6 s (capture log)
}
BLOW = (1.2, 4.06)      # source seconds of the hold in e-monsoon-blow-hold (BLOW_START/STOP in the capture log)
FINGER = (540, 1248)    # adb press at 540,1500 on screen = 540,1248 in the 1080x1920 crop
VOICE_AT = [0.15, 3.1, 10.0, 15.3, 21.3, 27.2]

# text: (start, end, lines, marigold words, y-centre)
TEXT = [
    (0.15, 3.0, ["For the days", "everything is", "too loud."], ["loud."], 430),
    (3.0, 6.0, ["Real soap bubbles."], [], 420),
    (6.0, 9.0, ["Soft pops."], ["Soft"], 420),
    (9.0, 15.0, ["Hold. Blow your own."], ["own."], 420),
    (15.0, 21.0, ["Bubbles on the beat"], ["beat"], 420),
    (21.0, 27.0, ["Breathe · 1 · 3 · 5 min"], [], 1660),
]

F800 = ImageFont.truetype(os.path.join(FONTS, "Bricolage-800.ttf"), 84)
F_TITLE = ImageFont.truetype(os.path.join(FONTS, "Bricolage-800.ttf"), 150)
F_SUB = ImageFont.truetype(os.path.join(FONTS, "Bricolage-800.ttf"), 68)
F_FOOT = ImageFont.truetype(os.path.join(FONTS, "Bricolage-800.ttf"), 40)
F500 = ImageFont.truetype(os.path.join(FONTS, "Bricolage-500.ttf"), 46)
F_LABEL = ImageFont.truetype(os.path.join(FONTS, "Bricolage-500.ttf"), 28)

# ---------------------------------------------------------------- Hindi version (owner, 11 Dec 2026)
# Script written for Hindi (not translated), voice A = hi-female-story on Fish s3 (audition
# _studio/voices/auditions/2026-12-11-hushpop-hindi, round 2). PIL here has no complex-script shaping (no raqm), so the
# Hindi pills and end-card lines are drawn by a headless browser (Playwright) and laid on as images.
LANG = "en"
HI_TEXT = [
    (0.15, 3.0, ["जब दिमाग़ में", "बहुत शोर हो"], ["शोर"], 430),
    (3.0, 6.0, ["असली जैसे बुलबुले"], [], 420),
    (6.0, 9.0, ["छूते ही, धीरे से पॉप"], ["धीरे"], 420),
    (9.0, 15.0, ["अपना बुलबुला खुद फुलाइए"], ["खुद"], 420),
    (15.0, 21.0, ["बुलबुले, गाने की beat पर"], ["beat"], 420),
    (21.0, 27.0, ["साँस लीजिए · 1 · 3 · 5 मिनट"], [], 1660),
]
HI_VOICE_AT = [0.15, 3.1, 9.9, 15.2, 21.2, 26.9]
HI_FONT = "C:/Users/Atul/projects/socials/founder/posts/hushpop-launch/assets/fonts/Mukta-ExtraBold.ttf"
BRIC = "C:/Users/Atul/projects/socials/founder/posts/hushpop-launch/assets/fonts/Bricolage-800.ttf"
HI_PNG = {}  # block index -> list of line images; "end" -> end-card text image


def prerender_hindi():
    from playwright.sync_api import sync_playwright
    import base64
    def b64(f):
        return base64.b64encode(open(f, "rb").read()).decode()
    # file:// fonts are blocked on an about:blank page, so embed them
    css = f"""@font-face{{font-family:Mukta;src:url(data:font/ttf;base64,{b64(HI_FONT)})}}
@font-face{{font-family:Bric;src:url(data:font/ttf;base64,{b64(BRIC)})}}
body{{margin:0;background:transparent}}
.pill{{display:inline-block;background:rgba(14,124,140,.94);color:#F5EEDF;font:800 80px/118px Mukta,Bric;padding:0 44px;
border-radius:999px;box-shadow:0 18px 44px rgba(21,40,42,.25);white-space:nowrap;margin:20px 50px 30px}}
.acc{{color:#F2A900}}
.end{{width:1080px;text-align:center;color:#15282A;padding:10px 0}}
.t{{font:800 150px/1.1 Bric}} .s .play{{font-family:Bric}} .s{{font:800 72px/1.3 Mukta,Bric}} .m{{font:500 48px/1.4 Mukta,Bric;opacity:.8}}
.play{{color:#F2A900;font-family:Bric}}"""
    import io
    with sync_playwright() as pw:
        b = pw.chromium.launch(channel="chrome")
        pg = b.new_page(viewport={"width": 1080, "height": 600})
        for i, (_, _, lines, accent, _) in enumerate(HI_TEXT):
            imgs = []
            for ln in lines:
                words = "".join(f'<span class="acc">{w}</span> ' if w in accent else f"{w} " for w in ln.split(" ")).strip()
                pg.set_content(f"<style>{css}</style><span class='pill' id='p'>{words}</span>")
                pg.evaluate('document.fonts.ready'); pg.wait_for_timeout(100)
                png = pg.locator("#p").screenshot(omit_background=True)
                im = Image.open(io.BytesIO(png)).convert("RGBA")
                # the element shot clips the shadow; draw a soft one again under it
                imgs.append(im)
            HI_PNG[i] = imgs
        pg.set_content(f"<style>{css}</style><div class='end' id='e'><div class='t'>Hushpop</div>"
                       f"<div class='s'>Google <span class='play'>Play</span> पर free</div>"
                       f"<div class='m'>हिंदी · offline · link in bio</div></div>")
        pg.evaluate('document.fonts.ready'); pg.wait_for_timeout(100)
        HI_PNG["end"] = Image.open(io.BytesIO(pg.locator("#e").screenshot(omit_background=True))).convert("RGBA")
        b.close()


def ease(x):
    x = min(1.0, max(0.0, x))
    return x * x * (3 - 2 * x)


def decode(path, sr=SR, ch=2, ss=None, t=None):
    cmd = ["ffmpeg", "-v", "error"] + (["-ss", str(ss)] if ss is not None else []) + ["-i", path]
    cmd += (["-t", str(t)] if t else []) + ["-ac", str(ch), "-ar", str(sr), "-f", "f32le", "-"]
    a = np.frombuffer(subprocess.run(cmd, capture_output=True, check=True).stdout, np.float32)
    return a.reshape(-1, ch).T.copy()


def rms_db(x):
    return 20 * np.log10(np.sqrt((x ** 2).mean()) + 1e-9)


# ---------------------------------------------------------------- pictures
def pill_line(lay, cx, y, words, accent, font, reveal):
    """One caption line: cream words (one mustard accent) on a teal pill that wipes in from the left."""
    space = font.getlength(" ")
    widths = [font.getlength(w) for w in words]
    tw = sum(widths) + space * (len(words) - 1)
    padx, h = 44, 118
    x0, x1 = cx - tw / 2 - padx, cx + tw / 2 + padx
    shadow = Image.new("RGBA", (W, H))
    ImageDraw.Draw(shadow).rounded_rectangle((x0, y - h / 2 + 18, x1, y + h / 2 + 18), radius=h / 2, fill=INK + (60,))
    lay.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(22)))
    d = ImageDraw.Draw(lay)
    if reveal > 0.02:
        d.rounded_rectangle((x0, y - h / 2, x0 + max(h, (x1 - x0) * reveal), y + h / 2), radius=h / 2, fill=TEAL + (240,))
    x = cx - tw / 2
    for w, wd in zip(words, widths):
        d.text((x, y), w, font=font, fill=(MUSTARD if w in accent else CREAM) + (int(255 * reveal),), anchor="lm")
        x += wd + space


def text_layer_hi(t):
    for i, (s, e, lines, accent, yc) in enumerate(HI_TEXT):
        if s <= t < e:
            a_in = ease((t - s) / 0.35)
            alpha = min(a_in, ease((e - t) / 0.2))
            lay = Image.new("RGBA", (W, H))
            lh = 134
            y0 = yc - lh * (len(lines) - 1) / 2 + 16 * (1 - a_in)
            for j, im in enumerate(HI_PNG[i]):
                reveal = ease((t - s - 0.06 * j) / 0.4)
                if reveal <= 0:
                    continue
                cut = im.crop((0, 0, max(1, int(im.width * reveal)), im.height))
                sh = Image.new("RGBA", (W, H))
                x, y = int(W / 2 - im.width / 2), int(y0 + j * lh - im.height / 2)
                ImageDraw.Draw(sh).rounded_rectangle((x, y + 18, x + cut.width, y + im.height + 18), radius=59,
                                                     fill=INK + (60,))
                lay.alpha_composite(sh.filter(ImageFilter.GaussianBlur(22)))
                lay.alpha_composite(cut, (x, y))
            if alpha < 1:
                lay.putalpha(lay.getchannel("A").point(lambda v: int(v * alpha)))
            return lay
    return None


def text_layer(t):
    if LANG == "hi":
        return text_layer_hi(t)
    for s, e, lines, accent, yc in TEXT:
        if s <= t < e:
            a_in = ease((t - s) / 0.35)
            alpha = min(a_in, ease((e - t) / 0.2))
            lay = Image.new("RGBA", (W, H))
            lh = 134
            y0 = yc - lh * (len(lines) - 1) / 2 + 16 * (1 - a_in)
            for i, ln in enumerate(lines):
                pill_line(lay, W / 2, y0 + i * lh, ln.split(" "), accent, F800, ease((t - s - 0.06 * i) / 0.4))
            if alpha < 1:
                lay.putalpha(lay.getchannel("A").point(lambda v: int(v * alpha)))
            return lay
    return None


def pop_ring(d, t, at, centre):
    k = (t - at) / 0.45
    if 0 <= k <= 1:
        r = 40 + 900 * ease(k)
        a = int(220 * (1 - k))
        cx, cy = centre
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=CREAM + (a,), width=4)


def finger_trace(d, t):
    s, e = 9 + (BLOW[0] - SHOTS[2][3]), 9 + (BLOW[1] - SHOTS[2][3])
    if not (s - 0.2 <= t <= e + 0.3):
        return
    a = min(ease((t - s + 0.2) / 0.25), ease((e + 0.3 - t) / 0.3))
    cx, cy = FINGER
    r = 74 + 6 * math.sin(t * 6)
    n = 18
    rot = t * 1.6
    for i in range(n):
        ang = rot + i * 2 * math.pi / n
        px, py = cx + r * math.cos(ang), cy + r * math.sin(ang)
        d.ellipse((px - 5, py - 5, px + 5, py + 5), fill=CREAM + (int(210 * a),))
    d.ellipse((cx - 16, cy - 16, cx + 16, cy + 16), fill=CREAM + (int(90 * a),))


def beat_rings(d, t):
    if not (15 <= t < 21):
        return
    beat = (t - 15) / 0.75
    k = beat - math.floor(beat)
    edge_fade = min(ease((t - 15) / 0.3), ease((21 - t) / 0.3))
    r = 18 + 70 * ease(min(1, k / 0.7))
    a = int(240 * (1 - min(1, k / 0.7)) * edge_fade)
    for cx in (70, W - 70):
        cy = 1060
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=CREAM + (a,), width=5)
        d.ellipse((cx - 10, cy - 10, cx + 10, cy + 10), fill=TEAL_LIGHT + (int(230 * edge_fade * (1 - k * 0.6)),))


def breathe_circle(d, t):
    if t < 21:
        return
    s = t - 21  # d-seaglass-breathe source time (in-point 0): in 0-4, hold 4-6, out 6-12
    if s < 4:
        f = ease(s / 4)
    elif s < 6:
        f = 1
    else:
        f = 1 - ease((s - 6) / 6)
    a = min(ease(s / 0.5), 1.0, 1 - ease((t - 27) / 0.4))
    if a <= 0:
        return
    r = 170 + 230 * f
    cx, cy = W / 2, 1110
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=CREAM + (int(70 * a),), width=3)
    d.ellipse((cx - r - 14, cy - r - 14, cx + r + 14, cy + r + 14), outline=CREAM + (int(28 * a),), width=2)


_mark = None


def end_card(img, t):
    """Cream card with the sun disc + leaf mark, then a teal band wipes in with the footer."""
    global _mark
    if t < 27:
        return img
    if _mark is None:
        _mark = Image.open(MARK).convert("RGBA").resize((150, 150), Image.LANCZOS)
    k = ease((t - 27) / 0.35)
    card = Image.new("RGBA", (W, H), CREAM + (255,))
    d = ImageDraw.Draw(card)
    sun_r = 250
    d.ellipse((W / 2 - sun_r - 26, -sun_r - 26, W / 2 + sun_r + 26, sun_r + 26), outline=MUSTARD + (255,), width=4)
    d.ellipse((W / 2 - sun_r, -sun_r, W / 2 + sun_r, sun_r), fill=MUSTARD + (255,))
    card.alpha_composite(_mark, (int(W / 2 - 75), 60))
    if LANG == "hi":
        e = HI_PNG["end"]
        card.alpha_composite(e, (int(W / 2 - e.width / 2), int(940 - e.height / 2)))
    else:
        _end_text_en(d)
    w = ease((t - 27.6) / 0.5)
    if w > 0:
        d.rectangle((0, H - 440, W * w, H), fill=TEAL + (255,))
        if w > 0.6:
            fa = int(255 * ease((w - 0.6) / 0.4))
            d.text((W / 2, H - 260), "@ashwathai · built in India", font=F_FOOT, fill=CREAM + (fa,), anchor="mm")
    card.putalpha(card.getchannel("A").point(lambda v: int(v * k)))
    return Image.alpha_composite(img, card)


def _end_text_en(d):
    d.text((W / 2, 820), "Hushpop", font=F_TITLE, fill=INK + (255,), anchor="mm")
    sub = "Free on Google "
    sw = F_SUB.getlength(sub + "Play")
    d.text((W / 2 - sw / 2, 960), sub, font=F_SUB, fill=INK + (255,), anchor="lm")
    d.text((W / 2 - sw / 2 + F_SUB.getlength(sub), 960), "Play", font=F_SUB, fill=MUSTARD + (255,), anchor="lm")
    d.text((W / 2, 1060), "Hindi · offline · link in bio", font=F500, fill=INK + (200,), anchor="mm")


def last_pop_centre():
    """Where the last pop before the first cut happens (frame difference around it)."""
    src, t0 = SHOTS[0][2], POPS[0][-1]
    fr = []
    for t in (t0 - 0.05, t0 + 0.15):
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(t), "-i", src, "-frames:v", "1", "-f", "rawvideo",
                              "-pix_fmt", "gray", "-"], capture_output=True, check=True).stdout
        fr.append(np.frombuffer(raw, np.uint8).reshape(H, W).astype(np.float32))
    diff = np.abs(fr[1] - fr[0])
    ys, xs = np.nonzero(diff > np.percentile(diff, 99.7))
    return (float(np.median(xs)), float(np.median(ys))) if len(xs) else (W / 2, H / 2)


def video(frames_dir, tmp_video):
    ring_centre = last_pop_centre()
    enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}",
                            "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-crf", "16", "-preset", "medium",
                            "-pix_fmt", "yuv420p", tmp_video], stdin=subprocess.PIPE)
    label = Image.new("RGBA", (W, H))
    ImageDraw.Draw(label).rectangle((0, H - 56, W, H), fill=TEAL + (215,))
    ImageDraw.Draw(label).text((W / 2, H - 28), "AI voice", font=F_LABEL, fill=CREAM + (235,), anchor="mm")
    previews = {1.2: "p1-hook", 17.0: "p2-beat", 28.6: "p3-endcard"}
    for s0, s1, src, inp in SHOTS:
        n = int(round((s1 - s0) * FPS))
        raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(inp), "-i", src, "-frames:v", str(n),
                              "-vf", f"fps={FPS},scale={W}:{H}", "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
                             capture_output=True, check=True).stdout
        clip = np.frombuffer(raw, np.uint8).reshape(-1, H, W, 3)
        for i in range(n):
            t = s0 + i / FPS
            img = Image.fromarray(clip[min(i, len(clip) - 1)]).convert("RGBA")
            g = Image.new("RGBA", (W, H))
            d = ImageDraw.Draw(g)
            pop_ring(d, t, 3 - 0.18, ring_centre)
            finger_trace(d, t)
            beat_rings(d, t)
            breathe_circle(d, t)
            img = Image.alpha_composite(img, g)
            tl = text_layer(t)
            if tl is not None:
                img = Image.alpha_composite(img, tl)
            img = end_card(img, t)
            img = Image.alpha_composite(img, label)
            rgb = img.convert("RGB")
            for pt, name in previews.items():
                if frames_dir and abs(t - pt) < 0.5 / FPS:
                    rgb.save(os.path.join(frames_dir, name + ".png"))
            if abs(t - 1.0) < 0.5 / FPS:
                rgb.save(os.path.join(os.path.dirname(tmp_video), "cover.jpg"), quality=92)
            enc.stdin.write(rgb.tobytes())
    enc.stdin.close()
    enc.wait()


# ---------------------------------------------------------------- sound
def audio(voice_dir, wav_out):
    n = int(DUR * SR)
    lofi = decode(os.path.join(RAW, "music_lofi.ogg"))
    L = lofi.shape[1]
    idx = (np.arange(n) + int(BED_START * SR)) % L
    bed = lofi[:, idx]

    voice = np.zeros((2, n), np.float32)
    active = np.zeros(n, np.float32)
    for i, at in enumerate(VOICE_AT, 1):
        v = decode(os.path.join(voice_dir, f"v{i}.mp3"))
        v = v * 10 ** ((-20 - rms_db(v)) / 20)
        a = int(at * SR)
        m = min(v.shape[1], n - a)
        voice[:, a:a + m] += v[:, :m]
        env = np.abs(v[:, :m]).mean(0)
        active[a:a + m] = np.maximum(active[a:a + m], (np.convolve(env, np.ones(2400) / 2400, "same") > 0.01))

    # duck: bed 8 dB under the voice between lines, 18 dB under while it speaks (80 ms attack, 300 ms release)
    g = np.empty(n, np.float32)
    level, att, rel = 0.0, 1 / (0.08 * SR), 1 / (0.3 * SR)
    for i in range(n):
        target = active[i]
        level += (target - level) * (att if target > level else rel) * 4
        g[i] = level
    voice_db = -20
    bed = bed * 10 ** ((voice_db - 8 - rms_db(bed)) / 20)
    bed = bed * (10 ** (-10 * g / 20))
    fade_in, fade_out = int(0.5 * SR), int(1.0 * SR)
    bed[:, :fade_in] *= np.linspace(0, 1, fade_in)
    bed[:, -fade_out:] *= np.linspace(1, 0, fade_out)

    sfx = np.zeros((2, n), np.float32)
    samples = [decode(os.path.join(RAW, f"soap_pop{i}.ogg")) for i in range(1, 6)]
    pop_gain = 10 ** ((voice_db - 6 - max(rms_db(s[:, :2400]) for s in samples)) / 20)
    k = 0

    def place(sig, at, gain):
        a = int(at * SR)
        if 0 <= a < n:
            m = min(sig.shape[1], n - a)
            sfx[:, a:a + m] += sig[:, :m] * gain

    for shot, times in POPS.items():
        s0, s1, _, inp = SHOTS[shot]
        for st in times:
            rt = s0 + st - inp
            if s0 <= rt < s1:
                place(samples[k % 5], rt, pop_gain)
                k += 1
    # demo pops: the demo's audio minus its (aligned) music = its pops; take their onsets, place clean pops
    s0, s1, src, inp = SHOTS[3]
    demo = decode(src, ss=inp, t=s1 - s0).mean(0)
    ref = lofi.mean(0)[(np.arange(len(demo)) + int(((BED_START + s0) % (L / SR)) * SR)) % L]
    gfit = float(demo @ ref / (ref @ ref))
    resid = demo - gfit * ref
    hop = 480
    e = np.array([np.abs(resid[i:i + hop]).mean() for i in range(0, len(resid) - hop, hop)])
    thr = np.median(e) * 4 + 1e-4
    last = -1
    for i, v in enumerate(e):
        if v > thr and (i - last) * hop / SR > 0.25:
            place(samples[k % 5], s0 + i * hop / SR, pop_gain)
            k += 1
            last = i
    # the visible hold-to-blow: blow loop while the bubble grows, release when it lets go
    blow = decode(os.path.join(RAW, "blow_loop.ogg"))
    rel_s = decode(os.path.join(RAW, "blow_release.ogg"))
    b0, b1 = 9 + BLOW[0] - SHOTS[2][3], 9 + BLOW[1] - SHOTS[2][3]
    m = int((b1 - b0) * SR)
    loop = np.tile(blow, (1, m // blow.shape[1] + 1))[:, :m]
    ramp = np.minimum(1, np.linspace(0, 6, m)) * np.minimum(1, np.linspace(6, 0, m))
    place(loop * ramp, b0, pop_gain * 0.5)
    place(rel_s, b1, pop_gain * 0.8)

    mix = bed + voice + sfx
    tmp = wav_out + ".pre.wav"
    import wave
    with wave.open(tmp, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(mix.T, -1, 1) * 32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tmp, "-af", "loudnorm=I=-14:TP=-1.5:LRA=11", "-ar", str(SR),
                    wav_out], check=True)
    os.remove(tmp)
    print(f"demo pops found: {k - sum(len(v) for v in POPS.values())}, music fit gain {gfit:.2f}")


def main():
    global LANG, VOICE_AT
    voice_dir, out = sys.argv[1], sys.argv[2]
    if "--lang" in sys.argv and sys.argv[sys.argv.index("--lang") + 1] == "hi":
        LANG, VOICE_AT = "hi", HI_VOICE_AT
        # Breathe re-recorded with the app in Hindi; its cycle runs 1.5 s later, so start 1.5 s in
        SHOTS[4] = (21, 30, os.path.join(CLIPS, "d-seaglass-breathe-hi.mp4"), 1.5)
        prerender_hindi()
    frames = sys.argv[sys.argv.index("--frames") + 1] if "--frames" in sys.argv else None
    if frames:
        os.makedirs(frames, exist_ok=True)
    work = os.path.dirname(os.path.abspath(out))
    tv, ta = out + ".video.mp4", out + ".audio.wav"
    audio(voice_dir, ta)
    video(frames, tv)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", tv, "-i", ta, "-c:v", "copy", "-c:a", "aac", "-b:a", "192k",
                    "-shortest", "-movflags", "+faststart", out], check=True)
    os.remove(tv); os.remove(ta)
    print("wrote", out)


if __name__ == "__main__":
    main()
