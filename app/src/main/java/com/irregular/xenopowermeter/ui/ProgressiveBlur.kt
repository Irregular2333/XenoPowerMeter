package com.irregular.xenopowermeter.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.nexioui.text.NexioText


/**
 * Page-scroll chrome helpers: the content fades ([scrollEdgeContentFade] /
 * [bottomEdgeContentFade]), the top-edge progress mappers
 * ([rememberTopEdgeProgress]) and the page title living in the top band
 * ([ScrollPageTitle]).
 *
 * The progressive blur slab itself now comes from the NexioUI library
 * (com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopEdge /
 * ProgressiveBlurBottomEdge) on top of a SoftGlass backdrop; the hand-rolled
 * slab this file used to carry is gone.
 */
/**
 * Height the slab is allowed to extend past the header it dissolves into.
 *
 * The content fade has to end here as well, not at the header: the slab's
 * bottom edge is the only place where both the blur and the fade are back to
 * "no effect", which is what makes the boundary invisible.
 */
internal val TopBarSkirt: Dp = 34.dp

/**
 * Depth of the top material below the status bar: the height a navigation bar
 * would occupy. Also the distance the content needs to fade over, because a
 * shorter fade reads as a step no matter what the blur does.
 */
internal val TopBarMaterialHeight: Dp = 56.dp

/** Scroll distance over which the top material fades in. */
private val TopEdgeFadeDistance = 56.dp

/**
 * Fade the foreground towards [headerTop] before it is recorded into the
 * backdrop: at full reveal the content is invisible there and back to 100% at
 * [headerHeight].
 *
 * The fade and the blur have to cover the same span. If the content is still
 * opaque where the blur is strongest, the page shows a row of perfectly
 * opaque, heavily smeared text right above a row of sharp text — one more
 * version of "one row blurred, the next one sharp", just washed out instead of
 * cut off.
 *
 * Applied to the content, never to the page background, so the recorded layer
 * stays opaque and the slab above it can be opaque too.
 */
fun Modifier.scrollEdgeContentFade(
    progress: () -> Float,
    headerHeight: Dp,
    headerTop: Dp = 0.dp,
    maskColor: Color,
): Modifier = graphicsLayer {
    // DstIn needs the content in its own buffer to mask against.
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val reveal = progress().coerceIn(0f, 1f)
    if (reveal <= 0f) return@drawWithContent
    val header = headerHeight.toPx().coerceAtLeast(1f)
    val top = headerTop.toPx().coerceIn(0f, header - 1f)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                maskColor.copy(alpha = 1f - reveal),
                maskColor
            ),
            startY = top,
            endY = header
        ),
        blendMode = BlendMode.DstIn
    )
}

/**
 * Bottom mirror of [scrollEdgeContentFade]: dissolve the content itself as it
 * slides under the floating bar, instead of letting the variable-radius pass
 * smear glyphs into streaks. Same trick, same geometry, opposite direction —
 * fully opaque at the band's top edge, fully gone at the screen bottom.
 *
 * Unlike the top fade there is no scroll gate on purpose: the bottom band's
 * blur runs permanently (content can rest inside it on first entry, since the
 * list is taller than the screen), so its dissolve must run permanently too —
 * gating it would show sharp-but-smeared rows until the first scroll.
 *
 * Must sit at the same chain position as the top fade (after the column's
 * opaque background, before the scroll): the offscreen buffer then contains
 * only the content, so rows dissolve into the page background rather than
 * washing the background itself out into a fog rectangle.
 */
fun Modifier.bottomEdgeContentFade(
    bandHeight: Dp,
    maskColor: Color,
): Modifier = graphicsLayer {
    // DstIn needs the content in its own buffer to mask against.
    compositingStrategy = CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    val band = bandHeight.toPx().coerceAtLeast(1f)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(maskColor, maskColor.copy(alpha = 0f)),
            startY = size.height - band,
            endY = size.height
        ),
        blendMode = BlendMode.DstIn
    )
}

/**
 * Scroll progress of the top material: 0 at rest, 1 once the page has moved
 * [TopEdgeFadeDistance].
 */
@Composable
fun rememberTopEdgeProgress(
    state: ScrollState,
    distance: Dp = TopEdgeFadeDistance
): State<Float> {
    val distancePx = with(LocalDensity.current) { distance.toPx().coerceAtLeast(1f) }
    return remember(state, distancePx) {
        derivedStateOf { (state.value / distancePx).coerceIn(0f, 1f) }
    }
}

/** Same progress for pages backed by a lazy staggered grid. */
@Composable
fun rememberTopEdgeProgress(
    state: LazyStaggeredGridState,
    distance: Dp = TopEdgeFadeDistance
): State<Float> {
    val distancePx = with(LocalDensity.current) { distance.toPx().coerceAtLeast(1f) }
    return remember(state, distancePx) {
        derivedStateOf {
            if (state.firstVisibleItemIndex > 0) 1f
            else (state.firstVisibleItemScrollOffset / distancePx).coerceIn(0f, 1f)
        }
    }
}

@Composable
fun ScrollPageTitle(
    progress: State<Float>,
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    // Appears over the second half of the band's fade-in: the material is
    // already mostly there before the text starts arriving, so the label
    // never reads as if it materialised out of nothing.
    val reveal = ((progress.value - 0.5f) / 0.4f).coerceIn(0f, 1f)
    Row(
        modifier = modifier.graphicsLayer {
            alpha = reveal
            // A short slide up with the fade, so the title settles into the
            // band instead of popping into place.
            translationY = (1f - reveal) * 6.dp.toPx()
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        NexioText(
            text = label,
            // Same size and weight as the pages' section titles (18sp Bold):
            // the floating label is the page's title, just parked in the band.
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            color = color
        )
    }
}
