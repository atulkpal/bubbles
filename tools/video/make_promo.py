"""Build the 16:9 Hushpop promo (YouTube / Play promo video) from real gameplay clips.

Each clip (9:16, from make_short.py, with the game's own sound) is placed on the right as a rounded
phone-shaped window over a blurred, darkened copy of itself; one short line of text sits on the left.
Clips are joined with soft cross-fades. Also writes a 9:16 Shorts cut (clips only + end text).

Usage: python -I tools/video/make_promo.py <clips_dir> <out_dir>
"""
import os
import subprocess
import sys
import tempfile

from PIL import Image, ImageDraw

FONT_LIGHT = "C\\:/Windows/Fonts/segoeuil.ttf"
FONT_REG = "C\\:/Windows/Fonts/segoeui.ttf"
W, H = 1920, 1080
PW, PH = 540, 960            # phone window
PX, PY = W - PW - 230, (H - PH) // 2
XF = 0.6                     # cross-fade seconds

# (clip, big line, small line) - every claim is real, see the app: soaps, pops, rain bed, Breathe 1/3/5 min.
SEGMENTS = [
    ("a-lavender-pops.mp4", "Real soap bubbles.", "Tap and they pop, softly."),
    ("b-monsoon-blow.mp4", "No timer. No score.", "Just soft pops and rain on the glass."),
    ("d-seaglass-breathe.mp4", "Breathe mode.", "One, three or five calm minutes."),
    ("c-marigold-pops.mp4", "Hushpop", "Free on Google Play"),
]


def run(cmd):
    subprocess.run(cmd, check=True)


def esc(s):
    return s.replace("\\", "\\\\").replace(":", "\\:").replace("'", "’").replace(",", "\\,")


def dur(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path],
                         capture_output=True, text=True).stdout
    return float(out.strip())


def mask(path):
    m = Image.new("L", (PW, PH), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, PW - 1, PH - 1], radius=44, fill=255)
    m.save(path)


def segment(clip, big, small, out, work, last):
    m = os.path.join(work, "mask.png")
    if not os.path.exists(m):
        mask(m)
    big_size, small_size = (112, 46) if last else (76, 40)
    ty = 430 if last else 460
    text = (
        f"drawtext=fontfile='{FONT_LIGHT}':text='{esc(big)}':fontsize={big_size}:fontcolor=white:"
        f"x=170:y={ty}:alpha='min(1,max(0,(t-0.4)/0.6))',"
        f"drawtext=fontfile='{FONT_REG}':text='{esc(small)}':fontsize={small_size}:fontcolor=0xD9CFF2:"
        f"x=174:y={ty + big_size + 26}:alpha='min(0.9,max(0,(t-0.9)/0.6))'"
    )
    fc = (
        f"[0:v]split[a][b];"
        f"[a]scale={W}:-2,crop={W}:{H},boxblur=30:2,eq=brightness=-0.12:saturation=1.1[bg];"
        f"[b]scale={PW}:{PH}[fg0];[fg0][1:v]alphamerge[fg];"
        f"[bg][fg]overlay={PX}:{PY},{text},format=yuv420p[v]"
    )
    run(["ffmpeg", "-v", "error", "-y", "-i", clip, "-loop", "1", "-i", m, "-filter_complex", fc,
         "-map", "[v]", "-map", "0:a", "-shortest", "-r", "30", "-c:v", "libx264", "-crf", "16", "-preset", "medium",
         "-c:a", "aac", "-b:a", "192k", "-ar", "44100", out])


def join(parts, out, extra_vf=""):
    durs = [dur(p) for p in parts]
    ins = sum((["-i", p] for p in parts), [])
    fc, v, a, off = [], "[0:v]", "[0:a]", 0.0
    for i in range(1, len(parts)):
        off += durs[i - 1] - XF
        fc.append(f"{v}[{i}:v]xfade=transition=fade:duration={XF}:offset={off:.3f}[v{i}]")
        fc.append(f"{a}[{i}:a]acrossfade=d={XF}[a{i}]")
        v, a = f"[v{i}]", f"[a{i}]"
    total = sum(durs) - XF * (len(parts) - 1)
    fc.append(f"{v}fade=t=out:st={total - 0.8:.3f}:d=0.8{extra_vf}[vo]")
    fc.append(f"{a}afade=t=out:st={total - 1.0:.3f}:d=1.0,loudnorm=I=-14:TP=-1.5:LRA=11[ao]")
    run(["ffmpeg", "-v", "error", "-y", *ins, "-filter_complex", ";".join(fc), "-map", "[vo]", "-map", "[ao]",
         "-c:v", "libx264", "-crf", "17", "-preset", "slow", "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "192k",
         "-ar", "48000", "-movflags", "+faststart", out])
    return total


def main():
    clips, outdir = sys.argv[1], sys.argv[2]
    os.makedirs(outdir, exist_ok=True)
    with tempfile.TemporaryDirectory() as work:
        parts = []
        for i, (c, big, small) in enumerate(SEGMENTS):
            p = os.path.join(work, f"seg{i}.mp4")
            segment(os.path.join(clips, c), big, small, p, work, last=i == len(SEGMENTS) - 1)
            parts.append(p)
        t = join(parts, os.path.join(outdir, "hushpop-promo-16x9.mp4"))
        print(f"16:9 promo: {t:.1f}s")

        # 9:16 Shorts cut: the same real clips, last one with the name and "Free on Google Play".
        vparts = []
        for i, (c, big, small) in enumerate(SEGMENTS):
            p = os.path.join(work, f"v{i}.mp4")
            vf = "scale=1080:1920,format=yuv420p"
            if i == len(SEGMENTS) - 1:
                vf = (f"scale=1080:1920,drawtext=fontfile='{FONT_LIGHT}':text='{esc(big)}':fontsize=120:fontcolor=white:"
                      f"x=(w-tw)/2:y=700:alpha='min(1,max(0,(t-0.4)/0.6))',"
                      f"drawtext=fontfile='{FONT_REG}':text='{esc(small)}':fontsize=52:fontcolor=0xD9CFF2:"
                      f"x=(w-tw)/2:y=860:alpha='min(0.9,max(0,(t-0.9)/0.6))',format=yuv420p")
            elif i == 2:
                vf = "scale=1080:1920,format=yuv420p"
            run(["ffmpeg", "-v", "error", "-y", "-i", os.path.join(clips, c), "-vf", vf, "-r", "30",
                 "-c:v", "libx264", "-crf", "16", "-c:a", "aac", "-ar", "44100", p])
            vparts.append(p)
        t = join(vparts, os.path.join(outdir, "hushpop-short-9x16.mp4"))
        print(f"9:16 short: {t:.1f}s")


if __name__ == "__main__":
    main()
