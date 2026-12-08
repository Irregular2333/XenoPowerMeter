package com.haooz.nexioui.overlaydialog

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.material.NexioMaterialLevel
import com.haooz.nexioui.theme.NexioDarkColorScheme
import com.haooz.nexioui.theme.NexioLightColorScheme
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.GlassEnvironment
import com.haooz.softglass.backdrop.backdrops.rememberCanvasBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberCombinedBackdrop
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.platform.isRuntimeShaderEffectSupported
import com.haooz.softglass.platform.isSoftGlassShaderAvailable
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Regression for transparent holes introduced AFTER a recorded background was already filled.
 *
 * This is a synthetic effect-input crop, not a reproduction of Android/HWUI clipping: a second
 * CanvasBackdrop deliberately clears the bottom 35% of the same input after the first backdrop
 * filled it. Unlike drawing a transparent LayerBackdrop over a filled canvas, Clear destroys that
 * earlier fill. The real DialogContent runs the upstream or fallback shader over this input.
 * Android correctness must additionally be established with the independent device captures.
 */
class DialogBackdropFallbackShaderTest {
    @Test
    fun finalSampleFallbackRepairsLateHoleWithoutDiscardingValidPattern() = withRealGlass {
        val reference = render(Input.Reference, pattern = true)
        val disabled = render(Input.LateHole, pattern = true)
        val unspecified = render(Input.LateHole, pattern = true, fallback = Color.Unspecified)
        val transparent = render(Input.LateHole, pattern = true, fallback = Color.Transparent)
        val repaired = render(Input.LateHole, pattern = true, fallback = PageColor)
        val plain = render(Input.Reference, pattern = false)

        // Omitting the API parameter, explicitly supplying Unspecified, and supplying Transparent
        // must all retain the old shader and exactly the same pixels, including the transparent hole.
        assertTrue(disabled.pixels.contentEquals(unspecified.pixels), "Unspecified changed the default shader")
        assertTrue(disabled.pixels.contentEquals(transparent.pixels), "Transparent enabled a fallback")
        assertEquals(reference.panel, repaired.panel)

        val validCenters = reference.region(0.35f, 0.495f, 0.65f, 0.504f)
        val blurRadius = NexioMaterial.glassDialogBlurDp() // This scene has density=1.
        val holeTop = reference.panel.top + reference.panel.height * HoleStart
        val distantOffsetY = minOf(reference.panel.width, reference.panel.height) * 0.42f * sin(0.6f)
        // SoftGlass 0.1.6 uses a 16dp dialog blur. A 420x420 panel gives three
        // center rows (local y=208..210), >64px above the hole at local y=275.1.
        // contentBig reaches down by about 99.6px, >32px into the transparent hole.
        // Keep both geometric guards and the original pixel thresholds unchanged.
        assertTrue(
            holeTop - validCenters.bottom >= 4f * blurRadius,
            "Opaque-center region must stay clear of the blur transition",
        )
        assertTrue(
            validCenters.top + distantOffsetY - holeTop >= 2f * blurRadius,
            "Distant lookup must reach well inside the late transparent hole",
        )
        val oldError = compare(disabled, reference, validCenters)
        assertTrue(
            oldError.darkenedRowRun >= 3,
            "Old shader did not produce at least 3 consecutive opaque-center rows darkened by >=5 RGB luma: $oldError",
        )
        assertNear(repaired, reference, reference.innerRegion(), "Opaque fallback must repair the late input hole")

        // A fallback-only / solid-color implementation would also remove the gray band. Require a
        // visibly patterned region to survive the real material processing, not just source drawing.
        val patternRegion = reference.region(0.36f, 0.16f, 0.64f, 0.23f)
        val retainedPattern = compare(repaired, plain, patternRegion)
        assertTrue(
            retainedPattern.changedRowRun >= 3 && retainedPattern.worstRowMedian >= 8,
            "Valid source pattern disappeared behind a flat replacement: $retainedPattern",
        )
        val materialCenter = plain.colorAt(plain.panel.left + plain.panel.width / 2, plain.panel.top + 100)
        assertTrue(
            rgbDistance(materialCenter, 0xFFF5F5F5.toInt()) >= 8,
            "Reference glass is indistinguishable from the page; shader may have fallen back to a solid surface",
        )
    }

    @Test
    fun blackAndHalfAlphaFallbackMatchExplicitPremultipliedSourceOverReferences() = withRealGlass {
        for (case in listOf(
            FallbackCase(page = Color.Black, fallback = Color.Black, dark = true),
            FallbackCase(page = PageColor, fallback = Color(0xFF4E91AC).copy(alpha = 0.5f), dark = false),
        )) {
            // The reference clears the same late hole, then draws the fallback color there using
            // SrcOver. Blur is linear, so this is the premultiplied-color oracle for compositing a
            // constant fallback into each final shader lookup, including the partly covered boundary.
            val reference = render(
                Input.PatchedHole,
                pattern = true,
                page = case.page,
                patch = case.fallback,
                dark = case.dark,
            )
            val repaired = render(
                Input.LateHole,
                pattern = true,
                page = case.page,
                fallback = case.fallback,
                dark = case.dark,
            )
            val disabled = render(Input.LateHole, pattern = true, page = case.page, dark = case.dark)
            assertNear(repaired, reference, reference.innerRegion(), "Premultiplied fallback case=$case")

            val holeInterior = reference.region(0.35f, 0.82f, 0.65f, 0.87f)
            val repairedDifference = compare(repaired, disabled, holeInterior)
            assertTrue(
                repairedDifference.changedRowRun >= 3,
                "Fallback had no visible effect in the late hole (black must not mean disabled): $case, $repairedDifference",
            )
        }
    }

