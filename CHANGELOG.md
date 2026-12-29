# Changelog — جمع‌بازی (JamBazi)

All notable milestones and release changes for **JamBazi (`com.jambazi.app`)** are documented here.

## v1.5.0 — Flagship Physical Iranian Tabletop Edition & Release Hardening (Phases 71–97)

### Highlights
- **All 24 Games Unified on the Physical Iranian Tabletop Standard:**
  - Consistent carved-walnut frames, double inlaid-brass borders, cached `drawWithCache` velvet/felt/board layers, and color-blind-safe emblems across all 24 registered games (Waves 1 & 2, closed out in Phases 69–93).
  - BiDi-isolated Persian tabular numerals (`tnum`), crisp RTL typography with zero font-padding clipping, `>= 48.dp` Material 3 touch targets on every interactive control, gated haptics & SFX, and dual-viewport adaptive parity across **`844×390dp` landscape** and **`320×470dp` compact portrait** viewports.
  - Zero regressions to game rules, physics, local audio/DSP pipelines, bot AI, confidentiality/redaction barriers, or LAN binary wire codecs.
- **Full App Shell Parity (Phases 94–95):**
  - Unified **Home Screen**, **LAN Room Lobby / Game Switcher**, and **Pass-and-Play Sealed-Dossier Privacy Handoff Curtain** (`AppShellTabletopVisuals.kt`) with sibling-scrim confirmation overlays.
  - Unified all secondary shell screens and shared setup dialogs: **Settings & Preferences**, **Create / Join LAN Room & Discovery** (including `48.dp` error banner dismiss), **Player Profile & Achievements**, **Party Stats**, and **`SoloCardGameSetupDialog`**.
  - Added dual-viewport Robolectric coverage across primary and secondary shell surfaces (`AppShellSecondaryScreensRobolectricTest`, `HomeShellRobolectricTest`, `PassAndPlayUiRobolectricTest`, `RoomLobbyQrRobolectricTest`).
- **Release Hardening & Android 13+ Polish (Phases 96–97):**
  - Added Android 13+ **monochrome Material You adaptive launcher icon** (`ic_launcher_monochrome.xml`) wired into `ic_launcher.xml` and `ic_launcher_round.xml` (`MonochromeLauncherIcon` Lint warnings `2 → 0`).
  - Hardened `proguard-rules.pro` for full R8 minification & resource shrinking (obfuscated `SourceFile` + preserved `LineNumberTable`, enum keep rules for `com.example.data.**` and `AppThemeMode`, deduplicated game subpackage rules).
  - Eliminated all **24 actionable Android Lint warnings** (`InlinedApi: 6 → 0`, `UnusedResources: 11 → 0`, `UseKtx: 7 → 0`); **0 Lint errors, 0 Kotlin compiler warnings**.
  - Verified minified unsigned release APK (`isMinifyEnabled = true`, `isShrinkResources = true`): **`~11 MB`** (`app-release-unsigned.apk`, down from `~34 MB` debug APK).
  - Verified cold-start main-thread hygiene across `MainActivity`, `JamBaziApplication`, `AppContainer` (`by lazy` DI), and `JamBaziFeedbackController` (lazy `SoundPool` loading).
- **Test Suite:** **985/985** unit & Robolectric tests passing across **195 suites** (`failures=0, errors=0, skipped=0`).

## Phase 101 — Core Performance, Audio, Concurrency & Gameplay Hardening

- **Decoupled Live Monotonic Clock:** Extracted `monotonicClockMs` out of `LiveSessionUiSnapshot` into a dedicated throttled `StateFlow<Long>` (`>= 150ms`) provided via `LocalSessionMonotonicClockMs`, stopping idle tick snapshot churn across `AppRoot` (`SessionClockDecouplingTest`).
- **Offloaded Heavy Bot Computation:** Added `OffloadedBotTask` on `Dispatchers.Default` for Chess, Kahroba, Battleship, Football, and Dots & Boxes lifecycle drivers with generation cancellation and stale-turn checks (`OffloadedBotTaskTest`).
- **Low-Latency Polyphonic `SoundPool`:** Replaced the single-thread blocking `AudioTrack` / `Thread.sleep` queue in `GameSfxSynthesizer` with cached WAV `SoundPool` (8 streams, per-cue cooldowns, safe pool-release guard; `GameSfxSynthesizerTest`).
- **Solo Rematch Navigation Fix:** Wired `effectiveRematchAction` (`onReplaySoloMatch` in solo-AI mode) across `chess`, `battleship`, `football`, `golyapooch`, `daberna`, `kahroba`, `bluff`, `trivia`, `pantomime`, `snakes_and_ladders`, `sher_yadet_nare`, and `tajer_shahr` (`LiveSessionSoloRematchRobolectricTest`).
- **Gameplay & AI Fixes:** Enforced ChaharBarg `CLASSIC_62` 50-point Soor-lock for default target `64` (leaving `COMPETITIVE_104` unlocked) and removed Hokm `MEDIUM` partner-sabotage while preserving `HARD > MEDIUM > EASY` skill separation with trump-Ace leads, 3rd-seat Ace/King control, void-opening discards, and longest-suit `MEDIUM` leads (`ChaharBargBotAndRulesTest`, `HokmBotAiTest`, `BotDifficultyDeterministicTest`, `BotDifficultyStatisticalBenchmarkTest`).
- **Async Album-Art Decoding & Docs:** Moved `SongGuessVisuals` artwork decoding off the main thread onto `Dispatchers.IO` with downsampled `inSampleSize` via `produceState`. Reconciled `README.md` and `CHANGELOG.md`.
- **Verification:** **985/985** tests passing across **195 suites** (`failures=0, errors=0, skipped=0`), **0 Lint errors** (69 non-blocking warnings), **0 Kotlin compiler warnings**.
