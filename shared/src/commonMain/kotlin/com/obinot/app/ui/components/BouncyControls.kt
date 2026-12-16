package com.obinot.app.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Portable API of the bouncy controls. Each platform provides its own
// implementation: Android keeps the Material 3 Expressive version (shapes
// morphing, ToggleButton, ButtonGroupDefaults); iOS uses a standard M3 fallback
// because Compose Multiplatform's material3 does not expose those APIs.

@Composable
expect fun BouncyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    expandOnPress: Dp = 16.dp,
    content: @Composable RowScope.() -> Unit
)

@Composable
expect fun BouncyOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    expandOnPress: Dp = 16.dp,
    content: @Composable RowScope.() -> Unit
)

@Composable
expect fun BouncyToggleButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
)

@Composable
expect fun BouncySegmentedRow(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    count: Int,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(index: Int, selected: Boolean) -> Unit
)

/** Spacing between connected segmented buttons (Android: ButtonGroupDefaults.ConnectedSpaceBetween). */
expect val expressiveSegmentedSpacing: Dp
