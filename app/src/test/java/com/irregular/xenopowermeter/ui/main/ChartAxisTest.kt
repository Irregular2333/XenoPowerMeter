package com.irregular.xenopowermeter.ui.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartAxisTest {
    @Test fun fullRangeVoltageLabelsAndTracesShareTheSameScale() {
        val axis = FullRangeVoltageAxis
        assertTrue(axis.max >= 33f)
        for (tick in 0..axis.steps) {
            assertEquals(tick.toFloat() / axis.steps, axis.fractionOf(axis.tickValue(tick)), 0.00001f)
        }
        assertEquals(35f, axis.max, 0f)
        assertEquals(2f / 7f, axis.fractionOf(10f), 0.00001f)
    }

    @Test fun fullRangeCurrentDisplaysBothDirectionsAndZero() {
        val axis = FullRangeCurrentAxis
        assertEquals(0f, axis.fractionOf(-12_000_000f), 0f)
        assertEquals(0.5f, axis.fractionOf(0f), 0f)
        assertEquals(1f, axis.fractionOf(12_000_000f), 0f)
    }

    @Test fun fullRangePowerCoversHardwareLimitInBothDirections() {
        val axis = FullRangePowerAxis
        // 33 V across ±6 A ≈ 198 W must fit inside the axis.
        assertTrue(axis.max >= 198f)
        assertTrue(axis.min <= -198f)
        assertEquals(-200f, axis.tickValue(0), 0f)
        assertEquals(200f, axis.tickValue(axis.steps), 0f)
        assertEquals(0.75f, axis.fractionOf(100f), 0.00001f)
    }

    @Test fun powerAxisValueIsDerivedFromVoltageTimesCurrent() {
        val point = com.irregular.xenopowermeter.viewmodel.WaveformPoint(
            voltage = 3f, currentUa = 500_000f, timeMs = 0L, segmentId = 0L
        )
        assertEquals(1.5f, point.axisValue(com.irregular.xenopowermeter.AppSettings.ChartAxisMetric.POWER), 0.00001f)
        assertEquals(3f, point.axisValue(com.irregular.xenopowermeter.AppSettings.ChartAxisMetric.VOLTAGE), 0f)
        assertEquals(500_000f, point.axisValue(com.irregular.xenopowermeter.AppSettings.ChartAxisMetric.CURRENT), 0f)
    }

    @Test fun axisFormattersSpanAllUnits() {
        assertEquals("12.5V", formatAxisVoltage(12.5f))
        assertEquals("0.500V", formatAxisVoltage(0.5f))
        assertEquals("1.5 A", formatAxisCurrent(1_500_000f))
        assertEquals("1.5 mA", formatAxisCurrent(1_500f))
        assertEquals("150 \u03BCA", formatAxisCurrent(150f))
        assertEquals("150W", formatAxisPower(150f))
        assertEquals("1.50W", formatAxisPower(1.5f))
        assertEquals("150.0mW", formatAxisPower(0.15f))
        assertEquals("150\u03BCW", formatAxisPower(0.00015f))
    }

    @Test fun automaticRangesCoverConstantSmallAndSignedSignals() {
        for ((min, max) in listOf(0f to 0f, 5f to 5f, -100f to 250f, 0.001f to 0.002f)) {
            val axis = computeNiceRange(min, max, 2f)
            assertTrue(axis.min <= min)
            assertTrue(axis.max >= max)
            assertTrue(axis.steps > 0)
            assertEquals(0f, axis.fractionOf(axis.tickValue(0)), 0.00001f)
            assertEquals(1f, axis.fractionOf(axis.tickValue(axis.steps)), 0.00001f)
        }
    }

}
