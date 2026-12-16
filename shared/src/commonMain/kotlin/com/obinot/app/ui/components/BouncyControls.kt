package com.obinot.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Portable versions of the bouncy controls. Same API and squish animation as
// the former androidMain file, built on standard Material3 only: Compose
// Multiplatform's material3 lacks the Expressive APIs (ButtonDefaults.shapes(),
// ToggleButton, ButtonGroupDefaults).

@Composable
fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    expandOnPress: Dp = 16.dp,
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
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier,
        content = content
    )
}

@Composable
fun BouncyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    expandOnPress: Dp = 16.dp,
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
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        modifier = modifier,
        content = content
    )
}

/** Toggle button with the same squish as BouncyIconButton (M3 Surface-based). */
@Composable
fun BouncyToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource) {
        observeBouncyPress(interactionSource, scale, pressedScale = 0.94f)
    }

    val containerColor = if (checked) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHighest
    val contentColor = if (checked) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .height(40.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides MaterialTheme.typography.labelLarge
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/** Unified segmented toggle row built on BouncyToggleButton. */
@Composable
fun BouncySegmentedRow(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(index: Int, selected: Boolean) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
