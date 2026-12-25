package com.irregular.xenopowermeter.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import com.irregular.xenopowermeter.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.zIndex
import com.haooz.nexioui.bottombar.BottomBarDefaults
import com.haooz.nexioui.interaction.InteractiveHighlight
import com.haooz.nexioui.material.NexioGlassStyle
import com.haooz.nexioui.material.NexioMaterial
import com.haooz.nexioui.capsuleslider.CapsuleFlingTracker
import com.haooz.nexioui.capsuleslider.CapsuleSelector
import com.haooz.nexioui.capsuleslider.CapsuleSlider
import com.haooz.nexioui.capsuleslider.capsuleBounds
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.theme.NexioTheme
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.backdrop.effects.runtimeShaderEffect
import com.haooz.softglass.glass.CustomizeFill
import com.haooz.softglass.glass.BrightLargeTone
import com.haooz.softglass.glass.SOFT_GLASS_LIVE_SHADER
import com.haooz.softglass.glass.applySoftGlassLive
import com.haooz.softglass.shape.ContinuousCapsule
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.math.floor
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

private const val LIVE_BOTTOM_BAR_PILL_GLASS_KEY = "NexioSoftGlassLiveBottomBarPill"
private const val LIVE_BOTTOM_BAR_ACTION_GLASS_KEY = "NexioSoftGlassLiveBottomBarAction"

/** 底栏中的一个页签。 */
@Immutable
data class BottomBarItem(
    val icon: ImageVector,
    val label: String,
    val contentDescription: String? = label,
)

/** 底栏右侧的圆形动作按钮。 */
@Immutable
data class BottomBarAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
)

/**
 * 柔光玻璃底栏：左侧页签胶囊 + 右侧圆形动作按钮。两块玻璃独立不融合；胶囊层级更高（[zIndex] 1f），放大时不被圆钮覆盖。
 * 手势由胶囊观察层统一处理：点按切换、拖动跟手、松手吸附最近页签。
 *
 * @param items 页签。
 * @param selectedIndex 当前页签。
 * @param onSelect 页签切换回调。
 * @param backdrop 底层玻璃采样。
 * @param modifier 外层修饰符。
 * @param height 底栏高度，也是右侧圆钮直径。
 * @param action 右侧圆钮；null 时只显示页签胶囊。
 * @param actionGap 胶囊与圆钮的间距。
 * @param tabWidthFraction 单个页签占可用宽度的比例。
 * @param iconSize 图标尺寸。
 * @param labelFontSize 标签字号。
 */
