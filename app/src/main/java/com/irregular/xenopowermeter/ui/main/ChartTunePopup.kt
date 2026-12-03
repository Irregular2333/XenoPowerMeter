package com.irregular.xenopowermeter.ui.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.AppSettings.ChartAxisMetric
import com.irregular.xenopowermeter.AppSettings.ChartScaleMode
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.ui.theme.AppColors
import com.irregular.xenopowermeter.ui.settings.miuixAppColors
import com.irregular.xenopowermeter.ui.settings.miuixAppTextStyles
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassSecondaryPopup
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Shared state of the chart-tune menu pair: a primary glass menu anchored to
 * a seed point above the home screen's tune disc, and a [GlassSecondaryPopup]
 * per setting that cascades out of the tapped row. The pair is split across
 * two hosts — the primary lives inside the scene layer the secondary samples
 * — so the state is hoisted here and both halves read the same object.
 */
class ChartTuneState {
    /** Which submenu is open: 0 = none, 1 = scale mode, 2 = left axis, 3 = right axis. */
    var section by mutableIntStateOf(0)

    /**
     * Whether a submenu is stacked on the primary. Set BEFORE the submenu
     * opens (the row freezes and the primary scales down) and released only
     * in the submenu's onDismissFinished, so the primary never pops back up
     * while the submenu is still animating out.
     */
    var stacked by mutableStateOf(false)

    /** The frozen window bounds of the row the submenu expands from. */
    var frozenRowBounds by mutableStateOf(Rect.Zero)

    /** Measured width of the primary panel; the submenu inherits it as minWidth. */
    var primaryWidth by mutableStateOf(GlassPopupDefaults.MinWidth)

    /**
     * Live bounds of the three rows, refreshed only while nothing is stacked
     * — a stacked menu must keep pointing its submenu at the frozen row.
     */
    val rowBounds = arrayOfNulls<Rect>(3)
}

@Composable
fun rememberChartTuneState(): ChartTuneState = remember { ChartTuneState() }

/**
 * Bridges the app's teal palette into MiuixTheme for the home screen's glass
 * popups. Every theme read inside the popup stack — GlassPopupDefaults'
 * material, stroke, container fallback, mask, pressed-item colors and the
 * item font size — resolves against this scheme. Without it, the popups run
 * on the library's DEFAULT scheme (light), and in dark mode the menu pops as
 * a light glass sheet with dark text over the dark chart.
 *
 * The content keeps the [BoxScope] receiver so the popup hosts inside still
 * satisfy the popup composables' BoxScope extension requirement.
 */
@Composable
private fun MiuixPopupTheme(content: @Composable BoxScope.() -> Unit) {
    MiuixTheme(
        colors = miuixAppColors(),
        textStyles = miuixAppTextStyles()
    ) {
        // The popup hosts position themselves from window-coordinate anchor
        // bounds, so a full-size passthrough Box at the root's own position
        // is geometrically transparent — it exists only to hand the content
        // a BoxScope.
        Box(Modifier.fillMaxSize(), content = content)
    }
}

/**
 * The chart's own settings, opened from the home screen's tune disc instead
 * of a trip to the settings page. The primary glass panel expands from a
 * seed point above the disc and shows the three settings (scale mode, left
 * axis, right axis) as arrow rows; tapping a row cascades a
 * [GlassSecondaryPopup] out of it with that row's option list.
 *
 * Writes go straight to [AppSettings], the same store the settings page's
 * DisplayCard rows read, so both entries stay in sync by construction.
 *
 * Must be composed in the same root [BoxScope] as the anchor disc, and inside
 * a node that records itself into the secondary's backdrop — the secondary's
 * blur must see the page plus this menu, but never itself.
 */
