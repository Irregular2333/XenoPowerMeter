package com.irregular.xenopowermeter.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.AppSettings.ChartAxisMetric
import com.irregular.xenopowermeter.data.converter.DataConverter
import com.irregular.xenopowermeter.ui.BarPressState
import com.irregular.xenopowermeter.ui.GlassRimHighlight
import com.irregular.xenopowermeter.ui.RecordingRimHighlight
import com.irregular.xenopowermeter.ui.barPressSource
import com.irregular.xenopowermeter.ui.isTabletLandscape
import com.irregular.xenopowermeter.ui.theme.AppColors
import com.kyant.backdrop.backdrops.emptyBackdrop
import com.kyant.backdrop.drawBackdrop
import com.irregular.xenopowermeter.viewmodel.WaveformViewModel

@Composable
fun MainScreen(viewModel: WaveformViewModel) {
    val isConnected by viewModel.isConnected.collectAsState()
    val isRecording by viewModel.recorder.isRecording.collectAsState()
    val isLandscape = isTabletLandscape()

    LaunchedEffect(isLandscape) {
        viewModel.setOrientation(isLandscape)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // In landscape the pager page already reserves the rail and applies the
        // shared gutters (MainActivity → RailPageStart), so the screen must not
        // add its own on top or the value card would sit 8dp further in than the
        // Settings/About columns. Portrait keeps the original 8dp.
        val edgeGutter = if (isLandscape) 0.dp else 8.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = edgeGutter, end = edgeGutter, top = 4.dp, bottom = 8.dp)
        ) {
            // ValuePanel and WaveformChart collect their own high-frequency
            // state (1Hz values / 4Hz waveform) internally, so those updates
            // recompose only their subtrees — never the button bar or the
            // screen-level layout.
            ValuePanel(viewModel)
            if (!isLandscape) {
                // Landscape moved the three actions onto the rail's glass
                // circles (MainActivity → RailActionButton); the column gives
                // their former rows to the chart.
                Spacer(Modifier.height(8.dp))
                ControlBar(
                    isConnected = isConnected,
                    isRecording = isRecording,
                    onConnect = { viewModel.connect() },
                    onDisconnect = { viewModel.disconnect() },
                    onToggleRecording = { viewModel.toggleRecording() },
                    onClear = { viewModel.clearWaveform() }
                )
            }
            // Keep the action row separated from both the readings and chart.
            Spacer(Modifier.height(8.dp))
            WaveformChart(
                viewModel = viewModel,
                modifier = Modifier.fillMaxWidth().weight(1f)
            )
        }

    }
}

/**
 * A pill of the same glass as the landscape action circles: the rim catches
 * the 45° light, a press dips the pill under a spring and pools light at the
 * finger. No ripple on purpose — glass answers with light, not ink. Disabled
 * pills neither react nor light up: their surface falls back to the muted
 * gray the old FilledTonalButtons used, and their content dims with it.
 */
