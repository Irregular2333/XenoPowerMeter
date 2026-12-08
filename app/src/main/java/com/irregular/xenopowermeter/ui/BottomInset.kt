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
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
 * The fixed 8dp inset is a FLOOR: union takes the max, so 3-button (~48dp) and
 * gesture (~24dp) navigation follow the system unchanged, but a device with
 * the navigation bar disabled entirely (inset = 0) keeps the pill a small
 * fixed distance off the physical edge instead of sitting flush against it.
 *
 * Every bottom-anchored measurement (bar placement, the space reserved under
 * page 0, the last-row rest space on both scrollable pages) must read this one
 * value — mixing it with `safeContent` makes the bar and the content padding
 * drift apart by the gesture strip's height.
 */
internal val BottomBarInset: WindowInsets
    @Composable get() = WindowInsets.navigationBars
        .union(WindowInsets.displayCutout)
        .union(WindowInsets(0.dp, 0.dp, 0.dp, 8.dp))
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

/** Length of one leg (exit or enter) of the rail's dock switch, in milliseconds. */
internal const val RailDockLegMs = 300

/**
 * Landscape only: the strip at the top of the window the panel must not treat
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
 * Air kept inside an animated glass container for its out-of-bounds shadow.
 *
 * NexioUI's [com.haooz.nexioui.iconbutton.IconButton] draws a ring shadow
 * *outside* the button's bounds (radius + 2dp, blurred by 10dp). Fade/scale
 * transitions render through an offscreen layer bounded by the content size,
 * which silently clips that shadow — it then pops in on the frame the layer is
 * dropped, read as a one-frame flicker. Padding the animated content by this
 * much keeps the whole shadow inside the layer.
 */
internal val ChartTuneShadowRoom: Dp = 16.dp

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
 * The landscape rail column's total footprint from its edge — gutter + rail +
 * gutter — i.e. how much room the pages must clear once the rail is docked
 * there. The dock switch animates each side's inset between this and the
 * plain [RailPageGutter].
 */
internal val RailDockInset: Dp = RailPageGutter + RailThickness + RailPageGutter

/**
 * Live state of the landscape rail's dock switch. [dockedRight] is the side
 * the rail currently OCCUPIES on screen — it flips mid-switch, while the rail
 * is fully off-screen, so the layout jump is invisible. [progress] runs
 * 1 (docked) → 0 (fully slid out through its edge) → 1 (docked on the new
 * side). [shift] is the pages' rigid glide between the two content slots:
 * 1 = the docked-LEFT slot, 0 = the docked-RIGHT slot — animated in lockstep
 * with [progress] during the ENTRY leg only (the same tween drives both, so
 * the rail's appearance and the content's translation are one synchronized
 * motion, and the 8dp gutter between them holds steady through the flight).
 * The pages are NEVER re-laid-out during a switch: their layout geometry is
 * the fixed docked-right slot below, and the pager container translates by
 * [RailDockSlide] * shift instead.
 */
internal object RailDock {
    val progress = Animatable(1f)
    val shift = Animatable(1f)
    var dockedRight by mutableStateOf(false)
}

/**
 * The horizontal distance the page content glides during a dock switch — the
 * delta between the two content slots (start inset 8dp vs 76dp at a constant
 * W−84dp width). Applied as a rigid graphicsLayer translation, never as an
 * animated inset: animating padding would re-layout every page per frame and
 * stretch the cards; translating keeps them pixel-still and just moves them.
 */
internal val RailDockSlide: Dp = RailDockInset - RailPageGutter

/**
 * Where page content is LAID OUT in landscape, measured from the window's
 * start edge. Single source of truth for Main / Settings / About. The layout
 * geometry is FIXED at the docked-right slot (gutter … rail … gutter of air
 * at the end); when the rail docks on the start edge the whole pager
 * translates by [RailDockSlide] instead of the insets ever changing, so a
 * dock switch is a pure translation with zero re-layout.
 */
internal val RailPageStart: Dp
    @Composable get() = if (!isTabletLandscape()) PageEndGutter else RailPageGutter

/**
 * Where page content is LAID OUT in landscape, measured back from the
 * window's end edge — the fixed mirror of [RailPageStart]. See its doc for
 * why this never animates.
 */
internal val RailPageEnd: Dp
    @Composable get() = if (!isTabletLandscape()) PageEndGutter else RailDockInset

/**
 * Trailing gutter shared by the pages. Landscape mirrors the start side's
 * rhythm ([RailPageGutter], so content — gutter — edge reads the same on both
 * ends of the rail row); portrait keeps the wider 16dp grip.
 */
internal val PageEndGutter: Dp
    @Composable get() = if (isTabletLandscape()) RailPageGutter else 16.dp

/**
 * Landscape-only: the action circles (chart settings / connect / clear /
 * record) ride beside the navigation panel as a floating column.
 */
internal val RailActionGap: Dp = 10.dp
