package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineTest {

    @Test
    fun sampleLinearProducesCorrectPoints() {
        val pts = MathEngine.sample("x", 0.0, 2.0, 2)
        assertEquals(3, pts.size)
        assertEquals(0.0, pts[0].x, 1e-9)
        assertEquals(0.0, pts[0].y, 1e-6)
        assertEquals(1.0, pts[1].x, 1e-9)
        assertEquals(1.0, pts[1].y, 1e-6)
        assertEquals(2.0, pts[2].x, 1e-9)
        assertEquals(2.0, pts[2].y, 1e-6)
    }

    @Test
    fun sampleQuadratic() {
        val pts = MathEngine.sample("x^2", 0.0, 2.0, 2)
        assertEquals(3, pts.size)
        assertEquals(0.0, pts[0].y, 1e-6)
        assertEquals(1.0, pts[1].y, 1e-6)
        assertEquals(4.0, pts[2].y, 1e-6)
    }

    @Test
    fun rmsScoreIdenticalIsPerfect() {
        val target = MathEngine.sample("sin(x)", 0.0, 3.14159265, 20)
        val result = MathEngine.rmsScore(target, target)
        assertEquals(100, result.score)
        assertEquals(0.0, result.rms, 1e-9)
    }

    @Test
    fun rmsScoreDecreasesWithOffset() {
        val target = MathEngine.sample("x", 0.0, 1.0, 10)
        val user = target.map { DataPoint(x = it.x, y = it.y + 0.5) }
        val result = MathEngine.rmsScore(target, user)
        assertTrue(result.score < 100)
        assertTrue(result.rms > 0.0)
    }

    @Test
    fun rmsScoreClampsAtZero() {
        val target = MathEngine.sample("x", 0.0, 1.0, 10)
        val user = target.map { DataPoint(x = it.x, y = 1000.0) }
        val result = MathEngine.rmsScore(target, user)
        assertEquals(0, result.score)
    }

    @Test
    fun trySampleInvalidEquationReported() {
        val result = MathEngine.trySample("not_a_function", 0.0, 1.0, 5)
        assertFalse(result.valid)
        assertTrue(result.error != null)
    }

    @Test
    fun customTrigFunctionsParse() {
        val pts = MathEngine.sample("sec(0)", 0.0, 1.0, 1)
        assertTrue(pts[0].y > 0.99 && pts[0].y < 1.01)
    }

    @Test
    fun rmsScoreHandlesNegativeOnlyTargetRange() {
        val target = listOf(
            DataPoint(x = 0.0, y = -10.0),
            DataPoint(x = 1.0, y = -11.0),
            DataPoint(x = 2.0, y = -12.0)
        )
        val user = listOf(
            DataPoint(x = 0.0, y = -9.0),
            DataPoint(x = 1.0, y = -10.0),
            DataPoint(x = 2.0, y = -11.0)
        )
        // True range is 2.0 (-10 - (-12)), RMS error is 1.0 -> score 50
        val result = MathEngine.rmsScore(target, user)
        assertEquals(2.0, result.range, 1e-9)
        assertEquals(50, result.score)
    }
}