@Composable
private fun GlassPill(
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    recording: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val pressState = remember(scope) { BarPressState(scope) }
    // A disabled pill drops its tint for the Material3 disabled-container
    // gray, so e.g. "record" without a device still reads as off — the old
    // FilledTonalButton look — instead of a pale but colored pill.
    // In dark mode that gray (12% onSurface) sinks into the black page, and
    // alpha-fading the dark teal makes it darker still (dark × transparent
    // × black background). Darken instead: an OPAQUE tint stepped BELOW the
    // enabled pills' colour, so the row reads bright → mid → dim while the
    // disabled pill stays legible against the black page; the "off" state
    // itself is carried by the dimmed content.
    // The red recording glass is blended upstream (RecordButton cross-fades
    // the tint), so the pill never hard-swaps between teal and red.
    val isRecordingPill = recording
    val isDark = AppColors.isDarkTheme()
    val surfaceTint = when {
        enabled -> tint
        isDark -> lerp(tint, Color.Black, 0.25f)
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    // Deep surfaces take a stronger halo; on a pale one the same alpha clips
    // to outright white instead of reading as light. These pills are small,
    // so the pool runs hotter and tighter than the bar's — at the bar's
    // levels the light measured +5 brightness, invisible under a thumb.
    val haloPeak = if (surfaceTint.luminance() < 0.5f) 0.13f else 0.085f
    // The glass node must see theme switches. Capturing surfaceTint in the
    // remembered draw lambda froze the disabled pill at the previous theme's
    // colour: composition updated (the label recoloured), the surface draw
    // didn't — the recorded pill stayed dark-disabled on a light page after
    // dark→light. So the draw reads a State instead: rememberUpdatedState
    // keeps one identity forever, and a snapshot read inside the draw scope
    // makes any colour change invalidate the layer itself. Rebuilding the
    // modifier is then only needed when the rim highlight swaps.
    val surfaceTintState = rememberUpdatedState(surfaceTint)
    val haloPeakState = rememberUpdatedState(haloPeak)
    val surface = remember(isRecordingPill) {
        Modifier.drawBackdrop(
            backdrop = emptyBackdrop(),
            shape = { RoundedCornerShape(50) },
            effects = {},
            highlight = if (isRecordingPill) RecordingRimHighlight else GlassRimHighlight,
            shadow = null,
            innerShadow = null,
            onDrawSurface = {
                drawRect(surfaceTintState.value)
            },
            onDrawFront = {
                val progress = pressState.progress.value
                if (progress > 0.001f) {
                    val peak = haloPeakState.value
                    val center = pressState.finger.value
                    val radius = size.minDimension * 1.3f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White.copy(alpha = peak * progress),
                            0.5f to Color.White.copy(alpha = peak * progress),
                            1f to Color.Transparent,
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Plus
                    )
                }
            }
        )
    }
    val interactionSource = remember { MutableInteractionSource() }
    // emptyBackdrop() gives the glass node no invalidation driver of its own:
    // after the first draw the node never re-renders, so a theme switch that
    // merely updates the draw lambda left the old colour baked in — the
    // recorded pill stayed dark-disabled on a light page after dark→light,
    // and near-black after light→dark (light's onSurface-12% over black).
    // The nav bar survives because its backdrop churns constantly. Re-key
    // the whole pill on the disabled-theme inputs so the node is torn down
    // and redrawn fresh on a theme flip; the record cross-fade keeps the
    // key stable so it still animates through modifier updates.
    key(enabled, isDark) {
        Box(
            modifier = modifier
                // The scale wraps the glass too, so the pill grows as one piece.
                .graphicsLayer {
                    val scale = 1f + 0.05f * pressState.progress.value
                    scaleX = scale
                    scaleY = scale
                }
                .then(surface)
                // Disabled pills stay inert: no press tracking, no light.
                .then(if (enabled) Modifier.barPressSource(pressState) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                )
                .defaultMinSize(minHeight = 40.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .alpha(if (enabled) 1f else 0.45f),
                verticalAlignment = Alignment.CenterVertically,
                content = content
            )
        }
    }
}

