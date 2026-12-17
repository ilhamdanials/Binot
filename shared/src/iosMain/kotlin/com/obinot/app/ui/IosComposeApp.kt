@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.obinot.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import com.obinot.app.IosAppBridge
import com.obinot.app.sharedIosContainer
import com.obinot.app.platform.IosNoteImporter
import com.obinot.app.platform.IosPlatformContext
import com.obinot.app.ui.screens.HistoryScreen
import com.obinot.app.ui.screens.ResultScreen
import com.obinot.app.ui.screens.TrashScreen
import com.obinot.app.ui.theme.ColorStyle
import com.obinot.app.ui.theme.PlatformBinotTheme
import com.obinot.app.viewmodel.HistoryViewModel
import com.obinot.app.viewmodel.ResultViewModel

private sealed interface IosScreen {
    data object History : IosScreen
    data class Result(val noteId: Int) : IosScreen
    data object Trash : IosScreen
}

/**
 * Compose Multiplatform entry point used by the iOS host (SwiftUI `ComposeView`).
 *
 * Hosts the shared core screens (History, Result, Trash) on top of the same
 * shared database/settings container used by the native SwiftUI screens.
 */
@Composable
fun IosComposeApp() {
    val container = sharedIosContainer
    val settings = container.settingsRepository
    val themeMode by settings.themeModeFlow.collectAsState(initial = 0)
    val colorStyleInt by settings.colorStyleFlow.collectAsState(initial = ColorStyle.DUO_MODE.ordinal)
    val colorStyle = ColorStyle.entries.getOrElse(colorStyleInt) { ColorStyle.DUO_MODE }

    PlatformBinotTheme(themeMode = themeMode, colorStyle = colorStyle) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surfaceContainer
        ) {
            IosNavigationHost()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun IosNavigationHost() {
    val container = sharedIosContainer
    val historyViewModel = remember {
        HistoryViewModel(container.noteRepository, container.labelRepository)
    }
    var screen by remember { mutableStateOf<IosScreen>(IosScreen.History) }

    val requestedNoteId by IosAppBridge.openNoteRequest.collectAsState()
    LaunchedEffect(requestedNoteId) {
        val noteId = requestedNoteId
        if (noteId != null) {
            screen = IosScreen.Result(noteId)
            IosAppBridge.consumeOpenNoteRequest()
        }
    }

    BackHandler(enabled = screen != IosScreen.History) {
        when (screen) {
            is IosScreen.Result, IosScreen.Trash -> screen = IosScreen.History
            IosScreen.History -> Unit
        }
    }

    SharedTransitionLayout {
        AnimatedContent(
            targetState = screen,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
            label = "ios_navigation"
        ) { target ->
            val avScope = this
            when (target) {
                IosScreen.History -> HistoryScreen(
                    viewModel = historyViewModel,
                    animatedVisibilityScope = avScope,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    onNoteClick = { id -> screen = IosScreen.Result(id) },
                    onTrashClick = { screen = IosScreen.Trash },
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
                        onNavigateBack = { screen = IosScreen.History }
                    )
                }

                IosScreen.Trash -> TrashScreen(
                    viewModel = historyViewModel,
                    onNavigateBack = { screen = IosScreen.History }
                )
            }
        }
    }
}
