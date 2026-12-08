package com.irregular.xenopowermeter.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.nexioui.dropdown.DropdownArrowEndAction
import com.haooz.nexioui.dropdown.DropdownDefaults
import com.haooz.nexioui.dropdown.DropdownEntry
import com.haooz.nexioui.dropdown.DropdownItem
import com.haooz.nexioui.dropdown.DropdownMaskMode
import com.haooz.nexioui.dropdown.DropdownPanelDragSelectState
import com.haooz.nexioui.dropdown.OverlayDropdownPopup
import com.irregular.xenopowermeter.ui.theme.AppColors
import com.irregular.xenopowermeter.ui.theme.LocalNexioGlassBackdrop

/**
 * A dropdown preference row with NexioUI's overlay dropdown panel.
 *
 * The ROW is the app's hand-built recipe — 44dp tall, 15sp normal-weight
 * label, 15sp medium-weight teal value with the up/down arrow — so it reads
 * exactly like the neighbouring non-dropdown rows. The PANEL is NexioUI's
 * [OverlayDropdownPopup]: it grows out of the trigger (value + arrow) in
 * place, renders into the root Nexio Scaffold's popup slot and blurs the
 * page through [LocalNexioGlassBackdrop].
 *
 * insideMargin keeps the row's original signature (callers pass the
 * 16dp horizontal inset); the clickable sits before the padding so the press
 * highlight covers the whole line, clipped by the card's rounded corners.
 */
