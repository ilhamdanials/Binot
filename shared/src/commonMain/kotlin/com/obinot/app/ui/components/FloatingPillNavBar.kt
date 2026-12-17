package com.obinot.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obinot.app.resources.*
import com.obinot.app.ui.theme.LocalIsDuoMode
import org.jetbrains.compose.resources.stringResource

/** Expressive floating pill navigation bar, shared across platforms. */
@Composable
fun FloatingPillNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isDuo = LocalIsDuoMode.current
    val backdrop = LocalFrostedBackdrop.current
    val shape = RoundedCornerShape(32.dp)
    val selectedContainer = if (isDuo) MaterialTheme.colorScheme.secondaryContainer
    else MaterialTheme.colorScheme.primaryContainer
    val selectedContent = if (isDuo) MaterialTheme.colorScheme.onSecondaryContainer
    else MaterialTheme.colorScheme.onPrimaryContainer
    val items = listOf(
        Triple("record", Icons.Default.Mic, Res.string.nav_record),
        Triple("history", Icons.Default.History, Res.string.nav_history),
        Triple("settings", Icons.Default.Settings, Res.string.nav_settings)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp)
            .height(68.dp)
            .shadow(elevation = 16.dp, shape = shape, clip = false)
            .then(
                if (backdrop != null) {
                    Modifier.frostedSurface(
                        backdrop = backdrop,
                        shape = shape,
                        tint = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                        fallbackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        radius = 28.dp
                    )
                } else {
                    Modifier
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                }
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                shape = shape
            )
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (route, icon, labelRes) ->
            val selected = currentRoute == route
            val pillColor by animateColorAsState(
                targetValue = if (selected) selectedContainer else Color.Transparent,
                animationSpec = spring(dampingRatio = 0.75f, stiffness = 900f),
                label = "nav_pill_$route"
            )
            val contentColor by animateColorAsState(
                targetValue = if (selected) selectedContent else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = spring(dampingRatio = 1f, stiffness = 1200f),
                label = "nav_content_$route"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(pillColor)
                    .bouncyClickable(pressedScale = 0.90f) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onNavigate(route)
                    }
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(labelRes),
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
