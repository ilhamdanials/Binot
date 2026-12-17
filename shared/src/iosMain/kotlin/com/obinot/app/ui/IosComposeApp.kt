@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.obinot.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import com.obinot.app.IosAppBridge
import com.obinot.app.platform.IosNoteImporter
import com.obinot.app.platform.IosPlatformContext
import com.obinot.app.platform.rememberPlatformContext
import com.obinot.app.sharedIosContainer
import com.obinot.app.ui.components.FloatingPillNavBar
import com.obinot.app.ui.components.LocalBlurEnabled
import com.obinot.app.ui.components.LocalBottomBarInset
import com.obinot.app.ui.components.LocalFrostedBackdrop
import com.obinot.app.ui.components.frostedSource
import com.obinot.app.ui.components.isLiveBlurSupported
import com.obinot.app.ui.components.rememberFrostedBackdrop
import com.obinot.app.ui.screens.HistoryScreen
import com.obinot.app.ui.screens.OnboardingScreen
import com.obinot.app.ui.screens.RecordScreen
import com.obinot.app.ui.screens.ResultScreen
import com.obinot.app.ui.screens.SettingsScreen
import com.obinot.app.ui.screens.TrashScreen
import com.obinot.app.ui.screens.settings.AiSettingsScreen
import com.obinot.app.ui.screens.settings.AppearanceSettingsScreen
import com.obinot.app.ui.screens.settings.AudioShareSettingsScreen
import com.obinot.app.ui.screens.settings.BackupAboutSettingsScreen
import com.obinot.app.ui.theme.ColorStyle
import com.obinot.app.ui.theme.PlatformBinotTheme
import com.obinot.app.viewmodel.HistoryViewModel
import com.obinot.app.viewmodel.RecordViewModel
import com.obinot.app.viewmodel.ResultViewModel
import com.obinot.app.viewmodel.SettingsViewModel
import okio.FileSystem
import okio.Path.Companion.toPath

private sealed interface IosScreen {
    data object Onboarding : IosScreen
    data object Record : IosScreen
    data object History : IosScreen
    data class Result(val noteId: Int) : IosScreen
    data object Trash : IosScreen
    data object Settings : IosScreen
    data object SettingsAi : IosScreen
    data object SettingsAppearance : IosScreen
    data object SettingsAudio : IosScreen
    data object SettingsBackup : IosScreen
}

/**
 * Compose Multiplatform entry point used by the iOS host. Mirrors the Android
 * NavHost: onboarding on first launch, then Record / History / Settings tabs
 * with Android's bottom pill, result/trash routes and the settings sub-screens.
 */
@Composable
fun IosComposeApp() {
    val container = sharedIosContainer
    val settingsViewModel = remember {
        SettingsViewModel(
            settingsRepository = container.settingsRepository,
            noteRepository = container.noteRepository,
            labelRepository = container.labelRepository
        )
    }
    val storedThemeMode by settingsViewModel.themeMode.collectAsState()
    val storedColorStyle by settingsViewModel.colorStyle.collectAsState()
    val blurEnabled by settingsViewModel.blurEnabled.collectAsState()
    val colorStyle = if (storedColorStyle == ColorStyle.DUO_MODE.ordinal) {
        ColorStyle.DUO_MODE
    } else {
        ColorStyle.TONAL_SPOT
    }
    val useFrostedBar = blurEnabled && isLiveBlurSupported
    val frostedBackdrop = rememberFrostedBackdrop()

    PlatformBinotTheme(themeMode = storedThemeMode, colorStyle = colorStyle) {
        CompositionLocalProvider(
            LocalBlurEnabled provides blurEnabled,
            LocalFrostedBackdrop provides (if (useFrostedBar) frostedBackdrop else null)
        ) {
            IosGate(settingsViewModel)
        }
    }
}

