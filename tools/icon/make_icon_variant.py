"""Icon B for the Play store-listing experiment (A = the live single bubble, B = this).

B tests "more going on": two soap bubbles and a third one popping (rings + droplets),
in a warmer lamp light. Same bubble renderer as the live icon (tools/icon/make_icon.py).

Run: python -I tools/icon/make_icon_variant.py  -> play-listing-assets/hushpop/icon-experiment/icon-B-512.png
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_icon as base  # noqa: E402

OUT = os.path.join(base.ROOT, "play-listing-assets", "hushpop", "icon-experiment")
WARM = np.array([0xFF, 0xD3, 0x8A], float)


def main():
    os.makedirs(OUT, exist_ok=True)
    s = 512
    k = 4  # supersample for the rings
    bg = Image.fromarray(base.night_bg(s, s, lamp_xy=(0.78, 0.18), lamp_strength=0.34).astype(np.uint8), "RGB").convert("RGBA")

    big = base.supersampled_bubble(330, phase=0.6)
    bg.alpha_composite(big, (40, 150))
    small = base.supersampled_bubble(150, phase=2.4, tint=WARM)
    bg.alpha_composite(small, (330, 300))

    # the third bubble, popping: two thin rings and a few droplets (as the game draws a pop)
    burst = Image.new("RGBA", (s * k, s * k), (0, 0, 0, 0))
    d = ImageDraw.Draw(burst)
    cx, cy = 375 * k, 140 * k
    for r, a, w in [(78, 150, 5), (104, 80, 4)]:
        d.ellipse([cx - r * k, cy - r * k, cx + r * k, cy + r * k], outline=(255, 236, 200, a), width=w * k)
    rng = np.random.default_rng(7)
    for _ in range(16):
        ang = rng.uniform(0, 2 * np.pi)
        dist = rng.uniform(30, 92) * k
        rr = rng.uniform(3, 7) * k
        x, y = cx + np.cos(ang) * dist, cy + np.sin(ang) * dist
        d.ellipse([x - rr, y - rr, x + rr, y + rr], fill=(255, 226, 170, int(rng.uniform(150, 230))))
    burst = burst.resize((s, s), Image.LANCZOS)
    glow = burst.filter(ImageFilter.GaussianBlur(6))
    bg.alpha_composite(glow)
    bg.alpha_composite(burst)

    bg.convert("RGB").save(os.path.join(OUT, "icon-B-512.png"))
    Image.open(os.path.join(base.OUT, "icon-512.png")).save(os.path.join(OUT, "icon-A-512-live.png"))
    print("written", OUT)


if __name__ == "__main__":
    main()
