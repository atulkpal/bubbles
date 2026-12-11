# Hushpop trailers + 1.5 store promo (11 Dec 2026)

Owner (via PA, 11 Dec): make the new Play promo for 1.5 + 3 pilot trailers first; a board meeting (PA, socials, SEO, HOME,
bubbles) then decides how to run ~30 daily trailers. All go on AshwathAI channels, never @atul.makes; Play promo videos go
on AshwathAI YouTube UNLISTED. Uploads need the owner's own words in the bubbles chat.

**Scripted, not played:** each scene is a text script the real game performs in debug "director mode"
(`docs/DIRECTOR_MODE.md`). Only what the game really has: boss, bomb, frozen, rainbow, chains, soaps, blow, beat, Breathe.

| File | What |
|---|---|
| `../promo-video/hushpop-promo-1.5-16x9.mp4` | Store promo, 16:9, 35 s: real bubbles, soft pops, hold to blow, music + beat, Breathe, boss, chain, end card. Bed: our own Lo-fi (no licence). |
| `pilots/t1-boss.mp4` | 11 s, energetic + AI voice (en-female, Fish s3): "Meet the boss. Five hits to pop it. Boss down!" Music: Make Believe by Felixjd (CC BY 3.0, Jamendo) |
| `pilots/t2-chain.mp4` | 8.6 s, no voice: three colour chains pop in one tap each, then a bomb. Music: Monotony (Original Mix) by Spencer Newton (CC BY 3.0, Jamendo) |
| `pilots/t3-calm.mp4` | 11.4 s, no voice, calm: blow one bubble, soft pops. Music: our own Lo-fi |
| `pilots/cover-*.jpg` | covers |
| `scenes/*.txt` | the scene scripts · `clips/*.mp4` the recorded scenes (real game sound) |

Remake: `python -I tools/video/make_short.py --soap <SOAP> --script scenes/<x>.txt --record 24 --cut 9 --music 0 --out clips/<x>.mp4`
(debug build on the emulator), then `tools/video/make_trailer.py <name> clips <out>` or `tools/video/make_store_promo.py <out>`.
The emulator runs the game slower than real time; make_short measures that from the scene clock and speeds the clip up to match.
