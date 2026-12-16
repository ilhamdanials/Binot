@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package com.obinot.app.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obinot.core.R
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

    val recordMode by viewModel.recordMode.collectAsState()
    val backgroundRecordingEnabled by viewModel.backgroundRecordingEnabled.collectAsState()
    val liveTranscriptEnabled by viewModel.liveTranscriptEnabled.collectAsState()
    val autoCompressionMode by viewModel.autoCompressionMode.collectAsState()
    val nativePickerEnabled by viewModel.nativePickerEnabled.collectAsState()

    var showInfoDialog by remember { mutableStateOf(false) }
    var showCompressionInfoDialog by remember { mutableStateOf(false) }
    var showWarningDialog by remember { mutableStateOf(false) }
    var pendingModeSelection by remember { mutableStateOf(-1) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Denied still lets the toggle work; only the notification is hidden. */ }

    SettingsSubScreenScaffold(
        title = stringResource(R.string.settings_section_recording),
        animatedVisibilityScope = animatedVisibilityScope,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState
    ) {
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_recording),
            icon = Icons.Default.Mic
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            ) {
                Text(
                    stringResource(R.string.recording_mode_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(4.dp))
                BouncyIconButton(onClick = { showInfoDialog = true }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
            ExpressiveToggleGroup(
                selectedIndex = recordMode,
                onSelect = { newIndex ->
                    if (recordMode != newIndex) {
                        if (isRecording) {
                            pendingModeSelection = newIndex
                            showWarningDialog = true
                        } else {
                            viewModel.saveRecordMode(newIndex)
                        }
                    }
                },
                labels = listOf(
                    stringResource(R.string.settings_fast),
                    stringResource(R.string.settings_accurate)
                ),
                icons = listOf(Icons.Default.FlashOn, Icons.Default.GraphicEq),
                modifier = Modifier.fillMaxWidth()
            )
            SectionRowDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_record_background),
                description = stringResource(R.string.settings_record_background_desc),
                checked = backgroundRecordingEnabled,
                onCheckedChange = { enabled ->
                    viewModel.saveBackgroundRecording(enabled)
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
            SectionRowDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_live_transcript),
                description = stringResource(R.string.settings_live_transcript_desc),
                checked = liveTranscriptEnabled,
                onCheckedChange = { viewModel.saveLiveTranscript(it) },
                badge = FeatureBadge.ALPHA
            )
        }


        SettingsSectionCard(
            title = stringResource(R.string.settings_auto_compression),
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
                stringResource(R.string.settings_auto_compression_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextToggleGroup(
                selectedIndex = autoCompressionMode,
                onSelect = { viewModel.saveAutoCompressionMode(it) },
                labels = listOf(
                    stringResource(R.string.settings_compression_off),
                    stringResource(R.string.settings_compression_balanced),
                    stringResource(R.string.settings_compression_max)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            SectionRowDivider()
            SettingsSwitchRow(
                title = stringResource(R.string.settings_native_picker),
                description = stringResource(R.string.settings_native_picker_desc),
                checked = nativePickerEnabled,
                onCheckedChange = { viewModel.saveNativePicker(it) }
            )
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(stringResource(R.string.mode_info_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_dialog_fast_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dialog_fast_body), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Text(stringResource(R.string.settings_dialog_accurate_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dialog_accurate_body), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showInfoDialog = false }) { Text(stringResource(R.string.settings_dialog_got_it)) } }
        )
    }

    if (showCompressionInfoDialog) {
        AlertDialog(
            onDismissRequest = { showCompressionInfoDialog = false },
            title = { Text(stringResource(R.string.settings_auto_compression)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.settings_dialog_compression_body), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Text(stringResource(R.string.settings_dialog_compression_off_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dialog_compression_off_body), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.settings_dialog_compression_balanced_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dialog_compression_balanced_body), style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.settings_dialog_compression_max_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.settings_dialog_compression_max_body), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.settings_dialog_compression_tip), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = { TextButton(onClick = { showCompressionInfoDialog = false }) { Text(stringResource(R.string.settings_dialog_got_it)) } }
        )
    }

    if (showWarningDialog) {
        AlertDialog(
            onDismissRequest = { showWarningDialog = false; pendingModeSelection = -1 },
            title = { Text(stringResource(R.string.settings_dialog_warning)) },
            text = { Text(stringResource(R.string.settings_dialog_warning_body)) },
            confirmButton = {
                BouncyButton(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onDiscardRecording()
                        if (pendingModeSelection != -1) viewModel.saveRecordMode(pendingModeSelection)
                        showWarningDialog = false
                        pendingModeSelection = -1
                    }
                ) { Text(stringResource(R.string.settings_dialog_warning_continue)) }
            },
            dismissButton = {
                TextButton(onClick = { showWarningDialog = false; pendingModeSelection = -1 }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }
}