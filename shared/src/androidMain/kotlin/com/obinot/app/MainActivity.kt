package com.obinot.app

import com.obinot.core.R

import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import com.obinot.app.ui.components.LocalBlurEnabled
import com.obinot.app.ui.components.LocalBottomBarInset
import com.obinot.app.ui.components.LocalFrostedBackdrop
import com.obinot.app.ui.components.bouncyClickable
import com.obinot.app.ui.components.frostedSource
import com.obinot.app.ui.components.frostedSurface
import com.obinot.app.ui.components.isLiveBlurSupported
import com.obinot.app.ui.components.rememberFrostedBackdrop
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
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
import com.obinot.app.ui.theme.BinotTheme
import com.obinot.app.ui.theme.ColorStyle
import com.obinot.app.ui.theme.LocalIsDuoMode
import com.obinot.app.utils.ImportExportHelper
import com.obinot.app.viewmodel.HistoryViewModel
import com.obinot.app.viewmodel.RecordViewModel
import com.obinot.app.viewmodel.ResultViewModel
import com.obinot.app.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : AppCompatActivity() {

    val incomingIntentUri = MutableStateFlow<Uri?>(null)
    val incomingAudioUri = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // installSplashScreen() DEBE ir antes de super.onCreate().
        val splash = installSplashScreen()

        // Exit animation: el splash no desaparece de golpe cuando la app está
        // lista, se disuelve en 500ms con un decelerate para que se sienta
        // como un fade del sistema en vez de un "pop".
        splash.setOnExitAnimationListener { splashScreenView ->
            val fadeOut = android.animation.ObjectAnimator.ofFloat(
                splashScreenView.view,
                android.view.View.ALPHA,
                1f,
                0f
            )
            fadeOut.duration = 500L
            fadeOut.interpolator = android.view.animation.DecelerateInterpolator()
            fadeOut.addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: android.animation.Animator) {
                    splashScreenView.remove()
                }
            })
            fadeOut.start()
        }

        super.onCreate(savedInstanceState)

        // Aplicar idioma ANTES de setContent. Idempotente con el LaunchedEffect
        // de BinotApp — acá solo cubrimos el arranque limpio.
        applyAppLanguageBlocking()

        enableEdgeToEdge()
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())

        val appContainer = (application as BinotApplication).container

        handleIntent(intent)

        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.provideFactory(
                    appContainer.settingsRepository,
                    appContainer.noteRepository,
                    appContainer.labelRepository
                )
            )
            val themeMode by settingsViewModel.themeMode.collectAsState()
            val colorStyleInt by settingsViewModel.colorStyle.collectAsState()
            val userName by settingsViewModel.userName.collectAsState()
            val duoModePrompted by settingsViewModel.duoModeMigrationPrompted.collectAsState()
            val storedColorStyle by settingsViewModel.storedColorStyle.collectAsState()
            // Existing users who haven't answered the Duo Mode migration prompt
            // keep their previous theme until they explicitly choose.
            val effectiveColorStyleInt = if (!duoModePrompted && userName.isNotBlank()) {
                storedColorStyle ?: com.obinot.app.data.SettingsRepository.COLOR_STYLE_LEGACY_DEFAULT
            } else {
                colorStyleInt
            }
            val colorStyle = ColorStyle.entries.getOrElse(effectiveColorStyleInt) { ColorStyle.DUO_MODE }

            BinotTheme(
                themeMode = themeMode,
                colorStyle = colorStyle
            ) {
                BinotApp(appContainer, settingsViewModel, this)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        when {
            intent?.action == Intent.ACTION_VIEW && intent.data != null -> {
                incomingIntentUri.value = intent.data
            }
            intent?.action == Intent.ACTION_SEND &&
                intent.type?.startsWith("audio/", ignoreCase = true) == true -> {
                val audioUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                if (audioUri != null) {
                    incomingAudioUri.value = audioUri
                }
            }
        }
    }

    private fun applyAppLanguageBlocking() {
        val settingsRepo = (application as BinotApplication).container.settingsRepository
        val lang = runBlocking { settingsRepo.appLanguageFlow.first() }
        applyAppLanguageValue(lang)
    }
}

/**
 * Helper compartido entre MainActivity.applyAppLanguageBlocking() y el
 * LaunchedEffect de BinotApp. Centraliza el mapeo código → LocaleListCompat
 * para que no haya dos lugares con la misma lógica.
 */
