@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.obinot.app.ui.screens.settings

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.obinot.app.platform.rememberDocumentPicker
import com.obinot.app.platform.rememberPlatformContext
import com.obinot.app.platform.supportsInAppLanguage
import com.obinot.app.resources.*
import com.obinot.app.ui.components.AppLanguage
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyIconButton
import com.obinot.app.ui.components.BouncyOutlinedButton
import com.obinot.app.ui.components.ProfileAvatar
import com.obinot.app.ui.components.bouncyClickable
import com.obinot.app.ui.components.displayLabel
import com.obinot.app.ui.theme.ColorStyle
import com.obinot.app.ui.theme.availableColorStyles
import com.obinot.app.ui.theme.colorStyleLabel
import com.obinot.app.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

@Composable
fun AppearanceSettingsScreen(
    viewModel: SettingsViewModel,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onNavigateBack: () -> Unit
) {
    val platformContext = rememberPlatformContext()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userName by viewModel.userName.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val colorStyle by viewModel.colorStyle.collectAsState()
    val blurEnabled by viewModel.blurEnabled.collectAsState()
    val noteImagesEnabled by viewModel.noteImagesEnabled.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val readingFont by viewModel.readingFont.collectAsState()
    val profileAvatarPath by viewModel.profileAvatarPath.collectAsState()

    val avatarPicker = rememberDocumentPicker(arrayOf("image/*"))
    val colorStyles = remember { availableColorStyles() }
    val normalizedColorStyle = remember(colorStyle, colorStyles) {
        if (colorStyles.any { it.ordinal == colorStyle }) colorStyle
        else ColorStyle.DUO_MODE.ordinal
    }

    var nameInput by remember(userName) { mutableStateOf(userName) }
    var isNameDirty by remember { mutableStateOf(false) }
    var showColorInfoDialog by remember { mutableStateOf(false) }
    var showColorPaletteSheet by remember { mutableStateOf(false) }
    var showAppLanguageSheet by remember { mutableStateOf(false) }

    val supportedAppLanguages = remember { AppLanguage.entries.toList() }
    val currentAppLanguage = remember(appLanguage) { AppLanguage.fromCode(appLanguage) }

    SettingsSubScreenScaffold(
        title = stringResource(Res.string.settings_appearance),
        animatedVisibilityScope = animatedVisibilityScope,
        onNavigateBack = onNavigateBack,
        snackbarHostState = snackbarHostState
    ) {
        SettingsSectionCard(
            title = stringResource(Res.string.settings_personalization),
            icon = Icons.Default.Person
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .bouncyClickable(pressedScale = 0.94f) {
                            avatarPicker.launch { uri ->
                                if (uri != null) viewModel.saveProfileAvatar(platformContext, uri)
                            }
                        }
                ) {
                    ProfileAvatar(
                        imagePath = profileAvatarPath,
                        userName = nameInput.ifBlank { userName },
                        size = 72.dp
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.profile_photo),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.profile_photo_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    isNameDirty = true
                },
                label = { Text(stringResource(Res.string.settings_your_name)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!profileAvatarPath.isNullOrBlank()) {
                    BouncyOutlinedButton(
                        onClick = { viewModel.clearProfileAvatar(platformContext) }
                    ) { Text(stringResource(Res.string.profile_remove_photo)) }
                }
                Spacer(modifier = Modifier.weight(1f))
                BouncyButton(
                    onClick = {
                        viewModel.saveUserName(nameInput)
                        isNameDirty = false
                        coroutineScope.launch { snackbarHostState.showSnackbar(getString(Res.string.snackbar_name_saved)) }
                    },
                    enabled = isNameDirty
                ) { Text(stringResource(Res.string.settings_save_name)) }
            }
        }


        SettingsSectionCard(
            title = stringResource(Res.string.settings_appearance),
            icon = Icons.Default.Palette,
            trailing = {
                BouncyIconButton(onClick = { showColorInfoDialog = true }) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        ) {
            Text(
                stringResource(Res.string.settings_theme_title),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            ExpressiveToggleGroup(
                selectedIndex = themeMode,
                onSelect = { viewModel.saveThemeMode(it) },
                labels = listOf(
                    stringResource(Res.string.settings_theme_auto),
                    stringResource(Res.string.settings_theme_light),
                    stringResource(Res.string.settings_theme_dark),
                    stringResource(Res.string.settings_theme_amoled)
                ),
                icons = listOf(
                    Icons.Default.PhoneAndroid,
                    Icons.Default.LightMode,
                    Icons.Default.DarkMode,
                    Icons.Default.Contrast
                ),
                modifier = Modifier.fillMaxWidth()
            )
            SectionRowDivider()
            SettingsSelectorRow(
                icon = Icons.Default.Palette,
                label = stringResource(Res.string.settings_color_style),
                value = colorStyleLabel(ColorStyle.entries.getOrElse(normalizedColorStyle) { ColorStyle.DUO_MODE }),
                onClick = { showColorPaletteSheet = true }
            )
            SectionRowDivider()
            Text(
                stringResource(Res.string.result_section_reading_font),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            TextToggleGroup(
                selectedIndex = readingFont,
                onSelect = { viewModel.saveReadingFont(it) },
                labels = listOf(
                    stringResource(Res.string.result_font_sans),
                    stringResource(Res.string.result_font_serif),
                    stringResource(Res.string.result_font_mono)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            SectionRowDivider()
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_blur),
                description = stringResource(Res.string.settings_blur_desc),
                checked = blurEnabled,
                onCheckedChange = { viewModel.saveBlurEnabled(it) }
            )
            SectionRowDivider()
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_note_images),
                description = stringResource(Res.string.settings_note_images_desc),
                checked = noteImagesEnabled,
                onCheckedChange = { viewModel.saveNoteImagesEnabled(it) }
            )
            if (supportsInAppLanguage) {
                SectionRowDivider()
                SettingsSelectorRow(
                    icon = Icons.Default.Language,
                    label = stringResource(Res.string.settings_app_language),
                    value = currentAppLanguage.displayLabel(),
                    onClick = { showAppLanguageSheet = true }
                )
            }
        }
    }


    if (showColorInfoDialog) {
        AlertDialog(
            onDismissRequest = { showColorInfoDialog = false },
            title = { Text(stringResource(Res.string.settings_dialog_color_palette)) },
            text = { Text(stringResource(Res.string.settings_dialog_color_palette_body), style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { showColorInfoDialog = false }) { Text(stringResource(Res.string.settings_dialog_got_it)) } }
        )
    }

    if (showColorPaletteSheet) {
        val styles = colorStyles
        val currentLabel = colorStyleLabel(ColorStyle.entries.getOrElse(normalizedColorStyle) { ColorStyle.DUO_MODE })
        SettingsSelectionSheet(
            title = stringResource(Res.string.settings_dialog_color_palette),
            options = styles.map { colorStyleLabel(it) },
            selected = currentLabel,
            searchable = false,
            onDismiss = { showColorPaletteSheet = false },
            onSelect = { label ->
                val picked = styles.firstOrNull { colorStyleLabel(it) == label } ?: ColorStyle.DUO_MODE
                viewModel.saveColorStyle(picked.ordinal)
                showColorPaletteSheet = false
            }
        )
    }

    if (showAppLanguageSheet && supportsInAppLanguage) {
        val currentLabel = currentAppLanguage.displayLabel()
        val optionLabels = supportedAppLanguages.map { it.displayLabel() }
        SettingsSelectionSheet(
            title = stringResource(Res.string.settings_select_app_language),
            options = optionLabels,
            selected = currentLabel,
            searchable = false,
            onDismiss = { showAppLanguageSheet = false },
            onSelect = { label ->
                val index = optionLabels.indexOf(label)
                val code = supportedAppLanguages.getOrNull(index)?.code ?: "device"
                viewModel.saveAppLanguage(code)
                showAppLanguageSheet = false
            }
        )
    }
}