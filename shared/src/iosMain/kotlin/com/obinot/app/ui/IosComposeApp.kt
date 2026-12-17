@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.obinot.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateBottomPadding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.unit.dp
import com.obinot.app.IosAppBridge
import com.obinot.app.platform.IosNoteImporter
import com.obinot.app.platform.IosPlatformContext
import com.obinot.app.platform.deleteAvatarFile
import com.obinot.app.platform.ioDispatcher
import com.obinot.app.platform.saveAvatarFromUri
import com.obinot.app.sharedIosContainer
import com.obinot.app.ui.components.FloatingPillNavBar
import com.obinot.app.ui.components.LocalBlurEnabled
import com.obinot.app.ui.components.LocalBottomBarInset
import com.obinot.app.ui.components.LocalFrostedBackdrop
import com.obinot.app.ui.screens.HistoryScreen
import com.obinot.app.ui.screens.RecordScreen
import com.obinot.app.ui.screens.ResultScreen
import com.obinot.app.ui.screens.TrashScreen
import com.obinot.app.ui.theme.ColorStyle
import com.obinot.app.ui.theme.PlatformBinotTheme
import com.obinot.app.viewmodel.HistoryViewModel
import com.obinot.app.viewmodel.RecordViewModel
import com.obinot.app.viewmodel.ResultViewModel
import kotlinx.coroutines.launch

private sealed interface IosScreen {
    data object Record : IosScreen
    data object History : IosScreen
    data class Result(val noteId: Int) : IosScreen
    data object Trash : IosScreen
}

/**
 * Compose Multiplatform entry point used by the iOS host (SwiftUI `ComposeView`).
 *
 * Hosts the shared screens (Record, History, Result, Trash) with Android's
 * floating pill navigation. Settings is still hosted by SwiftUI and opened via
 * [onOpenSettings].
 */
@Composable
fun IosComposeApp(onOpenSettings: () -> Unit = {}) {
    val container = sharedIosContainer
    val settings = container.settingsRepository
    val storedThemeMode by settings.themeModeFlow.collectAsState(initial = 0)
    val themeEvent by IosAppBridge.themeModeEvent.collectAsState()
    val themeMode = themeEvent ?: storedThemeMode
    val storedColorStyle by settings.colorStyleFlow.collectAsState(initial = ColorStyle.DUO_MODE.ordinal)
    val styleEvent by IosAppBridge.colorStyleEvent.collectAsState()
    val colorStyleInt = styleEvent ?: storedColorStyle
    val colorStyle = if (colorStyleInt == ColorStyle.DUO_MODE.ordinal) ColorStyle.DUO_MODE else ColorStyle.TONAL_SPOT

    val blurEnabled by settings.blurEnabledFlow.collectAsState(initial = true)

    PlatformBinotTheme(themeMode = themeMode, colorStyle = colorStyle) {
        CompositionLocalProvider(
            LocalBlurEnabled provides blurEnabled,
            LocalFrostedBackdrop provides null
        ) {
            IosNavigationHost(onOpenSettings = onOpenSettings)
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun IosNavigationHost(onOpenSettings: () -> Unit) {
    val container = sharedIosContainer
    val settings = container.settingsRepository
    val scope = rememberCoroutineScope()

    val historyViewModel = remember {
        HistoryViewModel(container.noteRepository, container.labelRepository)
    }
    val recordViewModel = remember {
        RecordViewModel(
            audioRecorderManager = container.audioRecorderManager,
            repository = container.noteRepository,
            geminiApiKey = "",
            groqApiKey = "",
            appContext = IosPlatformContext,
            settingsRepository = settings
        )
    }

    val userName by settings.userNameFlow.collectAsState(initial = "")
    val aiProvider by settings.aiProviderFlow.collectAsState(initial = 0)
    val profileAvatarPath by settings.profileAvatarPathFlow.collectAsState(initial = null)

    val snackbarHostState = remember { SnackbarHostState() }
    var stack by remember { mutableStateOf<List<IosScreen>>(listOf(IosScreen.Record)) }
    val currentScreen = stack.last()
    val showBottomBar = currentScreen is IosScreen.Record || currentScreen is IosScreen.History
    val currentTab = when (currentScreen) {
        IosScreen.Record -> "record"
        IosScreen.History -> "history"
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
                            "settings" -> onOpenSettings()
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CompositionLocalProvider(
            LocalBottomBarInset provides (if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "ios_navigation"
                ) { target ->
                    val avScope = this
                    when (target) {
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
                                scope.launch(ioDispatcher) {
                                    val saved = saveAvatarFromUri(IosPlatformContext, uri)
                                    if (saved != null) {
                                        settings.saveProfileAvatarPath(saved)
                                    }
                                }
                            },
                            onClearProfileAvatar = {
                                scope.launch(ioDispatcher) {
                                    deleteAvatarFile(IosPlatformContext)
                                    settings.saveProfileAvatarPath(null)
                                }
                            },
                            onSaveProfileName = { name ->
                                scope.launch(ioDispatcher) {
                                    settings.saveUserName(name)
                                }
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

                        is IosScreen.Result -> {
                            val resultViewModel = remember(target.noteId) {
                                ResultViewModel(
                                    noteId = target.noteId,
                                    noteRepository = container.noteRepository,
                                    settingsRepository = settings,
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