@Composable
fun XenoBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    height: Dp = BottomBarDefaults.Height,
    action: BottomBarAction? = null,
    actionGap: Dp = BottomBarDefaults.ActionGap,
    tabWidthFraction: Float = BottomBarDefaults.TabWidthFraction,
    iconSize: Dp = BottomBarDefaults.IconSize,
    labelFontSize: TextUnit = BottomBarDefaults.LabelFontSize,
    /** 玻璃填充色（应用自己的底栏青绿）；库里写死为白，这里开放出来。 */
    fillColor: Color = Color.Unspecified,
    /** 图标与文字色（未选中）；未指定时回退到库的 onSurfaceContainer。 */
    iconColor: Color = Color.Unspecified,
    /** 选中页签的图标与文字色；未指定时与 [iconColor] 相同。 */
    selectedIconColor: Color = Color.Unspecified,
) {
    if (items.isEmpty()) return

    val isLightTheme = !NexioTheme.isDark
    val themeColors = XenoTheme.colors
    val containerColor =
        if (fillColor != Color.Unspecified) fillColor else themeColors.navigationSolidSurface
    val iconTint = if (iconColor != Color.Unspecified) iconColor
    else NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f)
    // 选中页签的加深：浅色压黑 6%，深色提白 10%——迁移前底栏就是这个关系，
    // 库里选中胶囊是固定白色，选中反而更亮，方向相反。
    val selectorColor =
        themeColors.navigationSelector
    val us = LocalDensity.current
    val animationScope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    val glassBlur = NexioMaterial.glassBlurDp()
    val glassEffectsOn = NexioMaterial.glassEffectsEnabled()
    val glassStyle = NexioMaterial.chromeGlassStyle(
        base = NexioGlassStyle,
        isDark = !isLightTheme,
        fill = CustomizeFill(
            if (fillColor != Color.Unspecified) fillColor
            else themeColors.navigationGlassFill
        ),
        tone = BrightLargeTone,
    )
    val capsuleShape: () -> Shape = remember { { ContinuousCapsule() } }
    val pillEffects: GlassEffectScope.() -> Unit = remember(glassBlur, glassEffectsOn, glassStyle) {
        {
            if (glassEffectsOn) {
                blur(glassBlur.dp.toPx(), TileMode.Mirror)
                padding = 0f
                runtimeShaderEffect(
                    key = LIVE_BOTTOM_BAR_PILL_GLASS_KEY,
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlassLive(style = glassStyle, panelWidth = size.width, panelHeight = size.height, padding = padding)
                }
            }
        }
    }
    val actionEffects: GlassEffectScope.() -> Unit = remember(glassBlur, glassEffectsOn, glassStyle) {
        {
            if (glassEffectsOn) {
                blur(glassBlur.dp.toPx(), TileMode.Mirror)
                padding = 0f
                runtimeShaderEffect(
                    key = LIVE_BOTTOM_BAR_ACTION_GLASS_KEY,
                    shaderString = SOFT_GLASS_LIVE_SHADER,
                    uniformShaderName = "content",
                ) {
                    applySoftGlassLive(style = glassStyle, panelWidth = size.width, panelHeight = size.height, padding = padding)
                }
            }
        }
    }
    val surface: DrawScope.() -> Unit = remember(containerColor) { { drawRect(containerColor) } }

    val pillHighlight = remember(animationScope) {
        InteractiveHighlight(
            animationScope = animationScope,
            isDark = { !isLightTheme },
        )
    }
    val actionHighlight = if (action != null) {
        remember(animationScope) {
            InteractiveHighlight(
                animationScope = animationScope,
                isDark = { !isLightTheme },
            )
        }
    } else {
        null
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.CenterStart,
    ) {
        val viewConfiguration = LocalViewConfiguration.current
        val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
        val itemCount = items.size
        val pillWidthDp = maxWidth * tabWidthFraction * itemCount
        val trailingSize = if (action != null) height else 0.dp
        val gapDp = if (action != null) actionGap else 0.dp
        val groupWidth = pillWidthDp + gapDp + trailingSize
        val startX = ((maxWidth - groupWidth) / 2).coerceAtLeast(0.dp)

        val pillPx = with(us) { pillWidthDp.toPx() }
        val padDp = 4.dp
        val padPx = with(us) { padDp.toPx() }
        val tabWidthPx = (pillPx - padPx * 2f) / itemCount
        // Air between the selected capsule and the bar's outer edge. The
        // library's own values are asymmetric — 4dp vertically but 0.5dp
        // horizontally — so at the first/last tab the capsule's end sat almost
        // flush with the bar's rounded cap while its top/bottom already had
        // 4dp of breathing room, which read as the corner being cut.
        //
        // The end gap is not `inset` alone: the tab track itself is already
        // inset by [padDp], so the capsule's end sits pad + inset from the bar
        // edge. Subtracting the pad here is what makes the ring the same
        // [SelectorAir] on all four sides instead of 10dp at the ends.
        val selectorInsetPx = with(us) { (SelectorAir - padDp).toPx() }
        val selectorWidthPx = tabWidthPx - selectorInsetPx * 2f
        val selectorHeightPx = with(us) { (height - SelectorAir * 2).roundToPx() }
        val trailMaxPx = with(us) { CapsuleSlider.TrailMax.toPx() }
        val flingVelocityThresholdPxPerSec =
            with(us) { CapsuleSlider.FlingVelocityDpPerSecond.toPx() }
        val ltrSign = if (isLtr) 1f else -1f
        val maxIndex = (itemCount - 1).toFloat()

        var currentIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, itemCount - 1)) }
        val latestSelected by rememberUpdatedState(selectedIndex)

        val slotLeft: (Float) -> Float = { index ->
            if (isLtr) {
                padPx + index * tabWidthPx + selectorInsetPx
            } else {
                pillPx - padPx - (index + 1f) * tabWidthPx + selectorInsetPx
            }
        }
        val capsule = remember(animationScope, itemCount, tabWidthPx, pillPx, padPx, selectorInsetPx) {
            CapsuleSelector(
                scope = animationScope,
                widthPx = selectorWidthPx,
                startLeftPx = slotLeft(currentIndex.toFloat()),
                leftLimit = { padPx..(pillPx - padPx - selectorWidthPx) },
            )
        }
        val settleToSlot: (Int) -> Unit = { index ->
            val target = slotLeft(index.toFloat())
            capsule.settleTo(target, forward = target > capsule.leftPx)
        }
        val indexAtCapsule: () -> Int = {
            val raw = if (isLtr) {
                (capsule.centerPx - padPx) / tabWidthPx - 0.5f
            } else {
                (pillPx - padPx - capsule.centerPx) / tabWidthPx - 0.5f
            }
            raw.fastRoundToInt().fastCoerceIn(0, itemCount - 1)
        }

        LaunchedEffect(capsule) {
            snapshotFlow { latestSelected }.collectLatest { index ->
                val target = index.coerceIn(0, itemCount - 1)
                if (target != currentIndex) {
                    currentIndex = target
                    settleToSlot(target)
                }
            }
        }

        // 左侧页签胶囊：层级高于右侧圆钮。
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = startX)
                .width(pillWidthDp)
                .height(height)
                .zIndex(1f)
                .graphicsLayer {
                    clip = false
                    val drag = computeDragTransform(
                        width = size.width,
                        height = size.height,
                        fraction = 1f,
                        pressProgress = pillHighlight.pressProgress,
                        offset = pillHighlight.offset,
                        density = this,
                        shapeAspectRatio = 1f,
                        stretchRatio = GlassDragStretchRatio,
                        translationDamping = GlassDragTranslationDamping,
                        pressScaleDp = 2f,
                    )
                    scaleX = drag.scaleX
                    scaleY = drag.scaleY
                    translationX = drag.translationX
                    translationY = drag.translationY
                }
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    effects = pillEffects,
                    onDrawSurface = if (glassEffectsOn) null else surface,
                ),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(pillHighlight.modifier)
                    .clip(ContinuousCapsule()),
            )
            Box(
                modifier = Modifier.xenoSelectorPill(
                    selector = capsule,
                    heightPx = selectorHeightPx,
                    pressProgress = { pillHighlight.pressProgress },
                    color = selectorColor,
                ),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, item ->
                    // 选中页签用主色、未选中用 78% 的按钮文字色——迁移前底栏就是
                    // 这么区分"当前页"的，库内所有页签同一色，选中只剩位置可辨。
                    val tabTint = if (index == currentIndex) {
                        if (selectedIconColor != Color.Unspecified) selectedIconColor else iconTint
                    } else {
                        iconTint.copy(alpha = 0.78f)
                    }
                    val selectLabel = stringResource(R.string.a11y_select_tab, item.label)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(ContinuousCapsule())
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                selected = index == currentIndex
                                onClick(label = selectLabel) {
                                    onSelect(index)
                                    true
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.contentDescription,
                            modifier = Modifier.size(iconSize),
                            tint = tabTint,
                        )
                        NexioText(
                            text = item.label,
                            fontSize = labelFontSize,
                            fontWeight = FontWeight.Medium,
                            color = tabTint,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // 右侧圆形按钮：另一块独立玻璃，层级低于左侧胶囊。
        if (action != null && actionHighlight != null) {
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = startX + pillWidthDp + gapDp)
                    .size(height)
                    .zIndex(0f)
                    .graphicsLayer {
                        clip = false
                        val drag = computeDragTransform(
                            width = size.width,
                            height = size.height,
                            fraction = 0f,
                            pressProgress = actionHighlight.pressProgress,
                            offset = actionHighlight.offset,
                            density = this,
                            stretchRatio = GlassDragStretchRatio,
                            translationDamping = GlassDragTranslationDamping,
                            pressScaleDp = 2f,
                        )
                        scaleX = drag.scaleX
                        scaleY = drag.scaleY
                        translationX = drag.translationX
                        translationY = drag.translationY
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = capsuleShape,
                        effects = actionEffects,
                        onDrawSurface = if (glassEffectsOn) null else surface,
                    )
                    .then(actionHighlight.gestureModifier)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = action.contentDescription,
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            action.onClick()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(actionHighlight.modifier)
                        .clip(ContinuousCapsule()),
                )
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.contentDescription,
                    modifier = Modifier.size(iconSize + 4.dp),
                    tint = themeColors.navigationActionIcon,
                )
            }
        }

        // 手势层只覆盖胶囊宽度，不抢右侧圆钮的点击。
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = startX)
                .width(pillWidthDp)
                .fillMaxHeight()
                .then(pillHighlight.gestureModifier)
                .pointerInput(
                    capsule,
                    itemCount,
                    tabWidthPx,
                    isLtr,
                    padPx,
                    pillPx,
                    trailMaxPx,
                    flingVelocityThresholdPxPerSec,
                ) {
                    val touchSlop = viewConfiguration.touchSlop
                    val flingVelocityThreshold = flingVelocityThresholdPxPerSec
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downX = down.position.x
                        val startIndex = currentIndex.coerceIn(0, itemCount - 1)
                        val fling = CapsuleFlingTracker(down.uptimeMillis, downX)

                        val capsuleHalf = tabWidthPx * CapsuleSlider.GrabHalfWidthRatio
                        var dragging = abs(downX - capsule.centerPx) <= capsuleHalf
                        var pressedTab = -1
                        var dragAnchorLeft = capsule.leftPx
                        var dragAnchorX = downX
                        var trailVelocity = 0f

                        if (!dragging) {
                            pressedTab = if (isLtr) {
                                floor((downX - padPx) / tabWidthPx).toInt()
                            } else {
                                floor((pillPx - padPx - downX) / tabWidthPx).toInt()
                            }.fastCoerceIn(0, itemCount - 1)
                            currentIndex = pressedTab
                            settleToSlot(pressedTab)
                        }

                        var lastX = downX
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                val positionalTarget = if (dragging) {
                                    indexAtCapsule()
                                } else {
                                    pressedTab.fastCoerceIn(0, itemCount - 1)
                                }
                                val flingDir = if (dragging) {
                                    fling.flingDirection(flingVelocityThreshold, touchSlop) *
                                        ltrSign.toInt()
                                } else {
                                    0
                                }
                                val target = CapsuleSlider.flingTarget(
                                    startIndex = startIndex,
                                    positionalTarget = positionalTarget,
                                    indexDirection = flingDir,
                                    lastIndex = itemCount - 1,
                                )
                                currentIndex = target
                                settleToSlot(target)
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(target)
                                break
                            }

                            val dx = change.position.x - lastX
                            val totalDx = change.position.x - downX
                            fling.onMove(change.uptimeMillis, change.position, downX)

                            if (!dragging && abs(totalDx) > touchSlop) {
                                dragging = true
                                dragAnchorLeft = capsule.leftPx
                                dragAnchorX = change.position.x
                                trailVelocity = 0f
                                lastX = change.position.x
                            }
                            if (dragging) {
                                trailVelocity = trailVelocity * CapsuleSlider.TrailSmoothing +
                                    dx * (1f - CapsuleSlider.TrailSmoothing)
                                val trail = (abs(trailVelocity) * CapsuleSlider.TrailGain)
                                    .coerceAtMost(trailMaxPx)
                                val dir = when {
                                    trailVelocity > 0.5f -> 1
                                    trailVelocity < -0.5f -> -1
                                    else -> 0
                                }
                                capsule.onDrag(
                                    leftPx = dragAnchorLeft + (change.position.x - dragAnchorX),
                                    trailPx = trail,
                                    dir = dir,
                                )
                                currentIndex = indexAtCapsule()
                            }
                            lastX = change.position.x
                            change.consume()
                        }
                    }
                },
        )
    }
}


