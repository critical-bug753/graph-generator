package com.yourcollege.graphgenerator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoubleIntegrationViewModelTest {

    @Test
    fun unitSquareWithIntegrandOneEqualsArea() {
        val vm = DoubleIntegrationViewModel()
        vm.outerMin = "0"
        vm.outerMax = "2"
        vm.innerLower = "0"
        vm.innerUpper = "1"
        vm.integrand = "1"
        vm.calculate()
        assertTrue("expected no error, got ${vm.errorMessage}", vm.errorMessage == null)
        assertEquals(2.0, vm.result, 0.02)
    }

    @Test
    fun unitStripeWithIntegrandX() {
        val vm = DoubleIntegrationViewModel()
        vm.outerMin = "0"
        vm.outerMax = "2"
        vm.innerLower = "0"
        vm.innerUpper = "1"
        vm.integrand = "x"
        vm.calculate()
        assertTrue("expected no error, got ${vm.errorMessage}", vm.errorMessage == null)
        assertEquals(2.0, vm.result, 0.02)
    }

    @Test
    fun triangularRegionIntegrandOne() {
        val vm = DoubleIntegrationViewModel()
        vm.outerMin = "0"
        vm.outerMax = "1"
        vm.innerLower = "0"
        vm.innerUpper = "x"
        vm.integrand = "1"
        vm.calculate()
        assertTrue("expected no error, got ${vm.errorMessage}", vm.errorMessage == null)
        assertEquals(0.5, vm.result, 0.02)
    }

    @Test
    fun badOuterLimitsReportsError() {
        val vm = DoubleIntegrationViewModel()
        vm.outerMin = "3"
        vm.outerMax = "1"
        vm.calculate()
        assertTrue("expected an error message", vm.errorMessage != null)
    }

    @Test
    fun negativeOnlyRegionAutoScalesBelowZero() {
        val vm = DoubleIntegrationViewModel()
        vm.outerMin = "0"
        vm.outerMax = "2"
        vm.innerLower = "-5"
        vm.innerUpper = "-3"
        vm.integrand = "1"
        vm.calculate()
        assertTrue("expected no error, got ${vm.errorMessage}", vm.errorMessage == null)
        assertEquals(4.0, vm.result, 0.02)
        assertTrue("yMax should stay negative, got ${vm.plotBounds.yMax}", vm.plotBounds.yMax < 0f)
    }

    @Test
    fun trapezoidalAndMidpointMatchIntegral() {
        val vm = DoubleIntegrationViewModel()
        vm.applyPreset(DoubleIntegrationViewModel.PRESETS.first(), async = false) // sin(x) on [0, pi/2] -> 1.0
        assertEquals(1.0, vm.result, 0.01)

        vm.selectMethod(QuadratureMethod.TRAPEZOIDAL, async = false)
        assertEquals(1.0, vm.result, 0.01)

        vm.selectMethod(QuadratureMethod.MIDPOINT, async = false)
        assertEquals(1.0, vm.result, 0.01)
    }

    @Test
    fun dxDyOrderMatchesHorizontalRegionArea() {
        val vm = DoubleIntegrationViewModel()
        // Preset "x = y²": outer y in [0, 1], inner x in [y^2, y], integrand 1 -> area = 1/6
        val preset = DoubleIntegrationViewModel.PRESETS.last()
        vm.applyPreset(preset, async = false)
        assertTrue("expected no error, got ${vm.errorMessage}", vm.errorMessage == null)
        assertEquals(1.0 / 6.0, vm.result, 0.01)
        assertEquals(false, vm.isVerticalStrip)
    }

    @Test
    fun methodComparisonPopulatesAllThreeRules() {
        val vm = DoubleIntegrationViewModel()
        vm.applyPreset(DoubleIntegrationViewModel.PRESETS.first(), async = false)
        assertEquals(3, vm.methodComparison.size)
        QuadratureMethod.entries.forEach { method ->
            assertEquals(1.0, vm.methodComparison[method] ?: Double.NaN, 0.01)
        }
    }

    @Test
    fun surfaceMeshAndConvergenceDataAreGenerated() {
        val vm = DoubleIntegrationViewModel()
        vm.applyPreset(DoubleIntegrationViewModel.PRESETS[2], async = false) // Parabola z = x^2 + y
        assertTrue("expected non-empty mesh", vm.surfaceMesh.size >= 10)
        assertTrue("expected finite z range", vm.zMax >= vm.zMin)
        assertEquals(5, vm.convergenceData.size)
        assertTrue(vm.convergenceData.all { it.simpson.isFinite() })
    }
}
