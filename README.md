# Grapher
**A Scientific Grapher Suite by Critical Bug**

`Grapher` is a native Android application built with **Kotlin** and **Jetpack Compose** (Material 3) with real **PrismalAGSL** liquid-glass optical refraction.
It provides four interactive scientific modules: multi-series engineering plotting, a curve-matching graphing game with multi-curve sandbox mode, a 2D/3D double-integration visualizer, and a camera/photo OCR scanner that turns multi-column numeric tables directly into plotted points.

## Features

* **Command Canvas Home** — full-screen liquid-glass launchpad with a live **Multi-Plot Studio** hero preview (shows your active dataset + best-fit curve, or a continuously looping multi-series demo), seamless `2π`-periodic animated mini-previews, conditional resume capsule, one-tap **Quick Start** chips (`Sample Plot`, `Sandbox`, `2D Integral`, `Signal Pack`, `Photo OCR`), **About / Formula Help** sheet (`?`), and Android **App Shortcuts** (`Multi-Plot`, `Scan Table`, `Sandbox`).
* **Engineering Multi-Plot** — plot up to 5 Y-series on MPAndroidChart with **tap crosshair readout** (`(x, y)` and residual `Δy`), **per-series curve fitting**, **Linear / Quadratic / Polynomial (degree 2–5) / Exponential / Power** fits with **Auto Best-Fit** ($R^2$), **Residual Plot** toggle (`y − ŷ`), **Log Y** semi-log axis scaling, **Theory vs. Experiment** equation overlay ($y = f(x)$ via `MathEngine`), **named dataset storage with tags, timestamps, search & JSON Backup/Restore**, **import/share CSV**, and white-paper A4 vector **PDF reports**.
* **Scan Table OCR** — live CameraX preview with **live OCR cell bounding-box overlays**, **Freeze/Resume**, torch toggle, and **Photo Picker** import powered by ML Kit Text Recognition and `TableParser` (row-aligned `NaN`-safe pairing, multi-column up to 5 Y-series, handwriting fragment fusion, 3-frame stabilizer). Edit **every detected Y-column inline**, share **CSV** straight from Scan, or send straight into **Multi-Plot**.
* **Double Integration Visualizer** — switch between **`2D` Region** (with animated strip & `dy dx` ⇄ `dx dy` order toggle), **interactive drag-to-orbit `3D Surface` mesh** (`z = f(x, y)`), and **error `Convergence` chart** (`n = 6..80`). Includes presets (`sin(x)`, `Triangle`, `Parabola`, `Semicircle`, `x = y²`), **Simpson's 1/3**, **Trapezoidal**, and **Midpoint** rules with side-by-side comparison card, and white-paper A4 vector **PDF reports**.
* **Graph Match** — **15 curated levels** across 3 packs (**Core**, **Signals**, **Calculus**), plus **Sandbox Pro** with editable `xMin`/`xMax` domain and **multi-curve plotting (`f₁`, `f₂`, `f₃`)**, **touch crosshair `(x, y)` inspector**, optional debounced **Live Preview**, 5-column liquid-glass keypad with `x`, hints, persistent high scores, RMS accuracy scoring, haptics, and vector PDF reports.
* **Liquid Glass Design System (Obsidian Optics & Frosted Quartz)** — real `PrismalAGSL:v1.0.8` refraction (API 31+) with fast box-blur fallback (API 25–30), bundled variable **Plus Jakarta Sans** & **JetBrains Mono** fonts (400–700 weight axes), adaptive sine-wave launcher icon, detached floating glass pill nav dock, in-window `GlassDialogOverlay` popups, tactile `GlassPressSurface` ripples, and persisted dark/light toggle synced to system bar contrast.

## Tech Stack
* **Language:** Kotlin `2.4.20` (Java 17)
* **UI:** Jetpack Compose BOM `2026.06.01` (Material 3, Navigation Compose) + `PrismalAGSL:v1.0.8`
* **Typography:** Bundled variable `Plus Jakarta Sans` & `JetBrains Mono` (`res/font/`)
* **Charts:** MPAndroidChart + custom Compose `Canvas` (2D curves, 3D surface mesh, convergence plot)
* **Math:** `exp4j` (with custom `sec`/`csc`/`cot`)
* **OCR:** ML Kit Text Recognition + CameraX
* **Build & CI:** Gradle `9.5.0`, AGP `9.3.1`, `compileSdk 37`, `minSdk 25`, R8 minification & resource shrinking (`v2.0`, ~3.4 MB APK), GitHub Actions CI (`ci.yml` + tag-triggered `release.yml`)

## Testing
Unit tests under `app/src/test/`:
* `MathEngineTest` — expression sampling, custom trig functions, RMS scoring
* `DoubleIntegrationViewModelTest` — Simpson's 1/3, Trapezoidal, Midpoint rules, `dx dy` order, method comparison, 3D surface mesh & convergence curve
* `TableParserTest` — row-aligned `NaN` handling, multi-column `toEngineeringPayload()`, Unicode dash/comma normalization, numeric gating, `Stabilizer`
* `EngineeringAnalyticsTest` — Linear, Quadratic, Polynomial (degree 3–5), Exponential, Power fits, `bestFit()`, residuals, and CSV round-trip
* `DatasetStoreTest` — JSON backup encode/decode round-trip (datasets, tags, timestamps, high scores)
* `GameLevelsTest` — verifies all 15 level equations across all 3 packs parse and sample finitely
* `ExampleUnitTest` — baseline test

## Architecture
* `MainActivity.kt` — entry point, persisted theme toggle, launcher shortcut routing, navigation, splash
* `MainMenuScreen.kt` — full-screen Command Canvas with seamless periodic previews, Quick Start strip & About/Help sheet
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
