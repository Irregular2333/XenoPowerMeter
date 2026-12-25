package com.irregular.xenopowermeter.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import com.haooz.nexioui.anim.folmeSpring
import com.haooz.nexioui.motion.OobeCubicOutEasing
import com.haooz.nexioui.motion.SecondaryPageExitEasing
import com.haooz.nexioui.navstack.NAV_PARALLAX
import com.haooz.nexioui.navstack.NavTransitionConfig

/**
 * App-wide motion tokens.
 *
 * Durations, curves and springs live here so the app has one place to tune its
 * interaction rhythm. Curves and springs themselves come from NexioUI instead
 * of being re-declared at each call site.
 */
internal object XenoMotion {
    const val ChangelogWarmDelayMillis = 400
    const val ChangelogEnterMillis = 440
    const val ChangelogExitMillis = 240
    const val ChangelogScrimAlpha = 0.40f
    const val ChangelogParallax = NAV_PARALLAX

    const val RailDockLegMillis = 300
    const val DiscFadeMillis = 250

    /** Interface chrome reports to a user gesture immediately and settles smoothly. */
    val ControlSpring: SpringSpec<Float> =
        folmeSpring(damping = 1f, response = 0.25f)

    val BarOffsetSpring: SpringSpec<Dp> =
        folmeSpring(damping = 1f, response = 0.25f)

    val SizeSpring: SpringSpec<IntSize> =
        folmeSpring(damping = 1f, response = 0.25f)

    /** Recording is a state change rather than a direct gesture, so keep its gentler pace. */
    val RecordFloatSpring: SpringSpec<Float> =
        folmeSpring(damping = 1f, response = 0.5f)

    val RecordColorSpring: SpringSpec<Color> =
        folmeSpring(damping = 1f, response = 0.5f)

    val FadeInSpec: TweenSpec<Float> = tween(
        durationMillis = DiscFadeMillis,
        easing = OobeCubicOutEasing,
    )

    val FadeOutSpec: TweenSpec<Float> = tween(
        durationMillis = DiscFadeMillis,
        easing = SecondaryPageExitEasing,
    )

    val RailDockEnterEasing: Easing = OobeCubicOutEasing
    val RailDockExitEasing: Easing = SecondaryPageExitEasing

    val ChangelogNavConfig: NavTransitionConfig = NavTransitionConfig(
        enterMillis = ChangelogEnterMillis,
        exitMillis = ChangelogExitMillis,
        scrimAlpha = ChangelogScrimAlpha,
        parallax = ChangelogParallax,
    )
}
