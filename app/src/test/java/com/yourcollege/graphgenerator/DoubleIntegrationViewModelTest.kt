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
}
