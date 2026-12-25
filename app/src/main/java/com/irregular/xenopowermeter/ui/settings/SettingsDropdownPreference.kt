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
import androidx.compose.ui.res.stringResource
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
import com.haooz.nexioui.text.NexioText
import com.irregular.xenopowermeter.R
import com.irregular.xenopowermeter.ui.theme.LocalNexioGlassBackdrop
import com.irregular.xenopowermeter.ui.theme.XenoTheme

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

    val themeColors = XenoTheme.colors
    val labelColor = themeColors.buttonText
    val linkColor = themeColors.accent
    val changeLabel = stringResource(R.string.a11y_change_option, title)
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

    var triggerSize by remember { mutableStateOf(IntSize.Zero) }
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
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                interactionSource = interactionSource,
                onClick = handleClick,
                role = Role.DropdownList,
                onClickLabel = changeLabel,
            )
            .padding(insideMargin),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NexioText(
            text = title,
            fontSize = 15.sp,
            color = titleColor,
        )
        Box(
            modifier = Modifier.onSizeChanged { triggerSize = it },
        ) {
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
                dropdownColors = DropdownDefaults.dropdownColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = Color.Transparent,
                ),
                renderInRootScaffold = true,
                collapseOnSelection = true,
                liquidGlassBackdrop = backdrop,
                collapseSize = triggerSize,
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
            NexioText(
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
