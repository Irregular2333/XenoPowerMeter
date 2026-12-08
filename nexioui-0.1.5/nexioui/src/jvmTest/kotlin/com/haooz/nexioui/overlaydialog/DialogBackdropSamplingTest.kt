package com.haooz.nexioui.overlaydialog

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.material.NexioMaterialLevel
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.platform.isRuntimeShaderEffectSupported
import com.haooz.softglass.platform.isSoftGlassShaderAvailable
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * 手机预测返回把面板推过页面的有限录制边界时，透明采样不能把浅色玻璃染灰。
 *
 * 用真实 DialogContent 的 shader、两层 graphicsLayer 和有界 LayerBackdrop 复现旧路径；
 * CanvasBackdrop 只作为无限同色参考，以及实际页面采样之前的缺失区域补色。
 * 修复分支只复用 MainActivity 的组合源；三种源都保持默认 shader，比较前置补底契约。
 * 此处覆盖源外透明区，不作为 Android/HWUI 裁剪的复现证据；
 * 效果输入晚出现的缺口另由 DialogBackdropFallbackShaderTest 验证。
 */
class DialogBackdropSamplingTest {

    @Test
    fun pageColorUnderBoundedBackdropPreventsPredictiveBackGrayBand() {
        val previousLevel = NexioMaterial.level
        val previousDark = GlassEnvironment.isDark
        val previousWallpaper = GlassEnvironment.hasWallpaper
        val previousDensity = GlassEnvironment.density
        try {
            NexioMaterial.level = NexioMaterialLevel.Soft
            GlassEnvironment.update(isDark = false, hasWallpaper = true, density = 1f)
            assertTrue(isRenderEffectSupported(), "本测试必须运行真实 RenderEffect，不能实色降级")
            assertTrue(isRuntimeShaderEffectSupported(), "本测试必须运行 SoftGlass runtime shader")
            assertTrue(isSoftGlassShaderAvailable(), "SoftGlass shader 不可用，不能把降级结果当作通过")
            assertTrue(NexioMaterial.isSoft() && NexioMaterial.glassEffectsEnabled())

            for (scenario in listOf(Scenario(400, 880, 1f), Scenario(1440, 3168, 3.8375f))) {
                GlassEnvironment.update(density = scenario.density)
                for (contentHeight in listOf(120, 180)) {
                    var oldPathReproduced = false
                    val evidence = mutableListOf<String>()
                    for (progress in listOf(0f, 0.1f, 0.25f, 0.45f, 0.65f)) {
                        val reference = render(Source.Infinite, contentHeight, progress, scenario)
                        val bounded = render(Source.Bounded, contentHeight, progress, scenario)
                        val filled = render(Source.FilledBounded, contentHeight, progress, scenario)
                        assertEquals(reference.panelHeight, bounded.panelHeight)
                        assertEquals(reference.panelHeight, filled.panelHeight)
                        val region = visibleGlassRegion(reference.panelHeight, progress, scenario)
                        val label = "$scenario, contentHeight=$contentHeight, progress=$progress, region=$region"

                        // 所有源都只有 F5F5F5，内容 Box 无绘制。只有实际 shader 能产生青色面色；
                        // 禁用玻璃 / shader 只剩页面原色，不能令下面的像素对比假通过。
                        val center = reference.colorAt(
                            (region.left + region.right) / 2,
                            (region.top + region.bottom) / 2,
                        )
                        assertTrue(
                            rgbDistance(center, PageRgb) >= 8,
                            "参考玻璃没有产生材质颜色，疑似实色降级或 shader 未绘制：$label",
                        )

                        val oldError = compare(bounded, reference, region)
                        val fixedError = compare(filled, reference, region)
                        evidence += "$progress: old=$oldError, filled=$fixedError"
                        assertTrue(
                            fixedError.p95 <= 3 && fixedError.worstRowMedian <= 3,
                            "页面底色补齐后仍有可见玻璃偏色：$label, $fixedError",
                        )
                        if (progress == 0f) {
                            // 首帧录制或坐标未准备好也会造成色差，不能冒充越界复现。
                            assertTrue(
                                oldError.p95 <= 3 && oldError.worstRowMedian <= 3,
                                "尚未越界的旧源应与参考一致；请检查录制预热和坐标：$label, $oldError",
                            )
                        } else if (oldError.changedRowRun >= 3) {
                            oldPathReproduced = true
                        }
                    }
                    assertTrue(
                        oldPathReproduced,
                        "JVM 没有复现旧有界源的连续灰带，不能据此声称手机问题已验证。" +
                            " $scenario, contentHeight=$contentHeight, $evidence",
                    )
                }
            }
        } finally {
            NexioMaterial.level = previousLevel
            GlassEnvironment.update(
                isDark = previousDark,
                hasWallpaper = previousWallpaper,
                density = previousDensity,
            )
        }
    }

