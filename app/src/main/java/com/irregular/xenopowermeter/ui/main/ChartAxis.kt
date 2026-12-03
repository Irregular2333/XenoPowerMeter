package com.irregular.xenopowermeter.ui.main

import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.viewmodel.WaveformPoint
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/** The top value is derived from the ticks, so labels and traces cannot drift. */
data class NiceAxisRange(val min: Float, val step: Float, val steps: Int) {
    val max: Float get() = min + step * steps

    fun tickValue(index: Int): Float = min + step * index

    fun fractionOf(value: Float): Float = (value - min) / (max - min)
}

// Leave headroom above the 33 V ADC range while keeping 5 V ticks.
internal val FullRangeVoltageAxis = NiceAxisRange(0f, 5f, 7)
internal val FullRangeCurrentAxis = NiceAxisRange(-12_000_000f, 4_000_000f, 6)

// The hardware limit is 33 V across the ±6 A high-current range ≈ 198 W, so
// the power axis is symmetric ±200 W — current is bidirectional, so power
// follows its sign even though voltage never goes negative.
internal val FullRangePowerAxis = NiceAxisRange(-200f, 100f, 4)

/** Value of a chart metric for one waveform point; power is derived, not stored. */
internal fun WaveformPoint.axisValue(metric: AppSettings.ChartAxisMetric): Float = when (metric) {
    AppSettings.ChartAxisMetric.VOLTAGE -> voltage
    AppSettings.ChartAxisMetric.CURRENT -> currentUa
    AppSettings.ChartAxisMetric.POWER -> voltage * currentUa / 1_000_000f
    AppSettings.ChartAxisMetric.NONE -> 0f
}

/** Fixed axis used by FULL_RANGE scale mode for each metric. */
internal fun fullRangeAxisFor(metric: AppSettings.ChartAxisMetric): NiceAxisRange = when (metric) {
    AppSettings.ChartAxisMetric.VOLTAGE -> FullRangeVoltageAxis
    AppSettings.ChartAxisMetric.CURRENT -> FullRangeCurrentAxis
    AppSettings.ChartAxisMetric.POWER -> FullRangePowerAxis
    AppSettings.ChartAxisMetric.NONE -> FullRangeVoltageAxis
}

/** Axis shown before the first samples arrive, per metric. */
internal fun emptyDataAxisFor(metric: AppSettings.ChartAxisMetric): NiceAxisRange = when (metric) {
    AppSettings.ChartAxisMetric.VOLTAGE -> NiceAxisRange(0f, 0.1f, 10)
    AppSettings.ChartAxisMetric.CURRENT -> NiceAxisRange(0f, 200f, 5)
    AppSettings.ChartAxisMetric.POWER -> NiceAxisRange(0f, 0.1f, 5)
    AppSettings.ChartAxisMetric.NONE -> NiceAxisRange(0f, 0.1f, 10)
}

internal fun formatAxisVoltage(value: Float): String {
    val abs = abs(value)
    return when {
        abs >= 10f -> String.format("%.1fV", value)
        abs >= 1f -> String.format("%.2fV", value)
        else -> String.format("%.3fV", value)
    }
}

internal fun formatAxisCurrent(value: Float): String {
    val abs = abs(value)
    return when {
        abs >= 1_000_000f -> String.format("%.1f A", value / 1_000_000f)
        abs >= 1_000f -> String.format("%.1f mA", value / 1_000f)
        else -> String.format("%.0f \u03BCA", value)
    }
}

internal fun formatAxisPower(value: Float): String {
    val abs = abs(value)
    return when {
        abs >= 10f -> String.format("%.0fW", value)
        abs >= 1f -> String.format("%.2fW", value)
        abs >= 0.001f -> String.format("%.1fmW", value * 1_000f)
        else -> String.format("%.0f\u03BCW", value * 1_000_000f)
    }
}

internal fun formatAxisMetric(value: Float, metric: AppSettings.ChartAxisMetric): String = when (metric) {
    AppSettings.ChartAxisMetric.VOLTAGE -> formatAxisVoltage(value)
    AppSettings.ChartAxisMetric.CURRENT -> formatAxisCurrent(value)
    AppSettings.ChartAxisMetric.POWER -> formatAxisPower(value)
    AppSettings.ChartAxisMetric.NONE -> ""
}

internal fun computeNiceRange(dataMin: Float, dataMax: Float, minMarginFraction: Float): NiceAxisRange {
    val span = (dataMax - dataMin).coerceAtLeast(0.0001f)
    val margin = span * minMarginFraction
    val rawMin = dataMin - margin
    val rawMax = dataMax + margin
    val niceSpan = rawMax - rawMin

    val exponent = floor(log10(niceSpan.toDouble())).toInt()
    val fraction = niceSpan / 10.0.pow(exponent.toDouble()).toFloat()
    val niceFraction = when {
        fraction <= 1.5f -> 1.0f
        fraction <= 3.0f -> 2.0f
        fraction <= 7.0f -> 5.0f
        else -> 10.0f
    }

    val step = (niceFraction * 10.0.pow(exponent.toDouble())).toFloat() / 5f
    val niceMin = floor(rawMin / step) * step
    val niceMax = ceil(rawMax / step) * step
    val steps = ((niceMax - niceMin) / step).roundToInt().coerceAtLeast(1)
    return NiceAxisRange(niceMin, step, steps)
}

