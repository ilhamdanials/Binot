@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.obinot.app.ui.screens.settings

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obinot.app.data.formatMillis
import com.obinot.app.data.platformNowMillis
import com.obinot.app.platform.rememberAppVersionName
import com.obinot.app.platform.rememberDocumentPicker
import com.obinot.app.platform.rememberExternalUrlOpener
import com.obinot.app.platform.rememberFileCreateLauncher
import com.obinot.app.platform.rememberPlatformContext
import com.obinot.app.platform.supportsInAppUpdate
import com.obinot.app.platform.rememberNotificationPermissionRequester
import com.obinot.app.resources.*
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyIconButton
import com.obinot.app.ui.components.BouncyOutlinedButton
import com.obinot.app.ui.components.WavyLinearProgressIndicator
import com.obinot.app.ui.components.bouncyClickable
import com.obinot.app.viewmodel.SettingsViewModel
import com.obinot.app.viewmodel.UpdateState
import kotlinx.coroutines.launch

@Composable
fun BackupAboutSettingsScreen(
    viewModel: SettingsViewModel,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onNavigateBack: () -> Unit
) {
    val platformContext = rememberPlatformContext()
    val openUrl = rememberExternalUrlOpener()
    val requestNotificationPermission = rememberNotificationPermissionRequester()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val updateState by viewModel.updateState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val latestVersionStr by viewModel.latestVersionStr.collectAsState()
    var showBackupInfoDialog by remember { mutableStateOf(false) }

    val currentVersion = rememberAppVersionName()

    val exportLauncher = rememberFileCreateLauncher("application/zip")
    val exportLegacyLauncher = rememberFileCreateLauncher("application/zip")
    val importLauncher = rememberDocumentPicker(
        arrayOf("application/zip", "application/octet-stream", "*/*")
    )

    SettingsSubScreenScaffold(
        title = stringResource(Res.string.settings_backup_card_title),
        animatedVisibilityScope = animatedVisibilityScope,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState
    ) {
        SettingsSectionCard(
            title = stringResource(Res.string.settings_backup_card_title),
            icon = Icons.Default.Upload,
            trailing = {
                BouncyIconButton(onClick = { showBackupInfoDialog = true }) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        ) {

            Text(
                stringResource(Res.string.settings_full_backup),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(Res.string.settings_full_backup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BouncyOutlinedButton(
                    onClick = {
                        importLauncher.launch { uri ->
                            if (uri != null) {
                                viewModel.importBackup(platformContext, uri) { result ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(result.message) }
                                    if (result.permissionsToRequest.isNotEmpty()) {
                                        requestNotificationPermission()
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(Res.string.settings_import)) }
                BouncyButton(
                    onClick = {
                        val stamp = formatMillis(platformNowMillis(), "yyyyMMdd_HHmmss")
                        exportLauncher.launch("Obinot_Backup_${stamp}.obinotbak") { uri ->
                            if (uri != null) {
                                viewModel.exportBackup(platformContext, uri) { msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(Res.string.settings_backup)) }
            }
            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                stringResource(Res.string.settings_legacy_backup),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                stringResource(Res.string.settings_legacy_backup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            BouncyOutlinedButton(
                onClick = {
                    val stamp = formatMillis(platformNowMillis(), "yyyyMMdd_HHmmss")
                    exportLegacyLauncher.launch("Obinot_Legacy_${stamp}.binotbak") { uri ->
                        if (uri != null) {
                            viewModel.exportBackupLegacy(platformContext, uri) { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(Res.string.settings_backup_legacy_button)) }
        }


        SettingsSectionCard(
            title = stringResource(Res.string.settings_updates_card_title),
            icon = Icons.Default.SystemUpdate
        ) {
            Text(
                stringResource(Res.string.settings_app_version),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "v$currentVersion",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
            if (supportsInAppUpdate) {
                if (updateState == UpdateState.Downloading) {
                    val animatedProgress by animateFloatAsState(targetValue = downloadProgress / 100f, label = "progress")
                    Spacer(Modifier.height(8.dp))
                    WavyLinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.settings_downloading_progress, downloadProgress),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (updateState == UpdateState.Available) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.settings_new_version_ready, latestVersionStr),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (updateState == UpdateState.Error) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.settings_update_failed, latestVersionStr),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (updateState == UpdateState.Idle && latestVersionStr.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.settings_up_to_date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                when (updateState) {
                    UpdateState.Idle -> BouncyButton(
                        onClick = { viewModel.checkForUpdate(platformContext, currentVersion) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(Res.string.settings_check_update)) }
                    UpdateState.Checking -> BouncyButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
                    UpdateState.Available -> BouncyButton(
                        onClick = { viewModel.startDownload(platformContext) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(Res.string.settings_update_app)) }
                    UpdateState.Downloading -> BouncyOutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(Res.string.settings_downloading)) }
                    UpdateState.Downloaded -> BouncyButton(
                        onClick = { viewModel.promptInstall(platformContext) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(Res.string.settings_install))
                    }
                    UpdateState.Error -> BouncyOutlinedButton(
                        onClick = { viewModel.checkForUpdate(platformContext, currentVersion) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Error, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(Res.string.settings_retry))
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    stringResource(Res.string.settings_update_ios_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                BouncyButton(
                    onClick = { openUrl("https://github.com/LexicoON/Obinot/releases/latest") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(Res.string.settings_update_ios_button)) }
            }
        }


        SettingsSectionCard(
            title = stringResource(Res.string.settings_about),
            icon = Icons.Default.Info
        ) {
            Text(
                stringResource(Res.string.settings_about_fork_notice),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SectionRowDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    .bouncyClickable {
                        openUrl("https://github.com/LexicoON/Obinot")
                    }
                    .padding(14.dp)
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.settings_github_repo),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        stringResource(Res.string.settings_github_repo_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showBackupInfoDialog) {
        AlertDialog(
            onDismissRequest = { showBackupInfoDialog = false },
            title = { Text(stringResource(Res.string.settings_dialog_backup)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(Res.string.settings_dialog_backup_full_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_backup_full_body), style = MaterialTheme.typography.bodyMedium)
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    Text(stringResource(Res.string.settings_dialog_backup_legacy_title), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.settings_dialog_backup_legacy_body), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { TextButton(onClick = { showBackupInfoDialog = false }) { Text(stringResource(Res.string.settings_dialog_got_it)) } }
        )
    }
}