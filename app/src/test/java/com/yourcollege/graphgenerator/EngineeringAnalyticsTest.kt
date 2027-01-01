package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EngineeringAnalyticsTest {

    @Test
    fun linearRegressionMatchesExactLine() {
        val pts = listOf(0.0 to 1.0, 1.0 to 3.0, 2.0 to 5.0, 3.0 to 7.0)
        val fit = EngineeringAnalytics.linearRegression(pts)
        assertNotNull(fit)
        assertEquals(2.0, fit!!.slope, 1e-9)
        assertEquals(1.0, fit.intercept, 1e-9)
        assertEquals(1.0, fit.rSquared, 1e-9)
    }

    @Test
    fun linearRegressionReturnsNullForInsufficientOrVerticalPoints() {
        assertNull(EngineeringAnalytics.linearRegression(listOf(1.0 to 2.0)))
        assertNull(EngineeringAnalytics.linearRegression(listOf(2.0 to 1.0, 2.0 to 5.0)))
    }

    @Test
    fun csvRoundTripPreservesHeadersAndValues() {
        val original = listOf(
            EngineeringDataPoint(x = 0.0, yValues = listOf(1.5, 2.5)),
            EngineeringDataPoint(x = 2.0, yValues = listOf(3.0, 4.0))
        )
        val csv = EngineeringAnalytics.toCsv("Voltage (V)", listOf("I1", "I2"), original)
        val parsed = EngineeringAnalytics.parseCsv(csv)
        assertNotNull(parsed)
        assertEquals("Voltage (V)", parsed!!.xAxisTitle)
        assertEquals(listOf("I1", "I2"), parsed.seriesLabels)
        assertEquals(2, parsed.dataPoints.size)
        assertEquals(0.0, parsed.dataPoints[0].x, 1e-6)
        assertEquals(1.5, parsed.dataPoints[0].yValues[0], 1e-6)
        assertEquals(4.0, parsed.dataPoints[1].yValues[1], 1e-6)
    }

    @Test
    fun parseCsvHandlesHeaderlessData() {
        val parsed = EngineeringAnalytics.parseCsv("1,2\n3,4\n")
        assertNotNull(parsed)
        assertEquals("X Axis", parsed!!.xAxisTitle)
        assertEquals(listOf("Series 1"), parsed.seriesLabels)
        assertEquals(2, parsed.dataPoints.size)
        assertEquals(3.0, parsed.dataPoints[1].x, 1e-9)
        assertEquals(4.0, parsed.dataPoints[1].yValues[0], 1e-9)
    }

    @Test
    fun quadraticFitMatchesExactParabola() {
        val pts = (-2..3).map { x -> x.toDouble() to (2.0 * x * x - 3.0 * x + 1.0) }
        val fit = EngineeringAnalytics.fit(pts, EngineeringAnalytics.CurveFitType.QUADRATIC)
        assertNotNull(fit)
        assertEquals(1.0, fit!!.rSquared, 1e-9)
        assertEquals(2.0, fit.coefficients[0], 1e-6)
        assertEquals(-3.0, fit.coefficients[1], 1e-6)
        assertEquals(1.0, fit.coefficients[2], 1e-6)
        assertEquals(fit.predict(4.0), 21.0, 1e-6)
    }

    @Test
    fun exponentialFitMatchesExactGrowth() {
        val pts = (0..4).map { x -> x.toDouble() to (3.0 * kotlin.math.exp(0.5 * x)) }
        val fit = EngineeringAnalytics.fit(pts, EngineeringAnalytics.CurveFitType.EXPONENTIAL)
        assertNotNull(fit)
        assertEquals(1.0, fit!!.rSquared, 1e-9)
        assertEquals(3.0, fit.coefficients[0], 1e-6)
        assertEquals(0.5, fit.coefficients[1], 1e-6)
    }

    @Test
    fun powerFitMatchesExactPowerLaw() {
        val pts = listOf(1.0, 2.0, 3.0, 4.0, 5.0).map { x -> x to (2.5 * Math.pow(x, 1.5)) }
        val fit = EngineeringAnalytics.fit(pts, EngineeringAnalytics.CurveFitType.POWER)
        assertNotNull(fit)
        assertEquals(1.0, fit!!.rSquared, 1e-9)
        assertEquals(2.5, fit.coefficients[0], 1e-6)
        assertEquals(1.5, fit.coefficients[1], 1e-6)
    }

    @Test
    fun bestFitSelectsAppropriateModel() {
        val linearPts = (0..5).map { x -> x.toDouble() to (4.0 * x + 2.0) }
        assertEquals(EngineeringAnalytics.CurveFitType.LINEAR, EngineeringAnalytics.bestFit(linearPts)?.type)

        val quadPts = (-3..3).map { x -> x.toDouble() to (x * x - 2.0) }
        assertEquals(EngineeringAnalytics.CurveFitType.QUADRATIC, EngineeringAnalytics.bestFit(quadPts)?.type)

        val expPts = (0..5).map { x -> x.toDouble() to (2.0 * kotlin.math.exp(0.7 * x)) }
        assertEquals(EngineeringAnalytics.CurveFitType.EXPONENTIAL, EngineeringAnalytics.bestFit(expPts)?.type)
    }

    @Test
    fun polynomialDegree3MatchesExactCubicAndResidualsAreZero() {
        val pts = (-3..3).map { x ->
            val xd = x.toDouble()
            xd to (xd * xd * xd - 2.0 * xd * xd + xd - 5.0)
        }
        val fit = EngineeringAnalytics.fit(pts, EngineeringAnalytics.CurveFitType.POLYNOMIAL, polyDegree = 3)
        assertNotNull(fit)
        assertEquals(3, fit!!.degree)
        assertEquals(1.0, fit.rSquared, 1e-9)
        assertEquals(1.0, fit.coefficients[0], 1e-6)
        assertEquals(-2.0, fit.coefficients[1], 1e-6)
        assertEquals(1.0, fit.coefficients[2], 1e-6)
        assertEquals(-5.0, fit.coefficients[3], 1e-6)
        val res = EngineeringAnalytics.residuals(pts, fit)
        assertEquals(pts.size, res.size)
        res.forEach { (_, r) -> assertEquals(0.0, r, 1e-6) }
    }
}