/**
 * 选中页签的胶囊：位置/宽度在 layout 期由 [capsuleBounds] 决定，按压时向内收缩，
 * 底色由调用方给定。
 *
 * 库里的 `capsuleSliderPill` 把底色写死成白色，选中页签因此比底栏更亮；迁移前的
 * 底栏是「当前页签加深」，所以这里保留同一套按压收缩，只把底色换掉。
 */
private fun Modifier.xenoSelectorPill(
    selector: CapsuleSelector,
    heightPx: Int,
    pressProgress: () -> Float,
    color: Color,
): Modifier = this
    .capsuleBounds(selector, heightPx)
    .graphicsLayer {
        val progress = pressProgress()
        if (progress > 0f && size.width > 0f && size.height > 0f) {
            val shrink = CapsuleSlider.PressShrink.toPx() * 2f
            val targetX = ((size.width - shrink) / size.width).coerceAtLeast(0.5f)
            val targetY = ((size.height - shrink) / size.height).coerceAtLeast(0.5f)
            scaleX = 1f - (1f - targetX) * progress
            scaleY = 1f - (1f - targetY) * progress
        }
    }
    .clip(ContinuousCapsule())
    .background(color)

// ---------------------------------------------------------------------------
// 以下三项在库里是 internal（com.haooz.nexioui.internal），外部模块拿不到，
// 按原实现复制一份，数值与库完全一致。
// ---------------------------------------------------------------------------

