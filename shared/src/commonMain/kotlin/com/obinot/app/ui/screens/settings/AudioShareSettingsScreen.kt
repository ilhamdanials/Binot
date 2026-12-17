@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.obinot.app.ui.screens.settings

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obinot.app.platform.rememberNotificationPermissionRequester
import com.obinot.app.platform.supportsBackgroundRecording
import com.obinot.app.platform.supportsCustomPickerSheet
import com.obinot.app.platform.supportsFastRecordMode
import com.obinot.app.platform.supportsLiveTranscript
import com.obinot.app.resources.*
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyIconButton
import com.obinot.app.viewmodel.SettingsViewModel

@Composable
fun AudioShareSettingsScreen(
    viewModel: SettingsViewModel,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onNavigateBack: () -> Unit,
    isRecording: Boolean = false,
    onDiscardRecording: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val requestNotificationPermission = rememberNotificationPermissionRequester()

    val recordMode by viewModel.recordMode.collectAsState()
    val backgroundRecordingEnabled by viewModel.backgroundRecordingEnabled.collectAsState()
    val liveTranscriptEnabled by viewModel.liveTranscriptEnabled.collectAsState()
    val autoCompressionMode by viewModel.autoCompressionMode.collectAsState()
    val nativePickerEnabled by viewModel.nativePickerEnabled.collectAsState()

    var showInfoDialog by remember { mutableStateOf(false) }
    var showCompressionInfoDialog by remember { mutableStateOf(false) }
    var showWarningDialog by remember { mutableStateOf(false) }
    var pendingModeSelection by remember { mutableStateOf(-1) }

    SettingsSubScreenScaffold(
        title = stringResource(Res.string.settings_section_recording),
        animatedVisibilityScope = animatedVisibilityScope,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState
    ) {
        SettingsSectionCard(
            title = stringResource(Res.string.settings_section_recording),
            icon = Icons.Default.Mic
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(
                    stringResource(Res.string.recording_mode_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (supportsFastRecordMode) {
                    Spacer(modifier = Modifier.width(4.dp))
                    BouncyIconButton(onClick = { showInfoDialog = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
            ExpressiveToggleGroup(
                selectedIndex = if (supportsFastRecordMode) recordMode else 0,
                onSelect = { newIndex ->
                    if (supportsFastRecordMode && recordMode != newIndex) {
                        if (isRecording) {
                            pendingModeSelection = newIndex
                            showWarningDialog = true
                        } else {
                            viewModel.saveRecordMode(newIndex)
                        }
                    }
                },
                labels = if (supportsFastRecordMode) {
                    listOf(
                        stringResource(Res.string.settings_fast),
                        stringResource(Res.string.settings_accurate)
                    )
                } else {
                    listOf(stringResource(Res.string.settings_accurate))
                },
                icons = if (supportsFastRecordMode) {
                    listOf(Icons.Default.FlashOn, Icons.Default.GraphicEq)
                } else {
                    listOf(Icons.Default.GraphicEq)
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (supportsBackgroundRecording) {
                SectionRowDivider()
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_record_background),
                    description = stringResource(Res.string.settings_record_background_desc),
                    checked = backgroundRecordingEnabled,
                    onCheckedChange = { enabled ->
                        viewModel.saveBackgroundRecording(enabled)
                        if (enabled) requestNotificationPermission()
                    }
                )
            }
            if (supportsLiveTranscript) {
                SectionRowDivider()
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_live_transcript),
                    description = stringResource(Res.string.settings_live_transcript_desc),
                    checked = liveTranscriptEnabled,
                    onCheckedChange = { viewModel.saveLiveTranscript(it) },
                    badge = FeatureBadge.ALPHA
                )
            }
        }


        SettingsSectionCard(
            title = stringResource(Res.string.settings_auto_compression),
            icon = Icons.Default.GraphicEq,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BetaBadge()
                    Spacer(modifier = Modifier.width(6.dp))
                    BouncyIconButton(onClick = { showCompressionInfoDialog = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        ) {
            Text(
                stringResource(Res.string.settings_auto_compression_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextToggleGroup(
                selectedIndex = autoCompressionMode,
                onSelect = { viewModel.saveAutoCompressionMode(it) },
                labels = listOf(
                    stringResource(Res.string.settings_compression_off),
                    stringResource(Res.string.settings_compression_balanced),
                    stringResource(Res.string.settings_compression_max)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (supportsCustomPickerSheet) {
                SectionRowDivider()
                SettingsSwitchRow(
                    title = stringResource(Res.string.settings_native_picker),
                    description = stringResource(Res.string.settings_native_picker_desc),
                    checked = nativePickerEnabled,
                    onCheckedChange = { viewModel.saveNativePicker(it) }
                )
            }
        }
    }

    if (showInfoDialog && supportsFastRecordMode) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(stringResource(Res.string.mode_info_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.settings_dialog_fast_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_fast_body), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Text(stringResource(Res.string.settings_dialog_accurate_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_accurate_body), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text(stringResource(Res.string.settings_dialog_got_it)) } }
        )
    }

    if (showCompressionInfoDialog) {
        AlertDialog(
            onDismissRequest = { showCompressionInfoDialog = false },
            title = { Text(stringResource(Res.string.settings_auto_compression)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.settings_dialog_compression_body), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Text(stringResource(Res.string.settings_dialog_compression_off_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_compression_off_body), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(Res.string.settings_dialog_compression_balanced_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_compression_balanced_body), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(Res.string.settings_dialog_compression_max_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_compression_max_body), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(Res.string.settings_dialog_compression_tip), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton(onClick = { showCompressionInfoDialog = false }) { Text(stringResource(Res.string.settings_dialog_got_it)) } }
        )
    }

    if (showWarningDialog) {
        AlertDialog(
            onDismissRequest = { showWarningDialog = false; pendingModeSelection = -1 },
            title = { Text(stringResource(Res.string.settings_dialog_warning)) },
            text = { Text(stringResource(Res.string.settings_dialog_warning_body)) },
            confirmButton = {
                BouncyButton(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDiscardRecording()
                        if (pendingModeSelection != -1) viewModel.saveRecordMode(pendingModeSelection)
                        showWarningDialog = false
                        pendingModeSelection = -1
                    }
                ) { Text(stringResource(Res.string.settings_dialog_warning_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showWarningDialog = false; pendingModeSelection = -1 }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }
}