    private fun render(source: Source, contentHeight: Int, progress: Float, scenario: Scenario): RenderedDialog {
        val panelHeight = mutableIntStateOf(0)
        var windowSize = IntSize.Zero
        var largeScreen = true
        var recordedBackdrop: LayerBackdrop? = null
        val backgroundPaint = org.jetbrains.skia.Paint().apply {
            color = PageColor.toArgb()
            blendMode = org.jetbrains.skia.BlendMode.SRC
        }
        val scene = ImageComposeScene(
            width = scenario.width,
            height = scenario.height,
            density = Density(scenario.density),
        ) {
            NexioTheme(
                isDark = false,
                colorScheme = NexioLightColorScheme.copy(background = PageColor),
            ) {
                windowSize = LocalWindowInfo.current.containerSize
                largeScreen = DialogDefaults.isLargeScreen()
                val pageBackdrop = rememberLayerBackdrop()
                recordedBackdrop = pageBackdrop
                val infiniteBackdrop = rememberCanvasBackdrop { drawRect(PageColor) }
                // Android 用 drawColor(..., SRC)；Skia 用 drawPaint(..., SRC) 填同一实际 clip。
                val fullClipBackdrop = rememberCanvasBackdrop {
                    drawContext.canvas.nativeCanvas.drawPaint(backgroundPaint)
                }
                // 顺序与 App 修复相同：先补底色，再叠加真实有限页面。
                val filledBackdrop = rememberCombinedBackdrop(fullClipBackdrop, pageBackdrop)
                val selectedBackdrop = when (source) {
                    Source.Bounded -> pageBackdrop
                    Source.FilledBounded -> filledBackdrop
                    Source.Infinite -> infiniteBackdrop
                }
                Box(Modifier.fillMaxSize().background(PageColor)) {
                    // 独立兄弟层：DialogContent 永远不进入自身采样源。
                    Box(
                        Modifier.fillMaxSize()
                            .layerBackdrop(pageBackdrop, recordKey = Unit)
                            .background(PageColor),
                    )
                    DialogContent(
                        title = null,
                        titleColor = Color.Black,
                        summary = null,
                        summaryColor = Color.Black,
                        backgroundColor = PageColor,
                        outsideMargin = DialogDefaults.outsideMargin,
                        insideMargin = DialogDefaults.insideMargin,
                        defaultWindowInsetsPadding = false,
                        backProgress = remember { Animatable(progress) },
                        dialogHeightPx = panelHeight,
                        intercepting = false,
                        onDismissRequest = null,
                        // 对应 DialogContentLayout 的正常入场图层；内部还保留预测返回图层。
                        modifier = Modifier.graphicsLayer { alpha = 1f },
                        liquidGlassBackdrop = selectedBackdrop,
                        // Xeno AppColors.LightBarColor + 三个 OverlayDialog 的实际填充参数。
                        fill = CustomizeFill(Color(0xFFBDE5E9).copy(alpha = 0.58f)),
                    ) {
                        // 无文字、按钮或不透明表面，整个内区都可测玻璃 RGB。
                        Box(Modifier.fillMaxWidth().height(contentHeight.dp))
                    }
                }
            }
        }
        try {
            // 首帧建立坐标/录制页层，随后让面板高度和预测返回变换完成绘制失效。
            repeat(8) { scene.render().close() }
            assertEquals(IntSize(scenario.width, scenario.height), windowSize, "离屏窗口尺寸不正确")
            assertTrue(!largeScreen, "必须走手机下移路径，不能走宽屏缩放")
            assertTrue((recordedBackdrop?.contentVersion ?: 0) > 0, "有界页面尚未录制")
            assertEquals(
                with(Density(scenario.density)) { contentHeight.dp.roundToPx() + 24.dp.roundToPx() * 2 },
                panelHeight.intValue,
                "应包含上下各 24dp 内边距",
            )
            val image = scene.render()
            try {
                val bitmap = Bitmap.makeFromImage(image)
                try {
                    return RenderedDialog(
                        panelHeight = panelHeight.intValue,
                        width = scenario.width,
                        pixels = IntArray(scenario.width * scenario.height) { index ->
                            bitmap.getColor(index % scenario.width, index / scenario.width)
                        },
                    )
                } finally {
                    bitmap.close()
                }
            } finally {
                image.close()
            }
        } finally {
            scene.close()
            backgroundPaint.close()
        }
    }

