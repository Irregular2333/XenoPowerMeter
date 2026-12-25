package com.haooz.nexioui.overlaydialog

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.material.NexioGlassStyle
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BarFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.GlassFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.SoftGlassStyle
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.shape.ContinuousRoundedRectangle

/** 对话框面板的柔光 shader 缓存键。 */
internal const val DIALOG_GLASS_KEY = "NexioSoftGlassLiveDialog"
internal const val DIALOG_GLASS_FALLBACK_KEY = "NexioSoftGlassLiveDialogSampleFallbackV2"

/**
 * 对话框玻璃的统一效果链。
 * 对话框本体和 [OverlayDialogGlassPrewarm] 共用这一处，避免预热到另一条 shader
 * 或另一套效果顺序。
 */
internal fun GlassEffectScope.applyDialogGlassEffects(
    enabled: Boolean,
    blurRadiusPx: Float,
    glassStyle: SoftGlassStyle,
    cornerRadiusPx: Float,
    backdropFallbackColor: Color,
    hasBackdropFallback: Boolean,
) {
    if (!enabled) return

    blur(blurRadiusPx)
    runtimeShaderEffect(
        key = if (hasBackdropFallback) DIALOG_GLASS_FALLBACK_KEY else DIALOG_GLASS_KEY,
        shaderString = if (hasBackdropFallback) DialogGlassShaderWithFallback else SOFT_GLASS_LIVE_SHADER,
        uniformShaderName = "content",
    ) {
        // SoftGlass separates the panel from the padded sampling layer.
        applySoftGlassLive(
            style = glassStyle,
            panelWidth = size.width,
            panelHeight = size.height,
            padding = padding,
            radiusPx = cornerRadiusPx,
        )
        if (hasBackdropFallback) {
            // Skiko premultiplies color uniforms, Android leaves them straight.
            // Opaque RGB preserves color-space conversion; the shader applies alpha once.
            setColorUniform("uDialogBackdropFallback", backdropFallbackColor.copy(alpha = 1f))
            setFloatUniform("uDialogBackdropFallbackAlpha", backdropFallbackColor.alpha)
        }
    }
}

/**
 * 一次性的对话框玻璃预热节点。
 *
 * 它必须真的被绘制至少一帧，才会让 HWUI 为当前对话框使用的 shader 和
 * `blur + RuntimeShader` 效果链建立 GPU 管线。调用方应把节点放在不透明内容
 * 上方，画完几帧后移除；节点本身可以只有 1dp，效果层仍会按模糊半径外扩并
 * 执行完整 shader。
 */
@Composable
fun OverlayDialogGlassPrewarm(
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    fill: GlassFill = BarFill,
    backdropFallbackColor: Color = Color.Unspecified,
) {
    if (!isRenderEffectSupported() || !NexioMaterial.glassEffectsEnabled()) return

    val density = LocalDensity.current
    val dialogBlur = NexioMaterial.glassDialogBlurDp()
    val blurRadiusPx = with(density) { dialogBlur.dp.toPx() }
    val glassStyle = NexioMaterial.chromeGlassStyle(
        base = NexioGlassStyle,
        isDark = NexioTheme.isDark,
        fill = fill,
        tone = BrightLargeTone,
    )
    val dialogCornerRadius = DialogDefaults.CornerRadius
    val cornerRadiusPx = with(density) { dialogCornerRadius.toPx() }
    val hasBackdropFallback =
        backdropFallbackColor != Color.Unspecified && backdropFallbackColor.alpha > 0f
    val effects: GlassEffectScope.() -> Unit = remember(
        blurRadiusPx,
        glassStyle,
        cornerRadiusPx,
        backdropFallbackColor,
        hasBackdropFallback,
    ) {
        {
            applyDialogGlassEffects(
                enabled = true,
                blurRadiusPx = blurRadiusPx,
                glassStyle = glassStyle,
                cornerRadiusPx = cornerRadiusPx,
                backdropFallbackColor = backdropFallbackColor,
                hasBackdropFallback = hasBackdropFallback,
            )
        }
    }
    val shape: () -> Shape = remember(dialogCornerRadius) {
        { ContinuousRoundedRectangle(dialogCornerRadius) }
    }

    Box(
        modifier
            .clip(ContinuousRoundedRectangle(dialogCornerRadius))
            .drawBackdrop(
                backdrop = backdrop,
                shape = shape,
                effects = effects,
            ),
    )
}