@Composable
fun BoxScope.ChartTuneMenu(
    show: Boolean,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    state: ChartTuneState,
    onDismissRequest: () -> Unit
) {
    MiuixPopupTheme {
    // Every open starts at the three rows, and a mid-menu dismissal (device
    // rotated, incoming page swipe) never reopens stacked inside a submenu.
    LaunchedEffect(show) {
        if (show) {
            state.section = 0
            state.stacked = false
        }
    }

    val density = LocalDensity.current
    // The menu mostly floats over the dark chart, and the default popup
    // material's grey surface tint turns muddy there — the panel reads as a
    // grey blob instead of glass. In light theme, retint it to the same pale
    // colour the bottom bar wears (its own barColor, denser for text
    // contrast), so the menu and the bar read as one glass system; dark
    // theme keeps the stock dark material, which sits fine on the chart.
    // The secondary popup inherits these visuals through the shared
    // materialAnchor, so both levels stay identical by construction.
    val menuVisuals = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
        GlassPopupDefaults.visuals()
    } else {
        GlassPopupDefaults.visuals(
            material = GlassPopupDefaults.material().copy(
                third = GlassColorLayer(
                    // The bar's pale teal leaned 45% toward white, so the
                    // menu reads whiter than the bar while keeping a faint
                    // shared hue; denser than the bar for text contrast.
                    lerp(AppColors.barColor(), Color.White, 0.45f).copy(alpha = 0.85f),
                    GlassColorBlendMode.SrcOver
                )
            )
        )
    }
    GlassTransformPopup(
        show = show,
        onDismissRequest = onDismissRequest,
        anchor = anchor,
        backdrop = backdrop,
        visuals = menuVisuals,
        // Empty anchorContent on purpose: the anchor is an invisible seed
        // floating above the disc, so there is no icon to copy — the disc
        // (icon included) stays exactly where it is while the menu unfolds
        // above it.
        anchorContent = {},
        stacked = state.stacked,
        onMeasured = { size ->
            state.primaryWidth = with(density) { size.width.toDp() }
        },
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        val labelColor = AppColors.buttonTextColor()
        val linkColor = AppColors.linkColor()
        val ctx = AppSettings.localizedContext(LocalContext.current)

        fun axisLabel(metric: ChartAxisMetric): String = when (metric) {
            ChartAxisMetric.VOLTAGE -> ctx.getString(R.string.island_voltage_label)
            ChartAxisMetric.CURRENT -> ctx.getString(R.string.island_current_label)
            ChartAxisMetric.POWER -> ctx.getString(R.string.island_power_label)
            ChartAxisMetric.NONE -> ctx.getString(R.string.chart_axis_none)
        }

        // One openMenu per row: freeze the row's bounds (the secondary expands
        // from the row exactly where it sits), stack the primary, then open.
        // Rows are 0-based here; the section they open is row + 1 (0 = none).
        // The row's chevron follows the predictive-back progress while its
        // submenu is up, folding back to a plain arrow as the gesture pulls.
        fun openMenu(row: Int) {
            state.frozenRowBounds = state.rowBounds[row] ?: Rect.Zero
            state.stacked = true
            state.section = row + 1
        }

        GlassPopupItem(
            text = ctx.getString(R.string.chart_scale_mode),
            summary = ctx.getString(
                if (AppSettings.chartScaleMode == ChartScaleMode.FULL_RANGE)
                    R.string.chart_scale_full_range else R.string.chart_scale_auto
            ),
            showArrow = true,
            arrowRotation = {
                if (state.section == 1) 90f * (1f - anchor.secondaryBackProgress) else 0f
            },
            modifier = Modifier.onGloballyPositioned {
                if (!state.stacked) state.rowBounds[0] = it.boundsInWindow()
            },
            contentColor = labelColor,
            summaryColor = linkColor,
            onClick = { openMenu(0) }
        )
        GlassPopupItem(
            text = ctx.getString(R.string.chart_axis_left),
            summary = axisLabel(AppSettings.chartAxisLeft),
            showArrow = true,
            arrowRotation = {
                if (state.section == 2) 90f * (1f - anchor.secondaryBackProgress) else 0f
            },
            modifier = Modifier.onGloballyPositioned {
                if (!state.stacked) state.rowBounds[1] = it.boundsInWindow()
            },
            contentColor = labelColor,
            summaryColor = linkColor,
            onClick = { openMenu(1) }
        )
        GlassPopupItem(
            text = ctx.getString(R.string.chart_axis_right),
            summary = axisLabel(AppSettings.chartAxisRight),
            showArrow = true,
            arrowRotation = {
                if (state.section == 3) 90f * (1f - anchor.secondaryBackProgress) else 0f
            },
            modifier = Modifier.onGloballyPositioned {
                if (!state.stacked) state.rowBounds[2] = it.boundsInWindow()
            },
            contentColor = labelColor,
            summaryColor = linkColor,
            onClick = { openMenu(2) }
        )
        }
    }
}

