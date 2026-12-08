package com.irregular.xenopowermeter.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * NexioUI's press geometry (its `computeDragTransform`, which is internal):
 * a 2dp press scale, a stretch along the drag direction capped at 1.2%, and a
 * tanh-damped translation. Reimplemented because the library keeps the
 * original out of reach; the constants mirror TextButton so everything that
 * uses this helper feels the same under the finger. Shared by the home
 * control-bar pills and the changelog back disc.
 */

/** `computeDragTransform`'s `GlassDragStretchRatio`: stretch along the drag. */
private const val DragStretchRatio = 0.012f

/** `computeDragTransform`'s `GlassDragTranslationDamping`. */
private const val DragTranslationDamping = 0.032f

/**
 * The library's vertical reference length at `fraction = 1f`:
 * `minDim * (1 - (1 - VerticalDragRefScale))` with `VerticalDragRefScale = 0.6`.
 */
private const val DragRefFraction = 0.6f

/** `AspectPenaltyFloor`. A capsule is passed `shapeAspectRatio = 1f`, so both
 * axis penalties clamp to this same value. */
private const val DragAspectPenalty = 0.97f

data class GlassDrag(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
)

fun glassDragTransform(
    width: Float,
    height: Float,
    pressProgress: Float,
    offset: Offset,
    density: Density,
): GlassDrag {
    val selfH = height.coerceAtLeast(1f)
    val minDim = minOf(width, selfH).coerceAtLeast(1f)
    // 2dp of growth per press, spread over the short edge — TextButton's
    // `pressScaleDp = 2f`.
    val pressScale = 1f + with(density) { 2.dp.toPx() } / selfH *
        pressProgress.coerceAtLeast(0f)
    // fraction = 1f, so the library's vertical reference is
    // minDim * (1 - (1 - 0.6) * 1) = 0.6 * minDim. This used to say 0.4, which
    // divided the same drag by a smaller number and made the vertical stretch
    // 1.5× too strong — a short pull looked like rubber.
    val refY = minDim * DragRefFraction
    val angle = atan2(offset.y, offset.x)
    return GlassDrag(
        scaleX = pressScale + DragStretchRatio * abs(cos(angle) * offset.x / minDim) * DragAspectPenalty,
        scaleY = pressScale + DragStretchRatio * abs(sin(angle) * offset.y / refY) * DragAspectPenalty,
        translationX = minDim * tanh(DragTranslationDamping * offset.x / minDim),
        translationY = minDim * tanh(DragTranslationDamping * offset.y / minDim),
    )
}
