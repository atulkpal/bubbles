# Authoritative Agent Context & Handover (`AGENTS.md`)

Welcome, Agent! This document is your single source of truth for understanding the **Bubbles** project from Ashwath AI. Reading this file gives you full context of the project architecture, features, current progress, and next steps without needing to sift through thousands of lines of code.

---

## 1. Project High-Level Overview

**Hushpop** (formerly "Bubbles"; package unchanged) is a calm soap-bubble toy for stress relief: real-looking iridescent bubbles that pop on touch, hold-to-blow, a guided Breathe mode, a Soap Shelf collection, and an optional 20-level Challenge. Relaunched on 2026-11-24 — see `docs/RELAUNCH_SPEC.md` (approved) and `docs/audit-2026-11-24/00-SUMMARY.md`.

> **Relaunch note (2026-11-24):** the "Midnight Glass" gold/serif identity described in older sections below is superseded. New UI uses the **Soap** tokens in `ui/theme/soap/SoapTokens.kt` and the night-room palette; legacy `Luxury*` gold tokens were re-pointed to lilac/lamp colours. The game runs in density-independent **world units** (`WorldScale`), Float is home, and growth is organic only (no paid UA).

*   **Key Philosophy:** A relaxing yet engaging bubble-popper with realistic game mechanics, a complete economy system (coins, skins, themes), and a luxury aesthetic inspired by Apple/Google design language.
*   **Company & Brand:** Developed by **Ashwath AI** (Package ID: `com.ashwathai.bubbles`).
*   **Aesthetic Theme:** Premium **"Midnight Glass"** — liquid glass surfaces, gold accents (#A16207 / #F0B429), Cormorant serif + Montserrat sans typography, spring physics on all interactions.

---

## 2. Directory Structure & Key Code Entry Points

```
├── AGENTS.md                                # This authoritative instruction file
├── README.md                                # Project overview and quick start
├── LUXURY_DESIGN_PLAN.md                    # Detailed design system specification
├── docs/                                    # Repository documentation
│   ├── architecture.md                      # Tech stack, design patterns, data flow
│   ├── setup.md                             # Development environment setup guide
│   ├── contributing.md                      # Contribution guidelines
│   └── changelog.md                         # Version history
├── .github/workflows/
│   └── deploy-website.yml               # GitHub Actions: auto-deploy website to Pages
├── website/                                 # Website source (privacy, about, data deletion) — live on GitHub Pages
│   ├── index.html
│   ├── about.html
│   ├── privacy.html
│   ├── data-deletion.html
│   └── style.css
├── scripts/                                 # Play Store automation
│   ├── upload-to-internal-testing.mjs       # AAB upload to internal testing
│   ├── upload-screenshots.mjs               # Listing screenshot upload
│   ├── promote-to-closed-testing.mjs        # Promote from internal to closed testing
│   ├── update-play-listing.mjs              # Update store listing
│   └── update-release-notes.mjs             # Update release notes
├── play-listing-assets/                     # Phone mockup screenshots for Play Store
├── skills/                                  # Agent skills (reusable instruction sets)
│   ├── spec-driven-development/
│   ├── incremental-implementation/
│   ├── test-driven-development/
│   ├── debugging-and-error-recovery/
│   ├── code-review-and-quality/
│   ├── frontend-ui-engineering/
│   └── ... (24 skills total)
├── app/                                     # Android Application Module
│   ├── src/main/java/com/ashwathai/bubbles/
│   │   ├── BubblesApplication.kt           # Application entry (LevelPlay SDK init)
│   │   ├── MainActivity.kt                 # Single activity host (all Compose screens)
│   │   ├── data/
│   │   │   ├── local/
│   │   │   │   ├── ScoreRepositoryImpl.kt   # High scores via DataStore
│   │   │   │   ├── EconomyRepositoryImpl.kt # Coins, skins, themes persistence
│   │   │   │   └── SettingsRepositoryImpl.kt# Sound, haptics, reduced-motion prefs
│   │   │   └── sound/
│   │   │       └── SoundManager.kt          # SoundPool-based sound effects + haptics
│   │   ├── di/
│   │   │   └── AppModule.kt                 # Manual dependency injection (factory pattern)
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   └── GameModels.kt            # All data classes (Bubble, GameState, etc.)
│   │   │   ├── repository/
│   │   │   │   ├── ScoreRepository.kt       # Score persistence interface
│   │   │   │   ├── EconomyRepository.kt     # Economy persistence interface
│   │   │   │   └── SettingsRepository.kt    # Settings persistence interface
│   │   │   └── usecase/
│   │   │       └── GameUseCases.kt          # All use cases (spawn, update, tap, etc.)
│   │   └── ui/
│   │       ├── game/
│   │       │   └── GameViewModel.kt         # Main game logic + state management
│   │       └── theme/
│   │           ├── Theme.kt                 # Material 3 theme
│   │           └── luxury/                  # Premium design system
│   │               ├── LuxuryTokens.kt      # Colors, spacing, radius, glass opacities
│   │               ├── LuxuryTypography.kt  # Cormorant + Montserrat text styles
│   │               ├── LuxuryMotion.kt      # Spring presets, duration constants
│   │               ├── LuxuryIcons.kt       # Vector Path icons (bomb, prism, ice, crown, magnet, chaos, ghost)
│   │               ├── LuxuryComponents.kt  # Buttons, toggles, stats, timer ring
│   │               └── GlassSurface.kt      # Core glass card component
```

---

## 3. What Has Been Done

### Core App (v1.0)
1. **Bubble-Popping Game Engine:** Full game loop with spawn, update, tap detection, collision, and pop mechanics.
2. **Three Game Modes:** Adventure (timed, level-based), Zen (endless), Daily Challenge (seed-based).
3. **Economy System:** Coin earning, skin/theme unlocking, power-up upgrades, prestige system.
4. **Sound & Haptics:** SoundPool-based effects (13 distinct CC0 clips: pop x3, big pop, crack, split, power-up, combo, coin, click, level-up, game over, boss) + ambient BGM (`MusicManager`, dual-MediaPlayer, 1.5s crossfade, adventure/zen loops) + SFX/music volume sliders (defaults 1.0 / 0.35, DataStore-persisted) + distinct vibration patterns.
5. **Persistence:** DataStore-based for scores, economy, and settings.

### Luxury Design System
6. **"Midnight Glass" Visual Language:** Glass surfaces with gradient fills, hairline borders, blur effects.
7. **Typography:** Cormorant (serif display) + Montserrat (sans body) loaded from Google Fonts.
8. **Motion:** Spring physics on all interactions, staggered entry animations, reduced-motion support.
9. **Vector Icons:** Bomb, prism, ice crystal, crown, sparkle drawn via Path in `drawBubble()`. UI uses `LuxuryIcons` ImageVectors (Coin, Pause, Lotus, Timer, etc.).
10. **Multi-Layer Bubble Rendering:** 6-layer glass effect (refraction, gradient, lens, specular, highlight, icon).
11. **Gold Accent System:** Consistent gold palette across light/dark themes.

### Screens
12. **Start Screen:** Animated breathing logo, glass mode cards, coin pill, staggered entry, "CONTINUE · LEVEL N" + "SELECT LEVEL" expander (cleared levels + next playable).
13. **Game Screen:** Continuous glass HUD strip (score, timer ring, best, level, coins), luxury combo counter.
14. **Pause Overlay:** Glass modal with blurred backdrop.
15. **Level Complete / Game Over:** Gold celebration, elegant serif typography. Level clear = achievement choreography: spring card entrance, 3-star rating from remaining time (≥50% ★★★, ≥25% ★★, else ★ — `starsForTimeFraction`), score count-up, gold "LEVEL N UNLOCKED" chip.
16. **Settings Screen:** Sectioned glass cards, premium toggles, skin/theme selectors, About section (version, Ashwath AI credit, website links: About / Privacy / Data Deletion).

### Play Store & Web
17. **Play Store Scripts:** Automated upload, screenshot management, closed testing promotion.
18. **Website:** Landing page, privacy policy, about, data deletion — source in `website/`, deployed via `.github/workflows/deploy-website.yml` to GitHub Pages at **`https://bubbles.ashwathai.online/`** (custom domain since 2026-11-24: Cloudflare CNAME `bubbles` → `atulkpal.github.io`, DNS only; old github.io URL redirects). **Note (2026-09-08):** repo visibility was flipped private→public, which unpublished Pages once; it was re-enabled via API (`build_type: workflow`) and redeployed — if the site ever 404s again, re-run that Pages API call + `gh workflow run deploy-website.yml`. Floating decorative bubbles across all pages with `position: fixed` and radial-gradient edge fade mask.
19. **Repository Documentation:** Architecture, setup guide, contributing guidelines, changelog.

---

## 4. What Needs To Be Done (Backlog)

### High Priority
- [x] **Settings Screen Polish:** (2026-09-12) Settings extracted to `ui/settings/SettingsScreen.kt`; upgrade cost glass pills with next-level effect values; skin/theme gold selection ring + check chip + press spring; duplicate close button removed; consistent spacing.
- [x] **Release Signing:** Generate proper release keystore (current `release-key.jks` is a placeholder).
- [x] **ProGuard Rules:** (2026-09-12) Verified — release build passes and the minified APK runs on a Pixel emulator with zero crashes. Broad app keep rule covers DataStore/Compose; kotlinx-serialization rules vestigial (no `@Serializable` usage).
- [x] **Ad Integration:** ironSource LevelPlay banner ads are live. Add rewarded + interstitial ads for monetization.
- [x] **In-App Purchase: Remove Ads** — Google Play Billing 7.1.1 integration, BillingManager singleton, `adsRemoved` persistence, ad gating in LevelPlayAdManager + banner, "Remove Ads" UI in Settings.
- [x] **Play Store Listing:** Finalize store description, screenshots, and feature graphic.

### Medium Priority
- [x] **Unit Tests:** Cover GameUseCases, repositories, and GameViewModel logic. (`CheckLevelCompleteUseCaseTest`, `EconomyConfigTest`, `AchievementEngineTest`, `EconomyRepositoryImplAchievementsTest`, `SpawnBalanceTest`, `StarsForTimeFractionTest`, `CanSpawnBubbleUseCaseTest`)
- [x] **UI Tests:** (2026-09-12) `SettingsScreenUiTest` — 8 Compose tests on Settings flows (sections, achievements, upgrade pill, theme select, toggles, close, premium gating). Full start→pop→complete game-flow tests still open.
- [x] **Performance Profiling:** (2026-09-12) Emulator baseline: cold start 2.45s, zero crashes, PSS ~138MB (software GPU — pessimistic). Known optimization: `updateGame()` per-frame collection rebuilds. On-device profiling still recommended.
- [x] **Accessibility:** (2026-09-12) Basic pass — content descriptions on interactive controls, toggle-row touch targets ≥48dp, contrast fixes. Full TalkBack navigation audit still open.
- [ ] **Localization:** Hindi + English string resources. (SKIPPED by product decision 2026-09-12 — English-only hardcoded strings stay for now)

### Hushpop relaunch (2026-11-24, branch `feature/relaunch-hushpop`)
- [x] Step 1: world units (same game on every screen), pop on touch-down, topmost hit + touch slop
- [x] Step 2: soap bubble renderer + Soap night-room tokens
- [x] Step 3: Float as home, hold-to-blow, generated soft pops / blow / rain ambience
- [x] Step 4: Soap Shelf (jar, 7 soaps, soap of the day, kind streak, coin head start)
- [x] Step 5: Breathe mode (1/3/5 min)
- [x] Step 6: cuts (levels 21–100, 4 broken specials, prestige, upgrades, skins/themes, daily entry), rename, ad-free first 3 sessions, Supporter Pack + Moonlit Pearl, rewarded +50 drops
- [x] Step 7: icon, store screenshots, listing text, privacy/website text, QA pass, release build `releases/hushpop-v1.3-code4.aab`
- [ ] Owner: upload key reset decision, trademark check for "Hushpop", Play Console listing + in-app product rename/price, push website, upload build

### Hushpop 1.4 (2026-12-10, branch `feature/hushpop-1.4`, spec `docs/V1.4_SPEC.md`)
- [x] Ad privacy consent (EEA/UK/CH ask once; Settings > Privacy toggle for all) — `AdConsent.kt`, `LevelPlayAdManager`, `ui/consent/`
- [x] Hindi in-app (`values-hi`, generated by `tools/strings/make_strings.py`; `StringsParityTest` keeps both in step)
- [x] Dead Daily/Prestige/skins code + old result screens removed (`ui/result/ResultScreens.kt`)
- [x] Bugs B5 (load race), B15 (game-time clock), B27 (edge spawn); TalkBack switches
- [x] QA on emulator, low-end check, release build `releases/hushpop-v1.4.0-code7.aab` — `docs/qa-1.4/QA-NOTES.md`
- [x] Sent to Play internal + production 2026-12-10 (owner: "Go do it"), edit 08362496717410682281, `scripts/release_1_4.py`; merged to master, privacy/data-deletion pages live
- QA tip: debug builds only, `adb shell setprop debug.hushpop.country FR` shows the EU consent flow

### Hushpop 1.5 music (2026-12-11, branch `feature/hushpop-1.5-music`, spec `docs/V1.5_SPEC.md`)
- [x] Music picker in Settings (9 tracks: 3 code-made + 6 CC BY songs, owner-approved 11 Dec), remembered, previews on tap; rain bed removed
- [x] Bubbles on the beat in Float (`MusicBeats`, audible-track clock); Breathe plays Calm; CC BY credits in About; Hindi
- [x] Emulator QA + 23/23 UI tests — `docs/qa-1.5/QA-NOTES.md`
- [x] 1.5.0 (code 8) approved by owner 11 Dec; release-build QA passed; sent to Play internal + production 11 Dec 2026, **live 11 Dec** (edit 08493490524243649480, `scripts/release_1_5.py`) with store sound line + size 19 MB in all 11 listings
- Debug QA: `adb logcat -s HushpopMusic` shows each track switch; capture mode `--es music SONG_MONOTONY` logs BEAT events
- [x] Reel v2 English + Hindi (`tools/video/make_reel_v2.py`, `--lang hi`) owner-approved 11 Dec, posted on @ashwathai by socials 11 Dec 20:30; 1.5.0 live on Play 11 Dec; Data safety deletion URL confirmed live
- [ ] **Next, owner said YES via PA 11 Dec (make the videos first; a board meeting PA+socials+SEO+HOME+bubbles then decides how to run them; tell PA "videos ready"; uploads need the owner's own words here; Play promo → AshwathAI YouTube unlisted; never @atul.makes):** debug "director mode" that plays a scripted scene (bubble types, positions, paths, pop times, boss hits) in the real renderer → new 16:9 Play Store promo for 1.5 (the current one has rain, no music/beat) → 3 pilot trailers (boss fight, special-bubble chain, calm) → ~30 daily trailers EN+HI, socials plans the calendar. Rule: scripted, but only features the game really has
  - [x] Built 11 Dec: debug director mode (`ui/game/Director.kt`, `docs/DIRECTOR_MODE.md`, `DirectorTest`), `make_short.py --script`, `tools/video/make_trailer.py`, `tools/video/make_store_promo.py`; store promo `promo-video/hushpop-promo-1.5-16x9.mp4` + pilots in `play-listing-assets/hushpop/trailers/` (README). Store promo LIVE 12 Dec (owner yes): YouTube unlisted https://youtu.be/ovEsNtnxnzQ, Play video on all 11 listings (edit 13108342357628725995). Pilots await the board meeting (Mon 14 Dec 15:00)
  - [x] Game bug: pop words ("Boss down! +N") ran off the screen edge. Fixed 12 Dec on feature/director-mode (`popWordLeft` clamp, `PopWordLeftTest`; checked on emulator; 23/23 UI tests). Ships in the next app update (version bump needs the owner)

### Low Priority / Future
- [x] **New Bubble Types:** Magnet, Ticking Bomb, Chaos, Ghost — 4 new special types with unique mechanics.
- [x] **Procedural Level Generation:** `generateProceduralLevel()` scales levels 21–100 with wind, gravity, boss frequency, escalating difficulty.
- [x] **Milestone Rewards:** 25 + (level-1)×10 coins at each level-up, shown on LevelCompleteScreen.
- [x] **Interstitial Ads Between Levels:** Every 3rd level (1–10), every 2nd (11–20), every level (21+).
- [x] **Coin-Based Continue:** 50 coins → +15s on Game Over, no ad required.
- [ ] **Leaderboards:** Global and friend-based score competition.
- [x] **Achievements:** (2026-09-12) 12 local milestone badges, pure `AchievementEngine`, DataStore-persisted, 25-coin rewards, gold unlock chip, Settings section. No leaderboards/network by design.
- [ ] **KMP Migration:** CUT (2026-09-12) — conflicts with keeping the game simple.
- [ ] **Time-Travel Mode:** CUT (2026-09-12) — conflicts with keeping the game simple.
- [ ] **Leaderboards:** CUT (2026-09-12) — keeping the game simple; local Achievements fill the recognition niche.

---

## 5. Architectural & Implementation Strategy

### Clean Architecture + MVVM

```
User Interaction
       ↓
   Compose UI ← observes → GameViewModel (mutableStateOf)
       ↓                         ↓
  Recomposition            UseCases (SpawnBubbles, HandleTap, etc.)
                             ↓
                       Repositories (interfaces in domain/)
                             ↓
                    DataStore (implementations in data/local/)
```

- **State** flows up via `mutableStateOf` in ViewModel (observed by Compose)
- **Events** flow down via ViewModel methods
- **Persistence** via DataStore Preferences
- **DI** via manual `AppModule` object (factory pattern, NOT Hilt)
- **Ads** via ironSource LevelPlay (banner ads only, wired in `BubblesApplication`)

### Design System Architecture

All UI components MUST use the luxury design system:

| Concern | Source |
|---------|--------|
| Colors | `SoapTokens.kt` (relaunch) / `LuxuryTokens.kt` (legacy screens) — never hardcode |
| Typography | `LuxuryTypography.kt` — Cormorant + Montserrat |
| Spacing/Radius | `LuxuryTokens.kt` — spacing scale, radius scale |
| Motion | `LuxuryMotion.kt` — spring presets, durations |
| Cards | `GlassSurface.kt` — not plain `Surface` |
| Icons | `LuxuryIcons.kt` — vector paths, not emoji |
| Haptics | `SoundManager.kt` — distinct patterns |

---

## 6. Authoritative Document Iteration Process

> **Agent Workflow:** Before starting any task, agents MUST read [`agent-skills.md`](./agent-skills.md) and invoke the appropriate skill from [`skills/`](./skills/).

To maintain continuous alignment and prevent code-spec drift, all agents and developers must adhere to the following iteration loop:

```
  ┌─────────────────────────┐      ┌─────────────────────────┐      ┌─────────────────────────┐      ┌─────────────────────────┐
  │  Step 1: Select Branch  │ ───> │  Step 2: Update Spec    │ ───> │  Step 3: User Approval  │ ───> │  Step 4: Implement Code │
  │ Checkout feature/fix    │      │ Edit LUXURY_DESIGN_PLAN │      │ Confirm plan in chat    │      │ Write Kotlin & Tests    │
  └─────────────────────────┘      └─────────────────────────┘      └─────────────────────────┘      └─────────────────────────┘
```

0.  **Branch Discipline:** You MUST work on the correct branch based on the task type:
    *   **`master` branch**: Stable production code. All PRs merge here.
    *   **`feature/*` branches**: New features (e.g., `feature/leaderboards`).
    *   **`fix/*` branches**: Bug fixes (e.g., `fix/combo-reset`).
    *   **NEVER** implement features directly on `master` without a branch.
1.  **Spec-First Modification:** Before implementing a new feature or modifying existing interfaces, update `LUXURY_DESIGN_PLAN.md` or `docs/architecture.md` with the proposed design.
2.  **Review & Handshake:** Present the spec changes to the user for feedback.
3.  **Surgical Execution:** Once agreed, implement the feature, write corresponding unit/integration tests, and mark the task as complete (`[x]`) in `AGENTS.md`.
4.  **Mandatory Testing Rule:** Always add or update corresponding unit tests whenever new functionality is implemented or modified.
5.  **Background Tasks Rule:** Infinite loops or periodic background tasks must NEVER be placed in a `ViewModel`'s `init` block. Move these to explicit functions called by the Activity.
6.  **Versioning & Release Policy:** NEVER automatically bump version codes or numbers in `app/build.gradle.kts`. Always ask the user for explicit approval before performing a version bump.
7.  **No Dead-Ends:** Never add non-functional UI placeholders. Every visual affordance must connect to an active feature or remain omitted.
8.  **Design System Compliance:** Every new UI component MUST use `LuxuryTokens`, `GlassSurface`, `LuxuryTypography`, and `LuxuryMotion`. No hardcoded colors, fonts, or animations.

---

## 7. Build & Release Policy

1.  **Build Command:** `./gradlew assembleDebug` (debug) or `./gradlew assembleRelease` (release).
2.  **Signing:** Release builds require `app/release-key.jks` with proper credentials in `app/build.gradle.kts`.
3.  **ProGuard:** Enabled for release (`isMinifyEnabled = true`, `isShrinkResources = true`).
4.  **Play Store Upload:** Use `scripts/upload-to-internal-testing.mjs` for AAB upload.
5.  **Versioning Discipline:** Never automatically bump version codes without explicit user approval.
6.  **Archive Builds:** Move artifacts from `app/build/outputs/` to root `releases/` folder before new builds.

---

## 8. Rejected Implementations (Historical Reference)

> **DO NOT USE** — The following implementations were attempted but rejected. Preserved for reference only.

- **Level completion = board empty (`bubbles.isEmpty()`)** — REJECTED 2026-09-08. Every level starts with an empty board (bubbles spawn on a timer), so the first game-loop frame triggered instant completion, chaining endlessly through levels with no gameplay. Correct rule: level completes only when every assigned bubble (`maxBubbles`) has spawned AND the board is clear.
- **Spawn gate = board occupancy (`bubbles.size < maxBubbles`)** — REJECTED 2026-09-08. Pairing the new completion rule with a board-occupancy spawn gate makes every level uncompletable: each pop frees a slot, the level refills itself, and the board never empties after the spawn budget is spent (level 3, the first boss level, exposed it). Correct rule: Adventure spawns against the fixed level budget via `CanSpawnBubbleUseCase` (`bubblesSpawnedSoFar < maxBubbles`, board cap still applied); Zen/Daily refill endlessly up to the board cap.

---

## 9. Key Configuration Values

| Config | Value | Location |
|--------|-------|----------|
| Package ID | `com.ashwathai.bubbles` | `app/build.gradle.kts` |
| Min SDK | 26 (Android 8.0) | `app/build.gradle.kts` |
| Target SDK | 36 | `app/build.gradle.kts` |
| Compile SDK | 36 | `app/build.gradle.kts` |
| Kotlin | 2.0.20 | `settings.gradle.kts` |
| Compose BOM | Managed | `gradle/libs.versions.toml` |
| Hilt | 2.52 (classpath only, not used — manual DI via AppModule) | `build.gradle.kts` |
| Ad SDK | ironSource LevelPlay (banners only) | `gradle/libs.versions.toml` |
| Version | 1.5.0 (versionCode 8) — approved by owner 2026-12-11; sent to Play 2026-12-11, replacing 1.4.0 (code 7) which was still in review · store title "Hushpop: Bubble Pop & Relax" | `app/build.gradle.kts` + `APP_VERSION` in `MainActivity.kt` |
