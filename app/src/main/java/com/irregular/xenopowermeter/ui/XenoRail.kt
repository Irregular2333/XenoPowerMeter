package com.irregular.xenopowermeter.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.ui.theme.XenoTheme
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest

/**
 * 平板横屏的导航侧栏：竖屏 [XenoBottomBar] 的竖排孪生。同一套玻璃材质
 * （softglass live shader + chromeGlassStyle + [InteractiveHighlight]）、同一套
 * 选中加深逻辑（浅色压黑 6% / 深色提白 10%）、同一套 [CapsuleSelector] 拖拽
 * 吸附——只是轴从 X 换成 Y，条目带图标 + 小标签，整条胶囊挂在屏幕起身边、
 * 垂直居中。
 *
 * 不用库里的 TabletNavigation：那是带文字的宽面板，观感不是这个应用要的
 * 「竖起来的底栏」。
 *
 * @param items 页签（复用底栏的条目模型）。
 * @param selectedIndex 当前页签。
 * @param onSelect 页签切换回调。
 * @param backdrop 玻璃采样（横屏下与底栏共用同一张页面快照）。
 * @param length 胶囊长度（竖直方向，即竖屏底栏的宽度）。
 * @param thickness 胶囊厚度（水平方向，即竖屏底栏的高度）。
 */
