# 📊 Graph Generator
**A Scientific Grapher Suite by Critical Bug**

`Graph Generator` is a native Android application built with **Kotlin** and **Jetpack Compose**.
It offers four interactive scientific modules: multi-series engineering plotting, a curve-matching
graphing game, a double-integration visualizer, and a camera-based OCR scanner that turns a
photo of a numeric table into plotted points.

## ✨ Features

* **Engineering Multi-Plot** — plot up to 5 Y-series on MPAndroidChart, configure axis titles and
  series labels, edit a live data table, and export an A4 PDF (chart + paginated data table).
* **Scientific Graphing Game** — match a hidden target curve by typing an equation
  (`exp4j`). 7 engineering-relevant levels (sin, cosine, parabola, damped oscillator,
  Lorentzian response, diode exponential, wave interference).
* **Advanced Scoring & Feedback** — Root-Mean-Square accuracy scoring with a dynamic red→green
  curve color, a "draws itself" path phase animation on submit, and a pulsing dashed ghost target.
* **Custom Math Keypad** — responsive Material 3 grid for mathematical input (digits, operators,
  trig/log/exp, π & e constants) with backspace/clear to prevent invalid syntax.
* **Haptic Feedback** — long-press haptics trigger the instant an equation crosses the 90%
  auto-progression threshold.
* **Asynchronous Math** — equation parsing, coordinate sampling, and scoring run on
  `Dispatchers.Default` so the main thread never stutters.
* **Double Integration Visualizer** — define a 2D region (outer limits + inner loci + integrand),
  compute a double integral via composite Simpson's rule, and watch an animated scanning strip
  sweep the shaded region on a custom Compose canvas.
* **Scan Graph Data (OCR)** — CameraX preview + ML Kit text recognition + `TableParser` turns a
  photo of two-column numeric data into `(x, y)` points, shown as a table and plotted live.
* **PDF Reports** — export game performance and engineering reports as printable PDFs with an
  overlapping curve snapshot.
* **Material 3** — light/dark dynamic theme with a full palette.

## 🛠 Tech Stack
* **Language:** Kotlin (JVM target 11)
* **UI Framework:** Jetpack Compose (Material 3)
* **Graphing:** MPAndroidChart (View interop) + custom Compose `Canvas` (Bézier smoothing)
* **Math Engine:** exp4j (with custom `sec`/`csc`/`cot`)
* **OCR:** ML Kit Text Recognition + CameraX
* **Build:** Gradle (Kotlin DSL), Android Gradle plugin 8.8.0

## 🧪 Testing
* Unit tests cover the Simpson double-integral engine, `exp4j` expression sampling, RMS scoring,
  and handwriting correction in `TableParser`.

## 🚀 Getting Started
1. Clone this repository.
2. Open in **Android Studio** (Hedgehog/ Iguana+).
3. Sync Gradle and run on an emulator or physical device (camera permission requested at runtime).

---
Developed by **Critical Bug**
