@file:Suppress("unused")

package com.yourcollege.graphgenerator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

data class LevelSpec(
    val targetEquation: String,
    val name: String,
    val xMin: Double,
    val xMax: Double,
    val sampleCount: Int = 240
)

class GameViewModel : ViewModel() {

    var userEquation by mutableStateOf("")
    var targetEquation by mutableStateOf("")
    var levelName by mutableStateOf("")
    var score by mutableStateOf(0)
    var level by mutableStateOf(1)
    var xMin by mutableStateOf(LEVELS[0].xMin)
    var xMax by mutableStateOf(LEVELS[0].xMax)

    val userDataPoints = mutableStateListOf<DataPoint>()
    val targetDataPoints = mutableStateListOf<DataPoint>()

    var isEvaluating by mutableStateOf(false)
    var evaluateTrigger by mutableStateOf(0)
    var levelComplete by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    var onLevelUp: (() -> Unit)? = null
    var onEquationInvalid: (() -> Unit)? = null

    private var evalJob: Job? = null

    init {
        generateTargetGraph(level)
    }

    companion object {
        val LEVELS = listOf(
            LevelSpec("sin(x)", "Trigonometric", -6.2, 6.2),
            LevelSpec("cos(x)*0.5", "Scaled Cosine", -6.2, 6.2),
            LevelSpec("x^2/10", "Parabola", -6.0, 6.0),
            LevelSpec("exp(-x/4)*sin(x)", "Damped Oscillator", 0.0, 12.0),
            LevelSpec("1/(1+x^2)", "Lorentzian Response", -6.0, 6.0),
            LevelSpec("exp(x/3)-1", "Diode Exponential", -2.0, 4.0),
            LevelSpec("sin(x)*cos(2*x)", "Wave Interference", -6.28, 6.28)
        )
        val MAX_LEVEL = LEVELS.size
        const val LEVEL_UP_THRESHOLD = 90
    }

    fun generateTargetGraph(levelNum: Int) {
        val spec = LEVELS.getOrElse(levelNum - 1) { LEVELS.last() }
        targetEquation = spec.targetEquation
        levelName = spec.name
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
    }

    fun backspace() {
        if (userEquation.isNotEmpty()) {
            userEquation = userEquation.dropLast(1)
        }
    }

    fun clearEquation() {
        userEquation = ""
        userDataPoints.clear()
        score = 0
        errorMessage = null
        levelComplete = false
        evaluateTrigger = 0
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

    fun evaluateUserEquation() {
        val equation = userEquation
        if (equation.isBlank()) return
        if (xMax - xMin < 1e-9) return
        val currentLevel = level
        val targetSpec = LEVELS.getOrElse(currentLevel - 1) { LEVELS.last() }
        // Snapshot Compose state on the main thread before hopping to Default dispatcher
        val targetSnapshot = targetDataPoints.toList()

        evalJob?.cancel()
        isEvaluating = true
        errorMessage = null
        evalJob = viewModelScope.launch(Dispatchers.Default) {
            if (!isActive) return@launch
            val userResult = MathEngine.trySample(equation, targetSpec.xMin, targetSpec.xMax, targetSpec.sampleCount)
            val scoreResult = if (userResult.valid) {
                MathEngine.rmsScore(targetSnapshot, userResult.points)
            } else {
                MathEngine.ScoreResult(0, Double.NaN, 0.0)
            }
            val matched = userResult.valid && scoreResult.score >= LEVEL_UP_THRESHOLD
            withContext(Dispatchers.Main) {
                if (!isActive) return@withContext
                userDataPoints.clear()
                if (userResult.valid) {
                    userDataPoints.addAll(userResult.points)
                } else {
                    errorMessage = userResult.error ?: "Invalid equation"
                    onEquationInvalid?.invoke()
                }
                score = scoreResult.score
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
        level = levelNum
        generateTargetGraph(levelNum)
    }
}
