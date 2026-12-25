package com.irregular.xenopowermeter.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.AppSettings
import com.irregular.xenopowermeter.AppSettings.ChartAxisMetric
import com.irregular.xenopowermeter.data.converter.DataConverter
import com.haooz.nexioui.button.ButtonDefaults
import com.haooz.nexioui.button.FlatTextButton
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.overlaydialog.OverlayDialog
import com.haooz.nexioui.text.NexioText
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.softglass.shape.ContinuousRoundedRectangle
import com.irregular.xenopowermeter.ui.isTabletLandscape
import com.irregular.xenopowermeter.viewmodel.WaveformViewModel
import com.irregular.xenopowermeter.ui.glassDragTransform
import com.haooz.nexioui.theme.NexioTheme
import com.irregular.xenopowermeter.ui.theme.XenoMotion
import com.irregular.xenopowermeter.ui.theme.XenoTheme

@Composable
fun MainScreen(
    viewModel: WaveformViewModel,
    topInset: Dp,
) {
    val isConnected by viewModel.isConnected.collectAsState()
    val isRecording by viewModel.recorder.isRecording.collectAsState()
    val isLandscape = isTabletLandscape()
    val landscapeChartWindow = AppSettings.chartLandscapeWindow
    val statusBarTop = topInset

    LaunchedEffect(isLandscape, landscapeChartWindow) {
        viewModel.setOrientation(isLandscape, landscapeChartWindow)
    }

    // Sampling source for the value card and the three action pills. The
    // glass sits on flat page background, and the old sampling layer recorded
    // nothing but that one colour — so the layer is gone entirely. The source
    // is now a bare canvas painting the page colour over the WHOLE sampling
    // clip (nativeCanvas.drawColor fills the clip regardless of the record
    // translate, exactly the dialog's underlay recipe). A canvas source has
    // no bounds: the card can be dragged past the screen edge, and in
    // landscape the extended record node never reached the screen edge anyway
    // (the page is narrower than the screen by the rail insets), so the
    // grey-block class of bugs is impossible by construction.
    val pageBgColorState = rememberUpdatedState(NexioTheme.colorScheme.background)
    val pageFlatOnDraw: DrawScope.() -> Unit = remember {
        {
            drawContext.canvas.nativeCanvas.drawColor(
                pageBgColorState.value.toArgb(),
                android.graphics.BlendMode.SRC,
            )
        }
    }
    val pageBackdrop = rememberCanvasBackdrop(pageFlatOnDraw)

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexioTheme.colorScheme.background)
        )
        // In landscape the pager page already reserves the rail and applies the
        // shared gutters (MainActivity → RailPageStart), so the screen must not
        // add its own on top or the value card would sit 8dp further in than the
        // Settings/About columns. Portrait keeps the original 8dp.
        val edgeGutter = if (isLandscape) 0.dp else 8.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = edgeGutter,
                    end = edgeGutter,
                    top = statusBarTop + 4.dp,
                    bottom = 8.dp
                )
        ) {
            // ValuePanel and WaveformChart collect their own high-frequency
            // state (1Hz values / 4Hz waveform) internally, so those updates
            // recompose only their subtrees — never the button bar or the
            // screen-level layout.
            ValuePanel(viewModel, backdrop = pageBackdrop)
            if (!isLandscape) {
                // Landscape moved the three actions onto the rail's glass
                // circles (MainActivity → RailActionButton); the column gives
                // their former rows to the chart.
                Spacer(Modifier.height(8.dp))
                ControlBar(
                    isConnected = isConnected,
                    isRecording = isRecording,
                    backdrop = pageBackdrop,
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
 * A pill wearing NexioUI's soft-glass material: the same blur + soft-glass
 * shader + follow-the-finger press highlight that the library's own
 * TextButton / IconButton use, so the three home actions belong to one glass
 * family with the bottom bar and the tablet rail. The surface samples
 * [backdrop], a page-level layer that does not contain the pills themselves —
 * a layer must never sample the content it is recording.
 *
 * No ripple on purpose: glass answers with light, not ink. Disabled pills keep
 * the old colour logic (the muted gray on a pale page, a darkened teal on the
 * black one) and dim their content.
 */
@Composable
private fun GlassPill(
    onClick: () -> Unit,
    onClickLabel: String,
    tint: Color,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val animationScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val colors = XenoTheme.colors
    val isDark = colors.isDark
    val surfaceTint = when {
        enabled -> tint
        isDark -> lerp(tint, colors.glassDisabledBlend, 0.25f)
        // Opaque on purpose: the glass fill treats the colour as paint and
        // drops its alpha, so a 12%-black tint would land as solid graphite.
        // Composite it over the page first — the same light gray the old
        // disabled container showed.
        else -> NexioTheme.colorScheme.onSurface
            .copy(alpha = 0.12f)
            .compositeOver(NexioTheme.colorScheme.background)
    }
    val isDarkState = rememberUpdatedState(isDark)
    val highlight = remember(animationScope) {
        InteractiveHighlight(animationScope = animationScope, isDark = { isDarkState.value })
    }
    // The material recipe is the library's own: chromeGlassStyle applies the
    // tier's refraction / edge light, CustomizeFill carries the app's teal.
    val style = remember(isDark, surfaceTint) {
        NexioMaterial.chromeGlassStyle(
            isDark = isDark,
            fill = CustomizeFill(surfaceTint),
            tone = BrightTone,
        )
    }
    val glassBlurDp = NexioMaterial.glassBlurDp()
    val effectsOn = NexioMaterial.glassEffectsEnabled()
    val shape = remember { ContinuousCapsule() }
    val shapeBlock: () -> Shape = remember(shape) { { shape } }
    val effects: GlassEffectScope.() -> Unit = remember(glassBlurDp, effectsOn, style) {
        {
            if (effectsOn) {
                blur(glassBlurDp.dp.toPx())
                runtimeShaderEffect(
                    // The key is the program cache id: different sizes must not
                    // share it, or their uniforms overwrite each other.
                    key = "XenoGlassPill_${size.width.toInt()}x${size.height.toInt()}",
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlassLive(style = style, panelWidth = size.width, panelHeight = size.height, padding = padding)
                }
            }
        }
    }
    // No-material tier only: the glass shader is what normally paints the fill,
    // so without it the container colour has to step in or the pill becomes a
    // hole. The 3% press veil is the library's own (TextButton → buttonOnDrawSurface).
    val onDrawSurface: DrawScope.() -> Unit = remember(surfaceTint, highlight) {
        {
            drawRect(surfaceTint)
            drawRect(colors.glassPressHighlight.copy(alpha = 0.03f * highlight.pressProgress))
        }
    }
    // drawBackdrop is @Composable — call directly, never wrap in remember.
    val surface = Modifier.drawBackdrop(
        backdrop = backdrop,
        shadow = null,
        shape = shapeBlock,
        effects = effects,
        onDrawSurface = if (effectsOn) null else onDrawSurface,
        // The press scale and the drag stretch ride the glass layer, so the
        // pill and its label deform as one piece.
        layerBlock = {
            val drag = glassDragTransform(
                width = size.width,
                height = size.height,
                pressProgress = highlight.pressProgress,
                offset = highlight.offset,
                density = this,
            )
            scaleX = drag.scaleX
            scaleY = drag.scaleY
        },
    )
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .graphicsLayer {
                // The translate lives one layer above the glass, exactly as in
                // TextButton: the finger drags the whole pill while the stretch
                // stays inside the glass node.
                clip = false
                // tanh-damped translation: the pill leans towards the finger
                // without ever leaving its slot.
                val drag = glassDragTransform(
                    width = size.width,
                    height = size.height,
                    pressProgress = highlight.pressProgress,
                    offset = highlight.offset,
                    density = this,
                )
                translationX = drag.translationX
                translationY = drag.translationY
            }
    ) {
        Box(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClickLabel = onClickLabel,
                    role = Role.Button,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onClick()
                    }
                )
                .then(surface)
                // The light sits above the glass but under the label, the same
                // order TextButton uses.
                .then(highlight.modifier)
                // The library's full drag tracker — not the press-only one.
                // Press-only never reports a position, so the spotlight stayed
                // pinned to its initial point and the drag offset never left
                // zero. This tracker never consumes the pointer either, so the
                // clickable above still gets its tap and a pager swipe still
                // reaches the pager.
                .then(if (enabled) highlight.gestureModifier else Modifier)
                // The original footprint: a 40dp capsule with a 12/10 inset.
                // TextButton's 48dp + 12/12 read a full size too big here.
                .defaultMinSize(minHeight = 40.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.alpha(if (enabled) 1f else 0.45f),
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
    backdrop: GlassBackdrop,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onToggleRecording: () -> Unit,
    onClear: () -> Unit
) {
    val colors = XenoTheme.colors
    val barColor = colors.bar
    val buttonTextColor = colors.buttonText
    val connectButtonColor = colors.connectButton

    @Composable
    fun ConnectButton(modifier: Modifier = Modifier) {
        GlassPill(
            onClick = { if (isConnected) onDisconnect() else onConnect() },
            onClickLabel = stringResource(
                if (isConnected) R.string.disconnect else R.string.connect
            ),
            tint = connectButtonColor,
            backdrop = backdrop,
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
            animationSpec = XenoMotion.RecordFloatSpring,
            label = "recordColorTransition"
        )
        val recordingAccent = colors.recordingAccent
        val pillTint = lerp(barColor, lerp(barColor, recordingAccent, 0.62f), transition)
        val contentColor by animateColorAsState(
            targetValue = if (isRecording) colors.recordingContent else buttonTextColor,
            animationSpec = XenoMotion.RecordColorSpring,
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
            onClickLabel = stringResource(
                if (isRecording) R.string.stop else R.string.record
            ),
            enabled = isConnected,
            tint = pillTint,
            backdrop = backdrop,
            modifier = modifier,
            content = content
        )
    }

    @Composable
    fun ClearButton(modifier: Modifier = Modifier) {
        var showClearDialog by remember { mutableStateOf(false) }

        // Resolve the strings here in the page composition — where the
        // hot language switch provably re-resolves — and pass them in as
        // plain values. 正文删除后，问句那行直接作为弹窗标题。
        val title = stringResource(R.string.clear_waveform_confirm_message)
        val confirmLabel = stringResource(R.string.confirm_clear)
        val cancelLabel = stringResource(R.string.cancel)

        // NexioUI 玻璃确认弹窗：渲染进根 Scaffold 的弹层槽。
        // 填充/文字色对齐快捷菜单（蓝青玻璃 + 85% 黑标题）。
        OverlayDialog(
            show = showClearDialog,
            onDismissRequest = { showClearDialog = false },
            title = title,
                    titleColor = colors.dialogTitle,
            fill = CustomizeFill(colors.bar.copy(alpha = 0.58f)),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FlatTextButton(
                    text = cancelLabel,
                    onClick = { showClearDialog = false },
                    modifier = Modifier.weight(1f),
                textColor = colors.menuTitle,
                // 深色档 White@0.14：按钮面从暗玻璃上浮出来（见 MainActivity 同款注释）。
                colors = ButtonDefaults.textButtonColors(
                                color = colors.cancelButtonGlass,
                    alpha = if (colors.isDark) 0.14f else 0.10f,
                ),
                )
                FlatTextButton(
                    text = confirmLabel,
                    onClick = {
                        showClearDialog = false
                        onClear()
                    },
                    modifier = Modifier.weight(1f),
                    textColor = colors.onDestructiveAction,
                    colors = ButtonDefaults.textButtonColors(
                            color = colors.destructiveAction,
                        alpha = 1f,
                    ),
                )
            }
        }

        GlassPill(
            onClick = { showClearDialog = true },
            onClickLabel = stringResource(R.string.clear_waveform),
            enabled = !isRecording,
            tint = barColor,
            backdrop = backdrop,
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
        modifier = Modifier
            .fillMaxWidth()
            // The pills translate with the finger, but a translated sibling
            // still paints in declaration order: the chart is declared after
            // this row, so dragging a pill down put it *under* the chart. The
            // z-index lifts the whole row above its siblings — downward over
            // the chart, and it stays above the value card on the way up.
            .zIndex(1f),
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

/**
 * 首页读数卡：静态软玻璃——采样页面底色、chrome 玻璃样式（材质着色器自带
 * 边缘高光）。卡片是纯展示件，不做任何交互（无按压/拖拽形变与手势层），
 * 形状与成色恒定。
 */
@Composable
private fun GlassReadingCard(
    backdrop: GlassBackdrop,
    tint: Color,
    modifier: Modifier = Modifier,
    // 无材质档的兜底面色：玻璃填充色带复合补偿，直接当实色用会偏，
    // 所以这里用未经补偿的原卡片色。
    fallbackColor: Color,
    content: @Composable () -> Unit,
) {
    val isDark = XenoTheme.colors.isDark
    // 全宽大面板用大基调（与底栏一致）；填充即补偿后的卡片色，读数的对比度不变。
    // 边缘高光由 softglass 材质着色器自己画，无需额外描边参数。
    val style = remember(isDark, tint) {
        NexioMaterial.chromeGlassStyle(
            isDark = isDark,
            fill = CustomizeFill(tint),
            tone = BrightLargeTone,
        )
    }
    val glassBlurDp = NexioMaterial.glassBlurDp()
    val effectsOn = NexioMaterial.glassEffectsEnabled()
    val shape = remember { ContinuousRoundedRectangle(12.dp) }
    val shapeBlock: () -> Shape = remember(shape) { { shape } }
    val effects: GlassEffectScope.() -> Unit = remember(glassBlurDp, effectsOn, style) {
        {
            if (effectsOn) {
                blur(glassBlurDp.dp.toPx())
                runtimeShaderEffect(
                    // 不同尺寸不得共享 program 缓存键，否则 uniforms 互相覆写。
                    key = "XenoGlassReadingCard_${size.width.toInt()}x${size.height.toInt()}",
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    // 矩形卡必须显式给着色器圆角：药丸是胶囊（默认≈高度一半）
                    // 省略无碍，矩形卡缺省会被着色器画成大圆角。
                    applySoftGlassLive(
                        style = style,
                        panelWidth = size.width,
                        panelHeight = size.height,
                        padding = padding,
                        radiusPx = 12.dp.toPx(),
                    )
                }
            }
        }
    }
    // 无材质档兜底：玻璃关时容器色顶上。
    val onDrawSurface: DrawScope.() -> Unit = remember(fallbackColor) {
        { drawRect(fallbackColor) }
    }
    Box(
        modifier = modifier.then(
            // drawBackdrop is @Composable — call directly, never wrap in remember.
            Modifier.drawBackdrop(
                backdrop = backdrop,
                shadow = null,
                shape = shapeBlock,
                effects = effects,
                onDrawSurface = if (effectsOn) null else onDrawSurface,
            )
        ),
    ) {
        content()
    }
}

@Composable
fun ValuePanel(viewModel: WaveformViewModel, backdrop: GlassBackdrop) {
    val voltage by viewModel.currentVoltage.collectAsState()
    val current by viewModel.currentCurrent.collectAsState()
    val avgPower by viewModel.averagePower.collectAsState()
    val colors = XenoTheme.colors
    val cardColor = colors.card
    val labelColor = colors.label
    val dividerColor = colors.divider
    val voltageColor = colors.voltage
    val currentColor = colors.current
    val powerColor = colors.power
    val avgPowerColor = colors.avgPower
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
        24.sp.toDp() * 2f
    }
    GlassReadingCard(
        backdrop = backdrop,
        tint = colors.cardGlassTint,
        fallbackColor = cardColor,
        modifier = Modifier.fillMaxWidth().zIndex(2f),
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
                NexioText(stringResource(R.string.voltage_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    NexioText(DataConverter.formatVoltage(voltage), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = voltageColor, textAlign = TextAlign.Center)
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
                NexioText(stringResource(R.string.current_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    NexioText(DataConverter.formatCurrent(current), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = currentColor, textAlign = TextAlign.Center)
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
                NexioText(stringResource(R.string.power_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    NexioText(DataConverter.formatPower(voltage * current / 1_000_000f), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = powerColor, textAlign = TextAlign.Center)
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
                NexioText(stringResource(R.string.avg_power_label), fontSize = labelFontSize, lineHeight = labelFontSize * readingLineHeightMultiplier, color = labelColor, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                if (isLandscape) {
                    NexioText(DataConverter.formatPower(avgPower), fontSize = valueFontSize, lineHeight = valueFontSize * readingLineHeightMultiplier, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = avgPowerColor, textAlign = TextAlign.Center)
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
        NexioText(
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
    val colors = XenoTheme.colors
    val gridColor = colors.grid
    val axisLabelColor = colors.axisLabel
    val chartBg = colors.chartBackground
    val voltageColor = colors.voltage
    val currentColor = colors.current
    val powerColor = colors.power
    val screenWidth = LocalConfiguration.current.screenWidthDp
    val isLandscape = isTabletLandscape()
    // 12 s divides evenly into six 2 s steps; 8 s and 16 s keep eight
    // steps (1 s and 2 s), so each label lands on a whole second.
    val numTimeTicks = when {
        !isLandscape -> 5
        visibleTimeMs == 12_000L -> 6
        else -> 8
    }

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
        shape = ContinuousRoundedRectangle(12.dp)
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
                val tickLabelPadPx = 5.dp.toPx()
                val tickLabelBaselinePx = 4.dp.toPx()
                val tickLabelMarginPx = 6f.dp.toPx()
                // 刻度全量显示：轴沟槽取「预设宽」与「该侧最宽刻度实测宽 +
                // 标签间距 + 6dp 角部余量」的较大者——AUTO 空数据轴、µA/mW
                // 长标签、未来任何格式改动都不会再被卡片边缘裁字。
                val leftAxisW = if (hasLeftAxis && leftRange != null) {
                    maxOf(
                        axisWidth,
                        (0..leftRange.steps).maxOf {
                            leftTickPaint.measureText(
                                formatAxisMetric(leftRange.tickValue(it), leftMetric)
                            )
                        } + tickLabelPadPx + tickLabelMarginPx,
                    )
                } else bareMargin
                val rightAxisW = if (hasRightAxis && rightRange != null) {
                    maxOf(
                        axisWidth,
                        (0..rightRange.steps).maxOf {
                            rightTickPaint.measureText(
                                formatAxisMetric(rightRange.tickValue(it), rightMetric)
                            )
                        } + tickLabelPadPx + tickLabelMarginPx,
                    )
                } else bareMargin
                val topPad = (if (isLandscape) 13f else 9f).dp.toPx()
                val bottomPad = (if (isLandscape) 29f else if (screenWidth < 360) 20f else 23f).dp.toPx()
                val chartLeft = leftAxisW
                val chartRight = size.width - rightAxisW
                val chartTop = topPad
                val chartBottom = size.height - bottomPad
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
