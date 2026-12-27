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
}
