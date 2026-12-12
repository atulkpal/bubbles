# Hushpop promo video (10 Dec 2026)

All real gameplay from the app (emulator, debug capture mode), with the game's own pop sounds and rain bed. No music to license.

| File | Use |
|---|---|
| `hushpop-promo-16x9.mp4` | 1920×1080, 40 s. Upload to YouTube (public or unlisted), then paste its link in Play Console → Store listing → Video. |
| `hushpop-short-9x16.mp4` | 1080×1920, 40 s. YouTube Short / Reel cut of the same clips, name + "Free on Google Play" at the end. |
| `clips/` | the four source clips (Lavender Dusk, Monsoon Glass, Sea Glass Breathe, Marigold). |

Rebuild: `python -I tools/video/make_promo.py play-listing-assets/hushpop/promo-video/clips play-listing-assets/hushpop/promo-video`
New clips: `python -I tools/video/make_short.py --soap <SOAP> [--breathe] --out <clip.mp4>` (debug build on the emulator).

YouTube title: `Hushpop: pop soap bubbles, breathe, relax (Android)`
Description:
> A calm soap-bubble toy for stressful moments. Real-looking bubbles, soft pops, rain on the glass. No timer, no score, no way to lose. Breathe mode guides one, three or five calm minutes.
> Free on Google Play: https://play.google.com/store/apps/details?id=com.ashwathai.bubbles

**Uploaded 11 Dec 2026:** AshwathAI YouTube channel (@ashwathai), **unlisted**: https://youtu.be/wnfy8OJKZZo (16:9 cut). Stays unlisted until the owner says to list it (owner rule, 11 Dec 2026).
Upright cut uploaded 11 Dec 2026, unlisted: https://youtu.be/vxIFibpl-WI. Promo set as the Play Store video on all 11 listings (11 Dec 2026).

**12 Dec 2026 (owner yes in the bubbles chat):** the new 1.5 promo `hushpop-promo-1.5-16x9.mp4` (made with `tools/video/make_store_promo.py`, no rain) uploaded to AshwathAI YouTube, **unlisted**: https://youtu.be/ovEsNtnxnzQ, and set as the Play Store video on all 11 listings (edit 13108342357628725995, `scripts/listing_video_1_5.py`). It replaces wnfy8OJKZZo on the store; that old video stays unlisted on YouTube.
