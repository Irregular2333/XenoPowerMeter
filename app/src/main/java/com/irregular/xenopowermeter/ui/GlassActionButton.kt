package com.irregular.xenopowermeter.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.BrightTone
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.shape.ContinuousCapsule
import com.haooz.nexioui.theme.NexioTheme
import com.irregular.xenopowermeter.ui.theme.XenoTheme

/**
 * Settings-page sibling of the home screen's GlassPill: the same NexioUI
 * soft-glass material, the same follow-the-finger press light, and the same
 * 2dp press growth — but no finger-follow translation and no drag stretch.
 * The press response is deliberately press-only: this is a fixed-slot action
 * button inside a card, not a free-floating pill.
 *
 * The surface samples [backdrop], a layer that does not contain the button
 * itself — a glass node must never sample the layer it is part of. For the
 * settings page that layer is a flat card-colour rectangle (the glass only
 * needs the flat colour under the buttons, the same recipe the home pills
 * use with their background-only layer).
 *
 * No ripple on purpose: glass answers with light, not ink. Disabled buttons
 * keep the home pill's colour logic (muted gray on a pale page, darkened teal
 * on the black one) and dim their content.
 */
@Composable
fun GlassActionButton(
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
                    key = "XenoGlassAction_${size.width.toInt()}x${size.height.toInt()}",
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlassLive(style = style, panelWidth = size.width, panelHeight = size.height, padding = padding)
                }
            }
        }
    }
    // No-material tier only: the glass shader is what normally paints the fill,
    // so without it the container colour has to step in or the button becomes a
    // hole. The 3% press veil is the library's own (TextButton → buttonOnDrawSurface).
    val onDrawSurface: DrawScope.() -> Unit = remember(surfaceTint, highlight) {
        {
            drawRect(surfaceTint)
            drawRect(colors.glassPressHighlight.copy(alpha = 0.03f * highlight.pressProgress))
        }
    }
    // drawBackdrop is @Composable (reads composition locals, remembers its own
    // tracker/binding internally) — Kotlin 2.5 forbids wrapping it in remember,
    // so build it directly like the library's own components do.
    val surface = Modifier.drawBackdrop(
        backdrop = backdrop,
        shadow = null,
        shape = shapeBlock,
        effects = effects,
        onDrawSurface = if (effectsOn) null else onDrawSurface,
        // Press-only growth rides the glass layer, so the button and its
        // label deform as one piece. TextButton's `pressScaleDp = 2f`,
        // spread over the short edge — no drag stretch on this variant.
        layerBlock = {
            val selfH = size.height.coerceAtLeast(1f)
            val pressScale = 1f + 2.dp.toPx() / selfH *
                highlight.pressProgress.coerceAtLeast(0f)
            scaleX = pressScale
            scaleY = pressScale
        },
    )
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            // Never collapse even if a caller forgets to size the slot.
            .defaultMinSize(minHeight = 40.dp)
            .graphicsLayer {
                // Fixed-slot button: no finger-follow translation.
                clip = false
            }
    ) {
        Box(
            modifier = Modifier
                // Fill whatever the caller's modifier dictates (fillMaxSize in
                // the card rows, fixed height in the calibration card) — the
                // old M3 buttons were full-bleed inside their slots, this must
                // be too. Wrap-content here is what shrank the buttons.
                .matchParentSize()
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
                // pinned to its initial point. This tracker never consumes the
                // pointer either, so the clickable above still gets its tap.
                .then(if (enabled) highlight.gestureModifier else Modifier)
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
