# Winlator X7c — Test & Benchmark Results

Device: Honor X7c (Snapdragon 685 · Adreno 610 · 8 GB RAM)
Test Protocol:
- Games: **VenusBlood FRONTIER International** (main), 1 Unity DX11 game, 1 additional DX9 game
- Metrics: Avg FPS, 1% Low FPS, Time to main menu, 10-min crash-free run, End temperature (°C), Battery used (%)

| Date | Commit | Mode | Game | Config Notes | Avg FPS | 1% Low | Menu Time | 10-min Stable | Temp (°C) | Battery % |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 2026-12-14 | baseline (`dce5d3f`) | Default | VenusBlood FRONTIER International | Official 11.3 baseline (960x720, Turnip 26.2.0, DXVK 1.10.3) | — | — | — | — | — | — |

## VenusBlood FRONTIER International Step-by-Step Checklist
1. Baseline on Winlator 11.3 (`VBFI Stable`: 960x720, Turnip 26.2.0, DXVK 1.10.3, directshow=1, wmdecoder=1)
2. DX Wrapper comparison: DXVK 1.10.3 vs WineD3D vs DXVK 2.4.1
3. `dxvk.conf`: `d3d9.floatEmulation` (`Strict` -> `True` -> `Auto`) & `d3d9.maxFrameLatency` (`1` -> `2` -> `3`)
4. `VBFI.cf`: `memusage=low` -> `medium`/`high`, `bitmapheapsize=512` -> `768`/`1024`
5. Turnip comparison: 26.2.0 vs 26.0.3 vs 25.0.0 (via Contents)
6. Frame cap: 60 FPS vs 30 FPS thermals & battery
