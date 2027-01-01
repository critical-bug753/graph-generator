@file:Suppress("unused")

package com.yourcollege.graphgenerator

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LevelPack(val label: String) {
    CORE("Core"),
    ELECTRONICS("Signals"),
    CALCULUS("Calculus")
}

data class LevelSpec(
    val id: Int,
    val pack: LevelPack,
    val targetEquation: String,
    val name: String,
    val xMin: Double,
    val xMax: Double,
    val hint: String = "",
    val sampleCount: Int = 240
)

class GameViewModel : ViewModel() {

    var userEquation by mutableStateOf("")
    var targetEquation by mutableStateOf("")
    var levelName by mutableStateOf("")
    var currentHint by mutableStateOf("")
    var showHint by mutableStateOf(false)
    var score by mutableStateOf(0)
    var level by mutableStateOf(1)
    var selectedPack by mutableStateOf(LevelPack.CORE)
    var isSandboxMode by mutableStateOf(false)
    var livePreview by mutableStateOf(false)
    var xMin by mutableStateOf(LEVELS[0].xMin)
    var xMax by mutableStateOf(LEVELS[0].xMax)

    val highScores = mutableStateMapOf<Int, Int>()

    val userDataPoints = mutableStateListOf<DataPoint>()
    val targetDataPoints = mutableStateListOf<DataPoint>()
    val extraSandboxEquations = mutableStateListOf<String>()
    val extraSandboxPoints = mutableStateListOf<List<DataPoint>>()

    var isEvaluating by mutableStateOf(false)
    var evaluateTrigger by mutableStateOf(0)
    var levelComplete by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    var onLevelUp: (() -> Unit)? = null
    var onEquationInvalid: (() -> Unit)? = null

    private var evalJob: Job? = null
    private var liveJob: Job? = null
    private var prefsContext: Context? = null

    init {
        generateTargetGraph(level)
    }

    fun levelsInPack(pack: LevelPack): List<LevelSpec> = LEVELS.filter { it.pack == pack }

    fun attachPrefs(context: Context) {
        if (prefsContext != null) return
        prefsContext = context.applicationContext
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        for (lvl in 1..MAX_LEVEL) {
            val saved = prefs.getInt("best_lvl_$lvl", 0)
            if (saved > 0) highScores[lvl] = saved
        }
    }

