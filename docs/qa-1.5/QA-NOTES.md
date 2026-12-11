# Hushpop 1.5 music: QA notes (11 Dec 2026, emulator Pixel_10, debug build)

Playbook read (`_studio/qa/QA-PLAYBOOK.md`). No accounts in Hushpop; fresh install via `pm clear`.

| Check | Result |
|---|---|
| Fresh install opens Float with Lo-fi | pass (`HushpopMusic: play LOFI`) |
| Settings > Float music shows 9 choices, Lo-fi selected | pass (02-menu.png) |
| Tap a track: highlighted at once, plays at once (preview from the menu) | pass (03-picked-make-believe.png; log `play SONG_MAKE_BELIEVE`) |
| Close Settings: menu music back; Float then plays the pick | pass (`ADVENTURE` then `SONG_MAKE_BELIEVE`) |
| Pick remembered after force-stop + relaunch | pass (House came back) |
| Breathe plays Calm; End returns to the pick | pass (04-breathe.png) |
| Bubbles on the beat with songs (capture mode BEAT log vs playback position) | pass: Monotony every 2 beats, Dream keeper every beat, Groovy Day every 2 beats; spawn within one frame of the beat by playback position |
| Bug found + fixed: during a track switch the beat was read from the old song's position (one stray spawn) | fixed (`MusicManager.track` = audible track only); re-checked: first BEAT only after the new song starts |
| Hindi: picker, help line, credits | pass (05-hi-picker.png, 06-hi-credits.png) |
| Credits: every song + artist + licence link (promise check: CC BY attribution) | pass (UI test `aboutCreditsEverySongWithArtistAndLicence`) |
| Unit tests | pass (AudioConfig, MusicBeats, settings persistence) |
| UI tests (Compose, emulator) | 23 / 23 pass, incl. `floatMusicPickShowsSelectedAtOnceAndReportsTheChange` |
| Loops: start on a beat, smooth seam | all six within 10 ms of the beat; seam step within normal sample range |
| Assets not 0 bytes | pass (songs 1.06–1.14 MB each) |

Notes
- The emulator (software GPU) runs audio slower than real time under load, so wall-clock beat gaps look uneven there; on the playback clock they are exact. Check on a real phone before release.
- Not listened to by Claude (no audio); the owner approved the tracks by ear on 11 Dec.
- Store text still says "over rain on the window" and "about 11 MB": change both when 1.5 ships.

## Release build 1.5.0 (code 8), 11 Dec 2026, emulator-5554 (Pixel_10), `releases/hushpop-v1.5.0-code8.apk`
| Check | Result |
|---|---|
| Version in APK | 1.5.0 / 8 |
| Audio assets | 30 .ogg, none 0 bytes (all 6 songs + lofi/house/calm present) |
| Clean install opens Float with music playing | pass (MediaPlayer started; 10-release-first-launch.png) |
| Settings: pick Groovy Day shows selected at once; Back closes Settings | pass (11-release-pick.png) |
| Pick remembered after force-stop (R8 build) | pass (12-release-pick-remembered.png) |
| Breathe 1 min; leave app mid-Breathe and return; End | pass (13-release-breathe.png) |
| Challenge level 1; leave mid-level: comes back paused; Resume, Pause, Home, Float | pass (14-release-challenge.png) |
| Crashes (logcat crash buffer, FATAL) | none |
Sent to Play internal + production 11 Dec 2026 (edit 08493490524243649480, `scripts/release_1_5.py`), with the store sound line + size (19 MB) changed in all 11 listings.
