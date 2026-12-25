package com.irregular.xenopowermeter.ui.theme

import android.app.Activity
import android.content.Context
import android.os.Build
import android.view.RoundedCorner
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.window.ScreenCornerRadiiPx

private const val SmallWindowRatio = 0.95f
private val FallbackScreenCornerRadius = 20.dp

/**
 * Reads the four physical screen-corner radii for the current window.
 *
 * When Android cannot report them (multi-window, small window, older API) the
 * app uses one deliberate 20dp fallback instead of passing zero radii to
 * NexioNavStack, which would briefly expose square corners during a transition.
 */
@Composable
internal fun rememberScreenCornerRadiiPx(): ScreenCornerRadiiPx {
    val context = LocalContext.current
    val density = LocalDensity.current
    val containerSize = LocalWindowInfo.current.containerSize
    val fallback = remember(density) {
        ScreenCornerRadiiPx.uniform(
            with(density) { FallbackScreenCornerRadius.toPx() }
        )
    }
    val measured = remember(context, density, containerSize) {
        measureScreenCornerRadiiPx(context)
    }
    return if (measured != null && measured.maxRadius > 0f) measured else fallback
}

private fun measureScreenCornerRadiiPx(context: Context): ScreenCornerRadiiPx? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    if ((context as? Activity)?.isInMultiWindowMode == true) return null

    return try {
        val windowManager =
            context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return null
        val bounds = windowManager.currentWindowMetrics.bounds
        val maximumBounds = windowManager.maximumWindowMetrics.bounds
        val isSmallWindow =
            bounds.width() < maximumBounds.width() * SmallWindowRatio ||
                bounds.height() < maximumBounds.height() * SmallWindowRatio
        if (isSmallWindow) return null

        val insets = windowManager.currentWindowMetrics.windowInsets
        fun radius(position: Int): Float =
            insets.getRoundedCorner(position)?.radius?.toFloat() ?: 0f

        ScreenCornerRadiiPx(
            topLeft = radius(RoundedCorner.POSITION_TOP_LEFT),
            topRight = radius(RoundedCorner.POSITION_TOP_RIGHT),
            bottomRight = radius(RoundedCorner.POSITION_BOTTOM_RIGHT),
            bottomLeft = radius(RoundedCorner.POSITION_BOTTOM_LEFT),
        ).takeIf { it.maxRadius > 0f }
    } catch (_: Exception) {
        null
    }
}