    private fun saveHighScore(levelNum: Int, newScore: Int) {
        val prev = highScores[levelNum] ?: 0
        if (newScore > prev) {
            highScores[levelNum] = newScore
            prefsContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()
                ?.putInt("best_lvl_$levelNum", newScore)
                ?.apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "graph_game_scores"
        val LEVELS = listOf(
            // Pack 1: Core (IDs 1..7 preserved for existing saved high scores)
            LevelSpec(1, LevelPack.CORE, "sin(x)", "Trigonometric", -6.2, 6.2, "Starts at (0, 0) and oscillates between -1 and 1."),
            LevelSpec(2, LevelPack.CORE, "cos(x)*0.5", "Scaled Cosine", -6.2, 6.2, "Peaks at x = 0 with half normal amplitude."),
            LevelSpec(3, LevelPack.CORE, "x^2/10", "Parabola", -6.0, 6.0, "Symmetric U-shape scaled down by 10."),
            LevelSpec(4, LevelPack.CORE, "exp(-x/4)*sin(x)", "Damped Oscillator", 0.0, 12.0, "A sine wave multiplied by a decaying exp(-x/...)."),
            LevelSpec(5, LevelPack.CORE, "1/(1+x^2)", "Lorentzian Response", -6.0, 6.0, "Bell-like curve peaking at 1 when x = 0: 1/(1+...)."),
            LevelSpec(6, LevelPack.CORE, "exp(x/3)-1", "Diode Exponential", -2.0, 4.0, "Crosses (0, 0) and grows exponentially with exp(x/...)."),
            LevelSpec(7, LevelPack.CORE, "sin(x)*cos(2*x)", "Wave Interference", -6.28, 6.28, "Product of sin(x) and a faster cos(...)."),

            // Pack 2: Electronics & Signals (IDs 8..11)
            LevelSpec(8, LevelPack.ELECTRONICS, "1-exp(-x/2)", "RC Step Response", 0.0, 10.0, "Charging curve approaching 1 asymptotically: 1 - exp(-x/τ)."),
            LevelSpec(9, LevelPack.ELECTRONICS, "abs(sin(x))", "Full-Wave Rectifier", -6.28, 6.28, "Takes the absolute value of a sine wave."),
            LevelSpec(10, LevelPack.ELECTRONICS, "(sin(x)+abs(sin(x)))/2", "Half-Wave Rectifier", -6.28, 6.28, "Keeps only the positive half-cycles of sin(x)."),
            LevelSpec(11, LevelPack.ELECTRONICS, "sin(x)*(1+0.5*cos(x/3))", "AM Carrier", -12.56, 12.56, "Fast sin(x) modulated by (1 + 0.5*cos(x/3))."),

            // Pack 3: Calculus (IDs 12..15)
            LevelSpec(12, LevelPack.CALCULUS, "exp(-x^2/4)", "Gaussian Bell", -5.0, 5.0, "Classic normal bell curve using exp(-x^2/...)."),
            LevelSpec(13, LevelPack.CALCULUS, "x^3/8-x", "Cubic S-Curve", -4.0, 4.0, "Odd polynomial with local extrema near ±1.6."),
            LevelSpec(14, LevelPack.CALCULUS, "(exp(x)-exp(-x))/(exp(x)+exp(-x))", "Hyperbolic Tangent", -5.0, 5.0, "Smooth step from -1 to +1 using exp(x) and exp(-x)."),
            LevelSpec(15, LevelPack.CALCULUS, "sin(x)/(x+0.0001)", "Sinc Pulse", -12.0, 12.0, "Decaying wave peaking at 1 near x = 0: sin(x)/x.")
        )
        val MAX_LEVEL = LEVELS.size
        const val LEVEL_UP_THRESHOLD = 90
    }

    fun selectPack(pack: LevelPack) {
        selectedPack = pack
        isSandboxMode = false
        val first = levelsInPack(pack).firstOrNull() ?: return
        level = first.id
        generateTargetGraph(first.id)
    }

    fun toggleSandboxMode() {
        isSandboxMode = !isSandboxMode
        if (isSandboxMode) {
            levelComplete = false
            showHint = false
            score = 0
            errorMessage = null
            targetDataPoints.clear()
            targetEquation = ""
            levelName = "Sandbox"
            xMin = -6.28
            xMax = 6.28
            evaluateTrigger++
            if (userEquation.isNotBlank()) evaluateUserEquation(silent = true)
            resampleExtraSandboxCurves()
        } else {
            extraSandboxPoints.clear()
            generateTargetGraph(level)
        }
    }

    fun setSandboxDomain(newMin: Double, newMax: Double) {
        if (!newMin.isFinite() || !newMax.isFinite() || newMax - newMin < 0.1) return
        xMin = newMin
        xMax = newMax
        if (userEquation.isNotBlank()) evaluateUserEquation(silent = true)
        resampleExtraSandboxCurves()
    }

    fun addExtraSandboxCurve(equation: String): Boolean {
        val clean = equation.trim()
        if (clean.isEmpty() || extraSandboxEquations.size >= 2) return false
        val check = MathEngine.trySample(clean, xMin, xMax, 240)
        if (!check.valid) return false
        extraSandboxEquations.add(clean)
        extraSandboxPoints.add(check.points)
        return true
    }

    fun removeExtraSandboxCurve(index: Int) {
        if (index in extraSandboxEquations.indices) {
            extraSandboxEquations.removeAt(index)
        }
        if (index in extraSandboxPoints.indices) {
            extraSandboxPoints.removeAt(index)
        }
    }

    private fun resampleExtraSandboxCurves() {
        val copy = extraSandboxEquations.toList()
        val domainMin = xMin
        val domainMax = xMax
        viewModelScope.launch(Dispatchers.Default) {
            val resampled = copy.map { eq ->
                val res = MathEngine.trySample(eq, domainMin, domainMax, 240)
                if (res.valid) res.points else emptyList()
            }
            withContext(Dispatchers.Main) {
                extraSandboxPoints.clear()
                extraSandboxPoints.addAll(resampled)
            }
        }
    }

    fun toggleLivePreview() {
        livePreview = !livePreview
        if (livePreview && userEquation.isNotBlank()) {
            scheduleLivePreview()
        }
    }

    fun generateTargetGraph(levelNum: Int) {
        val spec = LEVELS.find { it.id == levelNum } ?: LEVELS.first()
        selectedPack = spec.pack
        level = spec.id
        targetEquation = spec.targetEquation
        levelName = spec.name
        currentHint = spec.hint
        showHint = false
        xMin = spec.xMin
        xMax = spec.xMax
        viewModelScope.launch(Dispatchers.Default) {
            if (!isActive) return@launch
            val points = MathEngine.trySample(spec.targetEquation, spec.xMin, spec.xMax, spec.sampleCount)
            withContext(Dispatchers.Main) {
                targetDataPoints.clear()
                if (points.valid) {
                    targetDataPoints.addAll(points.points)
                }
                userDataPoints.clear()
                userEquation = ""
                score = 0
                levelComplete = false
                errorMessage = null
                evaluateTrigger++
            }
        }
    }

    fun appendToEquation(text: String) {
        userEquation += text
        if (livePreview) scheduleLivePreview()
    }

    fun backspace() {
        if (userEquation.isNotEmpty()) {
            userEquation = userEquation.dropLast(1)
            if (livePreview) scheduleLivePreview()
        }
    }

    fun clearEquation() {
        liveJob?.cancel()
        userEquation = ""
        userDataPoints.clear()
        score = 0
        errorMessage = null
        levelComplete = false
        evaluateTrigger = 0
    }

    private fun scheduleLivePreview() {
        liveJob?.cancel()
        if (userEquation.isBlank()) {
            userDataPoints.clear()
            errorMessage = null
            score = 0
            return
        }
        liveJob = viewModelScope.launch {
            delay(250)
            evaluateUserEquation(silent = true)
        }
    }

    fun advanceToNextLevel() {
        levelComplete = false
        if (level < MAX_LEVEL) {
            level++
            generateTargetGraph(level)
        }
    }

    fun dismissLevelComplete() {
        levelComplete = false
    }

    fun evaluateUserEquation(silent: Boolean = false) {
        val equation = userEquation
        if (equation.isBlank()) return
        if (xMax - xMin < 1e-9) return
        val sandbox = isSandboxMode
        val currentLevel = level
        val targetSpec = LEVELS.find { it.id == currentLevel } ?: LEVELS.first()
        val domainMin = if (sandbox) xMin else targetSpec.xMin
        val domainMax = if (sandbox) xMax else targetSpec.xMax
        val sampleCount = if (sandbox) 240 else targetSpec.sampleCount
        val targetSnapshot = targetDataPoints.toList()

        evalJob?.cancel()
        isEvaluating = true
        if (!silent) errorMessage = null
        evalJob = viewModelScope.launch(Dispatchers.Default) {
            if (!isActive) return@launch
            val userResult = MathEngine.trySample(equation, domainMin, domainMax, sampleCount)
            val scoreResult = if (!sandbox && userResult.valid) {
                MathEngine.rmsScore(targetSnapshot, userResult.points)
            } else {
                MathEngine.ScoreResult(0, Double.NaN, 0.0)
            }
            val matched = !sandbox && !silent && userResult.valid && scoreResult.score >= LEVEL_UP_THRESHOLD
            withContext(Dispatchers.Main) {
                if (!isActive) return@withContext
                userDataPoints.clear()
                if (userResult.valid) {
                    userDataPoints.addAll(userResult.points)
                    errorMessage = null
                } else if (!silent) {
                    errorMessage = userResult.error ?: "Invalid equation"
                    onEquationInvalid?.invoke()
                }
                score = if (sandbox) 0 else scoreResult.score
                if (!sandbox && !silent && userResult.valid) {
                    saveHighScore(currentLevel, scoreResult.score)
                }
                evaluateTrigger++
                isEvaluating = false
                if (matched && level == currentLevel) {
                    levelComplete = true
                    onLevelUp?.invoke()
                }
            }
        }
    }

    fun selectLevel(levelNum: Int) {
        isSandboxMode = false
        level = levelNum
        generateTargetGraph(levelNum)
    }
}