/**
 * 选中胶囊四周留出的空气：离底栏外沿的宽度（上下左右同值）。
 *
 * 库里的默认值是竖向 4dp、横向 0.5dp，胶囊在首尾页签上几乎顶到圆头，角上
 * 看着像被切掉一块。统一成一个值后环宽处处相等，胶囊读起来才是"浮在底栏里"。
 */
private val SelectorAir: Dp = 5.5.dp

/** 玻璃控件沿拖动方向的拉伸倍率。 */
private const val GlassDragStretchRatio = 0.012f

/** 玻璃控件拖动位移阻尼。 */
private const val GlassDragTranslationDamping = 0.032f

private const val VerticalDragRefScale = 0.6f
private const val AspectPenaltyFloor = 0.97f

private data class XenoDragTransform(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
)

/** 按压缩放 + 沿拖动方向拉伸 + tanh 阻尼位移（与库 computeDragTransform 同式）。 */
private fun computeDragTransform(
    width: Float,
    height: Float,
    fraction: Float,
    pressProgress: Float,
    offset: Offset,
    density: Density,
    shapeAspectRatio: Float? = null,
    stretchRatio: Float = GlassDragStretchRatio,
    translationDamping: Float = GlassDragTranslationDamping,
    pressScaleDp: Float = 2f,
): XenoDragTransform {
    val selfH = height.coerceAtLeast(1f)
    val minDim = minOf(width, selfH).coerceAtLeast(1f)
    val pressScale = 1f + with(density) { pressScaleDp.dp.toPx() } / selfH *
        pressProgress.coerceAtLeast(0f)
    val refY = minDim * (1f - (1f - VerticalDragRefScale) * fraction.coerceIn(0f, 1f))
    val penaltyX = (shapeAspectRatio ?: width / selfH).coerceAtMost(AspectPenaltyFloor)
    val penaltyY = (shapeAspectRatio?.let { 1f / it } ?: (selfH / width)).coerceAtMost(AspectPenaltyFloor)
    val angle = atan2(offset.y, offset.x)
    return XenoDragTransform(
        scaleX = pressScale + stretchRatio * abs(cos(angle) * offset.x / minDim) * penaltyX,
        scaleY = pressScale + stretchRatio * abs(sin(angle) * offset.y / refY) * penaltyY,
        translationX = minDim * tanh(translationDamping * offset.x / minDim),
        translationY = minDim * tanh(translationDamping * offset.y / minDim),
    )
}

/**
 * The three pages the floating bar (and the landscape rail) navigate between.
 * Lives here because the bar is the only consumer that renders them; the
 * pager host (MainActivity) maps them to its pages.
 */
sealed class Screen(val icon: ImageVector, @StringRes val labelRes: Int) {
    data object Main : Screen(Icons.Default.Home, R.string.nav_home)
    data object Settings : Screen(Icons.Default.Settings, R.string.nav_settings)
    data object About : Screen(Icons.Default.Info, R.string.nav_about)
}

val bottomNavItems = listOf(Screen.Main, Screen.Settings, Screen.About)
