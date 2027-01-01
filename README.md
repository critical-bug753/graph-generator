# Grapher
**A Scientific Grapher Suite by Critical Bug**

`Grapher` is a native Android application built with **Kotlin** and **Jetpack Compose** (Material 3) with real **PrismalAGSL** liquid-glass optical refraction.
It provides four interactive scientific modules: multi-series engineering plotting, a curve-matching graphing game with sandbox mode, a double-integration visualizer, and a camera/photo OCR scanner that turns multi-column numeric tables directly into plotted points.

## Features

* **Command Canvas Home** — full-screen liquid-glass launchpad with a live **Multi-Plot Studio** hero preview (shows your active dataset + best-fit curve, or a continuously looping multi-series demo), animated mini-previews for **Visualizer**, **Graph Match**, and **Scan Table OCR**, a conditional resume capsule (only when an active plot or saved dataset exists), and one-tap **Quick Start** chips (`Sample Plot`, `Sandbox`, `2D Integral`, `Signal Pack`, `Photo OCR`). All ambient animations share a single strictly periodic `2π` clock for seamless looping with zero jumps or resets.
* **Engineering Multi-Plot** — plot up to 5 Y-series on MPAndroidChart, configure axis titles and series labels (preserving existing data), edit or delete points inline, overlay **Linear**, **Quadratic**, **Exponential**, or **Power** curve fits with an **Auto Best-Fit** ($R^2$) selector, add a **Theory vs. Experiment** equation overlay ($y = f(x)$ via `MathEngine`), **save/load named datasets** locally, **import/share CSV** files via `FileProvider`, and export white-paper A4 vector **PDF reports**.
* **Scan Table OCR** — live CameraX preview with **live OCR bounding-box overlays** (before freezing), **Freeze/Resume**, torch toggle, and **Photo Picker** import powered by ML Kit Text Recognition and `TableParser` (row-aligned `NaN`-safe pairing, multi-column up to 5 Y-series, handwriting fragment fusion, 3-frame stabilizer). Review/edit scanned points and send them straight into **Multi-Plot**.
* **Double Integration Visualizer** — define a 2D region with interactive **`dy dx` ⇄ `dx dy`** order toggle, pick from quick presets (`sin(x)`, `Triangle`, `Parabola`, `Semicircle`, `x = y²`), switch between **Simpson's 1/3**, **Trapezoidal**, and **Midpoint** rules with configurable grid resolution (`n = 20..120`), view a **side-by-side method comparison card**, watch an animated scanning strip sweep the shaded region on a Compose `Canvas`, and share vector A4 **PDF reports**.
* **Graph Match (Scientific Graphing Game)** — **15 curated levels** across 3 packs (**Core**, **Signals**, **Calculus**), plus **Sandbox / Free-Play** mode and an optional debounced **Live Preview** toggle. Uses `exp4j` (`sin`, `cos`, `tan`, `sec`, `csc`, `cot`, `log`, `exp`, `sqrt`, `abs`, `pi`, `e`), a 5-column liquid-glass keypad with `x` key, **hints**, persistent **high scores**, RMS accuracy scoring, pulsing dashed target curve, haptics, in-window glass **Match Achieved!** popup, and white-paper PDF reports.
* **Liquid Glass Design System (Obsidian Optics & Frosted Quartz)** — real `PrismalAGSL:v1.0.8` refraction (API 31+) with fast box-blur fallback (API 25–30), bundled variable **Plus Jakarta Sans** and **JetBrains Mono** fonts (explicit 400–700 weight axes), adaptive sine-wave launcher icon, detached floating glass pill nav dock (label shown on selected tab only), subtle animated Cartesian background, in-window `GlassDialogOverlay` popups, tactile `GlassPressSurface` ripples, and persisted dark/light toggle synced to system bar contrast.

## Tech Stack
* **Language:** Kotlin `2.4.20` (Java 17)
* **UI:** Jetpack Compose BOM `2026.06.01` (Material 3, Navigation Compose) + `PrismalAGSL:v1.0.8`
* **Typography:** Bundled variable `Plus Jakarta Sans` & `JetBrains Mono` (`res/font/`)
* **Charts:** MPAndroidChart + custom Compose `Canvas` (Bézier smoothing)
* **Math:** `exp4j` (with custom `sec`/`csc`/`cot`)
* **OCR:** ML Kit Text Recognition + CameraX
* **Build & CI:** Gradle `9.5.0`, AGP `9.3.1`, `compileSdk 37`, `minSdk 25`, R8 minification & resource shrinking for release (`v2.0`, ~3.4 MB APK), GitHub Actions CI (`.github/workflows/ci.yml`)

## Testing
Unit tests under `app/src/test/` (**33 tests passing**):
* `MathEngineTest` — expression sampling, custom trig functions, RMS scoring (including negative-only ranges)
* `DoubleIntegrationViewModelTest` — Simpson's 1/3, Trapezoidal, Midpoint rules, `dx dy` order, method comparison, error & negative-range auto-scaling
* `TableParserTest` — row-aligned `NaN` handling, multi-column `toEngineeringPayload()`, Unicode dash/comma normalization, numeric gating, `Stabilizer`
* `EngineeringAnalyticsTest` — Linear, Quadratic, Exponential, Power regression, `bestFit()` selector, and CSV round-trip parsing
* `GameLevelsTest` — verifies all 15 level equations across all 3 packs parse and sample finitely
* `ExampleUnitTest` — baseline test

## Architecture
* `MainActivity.kt` — entry point, persisted theme toggle, edge-to-edge bar contrast, navigation, splash
* `MainMenuScreen.kt` — full-screen Command Canvas with seamless periodic live previews & Quick Start strip
* `GlassPrimitives.kt` / `GlassDialogs.kt` / `GlassNavDock.kt` / `MathGraphBackground.kt` — split Liquid Glass design system
* `EngineeringPlotScreen.kt` / `EngineeringViewModel.kt` / `EngineeringAnalytics.kt` / `DatasetStore.kt`
* `DoubleIntegrationScreen.kt` / `DoubleIntegrationViewModel.kt`
* `ScienceGameScreen.kt` / `GameViewModel.kt` / `GameCanvas.kt` / `GameReportExporter.kt`
* `ScanScreen.kt` / `TableParser.kt`
* `PdfReportExporter.kt` — white-paper A4 vector PDF export (Multi-Plot & Double Integration)
* `MathEngine.kt` / `GraphView.kt` / `Theme.kt` / `ThemeIcons.kt` / `DataPoint.kt`

## Getting Started
1. Clone this repository.
2. Open in **Android Studio**.
3. Sync Gradle and run on a device or emulator (camera permission requested at runtime).

---
Developed by **Critical Bug**