private fun applyAppLanguageValue(lang: String) {
    // Lista de códigos soportados. Si agregás un idioma nuevo, sumalo acá
    // y en AppLanguage.kt.
    val supportedCodes = setOf("en", "es", "de")

    val localeList = if (lang in supportedCodes) {
        LocaleListCompat.forLanguageTags(lang)
    } else {
        LocaleListCompat.getEmptyLocaleList()
    }

    // Comparación por tag para evitar llamar setApplicationLocales de más.
    // (Un set innecesario dispara recreate() y puede entrar en loop.)
    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val newTag = if (lang in supportedCodes) lang else ""
    if (currentTag != newTag) {
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun BinotApp(appContainer: AppContainer, settingsViewModel: SettingsViewModel, mainActivity: MainActivity) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val userName by settingsViewModel.userName.collectAsState()

    val isDataLoaded by settingsViewModel.isDataLoaded.collectAsState()
    val appLanguage by settingsViewModel.appLanguage.collectAsState()
    val themeMode by settingsViewModel.themeMode.collectAsState()
    val duoModePrompted by settingsViewModel.duoModeMigrationPrompted.collectAsState()
    val storedColorStyle by settingsViewModel.storedColorStyle.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Aplica el idioma cada vez que cambia el flow. AppCompat recrea la activity
    // automáticamente cuando el tag efectivamente cambia; con la guarda del
    // helper (currentTag != newTag) no hay loops.
    LaunchedEffect(appLanguage) {
        applyAppLanguageValue(appLanguage)
    }

    val incomingUri by mainActivity.incomingIntentUri.collectAsState()
    val incomingAudio by mainActivity.incomingAudioUri.collectAsState()
    var isImportingFromExternal by remember { mutableStateOf(false) }
    var isImportingAudio by remember { mutableStateOf(false) }

    val importFailedMsg = stringResource(R.string.main_import_failed)
    val unpackingMsg = stringResource(R.string.main_unpacking)
    val importingAudioMsg = stringResource(R.string.main_importing_audio)
    val audioImportFailedMsg = stringResource(R.string.record_import_failed_audio)

    if (!isDataLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer))
        return
    }

    // One-time Duo Mode introduction for existing users (non-blank name means
    // they already completed onboarding in a previous version).
    if (userName.isNotBlank() && !duoModePrompted) {
        val currentStyle = ColorStyle.entries.getOrElse(
            storedColorStyle ?: com.obinot.app.data.SettingsRepository.COLOR_STYLE_LEGACY_DEFAULT
        ) { ColorStyle.TONAL_SPOT }
        com.obinot.app.ui.components.DuoModeMigrationDialog(
            themeMode = themeMode,
            currentStyle = currentStyle,
            onSwitchToDuo = { settingsViewModel.completeDuoModeMigration(true) },
            onKeepCurrent = { settingsViewModel.completeDuoModeMigration(false) }
        )
    }

    val startDestination = if (userName.isBlank()) "onboarding" else "record"
    val snackbarHostState = remember { SnackbarHostState() }
    val isRecordingGlobal by appContainer.audioRecorderManager.isRecording.collectAsState()

    LaunchedEffect(incomingUri) {
        incomingUri?.let { uri ->
            isImportingFromExternal = true
            val newId = ImportExportHelper.importFile(
                context = context,
                uri = uri,
                repository = appContainer.noteRepository,
                labelRepository = appContainer.labelRepository
            )
            mainActivity.incomingIntentUri.value = null
            isImportingFromExternal = false

            if (newId != null) {
                navController.navigate("result/$newId")
            } else {
                snackbarHostState.showSnackbar(importFailedMsg)
            }
        }
    }

    LaunchedEffect(incomingAudio) {
        incomingAudio?.let { uri ->
            // If the app is already open on another tab, jump to Record so the
            // shared audio enters the same flow as picking a file in the picker.
            if (currentRoute != "record") {
                navController.navigate("record") {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            isImportingAudio = true
            // importFile suspends on Dispatchers.IO and copies the content:// URI
            // into filesDir/audio_records immediately, so the temporary read
            // permission granted by the sending app cannot expire mid-copy.
            val newId = ImportExportHelper.importFile(
                context = context,
                uri = uri,
                repository = appContainer.noteRepository,
                labelRepository = appContainer.labelRepository
            )
            mainActivity.incomingAudioUri.value = null
            isImportingAudio = false

            if (newId != null) {
                navController.navigate("result/$newId")
            } else {
                snackbarHostState.showSnackbar(audioImportFailedMsg)
            }
        }
    }

    val tabFadeSpec = spring<Float>(dampingRatio = 1.0f, stiffness = 1600f)

    val blurEnabled by settingsViewModel.blurEnabled.collectAsState()
    val useFrostedBar = blurEnabled && isLiveBlurSupported
    val frostedBackdrop = rememberFrostedBackdrop()

    androidx.compose.runtime.CompositionLocalProvider(
        LocalBlurEnabled provides blurEnabled,
        LocalFrostedBackdrop provides (if (useFrostedBar) frostedBackdrop else null)
    ) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (currentRoute in listOf("record", "history", "settings")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                ) {
                    FloatingPillNavBar(
                        currentRoute = currentRoute,
                        onNavigate = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        androidx.compose.runtime.CompositionLocalProvider(
            // Content always extends behind the floating pill in both blur and
            // non-blur modes; screens use this inset so scroll content/buttons
            // clear the pill while the pill itself floats over the content.
            LocalBottomBarInset provides (
                if (currentRoute in listOf("record", "history", "settings"))
                    innerPadding.calculateBottomPadding()
                else 0.dp
            )
        ) {
        SharedTransitionLayout {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                // Contenido siempre a pantalla completa: la pill flota encima
                // tanto con blur como sin blur.
                modifier = if (useFrostedBar) Modifier.frostedSource(frostedBackdrop)
                           else Modifier.fillMaxSize(),
                enterTransition = {
                    val fromOnboarding = initialState.destination.route == "onboarding"
                    val toRecord = targetState.destination.route == "record"
                    if (fromOnboarding && toRecord) {
                        fadeIn(tween(700, easing = androidx.compose.animation.core.LinearEasing))
                    } else if (targetState.destination.route?.startsWith("result") == true || initialState.destination.route?.startsWith("result") == true) {
                        fadeIn(tween(0))
                    } else {
                        fadeIn(tabFadeSpec)
                    }
                },
                exitTransition = {
                    val fromOnboarding = initialState.destination.route == "onboarding"
                    val toRecord = targetState.destination.route == "record"
                    if (fromOnboarding && toRecord) {
                        fadeOut(tween(700, easing = androidx.compose.animation.core.LinearEasing))
                    } else if (targetState.destination.route?.startsWith("result") == true || initialState.destination.route?.startsWith("result") == true) {
                        fadeOut(tween(0))
                    } else {
                        fadeOut(tabFadeSpec)
                    }
                },
                popEnterTransition = {
                    if (targetState.destination.route?.startsWith("result") == true || initialState.destination.route?.startsWith("result") == true)
                        fadeIn(tween(0))
                    else
                        fadeIn(tabFadeSpec)
                },
                popExitTransition = {
                    if (targetState.destination.route?.startsWith("result") == true || initialState.destination.route?.startsWith("result") == true)
                        fadeOut(tween(0))
                    else
                        fadeOut(tabFadeSpec)
                }
            ) {
                composable("onboarding") {
                    OnboardingScreen(
                        settingsViewModel = settingsViewModel,
                        onComplete = { name, provider, key, task, format, compression, aiLanguage ->
                            settingsViewModel.completeOnboardingUserName(name)
                            settingsViewModel.saveAiProvider(provider)
                            if (provider == 0) settingsViewModel.saveApiKey(key) else settingsViewModel.saveGroqApiKey(key)
                            settingsViewModel.saveAiTask(task)
                            settingsViewModel.saveAiFormat(format)
                            settingsViewModel.saveAutoCompressionMode(compression)
                            settingsViewModel.saveAiLanguage(aiLanguage)
                            navController.navigate("record") { popUpTo("onboarding") { inclusive = true } }
                        }
                    )
                }
                composable("record") {
                    val apiKey by settingsViewModel.apiKey.collectAsState()
                    val groqApiKey by settingsViewModel.groqApiKey.collectAsState()
                    val recordMode by settingsViewModel.recordMode.collectAsState()
                    val aiProvider by settingsViewModel.aiProvider.collectAsState()
                    val useNativePicker by settingsViewModel.nativePickerEnabled.collectAsState()
                    val profileAvatarPath by settingsViewModel.profileAvatarPath.collectAsState()

                    val recordViewModel: RecordViewModel = viewModel(
                        factory = RecordViewModel.provideFactory(
                            appContainer.audioRecorderManager,
                            appContainer.noteRepository,
                            apiKey,
                            groqApiKey,
                            context.applicationContext,
                            appContainer.settingsRepository
                        )
                    )
                    RecordScreen(
                        viewModel = recordViewModel,
                        userName = userName,
                        recordMode = recordMode,
                        aiProvider = aiProvider,
                        snackbarHostState = snackbarHostState,
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        onNoteClick = { id -> navController.navigate("result/$id") },
                        onImportFile = { uri ->
                            ImportExportHelper.importFile(
                                context = context,
                                uri = uri,
                                repository = appContainer.noteRepository,
                                labelRepository = appContainer.labelRepository
                            )
                        },
                        useNativePicker = useNativePicker,
                        profileAvatarPath = profileAvatarPath,
                        onPickProfileAvatar = { uri ->
                            settingsViewModel.saveProfileAvatar(context.applicationContext, uri)
                        },
                        onClearProfileAvatar = {
                            settingsViewModel.clearProfileAvatar(context.applicationContext)
                        },
                        onSaveProfileName = { name -> settingsViewModel.saveUserName(name) }
                    )
                }
                composable("history") {
                    val useNativePicker by settingsViewModel.nativePickerEnabled.collectAsState()

                    val historyViewModel: HistoryViewModel = viewModel(
                        factory = HistoryViewModel.provideFactory(
                            repository = appContainer.noteRepository,
                            labelRepository = appContainer.labelRepository
                        )
                    )
                    HistoryScreen(
                        viewModel = historyViewModel,
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        onNoteClick = { id -> navController.navigate("result/$id") },
                        onTrashClick = { navController.navigate("trash") },
                        useNativePicker = useNativePicker,
                        onImportFile = { uri ->
                            ImportExportHelper.importFile(
                                context = context,
                                uri = uri,
                                repository = appContainer.noteRepository,
                                labelRepository = appContainer.labelRepository
                            )
                        }
                    )
                }
                composable("trash") {
                    val historyViewModel: HistoryViewModel = viewModel(
                        factory = HistoryViewModel.provideFactory(
                            repository = appContainer.noteRepository,
                            labelRepository = appContainer.labelRepository
                        )
                    )
                    TrashScreen(
                        viewModel = historyViewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        animatedVisibilityScope = this@composable,
                        onOpenAi = { navController.navigate("settings/ai") },
                        onOpenAppearance = { navController.navigate("settings/appearance") },
                        onOpenAudioShare = { navController.navigate("settings/audio") },
                        onOpenBackupAbout = { navController.navigate("settings/backup") }
                    )
                }
                composable("settings/ai") {
                    val settingsVm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.provideFactory(
                            appContainer.settingsRepository,
                            appContainer.noteRepository,
                            appContainer.labelRepository
                        )
                    )
                    AiSettingsScreen(
                        viewModel = settingsVm,
                        animatedVisibilityScope = this@composable,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable("settings/appearance") {
                    val settingsVm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.provideFactory(
                            appContainer.settingsRepository,
                            appContainer.noteRepository,
                            appContainer.labelRepository
                        )
                    )
                    AppearanceSettingsScreen(
                        viewModel = settingsVm,
                        animatedVisibilityScope = this@composable,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable("settings/audio") {
                    val settingsVm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.provideFactory(
                            appContainer.settingsRepository,
                            appContainer.noteRepository,
                            appContainer.labelRepository
                        )
                    )
                    AudioShareSettingsScreen(
                        viewModel = settingsVm,
                        animatedVisibilityScope = this@composable,
                        onNavigateBack = { navController.popBackStack() },
                        isRecording = isRecordingGlobal,
                        onDiscardRecording = {
                            val path = appContainer.audioRecorderManager.stopRecording()
                            if (path != null) try { java.io.File(path).delete() } catch (e: Exception) {}
                        }
                    )
                }
                composable("settings/backup") {
                    val settingsVm: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.provideFactory(
                            appContainer.settingsRepository,
                            appContainer.noteRepository,
                            appContainer.labelRepository
                        )
                    )
                    BackupAboutSettingsScreen(
                        viewModel = settingsVm,
                        animatedVisibilityScope = this@composable,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable("result/{noteId}") { backStackEntry ->
                    val noteId = backStackEntry.arguments?.getString("noteId")?.toIntOrNull() ?: return@composable

                    val resultViewModel: ResultViewModel = viewModel(
                        factory = ResultViewModel.provideFactory(
                            noteId = noteId,
                            repository = appContainer.noteRepository,
                            settingsRepository = appContainer.settingsRepository,
                            labelRepository = appContainer.labelRepository,
                            appContext = context.applicationContext
                        )
                    )
                    ResultScreen(
                        viewModel = resultViewModel,
                        noteId = noteId,
                        animatedVisibilityScope = this@composable,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
            }

            if (isImportingFromExternal || isImportingAudio) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isImportingAudio) importingAudioMsg else unpackingMsg,
                            modifier = Modifier.padding(top = 16.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
        }
    }
    }
}


/** Expressive floating pill navigation bar, detached from the screen edges. */
@Composable
private fun FloatingPillNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val backdrop = LocalFrostedBackdrop.current
    val isDuo = LocalIsDuoMode.current
    val shape = RoundedCornerShape(32.dp)
    val selectedContainer = if (isDuo) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
    val selectedContent = if (isDuo) MaterialTheme.colorScheme.onSecondaryContainer
                          else MaterialTheme.colorScheme.onPrimaryContainer
    val items = listOf(
        Triple("record", Icons.Default.Mic, R.string.nav_record),
        Triple("history", Icons.Default.History, R.string.nav_history),
        Triple("settings", Icons.Default.Settings, R.string.nav_settings)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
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