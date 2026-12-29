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

## Phase 102 (A/B/C) — Full 24-Game Deep Audit Hardening

- **Batch 1 — Phase 102A (`mafia`, `uno`, `spy`, `codenames`, `haft_khabis`, `mensch`):** Resolved `LEFT`/`KICKED` deadlocks and phase-transition bugs, prevented single-player skipping of Mafia morning reports, preserved transient `DISCONNECTED` state, and replaced `MEDIUM` artificial random blunders with strategic depth while preserving `HARD > MEDIUM > EASY` benchmark separation.
- **Batch 2 — Phase 102B (`bluff`, `battleship`, `football`, `kahroba`, `esm_famil`, `pantomime`):** Enforced viewer-scoped `redactedForViewer` in `SessionSnapshotBuilder` and Pass-and-Play runners, hardened `onParticipantStatusChanged` for permanent leave vs. transient disconnect, and tightened actor/host authorization and scoring rules.
- **Batch 3 — Phase 102C (`daberna`, `trivia`, `snakes_and_ladders`, `khafashi`, `yogi`, `sher_yadet_nare`, `SongAudioPlaybackManager`, `JamBaziRelayServer`):**
  - **Daberna:** Added idempotent `appliedActionIds` dedup, strict `-actor:` resolution, host authorization for config/draw commands, permanent-leave cleanup without ending matches on transient `DISCONNECTED`, and rule/codec guards.
  - **Trivia:** Excluded `LEFT`/`KICKED` from `alivePlayerIds`, redacted `currentQuestion` (`correctIndex = -1`, empty `funFact`) in `SessionSnapshotBuilder`, updated `TriviaQuestion.init` to accept the `-1` redaction sentinel, and preserved realistic bot accuracy.
  - **Snakes & Ladders:** Added `appliedActionIds` dedup, transient `DISCONNECTED` tolerance, victory `turnNumber` increment, single-penalty `FREEZE_TURN` on rolling a 6, and departed-aware competition tie ranks (`1, 1, 3`).
  - **Khafashi:** Added `appliedActionIds` dedup, permanent-leave vs. transient-disconnect handling with turn-clock reset, host/active-player guards, `ACCUSED_CANNOT_JUDGE_SELF` enforcement on mistake confirm/dismiss, and departed-aware standings.
  - **Yogi:** Added `appliedActionIds` dedup, paused pose-timer preservation on non-timeout violation dismissals, living-player/no-self-report guards, host-or-unanimous `sharedTieVotes` consensus for shared tie victory, and permanent-leave survival tier handling.
  - **Sher Yadet Nare & SongGuess Audio:** Added `redactedForViewer` (wired into `SessionSnapshotBuilder`), `appliedActionIds` dedup, permanent-leave handoff resets, no self-judge fallback in Pass-and-Play, departed-aware competition tie ranks, full `SongTrackItem.equals`/`hashCode` fields, `SongGuessGameController` non-empty pool check / safe cutoff clamping / streak reset on judge award, and `SongAudioPlaybackManager` release guards, coroutine cancellation, and `http`/`https` redirect URL validation.
  - **Relay Server Concurrency:** Fixed a `NoSuchElementException` race in `JamBaziRelayServer.stop()` when snapshotting `ConcurrentHashMap` collections concurrently with client disconnects (replaced Kotlin `toList()` with explicit iterator loops).
- **Regression Tests:** Added `Phase102CDeepAuditRegressionTest`, extended `SongGuessGameControllerTest` and `SessionSnapshotBuilderTest` redaction assertions, and updated legacy tests (`KhafashiStateMachineAndCodecTest`, `KhafashiLoopbackTcpIntegrationTest`, `YogiStateMachineAndCodecTest`, `TriviaRulesEngineTest`, `SherYadetNareLanSessionTest`) to enforce non-accused refereeing, redacted LAN payloads, and permanent-leave semantics.
- **Verification:** **1,007/1,007** tests passing across **196 suites** (`failures=0, errors=0, skipped=0`), **0 Lint errors** (69 non-blocking warnings), **0 Kotlin compiler warnings**, `:app:assembleDebug` green.

## Phase 103 (A/B) — Unified Victory Podium, Contextual Banter, Live Tabletop Lobby & Saved Tables

- **Phase 103A — Victory Podium & Contextual Social Juice:**
  - Added `UnifiedVictoryPodium`, `MatchAwardResolver`, and `ContextualBanterAndPodiumHosts` wired into `LiveSessionScreen`, `PassAndPlayHostScreen`, and compact post-match podium cards on `UnoResultsScreen`, `HokmResultsScreen`, and `ChaharBargResultsScreen`.
  - Added `ContextualQuickPhraseCatalog` chips inside `SessionChatAndReactionsSheet`, `BotReactionTrigger`, and `LocalTabletopBanterBubble` while respecting `LocalTabletopAnimationsEnabled` and `GamePacingConfig.instantForTests = true`.
  - Tests: `MatchAwardResolverTest`, `ContextualQuickPhraseCatalogTest`, `UnifiedVictoryPodiumRobolectricTest` (**1,015/1,015** tests passing across **199 suites**).
- **Phase 103B — Live Tabletop Lobby & One-Tap Saved Tables (`میزهای آماده من`):**
  - Added `SavedTablePreset`, `SavedTablePlayMode`, and `SavedTableSummaryBuilder` (24-game Persian rule chips + 3 curated starter templates) stored atop the existing `GameConfigPresetRepository` / `SavedGameConfigPreset` layer via reserved entry keys (`__table_mode`, `__table_players`, `__table_bots`, `__table_difficulty`) with **zero Room DB schema migration**.
  - Added `observeAllPresets()` query to `SavedGameConfigPresetDao` and `RoomGameConfigPresetRepository` (plus default method on `GameConfigPresetRepository`).
  - Upgraded `RoomLobbyScreen` with carved-walnut/brass `LobbyActiveGameSpotlightCard`, collapsible `LobbySavedTablesStrip`, and adaptive 2-column tabletop seats (`LobbyOccupiedSeatCard`, dashed QR-invite `LobbyEmptySeatCard`, and `LobbyOverflowSeatCard`), preserving all existing `testTag`s and single-instance `"تأیید‌شده SAS"` badge semantics.
  - Added `SavedTablesHomeSection` on `HomeScreen` (horizontal saved-table cards when populated; compact 1-row starter template strip when empty) and optional `ذخیره این میز در میزهای آماده` action across the 5 flagship solo setup dialogs (`SoloCardGameSetupDialog`, `SoloHokmSetupDialog`, `SoloMenschSetupDialog`, `SoloTajerShahrSetupDialog`, `SoloChessSetupDialog`).
  - Updated `HomeShellRobolectricTest` to re-measure `hokm` bounds in the same scroll frame as `chahar_barg` after adding `saved_tables`.
  - Tests: Added `SavedTablePresetTest` and `LobbyAndSavedTablesRobolectricTest`.
- **Verification:** **1,023/1,023** tests passing across **201 suites** (`failures=0, errors=0, skipped=0`), **0 Lint errors** (69 non-blocking warnings), **0 Kotlin compiler warnings**, `:app:assembleDebug` green.