@Composable
fun XenoRail(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: GlassBackdrop,
    modifier: Modifier = Modifier,
    length: Dp = RailLength,
    thickness: Dp = RailThickness,
    fillColor: Color = Color.Unspecified,
    iconColor: Color = Color.Unspecified,
    selectedIconColor: Color = Color.Unspecified,
) {
    if (items.isEmpty()) return

    val isLightTheme = !NexioTheme.isDark
    val themeColors = XenoTheme.colors
    val containerColor =
        if (fillColor != Color.Unspecified) fillColor else themeColors.navigationSolidSurface
    val iconTint = if (iconColor != Color.Unspecified) iconColor
    else NexioTheme.colorScheme.onSurfaceContainer.copy(alpha = 0.8f)
    // 与底栏同款选中加深：浅色压黑 6%，深色提白 10%。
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
    // key 带上尺寸：shader 注册表按 key 共享运行时 shader，不同尺寸不得共用。
    val pillEffects: GlassEffectScope.() -> Unit = remember(glassBlur, glassEffectsOn, glassStyle) {
        {
            if (glassEffectsOn) {
                blur(glassBlur.dp.toPx(), TileMode.Mirror)
                padding = 0f
                runtimeShaderEffect(
                    key = "XenoRail_${size.width.toInt()}x${size.height.toInt()}",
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

    val itemCount = items.size
    val lengthPx = with(us) { length.toPx() }
    val padDp = 4.dp
    val padPx = with(us) { padDp.toPx() }
    val tabHeightPx = (lengthPx - padPx * 2f) / itemCount
    // 选中胶囊四周空气（三边统一 5.5dp）：环宽处处相等。
    val insetPx = with(us) { (RailSelectorAir - padDp).toPx() }
    val selectorHeightPx = tabHeightPx - insetPx * 2f
    val selectorWidthPx = with(us) { (thickness - RailSelectorAir * 2).roundToPx() }
    val trailMaxPx = with(us) { CapsuleSlider.TrailMax.toPx() }
    val flingVelocityThresholdPxPerSec =
        with(us) { CapsuleSlider.FlingVelocityDpPerSecond.toPx() }

    var currentIndex by remember { mutableIntStateOf(selectedIndex.coerceIn(0, itemCount - 1)) }
    val latestSelected by rememberUpdatedState(selectedIndex)

    val slotTop: (Float) -> Float = { index ->
        padPx + index * tabHeightPx + insetPx
    }
    val capsule = remember(animationScope, itemCount, tabHeightPx, selectorHeightPx, padPx, lengthPx) {
        CapsuleSelector(
            scope = animationScope,
            widthPx = selectorHeightPx,
            startLeftPx = slotTop(currentIndex.toFloat()),
            leftLimit = { padPx..(lengthPx - padPx - selectorHeightPx) },
        )
    }
    val settleToSlot: (Int) -> Unit = { index ->
        val target = slotTop(index.toFloat())
        capsule.settleTo(target, forward = target > capsule.leftPx)
    }
    val indexAtCapsule: () -> Int = {
        val raw = (capsule.centerPx - padPx) / tabHeightPx - 0.5f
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

    Box(
        modifier = modifier
            .width(thickness)
            .height(length)
            .zIndex(1f)
            .graphicsLayer {
                clip = false
                val drag = glassDragTransform(
                    width = size.width,
                    height = size.height,
                    pressProgress = pillHighlight.pressProgress,
                    offset = pillHighlight.offset,
                    density = this,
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
            )
            // 手势层直接长在胶囊本体节点上。竖屏底栏里手势层是宿主 Box 内
            // 的叠放兄弟（align 后精确盖住胶囊）；这里调用方是 Column，独立
            // 的兄弟节点会被排到胶囊下方——点击全部落空、列高还被撑大一倍。
            // 挂在同一节点上，点按区域与可见胶囊天然重合。
            .then(pillHighlight.gestureModifier)
            .pointerInput(
                capsule,
                itemCount,
                tabHeightPx,
                padPx,
                lengthPx,
                trailMaxPx,
                flingVelocityThresholdPxPerSec,
            ) {
                val touchSlop = viewConfiguration.touchSlop
                val flingVelocityThreshold = flingVelocityThresholdPxPerSec
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downY = down.position.y
                    val startIndex = currentIndex.coerceIn(0, itemCount - 1)
                    val fling = CapsuleFlingTracker(down.uptimeMillis, downY)

                    val capsuleHalf = tabHeightPx * CapsuleSlider.GrabHalfWidthRatio
                    var dragging = abs(downY - capsule.centerPx) <= capsuleHalf
                    var pressedTab = -1
                    var dragAnchorTop = capsule.leftPx
                    var dragAnchorY = downY
                    var trailVelocity = 0f

                    if (!dragging) {
                        pressedTab = floor((downY - padPx) / tabHeightPx)
                            .toInt()
                            .fastCoerceIn(0, itemCount - 1)
                        currentIndex = pressedTab
                        settleToSlot(pressedTab)
                    }

                    var lastY = downY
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
                                fling.flingDirection(flingVelocityThreshold, touchSlop)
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

                        val dy = change.position.y - lastY
                        val totalDy = change.position.y - downY
                        fling.onMove(change.uptimeMillis, change.position, downY)

                        if (!dragging && abs(totalDy) > touchSlop) {
                            dragging = true
                            dragAnchorTop = capsule.leftPx
                            dragAnchorY = change.position.y
                            trailVelocity = 0f
                            lastY = change.position.y
                        }
                        if (dragging) {
                            trailVelocity = trailVelocity * CapsuleSlider.TrailSmoothing +
                                dy * (1f - CapsuleSlider.TrailSmoothing)
                            val trail = (abs(trailVelocity) * CapsuleSlider.TrailGain)
                                .coerceAtMost(trailMaxPx)
                            val dir = when {
                                trailVelocity > 0.5f -> 1
                                trailVelocity < -0.5f -> -1
                                else -> 0
                            }
                            capsule.onDrag(
                                leftPx = dragAnchorTop + (change.position.y - dragAnchorY),
                                trailPx = trail,
                                dir = dir,
                            )
                            currentIndex = indexAtCapsule()
                        }
                        lastY = change.position.y
                        change.consume()
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(pillHighlight.modifier)
                .clip(ContinuousCapsule()),
        )
        Box(
            modifier = Modifier.xenoRailSelectorPill(
                selector = capsule,
                widthPx = selectorWidthPx,
                pressProgress = { pillHighlight.pressProgress },
                color = selectorColor,
            ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items.forEachIndexed { index, item ->
                // 选中页签用主色、未选中用 78% 的按钮文字色——与底栏一致。
                val tabTint = if (index == currentIndex) {
                    if (selectedIconColor != Color.Unspecified) selectedIconColor else iconTint
                } else {
                    iconTint.copy(alpha = 0.78f)
                }
                val selectLabel = stringResource(R.string.a11y_select_tab, item.label)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(ContinuousCapsule())
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            selected = index == currentIndex
                            onClick(label = selectLabel) {
                                onSelect(index)
                                true
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.contentDescription,
                        modifier = Modifier.size(BottomBarDefaults.IconSize),
                        tint = tabTint,
                    )
                    NexioText(
                        text = item.label,
                        fontSize = BottomBarDefaults.LabelFontSize,
                        fontWeight = FontWeight.Medium,
                        color = tabTint,
                        maxLines = 1,
                    )
                }
            }
        }
    }

}

/**
 * 选中胶囊的垂直版边界修饰符：位置/高度在 layout 期读 [CapsuleSelector]（把
 * 控制器的「left」轴当 Y 用），水平居中放置。
 */
private fun Modifier.xenoRailCapsuleBounds(
    selector: CapsuleSelector,
    widthPx: Int,
): Modifier = layout { measurable, constraints ->
    val top = selector.leftPx.roundToInt()
    val height = (selector.rightPx - selector.leftPx).roundToInt().coerceAtLeast(1)
    val width = if (constraints.hasBoundedWidth) {
        widthPx.coerceAtMost(constraints.maxWidth)
    } else {
        widthPx
    }
    val placeable = measurable.measure(Constraints.fixed(width, height))
    val reportWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else width
    val reportHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else height
    layout(reportWidth, reportHeight) {
        placeable.place(((reportWidth - width) / 2).coerceAtLeast(0), top)
    }
}

/** 竖版选中胶囊：与底栏的 xenoSelectorPill 同一套按压收缩，底色由调用方给定。 */
private fun Modifier.xenoRailSelectorPill(
    selector: CapsuleSelector,
    widthPx: Int,
    pressProgress: () -> Float,
    color: Color,
): Modifier = this
    .xenoRailCapsuleBounds(selector, widthPx)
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

/** 选中胶囊四周留出的空气：左/右/下三边统一 5.5dp。 */
private val RailSelectorAir: Dp = 5.5.dp
