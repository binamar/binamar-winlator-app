# Changelog — Winlator X7c (Unofficial Fork)

Base upstream: `brunodev85/winlator-app` v11.3 (`versionCode 34`, commit `dce5d3f6486ad36981ec0d74e780f99e5a0a4530`, LGPL-2.1).
Target device: Honor X7c (Snapdragon 685 / Adreno 610 / arm64-v8a).

## 2026-12 — Phase 0 (Baseline & CI)
- Added `.github/workflows/build.yml` for Android SDK 35 / NDK 24 / CMake 3.22.1 APK builds with fixed signing keystore support (`DEBUG_KEYSTORE_B64`).
- Added `CHANGES.md` and `docs/results.md` benchmark tracking template.
- Added ProGuard keep rules in `app/proguard-rules.pro` for all new Winlator X7c classes.
- Added unofficial fork display branding (`Winlator X7c (Unofficial)`) and LGPL-2.1 attribution (`values/strings.xml`, `values-pt/strings.xml`, `values-ru/strings.xml`, `AboutDialog.java`).

## 2026-12 — Phase 1 (Diagnostics & FPS HUD)
- Added one-tap **Toggle FPS HUD** (`Off -> Simple -> Full -> Off`) in the in-game XServer drawer menu (`res/menu/xserver_menu.xml`, `FrameRating.java`, `XServerDisplayActivity.java`).
- Added session **Performance Log** (`PerformanceLogger.java`) toggle in Settings (`SettingsFragment.java`, `settings_fragment.xml`) and in-game XServer drawer (`XServerDisplayActivity.java`), writing live FPS, `/proc/stat` CPU load, CPU clocks, battery/SoC thermal readings, Box64/DXVK/Turnip versions, and environment variables to `Download/Winlator/perf_logs/Winlator_Perf_<timestamp>.txt`.

## 2026-12 — Phase 2 (Stable & Performance Modes)
- Added `PerformanceModeHelper.java` defining `Default` (upstream behavior), `Stable` (Conservative Box64 + 30 FPS DXVK cap), and `Performance` (Aggressive Box64 dynarec flags + 60 FPS cap).
- Persisted `performanceMode` in `Container.java` and per-shortcut extras, wired into Container settings (`ContainerDetailFragment.java`, `container_detail_fragment.xml`), Shortcut settings (`ShortcutSettingsDialog.java`, `shortcut_settings_dialog.xml`), and runtime / in-game switcher (`XServerDisplayActivity.java`, `values/arrays.xml`).

## 2026-12 — Phase 3 (Per-Game Profiles & VBFI Preset)
- Added `GameProfileManager.java` and UI actions in `ShortcutSettingsDialog.java` / `shortcut_settings_dialog.xml` for `.json` export (`Download/Winlator/profiles/`) and import, plus one-tap **Start Stable**, **Start Perf**, and **VBFI Stable** presets.
- Added `profiles/vbfi.json` and `app/src/main/assets/profiles/vbfi.json` targeting **VenusBlood FRONTIER International** (960x720, Turnip 26.2.0, DXVK 1.10.3, 60 FPS cap, Conservative Box64, `directshow=1`, `wmdecoder=1`).

## 2026-12 — Phase 5 (VBFI Touch Input Controls)
- Added `VBFITouchProfileBuilder.java` and one-tap **Create VBFI Touch Layout** button (`InputControlsFragment.java`, `input_controls_fragment.xml`) generating the `VBFI (KiriKiri Z)` profile (`CLICK`, `MENU`, `LOG`, `SKIP`, `AUTO`, `Q.SAVE`, `Q.LOAD`).