@Composable
fun SettingsDropdownPreference(
    items: List<String>,
    selectedIndex: Int,
    title: String,
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp),
    enabled: Boolean = true,
    onSelectedIndexChange: ((Int) -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val expanded = remember { mutableStateOf(false) }
    // Canonical trigger pattern (matches NexioSchedule's OverlayDropdownMenu):
    // the static trigger goes DARK for the whole popup lifetime — the panel
    // paints the value itself (selected row when open, collapse pill while
    // exiting) and it is translucent glass, so a live trigger underneath
    // would show through as a doubled "value + arrow" ghost. The swap is a
    // hard cut, never a cross-fade.
    //
    // Hiding waits TWO frames after expanding: frame 1 lets the popup draw
    // its collapse state, frame 2 confirms it is on screen — otherwise there
    // is a blank frame where neither copy has content. Restoring happens on
    // onDismissFinished, which the panel fires only after ALL exit animation
    // frames are done (a fraction threshold would misfire on the exit
    // spring's overshoot oscillation around zero).
    var popupFullyDismissed by remember { mutableStateOf(true) }
    LaunchedEffect(expanded.value) {
        if (expanded.value) {
            repeat(2) { withFrameNanos { } }
            popupFullyDismissed = false
        }
    }
    val hapticFeedback = LocalHapticFeedback.current
    val currentHapticFeedback by rememberUpdatedState(hapticFeedback)
    val currentOnSelectedIndexChange by rememberUpdatedState(onSelectedIndexChange)
    val backdrop = LocalNexioGlassBackdrop.current

    val itemsNotEmpty = items.isNotEmpty()
    val actualEnabled = enabled && itemsNotEmpty

    // Row titles unify on buttonTextColor (#1E6468): the hand-rolled switch /
    // read-out rows render their titles with it, so dropdown rows must wear
    // the same teal — labelColor (#111111) read black next to them.
    val labelColor = AppColors.buttonTextColor()
    val linkColor = AppColors.linkColor()
    // Title reads exactly like the neighbouring hand-written rows (black,
    // normal weight); only the value carries the teal accent.
    val titleColor = if (actualEnabled) labelColor else labelColor.copy(alpha = 0.45f)
    val actionColor = if (actualEnabled) linkColor else labelColor.copy(alpha = 0.45f)
    val valueText = items.getOrNull(selectedIndex).orEmpty()

    val setExpanded: (Boolean) -> Unit = remember {
        { next ->
            if (expanded.value != next) {
                expanded.value = next
            }
        }
    }
    val handleClick = remember(actualEnabled) {
        {
            if (actualEnabled) {
                setExpanded(!expanded.value)
                if (expanded.value) {
                    currentHapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                }
            }
        }
    }

    // The panel morphs out of this trigger's measured size.
    var triggerSize by remember { mutableStateOf(IntSize.Zero) }

    // 跟手滑选状态（与 NexioSchedule 的 OverlayDropdownMenu 同款，Sliding 连贯遮罩）。
    // 必须在本组件创建、不能由弹窗内容层自建：弹层挂在 Scaffold 弹层宿主里，
    // 跟手滑动要跨层回传选中项，只能靠调用方持有的同一个实例。不传的话
    // ListPopupLayout 不挂手势，菜单退化成只能点选。
    val dragSelectState = remember {
        DropdownPanelDragSelectState(maskMode = DropdownMaskMode.Sliding)
    }

    val entry = remember(items, selectedIndex, enabled) {
        DropdownEntry(
            items = items.mapIndexed { index, text ->
                DropdownItem(
                    text = text,
                    selected = index == selectedIndex,
                    enabled = enabled,
                    onClick = { currentOnSelectedIndexChange?.invoke(index) },
                )
            },
            enabled = enabled,
        )
    }

    Row(
        modifier = modifier
            // The card's Column wraps children: without fillMaxWidth the row
            // collapses to its content width — title and value pile up on the
            // left, the arrow never reaches the row end, and the press/click
            // area shrinks to the text span. Every sibling row fills the card.
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                interactionSource = interactionSource,
                onClick = handleClick,
                role = Role.DropdownList,
            )
            .padding(insideMargin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            color = titleColor,
        )
        Box(
            modifier = Modifier.onSizeChanged { triggerSize = it },
        ) {
            // Alpha, not removal: the measured triggerSize feeds the panel's
            // collapse morph, so the trigger's footprint must stay in the
            // layout the whole time. Hard cut — no cross-fade.
            DropdownTriggerValue(
                text = valueText,
                showText = itemsNotEmpty && valueText.isNotEmpty(),
                valueColor = actionColor,
                arrowColor = actionColor,
                modifier = Modifier.graphicsLayer {
                    alpha = if (popupFullyDismissed) 1f else 0f
                },
            )
            OverlayDropdownPopup(
                entries = listOf(entry),
                show = expanded.value && actualEnabled,
                onDismiss = { setExpanded(false) },
                onDismissFinished = { popupFullyDismissed = true },
                maxHeight = null,
                // The panel itself is the glass surface (NexioMaterial layers
                // it over the sampled page), so the rows must NOT paint their
                // own container color — the library default fills each row
                // with an opaque surfaceContainer pill, and four stacked
                // opaque pills read as four separate white blobs instead of
                // one continuous glass menu. This matches NexioSchedule's
                // liquidGlassDropdownColors: transparent rows everywhere, the
                // selection reads through the teal text + check icon alone.
                dropdownColors = DropdownDefaults.dropdownColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = Color.Transparent,
                ),
                renderInRootScaffold = true,
                collapseOnSelection = true,
                liquidGlassBackdrop = backdrop,
                collapseSize = triggerSize,
                // The collapse pill wraps the trigger with a little slack, so
                // the glass box is not skin-tight around text + arrow.
                collapseExtra = DpSize(14.dp, 10.dp),
                dragSelectState = dragSelectState,
                collapseContent = {
                    DropdownTriggerValue(
                        text = valueText,
                        showText = itemsNotEmpty && valueText.isNotEmpty(),
                        valueColor = actionColor,
                        arrowColor = actionColor,
                    )
                },
            )
        }
    }
}

/**
 * The trigger content, shared by the static row and the panel's collapsed
 * state: the selected value plus the up/down arrow, sized identically in
 * both places so the morph starts from the exact same footprint.
 */
@Composable
private fun DropdownTriggerValue(
    text: String,
    showText: Boolean,
    valueColor: Color,
    arrowColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showText) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = valueColor,
                textAlign = TextAlign.End,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        Row {
            DropdownArrowEndAction(actionColor = arrowColor)
        }
    }
}
