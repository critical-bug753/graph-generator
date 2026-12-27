# Graph Generator
**A Scientific Grapher Suite by Critical Bug**

`Graph Generator` is a native Android application built with **Kotlin** and **Jetpack Compose** (Material 3).
It provides four interactive scientific modules: multi-series engineering plotting, a curve-matching
graphing game, a double-integration visualizer, and a camera/photo OCR scanner that turns numeric
tables directly into plotted points.

## Features

* **Engineering Multi-Plot** — plot up to 5 Y-series on MPAndroidChart, configure axis titles and
  series labels (preserving existing data), edit or delete points inline, overlay an ordinary
  least-squares **linear regression trendline** ($y = mx + b$, $R^2$), **save/load named datasets**
  locally, **import/share CSV** files via `FileProvider`, and export paginated A4 **PDF reports**.
* **Scan Graph Data (OCR)** — live CameraX preview (with **Freeze/Resume** frame) + **Photo Picker**
  import powered by ML Kit Text Recognition and `TableParser` (row-aligned `NaN`-safe pairing,
  handwriting fragment fusion, 3-frame stabilizer). Review/edit scanned points and send them
  straight into **Multi-Plot**.
* **Double Integration Visualizer** — define a 2D region (`a, b, g1(x), g2(x), f(x, y)`), pick from
  quick presets (`sin(x)`, `Triangle`, `Parabola`, `Semicircle`), switch between **Simpson's 1/3**,
  **Trapezoidal**, and **Midpoint** rules with configurable grid resolution (`n = 20..120`), and
  watch an animated scanning strip sweep the shaded region on a Compose `Canvas`.
* **Scientific Graphing Game** — match hidden target curves across 7 engineering levels using
  `exp4j` (`sin`, `cos`, `tan`, `sec`, `csc`, `cot`, `log`, `exp`, `sqrt`, `abs`, `pi`, `e`),
  a 5-column custom math keypad with `x` variable key, **level selector**, **hints**, persistent
  **high scores**, RMS accuracy scoring, pulsing dashed target curve, haptics, a **Match Achieved!**
  dialog, and printable PDF reports.
* **Liquid Glass Design System (Obsidian Optics & Frosted Quartz)** — live Cartesian graph-paper
  background with animated curve trails, optical translucent glass cards with diagonal specular
  rims, detached floating pill navigation dock with custom scientific icons, explicit sans/tabular
  monospace typography, and persisted dark/light toggle synced to system bar contrast.

## Tech Stack
* **Language:** Kotlin 2.0 (JVM target 11)
* **UI:** Jetpack Compose (Material 3, Navigation Compose)
* **Charts:** MPAndroidChart + custom Compose `Canvas` (Bézier smoothing)
* **Math:** `exp4j` (with custom `sec`/`csc`/`cot`)
* **OCR:** ML Kit Text Recognition + CameraX 1.4.1
* **Build:** Gradle (Kotlin DSL), AGP 8.8.0, R8 minification & resource shrinking for release (`v2.0`)

## Testing
Unit tests under `app/src/test/`:
* `MathEngineTest` — expression sampling, custom trig functions, RMS scoring (including negative-only ranges)
* `DoubleIntegrationViewModelTest` — Simpson's 1/3, Trapezoidal, Midpoint rules, error & negative-range auto-scaling
* `TableParserTest` — row-aligned `NaN` handling, Unicode dash/comma normalization, numeric gating, `Stabilizer`
* `EngineeringAnalyticsTest` — linear regression (`slope`, `intercept`, `R²`) and CSV round-trip parsing
* `ExampleUnitTest` — baseline test

## Architecture
* `MainActivity.kt` — entry point, persisted theme toggle, edge-to-edge bar contrast, navigation, splash
* `MainMenuScreen.kt` — Bento grid menu cards
* `EngineeringPlotScreen.kt` / `EngineeringViewModel.kt` / `EngineeringAnalytics.kt` / `DatasetStore.kt`
* `DoubleIntegrationScreen.kt` / `DoubleIntegrationViewModel.kt`
* `ScienceGameScreen.kt` / `GameViewModel.kt` / `GameCanvas.kt` / `GameReportExporter.kt`
* `ScanScreen.kt` / `TableParser.kt`
* `MathEngine.kt` / `GraphView.kt` / `Theme.kt` / `ThemeIcons.kt` / `DataPoint.kt`

## Getting Started
1. Clone this repository.
2. Open in **Android Studio**.
3. Sync Gradle and run on a device or emulator (camera permission requested at runtime).

---
Developed by **Critical Bug**
