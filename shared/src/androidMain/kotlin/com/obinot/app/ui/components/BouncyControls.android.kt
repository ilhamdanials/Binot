package com.obinot.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Android keeps the full Material 3 Expressive implementation (shapes morphing,
// ToggleButton, ButtonGroupDefaults).

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    colors: ButtonColors,
    expandOnPress: Dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val extraPad by rememberBouncyExpand(interactionSource, enabled, expandOnPress)

    val layoutDirection = LocalLayoutDirection.current
    val basePadding = ButtonDefaults.ContentPadding
    val contentPadding = PaddingValues(
        start = basePadding.calculateStartPadding(layoutDirection) + extraPad,
        top = basePadding.calculateTopPadding(),
        end = basePadding.calculateEndPadding(layoutDirection) + extraPad,
        bottom = basePadding.calculateBottomPadding()
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        shapes = ButtonDefaults.shapes(),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier,
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun BouncyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    expandOnPress: Dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val extraPad by rememberBouncyExpand(interactionSource, enabled, expandOnPress)

    val layoutDirection = LocalLayoutDirection.current
    val basePadding = ButtonDefaults.ContentPadding
    val contentPadding = PaddingValues(
        start = basePadding.calculateStartPadding(layoutDirection) + extraPad,
        top = basePadding.calculateTopPadding(),
        end = basePadding.calculateEndPadding(layoutDirection) + extraPad,
        bottom = basePadding.calculateBottomPadding()
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier,
        content = content
    )
}

@Composable
actual fun BouncyToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource) {
        observeBouncyPress(interactionSource, scale, pressedScale = 0.94f)
    }

    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
        content = content
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
actual fun BouncySegmentedRow(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    count: Int,
    modifier: Modifier,
    content: @Composable RowScope.(index: Int, selected: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        for (index in 0 until count) {
            val isSelected = selectedIndex == index
            BouncyToggleButton(
                checked = isSelected,
                onCheckedChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(index)
                },
                modifier = Modifier.weight(1f)
            ) {
                content(index, isSelected)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
actual val expressiveSegmentedSpacing: Dp
    get() = ButtonGroupDefaults.ConnectedSpaceBetween
