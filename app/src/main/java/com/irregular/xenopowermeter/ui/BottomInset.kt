package com.irregular.xenopowermeter.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.irregular.xenopowermeter.AppSettings

/**
 * Single source of truth for the bottom inset the floating bar is anchored to.
 *
 * Do not use [androidx.compose.foundation.layout.WindowInsets.safeContent] here:
 * it unions `safeGestures`, whose `mandatorySystemGestures` region is the whole
 * swipe-up area rather than the visible navigation bar. On gesture navigation
 * that is roughly twice the bar's height (32dp vs 16dp on the test device), so
 * the pill floated 36dp above the screen edge with a visible gap underneath.
 *
 * `navigationBars` is what Material's own bottom bars use. `displayCutout` is
 * unioned in so a bottom cutout still pushes the bar clear of it.
 *
 * Every bottom-anchored measurement (bar placement, the space reserved under
 * page 0, the last-row rest space on both scrollable pages) must read this one
 * value — mixing it with `safeContent` makes the bar and the content padding
 * drift apart by the gesture strip's height.
 */
internal val BottomBarInset: WindowInsets
    @Composable get() = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom)

/**
 * Height of the floating pill itself.
 *
 * Every derived measurement (the pill's corner radius, the sliding highlight,
 * [BottomBarTopEdge]) reads this, so growing the bar is a one-line change.
 */
internal val BottomBarHeight: Dp = 60.dp

/** Gap between the pill and the gesture inset below it (portrait bottom bar). */
internal val BottomBarLift: Dp = 1.dp

/**
 * Top edge of the pill, measured up from the bottom of the screen. Pages that
 * need to line something up with the bar (reserved scroll space) derive it
 * from here instead of hard-coding a dp value, so a device with a different
 * gesture inset still matches.
 */
internal val BottomBarTopEdge: Dp
    @Composable get() = BottomBarInset.asPaddingValues().calculateBottomPadding() +
        BottomBarLift + BottomBarHeight

/**
 * How far the bottom blur band reaches above [BottomBarTopEdge]. The ramp
 * inside the band starts at exactly zero radius, so the overhang draws no
 * edge of its own — it only moves the melt start higher, spreading the
 * defocus over the pill's crown.
 */
internal val BottomMeltOverhang: Dp = 16.dp

/**
 * Which edge the landscape rail docks to: the window's start edge (default)
 * or its end edge — the "rail position" setting. Everything rail-derived
 * below reads this so the whole landscape frame mirrors as one.
 */
internal val RailOnStart: Boolean
    @Composable get() = AppSettings.railPosition == AppSettings.RailPosition.START

/**
 * Landscape counterpart of the pill: the same slab of glass, stood on its end
 * and hung off the window's start edge. Everything below is the vertical
 * layout's measurement with the axes swapped, so the rail and the pill can
 * never drift apart either.
 */
internal val RailInset: WindowInsets
    @Composable get() = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .only(if (RailOnStart) WindowInsetsSides.Start else WindowInsetsSides.End)

/**
 * Landscape only: the strip at the top of the window the rail must not treat
 * as usable canvas.
 *
 * The rail hangs off the window's start edge and is centred vertically, but
 * the window is edge-to-edge — its top 33dp are the status bar. Centring on
 * the raw window therefore put the column's centre 16dp above the centre of
 * everything the eye reads as the frame (the area below the status bar, and
 * the content block beside it), which is what made the rail look like it was
 * drifting upwards even though its box was dead centred. Reserving the status
 * bar first makes the centring literal: equal air above and below, measured
 * from the top of the visible canvas.
 */
internal val RailTopInset: WindowInsets
    @Composable get() = WindowInsets.statusBars.only(WindowInsetsSides.Top)

/** Width of the rail: the pill's height, standing up. */
internal val RailThickness: Dp = BottomBarHeight

/** Length of the rail: the pill's width, standing up. */
internal val RailLength: Dp = 260.dp

/**
 * Gap between the rail and the window's start edge. Independent from
 * [BottomBarLift] (the portrait pill sits nearly flush at 1dp). Unified with
 * [RailPageGutter] so the landscape row reads as one even 8dp frame:
 * edge — rail — content.
 */
internal val RailLift: Dp = 8.dp

/**
 * Distance from the rail's window edge to the rail's far edge — what a page
 * has to clear so nothing parks under the glass. Read in the layout direction
 * so the rail and the content inset mirror together (and with the rail on the
 * other side, the mirrored inset follows it there too).
 */
internal val RailEndEdge: Dp
    @Composable get() {
        val values = RailInset.asPaddingValues()
        val direction = LocalLayoutDirection.current
        return (if (RailOnStart) values.calculateStartPadding(direction)
               else values.calculateEndPadding(direction)) + RailLift + RailThickness
    }

/**
 * Air between the rail and the page content.
 *
 * Every page starts its content at [RailPageStart] instead of each doing its
 * own arithmetic — that is precisely how the three screens ended up with three
 * different left margins (74/90/90dp) after the rail landed. Unified with the
 * page's bottom margin (8dp) so the landscape frame reads as one even border:
 * rail — gutter — content — gutter — edge.
 */
internal val RailPageGutter: Dp = 8.dp

/**
 * Where page content begins in landscape, measured from the window's start
 * edge. Single source of truth for Main / Settings / About: rail, then gutter.
 * Mirrors with the rail — and collapses to the portrait gutter outside the
 * tablet-landscape layout, so the setting can't leak into portrait.
 */
internal val RailPageStart: Dp
    @Composable get() = when {
        !isTabletLandscape() -> PageEndGutter
        RailOnStart -> RailEndEdge + RailPageGutter
        else -> PageEndGutter
    }

/**
 * Where page content ends in landscape, measured back from the window's end
 * edge — the mirror twin of [RailPageStart], with the same portrait guard.
 */
internal val RailPageEnd: Dp
    @Composable get() = when {
        !isTabletLandscape() -> PageEndGutter
        RailOnStart -> PageEndGutter
        else -> RailEndEdge + RailPageGutter
    }

/**
 * Trailing gutter shared by the pages. Landscape mirrors the start side's
 * rhythm ([RailPageGutter], so content — gutter — edge reads the same on both
 * ends of the rail row); portrait keeps the wider 16dp grip.
 */
internal val PageEndGutter: Dp
    @Composable get() = if (isTabletLandscape()) RailPageGutter else 16.dp

/**
 * Landscape-only: the action circles (chart settings / connect / clear /
 * record) hang above the rail as part of the same slab of glass — the
 * reference project's "trailing circle" idea rotated onto the vertical rail.
 */
internal val RailActionGap: Dp = 10.dp

internal const val RailActionCount = 4

/**
 * Height of the circle stack above the capsule: the circles themselves plus
 * one gap after each — the last gap is the one separating the stack from the
 * capsule. Matches [RailShape]'s circle run exactly, so everything offset by
 * this value (tab column, highlight, gesture guard) lines up with the capsule
 * the shape actually draws.
 */
internal val RailActionStack: Dp =
    (RailThickness + RailActionGap) * RailActionCount