@Composable
private fun IosGate(settingsViewModel: SettingsViewModel) {
    val initialUserName by sharedIosContainer.settingsRepository.userNameFlow
        .collectAsState(initial = null as String?)
    val name = initialUserName
    if (name == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
        )
    } else {
        IosNavigationHost(
            settingsViewModel = settingsViewModel,
            initialUserName = name
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun IosNavigationHost(
    settingsViewModel: SettingsViewModel,
    initialUserName: String
) {
    val container = sharedIosContainer
    val platformContext = rememberPlatformContext()
    val frostedBackdrop = LocalFrostedBackdrop.current

    val historyViewModel = remember {
        HistoryViewModel(container.noteRepository, container.labelRepository)
    }
    val geminiKey by settingsViewModel.apiKey.collectAsState()
    val groqKey by settingsViewModel.groqApiKey.collectAsState()
    val recordViewModel = remember(geminiKey, groqKey) {
        RecordViewModel(
            audioRecorderManager = container.audioRecorderManager,
            repository = container.noteRepository,
            geminiApiKey = geminiKey,
            groqApiKey = groqKey,
            appContext = IosPlatformContext,
            settingsRepository = container.settingsRepository
        )
    }

    val userName by settingsViewModel.userName.collectAsState()
    val aiProvider by settingsViewModel.aiProvider.collectAsState()
    val profileAvatarPath by settingsViewModel.profileAvatarPath.collectAsState()
    val isRecordingGlobal by container.audioRecorderManager.isRecording.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var stack by remember(initialUserName) {
        mutableStateOf(
            listOf(if (initialUserName.isBlank()) IosScreen.Onboarding else IosScreen.Record)
        )
    }
    val currentScreen = stack.last()
    val showBottomBar = currentScreen is IosScreen.Record ||
        currentScreen is IosScreen.History ||
        currentScreen is IosScreen.Settings
    val currentTab = when (currentScreen) {
        IosScreen.Record -> "record"
        IosScreen.History -> "history"
        IosScreen.Settings -> "settings"
        else -> null
    }

    fun push(screen: IosScreen) {
        stack = stack + screen
    }

    fun pop() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }

    val requestedNoteId by IosAppBridge.openNoteRequest.collectAsState()
    LaunchedEffect(requestedNoteId) {
        val noteId = requestedNoteId
        if (noteId != null) {
            stack = stack + IosScreen.Result(noteId)
            IosAppBridge.consumeOpenNoteRequest()
        }
    }

    BackHandler(enabled = stack.size > 1) {
        pop()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                FloatingPillNavBar(
                    currentRoute = currentTab,
                    onNavigate = { route ->
                        when (route) {
                            "record" -> stack = listOf(IosScreen.Record)
                            "history" -> stack = listOf(IosScreen.History)
                            "settings" -> stack = listOf(IosScreen.Settings)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CompositionLocalProvider(
            LocalBottomBarInset provides (if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (frostedBackdrop != null) Modifier.frostedSource(frostedBackdrop)
                        else Modifier
                    )
            ) {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "ios_navigation"
                ) { target ->
                    val avScope = this
                    when (target) {
                        IosScreen.Onboarding -> OnboardingScreen(
                            settingsViewModel = settingsViewModel,
                            onComplete = { name, provider, key, task, format, compression, aiLanguage ->
                                settingsViewModel.completeOnboardingUserName(name)
                                settingsViewModel.saveAiProvider(provider)
                                if (provider == 0) settingsViewModel.saveApiKey(key)
                                else settingsViewModel.saveGroqApiKey(key)
                                settingsViewModel.saveAiTask(task)
                                settingsViewModel.saveAiFormat(format)
                                settingsViewModel.saveAutoCompressionMode(compression)
                                settingsViewModel.saveAiLanguage(aiLanguage)
                                stack = listOf(IosScreen.Record)
                            }
                        )

                        IosScreen.Record -> RecordScreen(
                            viewModel = recordViewModel,
                            userName = userName,
                            recordMode = 1,
                            aiProvider = aiProvider,
                            snackbarHostState = snackbarHostState,
                            animatedVisibilityScope = avScope,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            onNoteClick = { id -> push(IosScreen.Result(id)) },
                            onImportFile = { uri ->
                                IosNoteImporter.importFile(
                                    uri = uri,
                                    repository = container.noteRepository,
                                    labelRepository = container.labelRepository
                                )
                            },
                            useNativePicker = false,
                            profileAvatarPath = profileAvatarPath,
                            onPickProfileAvatar = { uri ->
                                settingsViewModel.saveProfileAvatar(platformContext, uri)
                            },
                            onClearProfileAvatar = {
                                settingsViewModel.clearProfileAvatar(platformContext)
                            },
                            onSaveProfileName = { name ->
                                settingsViewModel.saveUserName(name)
                            }
                        )

                        IosScreen.History -> HistoryScreen(
                            viewModel = historyViewModel,
                            animatedVisibilityScope = avScope,
                            sharedTransitionScope = this@SharedTransitionLayout,
                            onNoteClick = { id -> push(IosScreen.Result(id)) },
                            onTrashClick = { push(IosScreen.Trash) },
                            onImportFile = { uri ->
                                IosNoteImporter.importFile(
                                    uri = uri,
                                    repository = container.noteRepository,
                                    labelRepository = container.labelRepository
                                )
                            },
                            useNativePicker = false
                        )

                        IosScreen.Settings -> SettingsScreen(
                            animatedVisibilityScope = avScope,
                            onOpenAi = { push(IosScreen.SettingsAi) },
                            onOpenAppearance = { push(IosScreen.SettingsAppearance) },
                            onOpenAudioShare = { push(IosScreen.SettingsAudio) },
                            onOpenBackupAbout = { push(IosScreen.SettingsBackup) }
                        )

                        IosScreen.SettingsAi -> AiSettingsScreen(
                            viewModel = settingsViewModel,
                            animatedVisibilityScope = avScope,
                            onNavigateBack = { pop() }
                        )

                        IosScreen.SettingsAppearance -> AppearanceSettingsScreen(
                            viewModel = settingsViewModel,
                            animatedVisibilityScope = avScope,
                            onNavigateBack = { pop() }
                        )

                        IosScreen.SettingsAudio -> AudioShareSettingsScreen(
                            viewModel = settingsViewModel,
                            animatedVisibilityScope = avScope,
                            onNavigateBack = { pop() },
                            isRecording = isRecordingGlobal,
                            onDiscardRecording = {
                                val path = container.audioRecorderManager.stopRecording()
                                if (path != null) {
                                    try {
                                        FileSystem.SYSTEM.delete(path.toPath(), mustExist = false)
                                    } catch (_: Exception) {
                                        // ignore
                                    }
                                }
                            }
                        )

                        IosScreen.SettingsBackup -> BackupAboutSettingsScreen(
                            viewModel = settingsViewModel,
                            animatedVisibilityScope = avScope,
                            onNavigateBack = { pop() }
                        )

                        is IosScreen.Result -> {
                            val resultViewModel = remember(target.noteId) {
                                ResultViewModel(
                                    noteId = target.noteId,
                                    noteRepository = container.noteRepository,
                                    settingsRepository = container.settingsRepository,
                                    labelRepository = container.labelRepository,
                                    appContext = IosPlatformContext
                                )
                            }
                            ResultScreen(
                                viewModel = resultViewModel,
                                noteId = target.noteId,
                                animatedVisibilityScope = avScope,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                onNavigateBack = { pop() }
                            )
                        }

                        IosScreen.Trash -> TrashScreen(
                            viewModel = historyViewModel,
                            onNavigateBack = { pop() }
                        )
                    }
                }
            }
            }
        }
    }
}
