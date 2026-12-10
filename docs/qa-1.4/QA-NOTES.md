# Hushpop 1.4.0 (code 7): QA notes, 10 Dec 2026

Emulator only (Pixel_10 AVD, Android 17, 2 GB RAM). Playbook: `C:\Users\Atul\projects\_studio\qa\QA-PLAYBOOK.md`.

| Check | Result | Proof |
|---|---|---|
| Fresh install, EU user (QA country override FR, debug build) | Consent card on first open, two equal buttons | 01 |
| "Don't allow" | Card gone; Settings > Privacy toggle off; SDK got `gdpr.consent=false`, `do_not_sell=true` (logcat) | 03 |
| Toggle on / off in Settings | Switch state follows each tap; choice survives a restart; card never comes back | — |
| Fresh install, India user, Hindi | No card (not required); every screen in Hindi; toggle defaults on | 10–14, 21–24 |
| Back during Challenge | Pauses the level | 13 |
| Home mid-level, return | Still paused, nothing lost | — |
| Time's up screen (Soap style) | Retry, Continue (video), +50 coins (video), videos left, Home | 14 |
| Continue video (Unity test ad) | Plays, reward earned, level resumes with more time | 15, 18 |
| Level clear → level 2, high score saved, coins paid | Yes (best 5022, 923 coins) | 21 |
| Breathe 1 min + Stop, in Hindi | Works; ✕ has a spoken label | 24 |
| TalkBack labels | Every button has a name (uiautomator dumps); toggles are real switches (on/off read out) | — |
| Release build | versionCode 7 / 1.4.0, same signing key as 1.3.2, no 0-byte assets | — |
| Release ignores the QA country override | Yes (no card with FR override set) | — |
| Update over 1.3.2 with progress | Progress kept, no crash | — |
| Low-end: 720p, 320 dpi, 2 GB, Float, release vs release | 1.3.2: 8.8% janky, p90 25 ms, p99 44 ms, 141 MB · **1.4.0: 7.2% janky, p90 21 ms, p99 34 ms, 139 MB** | 30, 31 |
| Unit tests | 124 / 124 pass | — |
| UI tests (Compose, on emulator) | 21 / 21 pass | — |

Not tested: a real EU SIM (emulator cannot fake one; code path is the same, only the country source differs), real ads (test ads only), Play purchase flow (unchanged).