    private fun visibleGlassRegion(panelHeight: Int, progress: Float, scenario: Scenario): Region {
        val density = Density(scenario.density)
        // 外边距会按像素取整；预测返回位移中的 22dp 仍保留浮点精度。
        val bottomMargin = with(density) { 22.dp.roundToPx() }
        val extraBottomPadding = with(density) { 22.dp.toPx() }
        val horizontalMargin = with(density) { 12.dp.roundToPx() }
        val top = scenario.height - bottomMargin - panelHeight + progress * (panelHeight + extraBottomPadding)
        val width = scenario.width - horizontalMargin * 2
        val cornerGuard = with(density) { 36.dp.toPx() }
        val region = Region(
            left = horizontalMargin + ceil(width * 0.2f).toInt(),
            right = horizontalMargin + floor(width * 0.8f).toInt(),
            top = ceil(top + cornerGuard).toInt().coerceAtLeast(0),
            bottom = minOf(scenario.height - 2, floor(top + panelHeight - cornerGuard).toInt()),
        )
        // 左右只取中间 60%，上下避开圆角；面板越屏后一直检查到屏幕底边前 2px。
        assertTrue(region.right > region.left && region.bottom - region.top >= 12, "$region")
        return region
    }

    private fun compare(actual: RenderedDialog, reference: RenderedDialog, region: Region): Error {
        val errors = ArrayList<Int>()
        var worstRowMedian = 0
        var currentRun = 0
        var changedRowRun = 0
        for (y in region.top until region.bottom) {
            val row = IntArray(region.right - region.left) { offset ->
                val x = region.left + offset
                rgbDistance(actual.colorAt(x, y), reference.colorAt(x, y))
            }.sortedArray()
            errors.addAll(row.toList())
            val median = row[row.size / 2]
            worstRowMedian = maxOf(worstRowMedian, median)
            currentRun = if (median >= 5) currentRun + 1 else 0
            changedRowRun = maxOf(changedRowRun, currentRun)
        }
        errors.sort()
        return Error(
            p95 = errors[((errors.size - 1) * 95) / 100],
            worstRowMedian = worstRowMedian,
            changedRowRun = changedRowRun,
        )
    }

    private fun rgbDistance(first: Int, second: Int): Int = maxOf(
        abs(((first ushr 16) and 0xFF) - ((second ushr 16) and 0xFF)),
        abs(((first ushr 8) and 0xFF) - ((second ushr 8) and 0xFF)),
        abs((first and 0xFF) - (second and 0xFF)),
    )

    private enum class Source { Bounded, FilledBounded, Infinite }

    private data class Scenario(val width: Int, val height: Int, val density: Float)

    private data class RenderedDialog(val panelHeight: Int, val width: Int, val pixels: IntArray) {
        fun colorAt(x: Int, y: Int): Int = pixels[y * width + x]
    }

    private data class Region(val left: Int, val right: Int, val top: Int, val bottom: Int)

    private data class Error(val p95: Int, val worstRowMedian: Int, val changedRowRun: Int)

    private companion object {
        const val PageRgb = 0xF5F5F5
        val PageColor = Color(0xFFF5F5F5)
    }
}
