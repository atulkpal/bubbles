# Director mode (debug only) · scripted scenes for the store promo and trailers

Owner, 11 Dec 2026 (via PA): make a new Play Store promo for 1.5 and 3 pilot trailers first, then a board
meeting decides how to run ~30 daily trailers. The trailers are **scripted, not played**: we write what
happens and the real game performs it, so every take is exact and looks 100% like Hushpop.

## Rule
Scripted, but only what the game really has. Today that is:
- Float, Breathe and Challenge (levels 1–20)
- the boss (Challenge levels 3, 5, 7, 10, 11, 13, 15, 17, 19: 5 hits, throws 2 small bubbles per hit, a big blast at the end)
- bomb, frozen (two taps) and rainbow bubbles, chain pops and combos
- the 7 soaps, hold-to-blow, bubbles on the beat, and the Soap Shelf jar

**Never** show the magnet, ticking-bomb, chaos or ghost bubbles. They were cut in the relaunch, and showing them would be a misleading ad.

## How it works
- **Debug builds only**, inside capture mode. The script travels as base64 text:
  `--es script <base64>`, sent by `tools/video/make_short.py --script scene.txt`.
- The scene starts at the SYNC flash.
  - `mode challenge <level>` starts that Challenge level.
  - `mode float` stays in Float.
- **While a script runs:**
  - the game spawns nothing of its own (unless the script says `spawns on`)
  - the level timer and the level-complete or game-over screens are off
  - physics, drawing, pops, particles, words, sounds and haptics are the game's own
- Taps go through the same `handleTap` as a finger. The script's own time follows the game clock, so a slow
  emulator frame never skips an event.
- Every scripted event is logged as `EVT DIR_<KIND>`, so the video tool can line it up.

## Script format (one event per line, `#` comments)
```
mode challenge 3            # or: mode float
spawns off                  # default off; "on" lets the game keep spawning (Float ambience)
0.4 spawn boss BOSS x=0.5 y=0.38 r=2.6 hp=5
0.6 spawn a BOMB x=0.3 y=0.6 r=1.2 vx=0.02 vy=-0.03
0.6 spawn b NORMAL x=0.42 y=0.62 r=1.0 c=2          # c = soap palette colour index
1.5 tap boss                # tap the bubble's centre wherever it is now
2.1 tapat 0.5 0.5           # tap a screen point (fractions of width/height)
3.0 blow 0.5 0.7 2.6        # hold-to-blow at a point for 2.6 s (Float only)
```
- Positions are fractions of the screen; `r` is a multiple of the game's smallest bubble.
- `vx` and `vy` are in screen widths and heights per second. Float's own drift takes over in Float mode.
- A `tap` on a bubble that is already gone is skipped and logged as `DIR_MISS`.

## Files
- `ui/game/Director.kt`: parser and scheduler. It is pure Kotlin and unit-tested in `DirectorTest`.
- `GameViewModel`: runs the director inside `updateGame` and holds back normal spawning, the timer and the end of level.
- `CaptureMode.script`, `MainActivity` (starts the scene at SYNC), `tools/video/make_short.py --script`.
- Scene scripts live in `play-listing-assets/hushpop/trailers/scenes/*.txt`.
