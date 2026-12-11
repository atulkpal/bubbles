# Changelog

All notable changes to Bubbles are documented here.

Format follows [Keep a Changelog](https://keepachangelog.com/).

## [Unreleased]

### Hushpop 1.5 (not released; version number waits for the owner) — 2026-12-11
- **Music instead of rain:** the rain bed (`music_zen`, "like TV static") is gone. Float plays music the player picks in Settings > Float music: Lo-fi (default), House, Calm (made in code, `tools/sound/make_music.py`) or one of six CC BY 3.0 songs from Jamendo (Some soft n mellow fellow, Lazy beach breaks, Dream keeper, Groovy Day, Make Believe, Monotony), cut to ~95 s beat-exact loops by `tools/sound/prep_songs.py`. Owner approved all nine on 11 Dec 2026.
- **On the beat:** in Float new bubbles arrive on beats (every beat below 100 BPM, every other beat above) and every bubble swells 7% on the beat (not with Reduced motion). The beat clock reads the audible track only, so a track switch never uses the old song's position.
- **Picker:** tapping a track plays it at once (a preview from the menu; closing Settings brings the menu music back); the pick is remembered. Breathe always plays Calm and returns to the pick when it ends.
- **Credits:** Settings > About lists each song with its artist (tap opens its Jamendo page) and the CC BY 3.0 licence. English + Hindi.
- **Size:** +6.5 MB of songs, −1 MB rain bed.

### Hushpop 1.4.0 (versionCode 7) — 2026-12-10
- **Ad privacy choice:** players in the EEA, UK and Switzerland are asked once whether ads may be personalised (two equal buttons); everyone can change it any time in Settings > Privacy. The answer goes to LevelPlay/Unity Ads (`setConsent`, `do_not_sell`) before ads load.
- **Hindi:** every in-app text is a string resource, with a full Hindi translation (`tools/strings/make_strings.py`).
- **Cleanup:** Daily Challenge, prestige, skins/themes/upgrade code and the old gold result screens removed; Pause / Level Complete / Time's up redrawn in the Soap style.
- **Fixes:** timers run on game time, so pausing or a slow frame never eats seconds (B15); saves wait for the first load, so coins and scores can't be overwritten at start-up (B5); boss and big bubbles enter from a random edge point instead of a corner (B27); the session counter counts once per launch.
- **Accessibility:** settings toggles are real switches for TalkBack; icon buttons have spoken names.

### Hushpop relaunch (v1.3, versionCode 4) — 2026-11-24
- **New identity:** "Hushpop: Bubble Pop & Relax"; real-looking soap bubbles (thin-film rainbow, rim, window highlight, lamp reflection, wobble) in a night room; new icon generated from code; no gold, no serif.
- **Float is home:** the app opens straight into calm endless bubbles that rise and drift away. No timer, no fail, no score words; a "pops today" pill, a jar button and a menu button.
- **Hold to blow:** hold on empty space to inflate your own bubble above the fingertip; release (or wait) and it floats away.
- **Breathe mode:** 1/3/5-minute guided sessions (inhale 4 s, hold 2 s, exhale 6 s, pop).
- **Soap Shelf:** every pop adds a drop; 250 drops unlock the next of 6 soaps (colours, room, lamp, pop pitch). Soap of the day (free for everyone), a streak that never resets, a one-time head start for existing players.
- **Sound:** procedurally generated wet pops pitched by size that climb a pentatonic phrase, a breathy blow loop, rain-on-glass ambience (`tools/sound/make_soap_sounds.py`).
- **Same game on every phone:** simulation in density-independent world units; smallest bubble about 56 dp; pops on touch-down; taps hit the topmost bubble.
- **Challenge:** the old Adventure, now 20 levels, none under 30 s; Magnet, Ticking Bomb, Chaos, Ghost and the Prism power-up no longer spawn (their promised effects were never built).
- **Removed:** levels 21–100, prestige, upgrade tree, skins/themes pickers, Daily Challenge entry, power-up-guarantee ad.
- **Ads & money:** no banner or interstitial in a player's first 3 sessions and never during play; opt-in "+50 drops" video; Remove Ads is presented as the **Supporter Pack** with the exclusive Moonlit Pearl soap.
- **Achievements:** prestige / daily / level-50 badges replaced by First Soap, Soap Collector and A Calm Week.
- **Fixes found in QA:** Float no longer shows a pause menu after returning to the app; jar and shelf-close buttons have TalkBack labels; Breathe is visible to brand-new players; Settings and the shelf are opaque and inset correctly.

### Fixed (v1.3 "stop the harm", from the 2026-11-24 audit)
- **Ads follow Play policy:**
  - The forced rewarded ad between levels is replaced by a real interstitial: none before level 6, then at most every 3rd level with a 3-minute gap.
  - The interstitial's callback always fires, so the game can't freeze on a blank screen.
  - The full-screen ad on every return to the app is removed.
  - Rewarded ads now only ever play after the player taps a button that offers them.
  - The `is_child_directed=false` privacy flag is sent to LevelPlay before init.
- **Daily ad limit:**
  - It is now saved, so restarting the app no longer resets it.
  - Failed opt-in ads now show a message instead of doing nothing.
- **Background pause:** leaving the app pauses the run, so the timer can no longer run out unseen.
- **Back button:** Back now pauses the game, closes Settings, or returns to the menu instead of exiting.
- **Restart and Play Again:** they replay the same level and mode (they used to always start Adventure level 1).
- **Pop/COMBO labels:** they are positioned in pixels, not dp, so they now appear where you tap.
- **Coin and stat saving:**
  - Updates run one at a time, so overlapping updates can no longer lose coins.
  - An achievement now unlocks and pays exactly once, in a single atomic step.
- **Economy exploits:**
  - The combo coin bonus stops growing at x10.
  - The +50 / Double reward buttons hide after one use.
  - The Daily reward is paid once per day.
  - Prestige requires clearing level 20.
  - The continue fixes:
    - Coin Continue only starts if the coins were actually spent.
    - The ad Continue's +15 s is no longer clamped away.
- **Menu taps:** taps on menus are no longer queued and replayed when play resumes.
- **Music size:** the music loops are now OGG instead of WAV (3.2 MB → 0.17 MB).

### Added
- **Achievements** — 12 local milestone badges across 4 families (Pops 100/1k/10k · Combo 10x/25x/50x · Levels 5/20/50 · Progress: Prestige 1, 10 games, Daily 500). Pure `AchievementEngine` in the domain layer evaluates `EconomyState` (25 coins per badge, exactly-once, persisted via DataStore `unlockedAchievements`). Gold glass unlock chip with spring entrance (static under reduced-motion), level-up sound + haptic. New "Achievements" section in Settings above Stats (unlocked = gold serif title, locked = dimmed "?").
- **Compose UI tests** — `SettingsScreenUiTest` (8 tests): section rendering, achievements display, upgrade pill callback, theme selection, sound toggle, close affordance, premium-section gating.

### Changed
- **Settings screen polish** — upgrade cost pill restyled as a glass pill (gold hairline when affordable, dimmed when not, gold outline "MAX") showing next-level effect values ("5s → 7s"); skin/theme cards get gold selection ring + check chip + press-scale spring (`LuxuryMotion.Press`) and dimmed locked state; duplicate bottom CLOSE button removed (top-right glass chip remains, now 48dp); consistent MD/SM section spacing.
- **Settings extraction** — `SettingsScreen`, `UpgradeRow`, `SkinCard`, `ThemeCard`, `StatRow`, `AboutLinkChip` moved verbatim out of `MainActivity.kt` (2,566 → ~2,034 lines) into `ui/settings/SettingsScreen.kt`. No behavior change.
- **Accessibility** — whole toggle row is the touch target (`LuxuryToggle`, switch itself is 52×30dp); locked-achievement icon contrast raised; all interactive controls have content descriptions; buttons ≥ 48dp.

### Verified
- **ProGuard/R8** — release build (`assembleRelease`, minify + shrinkResources) succeeds and the minified APK installs and runs on a Pixel emulator with zero fatal exceptions. Broad `com.ashwathai.bubbles.**` keep rule makes DataStore/Compose safe (app code is kept); kotlinx-serialization rules are vestigial (no `@Serializable` in app code).
- **Performance (emulator, software GPU — pessimistic)** — cold start 2.45s, no crashes over a driven gameplay session, PSS ~138MB. Frame jank on headless emulator is not representative of device GPUs; on-device profiling still recommended. Known future optimization: `updateGame()` rebuilds three collections per frame (GC pressure).

## [1.2] — 2026-09-08

### Changed
- **Google Play Billing 7.1.1 → 8.0.0** — required by Play Console for new uploads (deadline Aug 31, 2026). `queryProductDetailsAsync` callback migrated to the PBL 8 `QueryProductDetailsResult` signature; `enablePendingPurchases(PendingPurchasesParams)` usage already compliant.

### Added
- **About section in Settings** — app version, "© Ashwath AI" owner credit, and link chips to the website (About / Privacy / Data Deletion).

### Fixed

#### Critical: Level 3 never completed (spawn budget not enforced)
- The new completion rule (all assigned bubbles spawned AND board clear) was paired with the OLD spawn gate (`bubbles.size < maxBubbles`): every pop freed a slot, the level refilled itself, and the board could never be empty after the budget was spent — levels 1–2 only completed by luck, level 3 (boss + 8 spawns) never did.
- Extracted the gate into `CanSpawnBubbleUseCase`: Adventure mode spawns against the fixed level budget (`bubblesSpawnedThisLevel < maxBubbles`) with the board cap still applied; Zen/Daily keep endless refill up to the board cap. Wired via `AppModule`.
- `continueGame()` / `continueGameWithTimeBonus()` now reset `bubblesSpawnedThisLevel` (stale counter previously survived a continue — a cleared board would trigger instant level-complete, reopening the skip bug through another door).
- Unit tests: `CanSpawnBubbleUseCaseTest` (6 cases — adventure budget/cap/overshoot, endless cap, regression case for empty-board refill).

#### Critical: Instant level-skip loop
- **Levels auto-completed back-to-back with no gameplay** — `CheckLevelCompleteUseCase` declared a level complete whenever the board was empty, but every level *starts* with an empty board (bubbles spawn on a timer). The first game-loop frame of each level triggered instant "CLEAR!", chaining endlessly through levels.
- `CheckLevelCompleteUseCase.invoke()` now takes `totalBubblesToSpawn` + `bubblesSpawnedSoFar` and only completes a level once every assigned bubble has spawned AND the board is clear.
- `GameViewModel` tracks `bubblesSpawnedThisLevel`, incremented per spawn batch and reset in `beginSession()` / `startNextLevelConfirmed()`.

#### Continue-after-game-over lost level progress
- `GameState.GameOver` now carries `currentLevel` (recorded in `gameOver()`).
- `continueGame()` / `continueGameWithTimeBonus()` resume from the level the player died on instead of hardcoded level 1.

#### Ad pacing math (levels 11–20 and 21+)
- `EconomyConfig.shouldShowAdBetweenLevels()`: `(completedLevel - 10) % 2 == 1` was true for *every* level 11–20, and `(completedLevel - 20) % 1 == 1` was never true — so no ads fired at all past level 21. Now: every 3rd level (1–10), odd levels 11–19, every level 21+.

#### Daily Challenge showed dead Continue buttons
- Game-over screen showed "CONTINUE · WATCH AD" / "CONTINUE · 50 COINS" for daily runs, but the ViewModel silently rejects continues for daily games. Both buttons (and the coin check) now gate on `!daily`.

#### Interstitial ad fired during composition
- The `level_interstitial` rewarded-ad call ran directly in the `GameState.LevelComplete` branch, re-firing on every recomposition. Now wrapped in `LaunchedEffect(completedLevel)`; daily ad cap reached skips straight to the next level.

#### Duplicate banners
- `PauseOverlay` and `LevelCompleteScreen` each rendered their own `LevelPlayBanner` stacked on the root one in `BubbleScreen`. Both removed — the root banner covers all states.

#### Deprecations
- Replaced 2 deprecated `quadraticBezierTo` calls with `quadraticTo` (ghost icon path).

### Added
- **Achievement moment on level clear** — `LevelCompleteScreen` rebuilt: the glass card springs in with a gentle overshoot, a 3-star rating derived from remaining time (≥50% ★★★, ≥25% ★★, else ★) pops in star-by-star, the score counts up from 0, and a gold "LEVEL N UNLOCKED" chip lands when a new level unlocks. Reduced-motion setting shows the static version.
- **Continue & level select** — the highest cleared level now persists (`ScoreRepository.highestLevel`, DataStore). The start screen shows "CONTINUE · LEVEL N" and a "SELECT LEVEL" expander with a horizontally scrollable chip row: every cleared level plus the next one (marked gold with a star) are playable; anything beyond stays locked.
- `GameViewModel.startGame(level)` starts Adventure at any previously cleared level; `GameViewModel` exposes `highestLevel`, `levelUnlockedThisRun` and `lastLevelTimeFraction` for the UI.
- Unit tests: `StarsForTimeFractionTest` (4 cases — star thresholds, clamping).
- Unit tests: `CheckLevelCompleteUseCaseTest` (5 cases — empty board at level start, partial spawn, fully spawned + cleared, bubbles remain, spawn overshoot)
- Unit tests: `EconomyConfigTest` (4 cases — ad gating bands 1–10 / 11–20 / 21+, milestone reward scaling)

- **In-App Purchase: Remove Ads** — one-time purchase to disable all ads (banner, interstitial, rewarded). Rewarded ad rewards grant instantly without watching.
- Google Play Billing Library 7.1.1 integration (`BillingManager` singleton)
- `adsRemoved` preference persisted via DataStore
- "Remove Ads" section in Settings screen with premium styling
- Tagged `ad-supported-v1.1` release point before IAP work

### Changed
- `LevelPlayAdManager`: gates all ad displays on `BillingManager.adsRemoved`
- `LevelPlayBanner`: hides entirely when ads are removed
- `LevelPlayAdManager.loadAndShowRewardedAd`: grants reward immediately when ads removed (no ad shown)
- `SettingsRepository`: added `adsRemoved` / `setAdsRemoved()`
- `BubblesApplication`: initializes `BillingManager` on startup

### Added
- Repository documentation (architecture, setup, contributing, changelog)
- GitHub Pages website with privacy policy, about, and data deletion pages
- GitHub Actions workflow for automatic website deployment to GitHub Pages
- `.nojekyll` file to prevent Jekyll processing on GitHub Pages

### Changed
- Website source lives in `website/` directory, deployed via GitHub Actions (not branch-based)
- Floating bubbles moved from hero-only to full-page across all website pages
- Floating bubbles use `position: fixed` with radial-gradient edge fade mask

---

## [1.0.3] — 2026-08-29

### Added

#### Special Bubble Types
- **Magnet** — pulls nearby bubbles toward it on tap; no chain propagation
- **Ticking Bomb** — auto-explodes after 1.5s (180px blast radius); can be popped early
- **Chaos** — reverses + amplifies velocity of all bubbles within 3× radius on pop
- **Ghost** — 1-health, phaser visual, chains exactly 1 bubble then stops (no propagation)

#### Procedural Level Generator
- `generateProceduralLevel(level)` scales difficulty from level 21 to 100 with:
  - Logarithmic + linear blended difficulty curve
  - Max bubbles: 26 → 55 over the range
  - Spawn interval: 0.25s → 0.08s
  - Base speed: 980 → 1400
  - Power-up chance: 15% → 35%
  - Wind: appears at level 21+, grows with stage bands, oscillates by level parity
  - Gravity: appears at level 31+, grows with stage bands
  - Boss every 3rd level starting at 21
  - Time limit: 19s → 8s

#### Burst Particles (on bubble pop)
- Armored star, snowflake, diamond, hexagon, diamond-star variants in addition to existing circular particles
- Type-specific burst: colorful sparkles for rainbow, explosion particles for bomb, ghost phaser particles for ghost

#### HUD / Visuals
- 24-particle gold burst at screen center on level clear (`completeLevel()`)
- "N levels cleared" on level-complete screen (no cap — procedural generation means infinite progression)
- Start screen copy updated to "100 levels, 4 special bubble types, 5 particle variants"

#### Economy / Monetization
- Milestone rewards: `25 + (level - 1) × 10` coins at each level-up (e.g., level 3 = 45, level 10 = 115)
- Interstitial ad schedule: every 3rd level in 1–10, every 2nd in 11–20, every level from 21+
- Coin-based continue on Game Over: 50 coins → +15s time bonus (no ad required)
- LevelCompleteScreen shows "spend on upgrades" hint for milestone coins

#### Progression Copy
- StartScreen: "Clear each level before time runs out. Difficulty grows with every level — speed, count, wind, gravity. Coins from pops & milestones buy power-up upgrades."

### Changed

#### Gameplay Mechanics
- Spawner now respects `spawnInterval` — spawns 1 bubble per tick (not 2), stops at `maxBubbles`
- Level ends when screen is empty (original bubbles + any child bubbles from chain pops)
- Chain logic excludes new special types (MAGNET, TICKING_BOMB, CHAOS, GHOST) from chain expansion; RAINBOW still chains with them
- Only NORMAL bubbles (level 2+) split into 2 child bubbles on pop; special types do not
- Score: special bubbles worth `(level + 1) × 15` instead of `(level + 1) × 10`

#### Bug Fixes
- Levels now properly progress (spawner no longer refills faster than pop rate)
- HUD "Bubbles left" no longer goes up from spawner — only goes up from chain children, which is intentional and visible
- LevelCompleteScreen no longer says "Level mastered!" (hard cap removed)

---

## [1.0.2] — 2026-08-29

### Added
- **In-App Purchase: Remove Ads** — one-time purchase to disable all ads (banner, interstitial, rewarded). Rewarded ad rewards grant instantly without watching.
- Google Play Billing Library 7.1.1 integration (`BillingManager` singleton)
- `adsRemoved` preference persisted via DataStore
- "Remove Ads" section in Settings screen with premium styling
- Tagged `ad-supported-v1.1` release point before IAP work

### Changed
- `LevelPlayAdManager`: gates all ad displays on `BillingManager.adsRemoved`
- `LevelPlayBanner`: hides entirely when ads are removed
- `LevelPlayAdManager.loadAndShowRewardedAd`: grants reward immediately when ads removed (no ad shown)
- `SettingsRepository`: added `adsRemoved` / `setAdsRemoved()`
- `BubblesApplication`: initializes `BillingManager` on startup

---

## [1.0.1] — 2026-08-29

### Added
- Repository documentation (architecture, setup, contributing, changelog)
- GitHub Pages website with privacy policy, about, and data deletion pages
- GitHub Actions workflow for automatic website deployment to GitHub Pages
- `.nojekyll` file to prevent Jekyll processing on GitHub Pages

### Changed
- Website source lives in `website/` directory, deployed via GitHub Actions (not branch-based)
- Floating bubbles moved from hero-only to full-page across all website pages
- Floating bubbles use `position: fixed` with radial-gradient edge fade mask

---

## [1.0.0] — 2026-08-28

### Added

#### Core App
- Bubble-popping stress buster game
- Three game modes: Adventure, Zen, Daily Challenge
- Coin economy with earn/spend mechanics
- Sound effects via SoundPool
- Haptic feedback for pop, combo, and success events

#### Luxury Design System
- "Midnight Glass" visual language
- Glass surface component with gradient, blur, and refraction
- Premium typography: Cormorant (display) + Montserrat (body)
- Spring-based motion system with reduced-motion support
- Vector icons replacing emoji (bomb, prism, ice, crown, sparkle)
- Multi-layer glass bubble rendering (6 visual layers)
- Gold accent color system with light/dark palettes
- Staggered entry animations for start screen

#### Game Features
- Boss bubbles every 10 levels (Adventure mode)
- Combo counter with spring scale animation
- Level progression with increasing difficulty
- Daily challenge with seed-based puzzles
- Pause overlay with glass modal

#### Skins & Themes
- Unlockable bubble skins (Common → Legendary)
- Unlockable background themes
- Coin-based economy for purchases

#### Data & Persistence
- DataStore-based preferences for settings
- Score persistence (high scores per mode)
- Economy persistence (coins, owned items)

#### Play Store
- Automated upload scripts (internal testing)
- Screenshot upload automation
- Release notes management
- Closed testing promotion scripts

#### Website
- GitHub Pages landing page
- Privacy policy page
- About page
- Data deletion instructions
- Floating decorative bubbles across all pages with smooth edge fade-out

---

## [0.1.0] — 2026-08-20

### Added
- Initial project setup
- Basic bubble-popping gameplay
- Jetpack Compose UI
- Hilt dependency injection