/**
 * The submenu half of the pair. Anchored to whichever primary row was last
 * tapped, sharing the primary's anchor so the two panels morph as one piece
 * of glass; its backdrop is the scene layer that recorded the page plus the
 * primary menu (never this panel itself).
 */
@Composable
fun BoxScope.ChartTuneSecondary(
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    state: ChartTuneState
) {
    MiuixPopupTheme {
    GlassSecondaryPopup(
        show = state.section != 0,
        onDismissRequest = { state.section = 0 },
        anchorBounds = state.frozenRowBounds,
        backdrop = backdrop,
        materialAnchor = anchor,
        sizing = GlassPopupSizing(minWidth = state.primaryWidth),
        onDismissFinished = { state.stacked = false }
    ) {
        val labelColor = AppColors.buttonTextColor()
        val linkColor = AppColors.linkColor()
        val ctx = AppSettings.localizedContext(LocalContext.current)

        fun axisLabel(metric: ChartAxisMetric): String = when (metric) {
            ChartAxisMetric.VOLTAGE -> ctx.getString(R.string.island_voltage_label)
            ChartAxisMetric.CURRENT -> ctx.getString(R.string.island_current_label)
            ChartAxisMetric.POWER -> ctx.getString(R.string.island_power_label)
            ChartAxisMetric.NONE -> ctx.getString(R.string.chart_axis_none)
        }

        // Collapse row: folds the submenu back into the primary menu.
        GlassPopupItem(
            text = stringResource(R.string.back),
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentColor = labelColor,
            onClick = { state.section = 0 }
        )
        when (state.section) {
            1 -> {
                ChartScaleMode.entries.forEach { mode ->
                    GlassPopupItem(
                        text = ctx.getString(
                            if (mode == ChartScaleMode.FULL_RANGE)
                                R.string.chart_scale_full_range else R.string.chart_scale_auto
                        ),
                        selected = AppSettings.chartScaleMode == mode,
                        contentColor = labelColor,
                        selectedContentColor = linkColor,
                        onClick = {
                            AppSettings.updateChartScaleMode(mode)
                            state.section = 0
                        }
                    )
                }
            }
            2 -> {
                ChartAxisMetric.entries.forEach { metric ->
                    GlassPopupItem(
                        text = axisLabel(metric),
                        selected = AppSettings.chartAxisLeft == metric,
                        contentColor = labelColor,
                        selectedContentColor = linkColor,
                        onClick = {
                            pickChartAxisMetric(primary = true, chosen = metric)
                            state.section = 0
                        }
                    )
                }
            }
            else -> {
                ChartAxisMetric.entries.forEach { metric ->
                    GlassPopupItem(
                        text = axisLabel(metric),
                        selected = AppSettings.chartAxisRight == metric,
                        contentColor = labelColor,
                        selectedContentColor = linkColor,
                        onClick = {
                            pickChartAxisMetric(primary = false, chosen = metric)
                            state.section = 0
                        }
                    )
                }
            }
        }
        }
    }
}

/**
 * The two axes always stay distinct: picking the other side's metric swaps
 * the two instead of duplicating it — the same rule the settings page's axis
 * rows follow, sourced from the same AppSettings call so the two entries
 * can't drift.
 */
private fun pickChartAxisMetric(primary: Boolean, chosen: ChartAxisMetric) {
    if (primary) {
        if (chosen == AppSettings.chartAxisRight) {
            AppSettings.updateChartAxes(chosen, AppSettings.chartAxisLeft)
        } else {
            AppSettings.updateChartAxes(chosen, AppSettings.chartAxisRight)
        }
    } else {
        if (chosen == AppSettings.chartAxisLeft) {
            AppSettings.updateChartAxes(AppSettings.chartAxisRight, chosen)
        } else {
            AppSettings.updateChartAxes(AppSettings.chartAxisLeft, chosen)
        }
    }
}