    private fun render(
        input: Input,
        pattern: Boolean,
        page: Color = PageColor,
        fallback: Color? = null,
        patch: Color = page,
        dark: Boolean = false,
    ): RenderedPanel {
        GlassEnvironment.update(isDark = dark, hasWallpaper = true, density = 1f)
        val heightState = mutableIntStateOf(0)
        var panel: Region? = null
        val scene = ImageComposeScene(width = WindowWidth, height = WindowHeight, density = Density(1f)) {
            NexioTheme(
                isDark = dark,
                colorScheme = (if (dark) NexioDarkColorScheme else NexioLightColorScheme).copy(background = page),
            ) {
                val earlierPageFill = rememberCanvasBackdrop { drawRect(page) }
                val lateInput = rememberCanvasBackdrop {
                    drawRect(page)
                    if (pattern) {
                        drawRect(
                            color = PatternColor,
                            topLeft = Offset(size.width * 0.18f, size.height * 0.10f),
                            size = Size(size.width * 0.64f, size.height * 0.20f),
                        )
                    }
                    if (input != Input.Reference) {
                        val holeTop = size.height * HoleStart
                        val holeSize = Size(size.width, size.height - holeTop)
                        // Do not isolate this callback in saveLayer: Clear must erase earlierPageFill
                        // in the shared effect input, modelling information lost after pre-filling.
                        drawRect(
                            color = Color.Transparent,
                            topLeft = Offset(0f, holeTop),
                            size = holeSize,
                            blendMode = BlendMode.Clear,
                        )
                        if (input == Input.PatchedHole) {
                            drawRect(
                                color = patch,
                                topLeft = Offset(0f, holeTop),
                                size = holeSize,
                                blendMode = BlendMode.SrcOver,
                            )
                        }
                    }
                }
                val backdrop = rememberCombinedBackdrop(earlierPageFill, lateInput)
                val panelModifier = Modifier.graphicsLayer { alpha = 1f }.onGloballyPositioned { coordinates ->
                    val position = coordinates.positionInRoot()
                    panel = Region(
                        position.x.roundToInt(),
                        position.y.roundToInt(),
                        position.x.roundToInt() + coordinates.size.width,
                        position.y.roundToInt() + coordinates.size.height,
                    )
                }
                Box(Modifier.fillMaxSize().background(page)) {
                    val content: @Composable () -> Unit = {
                        Box(Modifier.fillMaxWidth().height(ContentHeight.dp))
                    }
                    if (fallback == null) {
                        // This branch actually omits backdropFallbackColor, exercising its API default.
                        DialogContent(
                            title = null,
                            titleColor = Color.Black,
                            summary = null,
                            summaryColor = Color.Black,
                            backgroundColor = page,
                            outsideMargin = DialogDefaults.outsideMargin,
                            insideMargin = DialogDefaults.insideMargin,
                            defaultWindowInsetsPadding = false,
                            backProgress = remember { Animatable(0f) },
                            dialogHeightPx = heightState,
                            intercepting = false,
                            onDismissRequest = null,
                            modifier = panelModifier,
                            liquidGlassBackdrop = backdrop,
                            fill = CustomizeFill(Color(0xFFBDE5E9).copy(alpha = 0.58f)),
                            content = content,
                        )
                    } else {
                        DialogContent(
                            title = null,
                            titleColor = Color.Black,
                            summary = null,
                            summaryColor = Color.Black,
                            backgroundColor = page,
                            outsideMargin = DialogDefaults.outsideMargin,
                            insideMargin = DialogDefaults.insideMargin,
                            defaultWindowInsetsPadding = false,
                            backProgress = remember { Animatable(0f) },
                            dialogHeightPx = heightState,
                            intercepting = false,
                            onDismissRequest = null,
                            modifier = panelModifier,
                            liquidGlassBackdrop = backdrop,
                            fill = CustomizeFill(Color(0xFFBDE5E9).copy(alpha = 0.58f)),
                            backdropFallbackColor = fallback,
                            content = content,
                        )
                    }
                }
            }
        }
        try {
            repeat(8) { scene.render().close() }
            assertEquals(ContentHeight + 48, heightState.intValue, "Panel geometry changed")
            val measuredPanel = requireNotNull(panel) { "Panel was not positioned" }
            assertTrue(measuredPanel.top >= 0 && measuredPanel.bottom < WindowHeight, "Panel must be fully visible")
            val image = scene.render()
            try {
                val bitmap = Bitmap.makeFromImage(image)
                try {
                    return RenderedPanel(
                        panel = measuredPanel,
                        pixels = IntArray(WindowWidth * WindowHeight) { index ->
                            bitmap.getColor(index % WindowWidth, index / WindowWidth)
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
        }
    }

    private fun assertNear(actual: RenderedPanel, reference: RenderedPanel, region: Region, label: String) {
        val error = compare(actual, reference, region)
        assertTrue(error.p95 <= 3 && error.worstRowMedian <= 3, "$label: $region, $error")
    }

    private fun compare(actual: RenderedPanel, reference: RenderedPanel, region: Region): Error {
        assertEquals(reference.panel, actual.panel)
        val errors = ArrayList<Int>(region.width * region.height)
        var worstRowMedian = 0
        var changedRun = 0
        var changedRowRun = 0
        var darkenedRun = 0
        var darkenedRowRun = 0
        for (y in region.top until region.bottom) {
            val rowErrors = IntArray(region.width)
            val rowDarkening = FloatArray(region.width)
            for (offset in rowErrors.indices) {
                val x = region.left + offset
                val observed = actual.colorAt(x, y)
                val expected = reference.colorAt(x, y)
                rowErrors[offset] = rgbDistance(observed, expected)
                rowDarkening[offset] = luma(expected) - luma(observed)
            }
            rowErrors.sort()
            rowDarkening.sort()
            errors.addAll(rowErrors.toList())
            val median = rowErrors[rowErrors.size / 2]
            worstRowMedian = maxOf(worstRowMedian, median)
            changedRun = if (median >= 5) changedRun + 1 else 0
            changedRowRun = maxOf(changedRowRun, changedRun)
            darkenedRun = if (rowDarkening[rowDarkening.size / 2] >= 5f) darkenedRun + 1 else 0
            darkenedRowRun = maxOf(darkenedRowRun, darkenedRun)
        }
        errors.sort()
        return Error(
            p95 = errors[(errors.size - 1) * 95 / 100],
            worstRowMedian = worstRowMedian,
            changedRowRun = changedRowRun,
            darkenedRowRun = darkenedRowRun,
        )
    }

    private fun rgbDistance(first: Int, second: Int): Int = maxOf(
        abs(((first ushr 16) and 0xFF) - ((second ushr 16) and 0xFF)),
        abs(((first ushr 8) and 0xFF) - ((second ushr 8) and 0xFF)),
        abs((first and 0xFF) - (second and 0xFF)),
    )

    private fun luma(color: Int): Float =
        ((color ushr 16) and 0xFF) * 0.2126f + ((color ushr 8) and 0xFF) * 0.7152f + (color and 0xFF) * 0.0722f

    private fun withRealGlass(block: () -> Unit) {
        val previousLevel = NexioMaterial.level
        val previousDark = GlassEnvironment.isDark
        val previousWallpaper = GlassEnvironment.hasWallpaper
        val previousDensity = GlassEnvironment.density
        try {
            NexioMaterial.level = NexioMaterialLevel.Soft
            GlassEnvironment.update(isDark = false, hasWallpaper = true, density = 1f)
            assertTrue(isRenderEffectSupported(), "Requires real RenderEffect")
            assertTrue(isRuntimeShaderEffectSupported(), "Requires the runtime shader backend")
            assertTrue(isSoftGlassShaderAvailable(), "SoftGlass shader must not fall back")
            assertTrue(NexioMaterial.isSoft() && NexioMaterial.glassEffectsEnabled())
            block()
        } finally {
            NexioMaterial.level = previousLevel
            GlassEnvironment.update(
                isDark = previousDark,
                hasWallpaper = previousWallpaper,
                density = previousDensity,
            )
        }
    }

    private enum class Input { Reference, LateHole, PatchedHole }
    private data class FallbackCase(val page: Color, val fallback: Color, val dark: Boolean)
    private data class Error(val p95: Int, val worstRowMedian: Int, val changedRowRun: Int, val darkenedRowRun: Int)
    private data class Region(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left
        val height: Int get() = bottom - top
    }

    private data class RenderedPanel(val panel: Region, val pixels: IntArray) {
        fun colorAt(x: Int, y: Int): Int = pixels[y * WindowWidth + x]

        fun region(left: Float, top: Float, right: Float, bottom: Float): Region = Region(
            this.panel.left + ceil(this.panel.width * left).toInt(),
            this.panel.top + ceil(this.panel.height * top).toInt(),
            this.panel.left + floor(this.panel.width * right).toInt(),
            this.panel.top + floor(this.panel.height * bottom).toInt(),
        ).also { assertTrue(it.width > 0 && it.height >= 3, "Invalid region: $it") }

        fun innerRegion(): Region = Region(panel.left + 60, panel.top + 36, panel.right - 60, panel.bottom - 36)
    }

    private companion object {
        const val WindowWidth = 480
        const val WindowHeight = 640
        const val ContentHeight = 372
        const val HoleStart = 0.655f
        val PageColor = Color(0xFFF5F5F5)
        val PatternColor = Color(0xFF246B80)
    }
}