@Composable
fun ControlBar(
    isConnected: Boolean,
    isRecording: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleRecording: () -> Unit,
    onClear: () -> Unit
) {
    val barColor = AppColors.barColor()
    val buttonTextColor = AppColors.buttonTextColor()
    val connectButtonColor = AppColors.connectButtonColor()

    @Composable
    fun ConnectButton(modifier: Modifier = Modifier) {
        GlassPill(
            onClick = { if (isConnected) onDisconnect() else onConnect() },
            tint = connectButtonColor,
            modifier = modifier
        ) {
            val icon = if (isConnected) Icons.Default.LinkOff else Icons.Default.Usb
            AutoSizeButtonContent(
                icon = icon,
                text = if (isConnected) stringResource(R.string.disconnect) else stringResource(R.string.connect),
                color = buttonTextColor
            )
        }
    }

    @Composable
    fun RecordButton(modifier: Modifier = Modifier) {
        // Cross-fade the pill between the regular teal glass and the red
        // recording glass, so start/stop reads as a colour shift instead of
        // an instant swap.
        val transition by animateFloatAsState(
            targetValue = if (isRecording) 1f else 0f,
            animationSpec = tween(durationMillis = 500),
            label = "recordColorTransition"
        )
        val pillTint = lerp(barColor, lerp(barColor, Color(0xFFE53935), 0.62f), transition)
        val contentColor by animateColorAsState(
            targetValue = if (isRecording) Color.White else buttonTextColor,
            animationSpec = tween(durationMillis = 500),
            label = "recordContentColor"
        )
        val content: @Composable RowScope.() -> Unit = {
            AutoSizeButtonContent(
                icon = if (isRecording) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                text = if (isRecording) stringResource(R.string.stop) else stringResource(R.string.record),
                // The recording pill is red glass — white content keeps the
                // contrast on both the light and dark red base.
                color = contentColor
            )
        }
        GlassPill(
            onClick = onToggleRecording,
            enabled = isConnected,
            tint = pillTint,
            modifier = modifier,
            recording = isRecording,
            content = content
        )
    }

    @Composable
    fun ClearButton(modifier: Modifier = Modifier) {
        var showClearDialog by remember { mutableStateOf(false) }

        if (showClearDialog) {
            // Resolve the strings here in the page composition — where the
            // hot language switch provably re-resolves — and pass them in as
            // plain values. A Dialog captures its locals when it opens, so
            // stringResource inside the dialog can lag a language switch.
            val title = stringResource(R.string.clear_waveform_confirm_title)
            val message = stringResource(R.string.clear_waveform_confirm_message)
            val confirmLabel = stringResource(R.string.confirm_clear)
            val cancelLabel = stringResource(R.string.cancel)
            AlertDialog(
                onDismissRequest = { showClearDialog = false },
                title = { Text(title) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = {
                        showClearDialog = false
                        onClear()
                    }) {
                        Text(confirmLabel)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearDialog = false }) {
                        Text(cancelLabel)
                    }
                }
            )
        }

        GlassPill(
            onClick = { showClearDialog = true },
            enabled = !isRecording,
            tint = barColor,
            modifier = modifier
        ) {
            AutoSizeButtonContent(
                icon = Icons.Default.Clear,
                text = stringResource(R.string.clear_waveform),
                color = buttonTextColor
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ConnectButton(modifier = Modifier.weight(1f))
        ClearButton(modifier = Modifier.weight(1f))
        RecordButton(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AutoSizeButtonContent(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val textMaxWidth = (maxWidth - 17.dp).coerceAtLeast(0.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            // Platform auto-size (BasicText + TextAutoSize): the font size is
            // stepped down inside the real layout pipeline, so the label is
            // guaranteed to fit its constraints. The hand-rolled TextMeasurer
            // estimator this replaced could disagree with the actual render
            // and let "Connect Device" overflow the pill's right edge on
            // narrow phones.
            BasicText(
                text = text,
                modifier = Modifier.widthIn(max = textMaxWidth),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 7.sp,
                    maxFontSize = 13.sp,
                    stepSize = 0.5.sp
                ),
                style = TextStyle(
                    color = color,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif,
                    textAlign = TextAlign.Start
                )
            )
        }
    }
}

@Composable
fun ValuePanel(viewModel: WaveformViewModel) {
    val voltage by viewModel.currentVoltage.collectAsState()
    val current by viewModel.currentCurrent.collectAsState()
    val avgPower by viewModel.averagePower.collectAsState()
    val cardColor = AppColors.cardColor()
    val labelColor = AppColors.labelColor()
    val dividerColor = AppColors.dividerColor()
    val voltageColor = AppColors.voltageColor()
    val currentColor = AppColors.currentColor()
    val powerColor = AppColors.powerColor()
    val avgPowerColor = AppColors.avgPowerColor()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isLandscape = isTabletLandscape()
    val valueFontSize = when {
        isLandscape -> 20.sp
        screenWidthDp < 360 -> 13.sp
        else -> 15.sp
    }
    val labelFontSize = when {
        isLandscape -> 12.sp
        screenWidthDp < 360 -> 10.sp
        else -> 11.sp
    }
    val readingLineHeightMultiplier = if (isLandscape) 1.25f else 1.08f
    val readingPairGap = if (isLandscape) 4.dp else 5.dp
    // Keep the card's original height while compacting the label/value pair.
    val readingColumnHeight = with(LocalDensity.current) {
        MaterialTheme.typography.bodyLarge.lineHeight.toDp() * 2f
    }
    // The reading card is a plain solid-colour rounded rectangle: no backdrop,
    // no rim highlight, no press light — just the theme's card colour.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(cardColor, RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = if (isLandscape) 8.dp else 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier.weight(1f).height(readingColumnHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(readingPairGap, Alignment.CenterVertically)
            ) {
                Text(stringResource(R.string.voltage_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    Text(DataConverter.formatVoltage(voltage), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = voltageColor, textAlign = TextAlign.Center)
                } else {
                    AutoSizeText(DataConverter.formatVoltage(voltage), maxFontSize = valueFontSize, minFontSize = 8.sp, color = voltageColor, lineHeight = valueFontSize * readingLineHeightMultiplier)
                }
            }
            Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(dividerColor))
            Column(
                modifier = Modifier.weight(1f).height(readingColumnHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(readingPairGap, Alignment.CenterVertically)
            ) {
                Text(stringResource(R.string.current_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    Text(DataConverter.formatCurrent(current), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = currentColor, textAlign = TextAlign.Center)
                } else {
                    AutoSizeText(DataConverter.formatCurrent(current), maxFontSize = valueFontSize, minFontSize = 8.sp, color = currentColor, lineHeight = valueFontSize * readingLineHeightMultiplier)
                }
            }
            Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(dividerColor))
            Column(
                modifier = Modifier.weight(1f).height(readingColumnHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(readingPairGap, Alignment.CenterVertically)
            ) {
                Text(stringResource(R.string.power_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    Text(DataConverter.formatPower(voltage * current / 1_000_000f), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = powerColor, textAlign = TextAlign.Center)
                } else {
                    AutoSizeText(DataConverter.formatPower(voltage * current / 1_000_000f), maxFontSize = valueFontSize, minFontSize = 8.sp, color = powerColor, lineHeight = valueFontSize * readingLineHeightMultiplier)
                }
            }
            Box(Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically).background(dividerColor))
            Column(
                modifier = Modifier.weight(1f).height(readingColumnHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(readingPairGap, Alignment.CenterVertically)
            ) {
                Text(stringResource(R.string.avg_power_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    Text(DataConverter.formatPower(avgPower), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = avgPowerColor, textAlign = TextAlign.Center)
                } else {
                    AutoSizeText(DataConverter.formatPower(avgPower), maxFontSize = valueFontSize, minFontSize = 8.sp, color = avgPowerColor, lineHeight = valueFontSize * readingLineHeightMultiplier)
                }
            }
        }
    }
}

@Composable
private fun AutoSizeText(
    text: String,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Bold,
    fontFamily: FontFamily = FontFamily.Monospace,
    textAlign: TextAlign = TextAlign.Center,
    // Tight leading like the label/landscape texts; without it the value
    // inherits the theme's roomy bodyLarge line height, which pads the pair
    // asymmetrically and makes the column look off-centre.
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    // Direct TextMeasurer shrink: a linear estimate from one full-size layout
    // plus a step-down verify — at most 2-3 plain text layouts per text change.
    // The subcompose-based linear search this replaces re-ran up to 8
    // sub-compositions per value at 1 Hz forever.
    BoxWithConstraints(modifier = modifier) {
        val maxWidthPx = constraints.maxWidth
        val measurer = rememberTextMeasurer()
        val style = TextStyle(
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            textAlign = textAlign
        )
        val fontSize = remember(text, maxWidthPx) {
            var size = maxFontSize
            val full = measurer.measure(
                text, style.copy(fontSize = size), maxLines = 1, constraints = Constraints()
            )
            if (full.size.width > maxWidthPx) {
                val estimated = (maxFontSize.value * maxWidthPx / full.size.width)
                    .coerceIn(minFontSize.value, maxFontSize.value)
                size = TextUnit(estimated, TextUnitType.Sp)
                while (size > minFontSize) {
                    val layout = measurer.measure(
                        text, style.copy(fontSize = size), maxLines = 1, constraints = Constraints()
                    )
                    if (layout.size.width <= maxWidthPx) break
                    size = TextUnit(size.value - 1f, TextUnitType.Sp)
                }
            }
            size
        }
        Text(
            text,
            modifier = Modifier,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            fontFamily = fontFamily,
            color = color,
            textAlign = textAlign,
            maxLines = 1
        )
    }
}

@Composable
fun WaveformChart(
    viewModel: WaveformViewModel,
    modifier: Modifier = Modifier
) {
    val data by viewModel.waveformData.collectAsState()
    val visibleTimeMs by viewModel.visibleTimeMs.collectAsState()
    val gridColor = AppColors.gridColor()
    val axisLabelColor = AppColors.axisLabelColor()
    val chartBg = AppColors.chartBg()
    val voltageColor = AppColors.voltageColor()
    val currentColor = AppColors.currentColor()
    val powerColor = AppColors.powerColor()
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val isLandscape = isTabletLandscape()
    val numTimeTicks = if (isLandscape) 8 else 5

    // The window rides on the newest sample so the trace scrolls under a fixed
    // "now" at the right edge. A session that was just started has no full
    // window of history behind it though, and anchoring on its first samples
    // pushed the axis into negative time ("-7s ... 0s"). While the session is
    // younger than one window the axis therefore stays at [0, span] and the
    // trace grows in from the left edge; at the moment elapsed reaches the span
    // both rules give the same window, so the hand-over is seamless rather than
    // a jump.
    val sessionEnd = if (data.isNotEmpty()) data.last().timeMs else 0L
    val windowEnd = maxOf(sessionEnd, visibleTimeMs)
    val windowStart = windowEnd - visibleTimeMs

    val leftMetric = AppSettings.chartAxisLeft
    val rightMetric = AppSettings.chartAxisRight

    // One pass over the data gathers min/max for every metric so either side
    // can pick its axis from the same snapshot; power is derived per point.
    val niceRange = remember(data, AppSettings.chartScaleMode, leftMetric, rightMetric) {
        var vMin = Float.MAX_VALUE; var vMax = -Float.MAX_VALUE
        var iMin = Float.MAX_VALUE; var iMax = -Float.MAX_VALUE
        var pMin = Float.MAX_VALUE; var pMax = -Float.MAX_VALUE
        for (point in data) {
            val v = point.voltage
            val i = point.currentUa
            val p = v * i / 1_000_000f
            if (v < vMin) vMin = v
            if (v > vMax) vMax = v
            if (i < iMin) iMin = i
            if (i > iMax) iMax = i
            if (p < pMin) pMin = p
            if (p > pMax) pMax = p
        }
        fun axisFor(metric: ChartAxisMetric): NiceAxisRange? {
            if (metric == ChartAxisMetric.NONE) return null
            if (AppSettings.chartScaleMode == AppSettings.ChartScaleMode.FULL_RANGE) {
                return fullRangeAxisFor(metric)
            }
            if (data.isEmpty()) return emptyDataAxisFor(metric)
            val min: Float
            val max: Float
            when (metric) {
                ChartAxisMetric.VOLTAGE -> { min = vMin; max = vMax }
                ChartAxisMetric.CURRENT -> { min = iMin; max = iMax }
                else -> { min = pMin; max = pMax }
            }
            return computeNiceRange(min, max, 2.00f)
        }
        axisFor(leftMetric) to axisFor(rightMetric)
    }

    val (leftRange, rightRange) = niceRange

    // Sizes were tuned in raw px on a ~2.75x-density screen and are re-expressed
    // in dp so text and layout scale with display density.
    val density = LocalDensity.current
    val axisTextSizePx = with(density) {
        (if (isLandscape) 11f else if (screenWidth < 360) 8f else 9.5f).dp.toPx()
    }
    val timeTextSizePx = axisTextSizePx + with(density) { 1.dp.toPx() }

    // Reused across draws; recreated only when theme colors or sizing change.
    val gridPaint = remember(gridColor) {
        android.graphics.Paint().apply {
            color = gridColor.toArgb(); strokeWidth = 1f
            style = android.graphics.Paint.Style.STROKE
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(6f, 4f), 0f)
        }
    }
    // Each side's tick labels take the color of the metric bound to it. With
    // no metric on a side nothing is labelled, so the axis color is harmless.
    val leftTickColor = when (leftMetric) {
        ChartAxisMetric.VOLTAGE -> voltageColor
        ChartAxisMetric.CURRENT -> currentColor
        ChartAxisMetric.POWER -> powerColor
        ChartAxisMetric.NONE -> axisLabelColor
    }
    val rightTickColor = when (rightMetric) {
        ChartAxisMetric.VOLTAGE -> voltageColor
        ChartAxisMetric.CURRENT -> currentColor
        ChartAxisMetric.POWER -> powerColor
        ChartAxisMetric.NONE -> axisLabelColor
    }
    val leftTickPaint = remember(leftTickColor, axisTextSizePx) {
        android.graphics.Paint().apply {
            color = leftTickColor.toArgb(); textSize = axisTextSizePx
            isAntiAlias = true; isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.RIGHT
        }
    }
    val rightTickPaint = remember(rightTickColor, axisTextSizePx) {
        android.graphics.Paint().apply {
            color = rightTickColor.toArgb(); textSize = axisTextSizePx
            isAntiAlias = true; isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.LEFT
        }
    }
    val timePaint = remember(axisLabelColor, timeTextSizePx) {
        android.graphics.Paint().apply {
            color = axisLabelColor.toArgb(); textSize = timeTextSizePx
            isAntiAlias = true; isFakeBoldText = true
            // Centred on its gridline: the old LEFT alignment compensated for
            // a two-character "0s" with a fixed 7dp nudge, which only happens
            // to be half a label. Once the axis reaches "2m05s" that nudge is
            // nowhere near half a label and both end ticks ran into the plot.
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    // Trace paths are reused across publishes: reallocating two Paths every
    // 250 ms publish churned the heap four times a second for objects whose
    // size only depends on the point count.
    val leftPath = remember { Path() }
    val rightPath = remember { Path() }
    val traceStrokePx = with(density) { 1.dp.toPx() }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = chartBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Sizes were tuned in raw px on a ~2.75x-density screen and are
                // re-expressed in dp so text and layout scale with display density.
                // A side with no metric keeps only a slim margin so the trace
                // does not touch the card edge.
                val hasLeftAxis = leftMetric != ChartAxisMetric.NONE
                val hasRightAxis = rightMetric != ChartAxisMetric.NONE
                val axisWidth = (if (isLandscape) 44f else if (screenWidth < 360) 29f else 36f).dp.toPx()
                val bareMargin = 8f.dp.toPx()
                val leftAxisW = if (hasLeftAxis) axisWidth else bareMargin
                val rightAxisW = if (hasRightAxis) axisWidth else bareMargin
                val topPad = (if (isLandscape) 13f else 9f).dp.toPx()
                val bottomPad = (if (isLandscape) 29f else if (screenWidth < 360) 20f else 23f).dp.toPx()
                val chartLeft = leftAxisW
                val chartRight = size.width - rightAxisW
                val chartTop = topPad
                val chartBottom = size.height - bottomPad
                // Tick-label offsets, resolved once per draw instead of once
                // per tick inside the loops below.
                val tickLabelPadPx = 5.dp.toPx()
                val tickLabelBaselinePx = 4.dp.toPx()
                val timeTickBaselinePx = bottomPad - tickLabelBaselinePx
                val drawWidth = chartRight - chartLeft
                val drawHeight = chartBottom - chartTop

                // Horizontal gridlines follow whichever axis sits on the left;
                // with no left axis the right axis drives them instead.
                val gridRange = if (hasLeftAxis) leftRange else rightRange
                val gridSteps = gridRange?.steps ?: 0
                for (i in 0..gridSteps) {
                    val y = chartTop + drawHeight * (1f - i.toFloat() / gridSteps)
                    drawContext.canvas.nativeCanvas.drawLine(chartLeft, y, chartRight, y, gridPaint)
                }

                if (hasLeftAxis && leftRange != null) {
                    for (i in 0..leftRange.steps) {
                        val y = chartTop + drawHeight * (1f - i.toFloat() / leftRange.steps)
                        drawContext.canvas.nativeCanvas.drawText(
                            formatAxisMetric(leftRange.tickValue(i), leftMetric),
                            chartLeft - tickLabelPadPx, y + tickLabelBaselinePx, leftTickPaint
                        )
                    }
                }

                if (hasRightAxis && rightRange != null) {
                    for (i in 0..rightRange.steps) {
                        val y = chartTop + drawHeight * (1f - i.toFloat() / rightRange.steps)
                        drawContext.canvas.nativeCanvas.drawText(
                            formatAxisMetric(rightRange.tickValue(i), rightMetric),
                            chartRight + tickLabelPadPx, y + tickLabelBaselinePx, rightTickPaint
                        )
                    }
                }

                val numTimeTicksLocal = numTimeTicks

                for (i in 0..numTimeTicksLocal) {
                    val fraction = i.toFloat() / numTimeTicksLocal
                    val x = chartLeft + fraction * drawWidth
                    val timeMs = windowStart + (fraction * visibleTimeMs).toLong()
                    drawContext.canvas.nativeCanvas.drawLine(x, chartTop, x, chartBottom, gridPaint)
                    val totalSec = timeMs / 1000
                    // Seconds while the tick is still in the first minute,
                    // minutes once it is past it ("59s", "1m00s"). The old test
                    // looked at the window *length* — always 5 s or 8 s — so a
                    // two-minute session kept labelling its axis "125s".
                    val timeLabel = if (totalSec < 60L) {
                        String.format("%ds", totalSec)
                    } else {
                        String.format("%dm%02ds", totalSec / 60, totalSec % 60)
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        timeLabel, x, chartBottom + timeTickBaselinePx, timePaint
                    )
                }

                if (data.isEmpty()) return@Canvas

                val leftAxis = if (hasLeftAxis) leftRange else null
                val rightAxis = if (hasRightAxis) rightRange else null

                leftPath.rewind()
                rightPath.rewind()

                var previousSegment: Long? = null
                data.forEach { point ->
                    val xFraction = (point.timeMs - windowStart).toFloat() / visibleTimeMs
                    val x = chartLeft + xFraction * drawWidth
                    val newSegment = point.segmentId != previousSegment
                    // A missing run of original packets is empty space,
                    // not a measured ramp between two sampled values.
                    if (leftAxis != null) {
                        val y = (
                            chartTop + drawHeight *
                                (1f - leftAxis.fractionOf(point.axisValue(leftMetric)))
                            ).coerceIn(chartTop, chartBottom)
                        if (newSegment) leftPath.moveTo(x, y) else leftPath.lineTo(x, y)
                    }
                    if (rightAxis != null) {
                        val y = (
                            chartTop + drawHeight *
                                (1f - rightAxis.fractionOf(point.axisValue(rightMetric)))
                            ).coerceIn(chartTop, chartBottom)
                        if (newSegment) rightPath.moveTo(x, y) else rightPath.lineTo(x, y)
                    }
                    previousSegment = point.segmentId
                }

                if (leftAxis != null) drawPath(leftPath, leftTickColor, style = Stroke(traceStrokePx))
                if (rightAxis != null) drawPath(rightPath, rightTickColor, style = Stroke(traceStrokePx))
            }
        }
    }
}

