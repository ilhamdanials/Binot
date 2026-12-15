@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.obinot.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyHorizontalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.obinot.app.R
import com.obinot.app.ui.components.AudioFilePickerSheet
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyOutlinedButton
import com.obinot.app.ui.components.ProfileAvatar
import com.obinot.app.ui.components.bouncyClickable
import com.obinot.app.ui.components.observeBouncyPress
import com.obinot.app.viewmodel.RecordViewModel
import com.obinot.app.ui.components.AudioWaveform
import com.obinot.app.ui.theme.DuoCoralDark
import com.obinot.app.ui.theme.DuoCoralLight
import com.obinot.app.ui.theme.LocalIsDuoMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class, ExperimentalFoundationApi::class)
@Composable
fun RecordScreen(
    viewModel: RecordViewModel,
    userName: String,
    recordMode: Int,
    aiProvider: Int = 0,
    snackbarHostState: SnackbarHostState,
    animatedVisibilityScope: AnimatedVisibilityScope,
    sharedTransitionScope: SharedTransitionScope,
    onNoteClick: (Int) -> Unit,
    onImportFile: suspend (Uri) -> Int? = { null },
    useNativePicker: Boolean = false,
    profileAvatarPath: String? = null,
    onPickProfileAvatar: (Uri) -> Unit = {},
    onClearProfileAvatar: () -> Unit = {},
    onSaveProfileName: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val isAppInLightMode = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val isDuoMode = LocalIsDuoMode.current
    val noteCardBackground = if (isDuoMode) {
        if (isAppInLightMode) Color(0xFFF7F7F7) else Color(0xFF1A1A1A)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val noteCardTitleColor = if (isDuoMode) {
        if (isAppInLightMode) Color(0xFF111111) else Color(0xFFF5F5F5)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val noteCardSecondaryColor = if (isDuoMode) {
        if (isAppInLightMode) Color(0xFF55555E) else Color(0xFFB8B8C2)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val isRecording by viewModel.isRecording.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val amplitude by viewModel.amplitude.collectAsState()
    val recognizedText by viewModel.recognizedText.collectAsState()
    val recordingSeconds by viewModel.recordingSeconds.collectAsState()
    val recentNotes by viewModel.recentNotes.collectAsState()
    val liveTranscriptEnabled by viewModel.liveTranscriptEnabled.collectAsState()

    val visibleNotes = remember(recentNotes) {
        recentNotes.filterNot { note ->
            val t = note.title.trim()
            t.contains("binot_syst", ignoreCase = true) ||
            t.contains("binot_system", ignoreCase = true) ||
            (t.startsWith("[") && t.endsWith("]"))
        }
    }

    val coroutineScope = rememberCoroutineScope()

    var isTappedExpanded by remember { mutableStateOf(false) }
    var isPressExpanded by remember { mutableStateOf(false) }
    val isExpanded = isTappedExpanded || isPressExpanded

    var greetingTapCount by remember { mutableStateOf(0) }
    var showEasterEggDialog by remember { mutableStateOf(false) }
    var easterEggAnswer by remember { mutableStateOf("") }
    var showLovePopup by remember { mutableStateOf(false) }
    var showAudioPicker by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var isDragHovering by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickProfileAvatar(uri)
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    val calendar = remember { Calendar.getInstance() }
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val year = calendar.get(Calendar.YEAR)

    // Saludos nativos por idioma → mes → franja horaria, más días especiales
    // (GTA VI, fiestas). Ver Greetings.kt. El nombre se coloca donde cada
    // idioma lo prefiere mediante el hueco "{n}".
    val appLanguage = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]?.language ?: "en"
    val greetingTemplate = remember(appLanguage, hour, month, day, year) {
        com.obinot.app.ui.components.Greetings.pick(appLanguage, year, month, day, hour)
    }

    val guestFallback = stringResource(R.string.record_guest)
    val greetingText = buildAnnotatedString {
        val nameText = if (userName.isNotBlank()) userName else guestFallback
        val parts = greetingTemplate.split(com.obinot.app.ui.components.Greetings.NAME)
        parts.forEachIndexed { i, part ->
            append(part)
            if (i < parts.lastIndex) {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) { append(nameText) }
            }
        }
    }

    val minutes = (recordingSeconds / 60).toString().padStart(2, '0')
    val seconds = (recordingSeconds % 60).toString().padStart(2, '0')
    val timeString = "$minutes:$seconds"

    val topInsets = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopMargin = if (topInsets < 24.dp) 24.dp else topInsets

    val listeningText = stringResource(R.string.record_listening)
    val recordingForAiText = stringResource(R.string.record_recording_for_ai)
    val waitingVoiceText = stringResource(R.string.record_waiting_voice)
    val displayLiveText = when {
        recognizedText.isNotEmpty() -> recognizedText
        recordMode == 1 && liveTranscriptEnabled -> listeningText
        recordMode == 1 && !liveTranscriptEnabled -> recordingForAiText
        else -> waitingVoiceText
    }

    val scrollState = rememberScrollState()

    val dragDropTarget = remember(context, coroutineScope, snackbarHostState, onImportFile) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                isDragHovering = true
            }
            override fun onEnded(event: DragAndDropEvent) {
                isDragHovering = false
            }
            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragHovering = false
                val activity = context as? android.app.Activity
                val androidEvent = event.toAndroidDragEvent()
                val permission = activity?.requestDragAndDropPermissions(androidEvent)

                val clipData = androidEvent.clipData
                if (clipData != null && clipData.itemCount > 0) {
                    var firstImportedId: Int? = null
                    var successCount = 0
                    var failCount = 0
                    coroutineScope.launch {
                        isImporting = true
                        for (i in 0 until clipData.itemCount) {
                            val uri = clipData.getItemAt(i).uri
                            if (uri != null) {
                                val newId = onImportFile(uri)
                                if (newId != null) {
                                    successCount++
                                    if (firstImportedId == null) firstImportedId = newId
                                } else {
                                    failCount++
                                }
                            }
                        }
                        isImporting = false
                        permission?.release()

                        val msg = when {
                            failCount == 0 && successCount > 1 -> context.getString(R.string.record_imported_multiple, successCount)
                            failCount == 0 -> context.getString(R.string.record_imported_success)
                            successCount == 0 -> context.getString(R.string.record_imported_none)
                            else -> context.getString(R.string.record_imported_partial, successCount, failCount)
                        }
                        snackbarHostState.showSnackbar(msg)
                        if (firstImportedId != null && clipData.itemCount == 1) {
                            onNoteClick(firstImportedId)
                        }
                    }
                    return true
                }
                permission?.release()
                return false
            }
        }
    }

    with(animatedVisibilityScope) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().isEmpty() ||
                        event.mimeTypes().any { mimeType ->
                            mimeType.startsWith("audio/") ||
                            mimeType == "application/zip" ||
                            mimeType == "application/octet-stream" ||
                            mimeType.startsWith("application/")
                        }
                    },
                    target = dragDropTarget
                )
        ) {
            M3ExpressiveBackground()

            if (isLandscape) {
                // ============================================================
                // LANDSCAPE — dos columnas.
                // Izquierda: flujo de grabación completo.
                // Derecha: notas recientes en grid vertical.
                // ============================================================
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isExpanded) {
                            if (isExpanded) {
                                detectTapGestures(
                                    onTap = {
                                        isTappedExpanded = false
                                        isPressExpanded = false
                                    }
                                )
                            }
                        }
                ) {
                    // --- Columna izquierda: grabación ---
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(safeTopMargin + 16.dp))

                        RecordScreenGreetingBlock(
                            greetingText = greetingText,
                            timeString = timeString,
                            isRecording = isRecording,
                            isPaused = isPaused,
                            onGreetingTap = {
                                greetingTapCount++
                                if (greetingTapCount > 4) {
                                    greetingTapCount = 0
                                    showEasterEggDialog = true
                                    easterEggAnswer = ""
                                }
                            },
                            userName = userName,
                            profileAvatarPath = profileAvatarPath,
                            onProfileClick = { showProfileDialog = true },
                            horizontalPadding = 24.dp
                        )

                        Spacer(modifier = Modifier.weight(0.3f))

                        RecordScreenActionButtons(
                            isRecording = isRecording,
                            isPaused = isPaused,
                            hasPermission = hasPermission,
                            recordMode = recordMode,
                            aiProvider = aiProvider,
                            onRequestPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                            onToggleRecording = {
                                val isEmulator = Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator")
                                viewModel.toggleRecording(isEmulator, recordMode)
                            },
                            onPauseRecording = { viewModel.pauseRecording() },
                            onResumeRecording = { viewModel.resumeRecording() },
                            onStopRecording = {
                                viewModel.stopRecordingInstant()
                                coroutineScope.launch {
                                    val saved = viewModel.saveNote(recordMode, aiProvider)
                                    val savedMsg = context.getString(R.string.record_note_saved)
                                    val noTextMsg = context.getString(R.string.record_no_text_to_save)
                                    snackbarHostState.showSnackbar(
                                        message = if (saved) savedMsg else noTextMsg,
                                        duration = SnackbarDuration.Short
                                    )
                                }
                            },
                            onImportClick = { showAudioPicker = true }
                        )

                        Spacer(modifier = Modifier.height(24.dp + com.obinot.app.ui.components.LocalBottomBarInset.current))
                    }

                    // --- Columna derecha: notas recientes ---
                    Column(
                        modifier = Modifier
                            .weight(0.7f)
                            .fillMaxHeight()
                            .padding(end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(safeTopMargin + 16.dp))

                        if (visibleNotes.isNotEmpty()) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(1),
                                modifier = Modifier.fillMaxSize(),
                                verticalItemSpacing = 8.dp,
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                items(visibleNotes, key = { it.id }) { note ->
                                    val displayTitle = if (note.title.isBlank()) stringResource(R.string.trash_empty_note) else note.title
                                    val previewText = remember(note.summary, note.rawText) {
                                        notePreviewText(note.summary, note.rawText)
                                    }
                                    val timeText = remember(note.timestamp) { formatNoteTime(note.timestamp) }

                                    val noteInteraction = remember { MutableInteractionSource() }
                                    val noteScale = remember { Animatable(1f) }
                                    LaunchedEffect(noteInteraction) {
                                        observeBouncyPress(
                                            interactionSource = noteInteraction,
                                            scale = noteScale,
                                            pressedScale = 0.95f
                                        )
                                    }

                                    with(sharedTransitionScope) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = noteScale.value
                                                    scaleY = noteScale.value
                                                }
                                                .sharedBounds(
                                                    sharedContentState = rememberSharedContentState("record_note-${note.id}"),
                                                    animatedVisibilityScope = animatedVisibilityScope,
                                                    resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                                    boundsTransform = { _, _ -> tween(300) }
                                                )
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(noteCardBackground)
                                                .clickable(
                                                    interactionSource = noteInteraction,
                                                    indication = null,
                                                    onClick = { onNoteClick(note.id) }
                                                )
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Text(
                                                    text = displayTitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = noteCardTitleColor,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (previewText.isNotEmpty()) {
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = previewText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = noteCardSecondaryColor,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = timeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = noteCardSecondaryColor
                                                )
                                            }
                                        }
                                    }
                                }
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.history_empty_title),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // ============================================================
                // PORTRAIT — comportamiento original intacto.
                // ============================================================
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isExpanded) {
                            if (isExpanded) {
                                detectTapGestures(
                                    onTap = {
                                        isTappedExpanded = false
                                        isPressExpanded = false
                                    }
                                )
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(safeTopMargin + 24.dp))

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        val availableHeight = maxHeight

                        val stiffSpring = spring<Dp>(dampingRatio = 0.9f, stiffness = 400f)

                        val boxHeight by animateDpAsState(
                            targetValue = if (isExpanded) availableHeight else 160.dp,
                            animationSpec = stiffSpring,
                            label = "boxHeight"
                        )
                        val topAlpha by animateFloatAsState(
                            targetValue = if (isExpanded) 0f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "topAlpha"
                        )
                        val cornerRadius by animateDpAsState(
                            targetValue = if (isExpanded) 40.dp else 32.dp,
                            animationSpec = stiffSpring,
                            label = "cornerRadius"
                        )
                        val containerColor by animateColorAsState(
                            targetValue = if (isExpanded) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "containerColor"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isExpanded) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "contentColor"
                        )

                        val boxScale by animateFloatAsState(
                            targetValue = if (isPressExpanded) 0.97f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessHigh),
                            label = "boxScale"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 176.dp)
                                .alpha(topAlpha)
                                .animateEnterExit(enter = slideInVertically { -50 } + fadeIn()),
                            horizontalAlignment = Alignment.Start
                        ) {
                            RecordScreenGreetingBlock(
                                greetingText = greetingText,
                                timeString = timeString,
                                isRecording = isRecording,
                                isPaused = isPaused,
                                onGreetingTap = {
                                    greetingTapCount++
                                    if (greetingTapCount > 4) {
                                        greetingTapCount = 0
                                        showEasterEggDialog = true
                                        easterEggAnswer = ""
                                    }
                                },
                                userName = userName,
                                profileAvatarPath = profileAvatarPath,
                                onProfileClick = { showProfileDialog = true },
                                horizontalPadding = 24.dp
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isRecording || isPaused,
                                    enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.8f)),
                                    exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.8f)
                                ) {
                                    AudioWaveform(
                                        amplitude = amplitude,
                                        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)
                                    )
                                }

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = !isRecording && !isPaused && visibleNotes.isNotEmpty(),
                                    enter = fadeIn(tween(400)) + slideInVertically(initialOffsetY = { 50 }),
                                    exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { 50 })
                                ) {
                                    LazyHorizontalStaggeredGrid(
                                        rows = StaggeredGridCells.Fixed(2),
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalItemSpacing = 12.dp,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp)
                                    ) {
                                        items(visibleNotes, key = { it.id }) { note ->
                                            val displayTitle = if (note.title.isBlank()) stringResource(R.string.trash_empty_note) else note.title
                                            val randomPadding = remember(note.id) { (note.id * 23 % 40).dp }

                                            val noteInteraction = remember { MutableInteractionSource() }
                                            val noteScale = remember { Animatable(1f) }
                                            LaunchedEffect(noteInteraction) {
                                                observeBouncyPress(
                                                    interactionSource = noteInteraction,
                                                    scale = noteScale,
                                                    pressedScale = 0.95f
                                                )
                                            }

                                            with(sharedTransitionScope) {
                                                Box(
                                                    modifier = Modifier
                                                        .graphicsLayer {
                                                            scaleX = noteScale.value
                                                            scaleY = noteScale.value
                                                        }
                                                        .sharedBounds(
                                                            sharedContentState = rememberSharedContentState("record_note-${note.id}"),
                                                            animatedVisibilityScope = animatedVisibilityScope,
                                                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                                            boundsTransform = { _, _ -> tween(300) }
                                                        )
                                                        .clip(RoundedCornerShape(32.dp))
                                                        .background(noteCardBackground)
                                                        .clickable(
                                                            interactionSource = noteInteraction,
                                                            indication = null,
                                                            onClick = { onNoteClick(note.id) }
                                                        )
                                                        .heightIn(min = 64.dp)
                                                        .padding(
                                                            horizontal = (32.dp + randomPadding),
                                                            vertical = 22.dp
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = displayTitle,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = noteCardTitleColor,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(0.5f))
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(boxHeight)
                                .scale(boxScale)
                                .padding(horizontal = 24.dp)
                                .clip(RoundedCornerShape(cornerRadius))
                                .background(containerColor)
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { _, dragAmount ->
                                        if (!isExpanded && dragAmount < -5) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isTappedExpanded = true
                                        }
                                    }
                                }
                                .pointerInput("tap", isTappedExpanded) {
                                    if (!isTappedExpanded) {
                                        detectTapGestures(
                                            onTap = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                isTappedExpanded = true
                                            }
                                        )
                                    }
                                }
                                .pointerInput("hold", isTappedExpanded) {
                                    if (!isTappedExpanded) {
                                        detectTapGestures(
                                            onPress = {
                                                isPressExpanded = true
                                                tryAwaitRelease()
                                                isPressExpanded = false
                                            }
                                        )
                                    }
                                }
                                .padding(top = 8.dp, start = 24.dp, end = 24.dp, bottom = 24.dp)
                        ) {
                            LaunchedEffect(recognizedText, isExpanded) {
                                if (recognizedText.isNotEmpty()) {
                                    scrollState.animateScrollTo(scrollState.maxValue)
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clickable(
                                            enabled = isExpanded,
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            isTappedExpanded = false
                                            isPressExpanded = false
                                        }
                                        .pointerInput(isExpanded) {
                                            if (isExpanded) {
                                                detectVerticalDragGestures { _, dragAmount ->
                                                    if (dragAmount > 5) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        isTappedExpanded = false
                                                        isPressExpanded = false
                                                    }
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(32.dp)
                                            .height(4.dp)
                                            .clip(CircleShape)
                                            .background(contentColor.copy(alpha = 0.3f))
                                    )
                                }

                                AnimatedVisibility(visible = isExpanded) {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.record_live_transcription),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }

                                AnimatedContent(
                                    targetState = displayLiveText,
                                    transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
                                    label = "TranscriptionFade"
                                ) { text ->
                                    Text(
                                        text = text,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = contentColor,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(scrollState, enabled = isExpanded)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    RecordScreenActionButtons(
                        isRecording = isRecording,
                        isPaused = isPaused,
                        hasPermission = hasPermission,
                        recordMode = recordMode,
                        aiProvider = aiProvider,
                        onRequestPermission = { launcher.launch(Manifest.permission.RECORD_AUDIO) },
                        onToggleRecording = {
                            val isEmulator = Build.FINGERPRINT.contains("generic") || Build.MODEL.contains("Emulator")
                            viewModel.toggleRecording(isEmulator, recordMode)
                        },
                        onPauseRecording = { viewModel.pauseRecording() },
                        onResumeRecording = { viewModel.resumeRecording() },
                        onStopRecording = {
                            viewModel.stopRecordingInstant()
                            coroutineScope.launch {
                                val saved = viewModel.saveNote(recordMode, aiProvider)
                                val savedMsg = context.getString(R.string.record_note_saved)
                                val noTextMsg = context.getString(R.string.record_no_text_to_save)
                                snackbarHostState.showSnackbar(
                                    message = if (saved) savedMsg else noTextMsg,
                                    duration = SnackbarDuration.Short
                                )
                            }
                        },
                        onImportClick = { showAudioPicker = true }
                    )

                    Spacer(modifier = Modifier.height(32.dp + com.obinot.app.ui.components.LocalBottomBarInset.current))
                }
            }

            // Overlay de import (aplica en ambos layouts)
            if (isImporting) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LoadingIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.record_importing),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Overlay de drag hover (aplica en ambos layouts)
            if (isDragHovering) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 32.dp, vertical = 24.dp)
                    ) {
                        Icon(
                            Icons.Default.Audiotrack,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.record_drop_to_import),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            stringResource(R.string.record_drop_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }

    // SAF fallback
    val safAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isImporting = true
            coroutineScope.launch {
                val newId = onImportFile(uri)
                isImporting = false
                if (newId != null) onNoteClick(newId)
                else snackbarHostState.showSnackbar(context.getString(R.string.record_import_failed_audio))
            }
        }
    }

    LaunchedEffect(showAudioPicker) {
        if (showAudioPicker && !useNativePicker) {
            showAudioPicker = false
            safAudioLauncher.launch(arrayOf("audio/*"))
        }
    }

    if (showAudioPicker && useNativePicker) {
        AudioFilePickerSheet(
            onDismiss = { showAudioPicker = false },
            onFileSelected = { uri ->
                showAudioPicker = false
                isImporting = true
                coroutineScope.launch {
                    val newId = onImportFile(uri)
                    isImporting = false
                    if (newId != null) {
                        onNoteClick(newId)
                    } else {
                        snackbarHostState.showSnackbar(context.getString(R.string.record_import_failed_audio))
                    }
                }
            }
        )
    }

    if (showEasterEggDialog) {
        AlertDialog(
            onDismissRequest = {
                showEasterEggDialog = false
                easterEggAnswer = ""
            },
            title = {
                Text(
                    text = stringResource(R.string.record_egg_question_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.record_egg_question_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = easterEggAnswer,
                        onValueChange = { if (it.length <= 5) easterEggAnswer = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(R.string.record_egg_answer_hint)) },
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        if (easterEggAnswer.trim().equals("smarky", ignoreCase = true)) {
                            showEasterEggDialog = false
                            showLovePopup = true
                        }
                        easterEggAnswer = ""
                    },
                    colors = ButtonDefaults.filledTonalButtonColors()
                ) {
                    Text(stringResource(R.string.record_egg_submit))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEasterEggDialog = false
                    easterEggAnswer = ""
                }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showLovePopup) {
        AlertDialog(
            onDismissRequest = { showLovePopup = false },
            title = null,
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(text = "💖", style = MaterialTheme.typography.displayMedium)
                    Text(
                        text = stringResource(R.string.record_egg_poem_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.record_egg_poem),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.record_egg_signature),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = { showLovePopup = false },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.record_egg_close))
                }
            }
        )
    }

    if (showProfileDialog) {
        ProfileCustomizationDialog(
            userName = userName,
            profileAvatarPath = profileAvatarPath,
            onChoosePhoto = {
                avatarPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemovePhoto = onClearProfileAvatar,
            onSaveName = onSaveProfileName,
            onDismiss = { showProfileDialog = false }
        )
    }
}

/** Preview plano y corto para las cards del carrusel de notas recientes. */
private fun notePreviewText(summary: String?, rawText: String): String {
    val source = (summary?.takeIf { it.isNotBlank() } ?: rawText)
        .replace(Regex("<!--BINOT_META:.*?-->"), " ")
        .replace(Regex("[#>*_`~\\[\\]()!|-]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (source.isEmpty() || source.equals("Pending Transcription", ignoreCase = true)) return ""
    return source.take(140)
}

private fun formatNoteTime(timestamp: Long): String =
    java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
        .format(java.util.Date(timestamp))

@Composable
private fun ProfileCustomizationDialog(
    userName: String,
    profileAvatarPath: String?,
    onChoosePhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onSaveName: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember(userName) { mutableStateOf(userName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.profile_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileAvatar(
                    imagePath = profileAvatarPath,
                    userName = nameInput.ifBlank { userName },
                    size = 84.dp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BouncyButton(onClick = onChoosePhoto) {
                        Text(stringResource(R.string.profile_choose_photo))
                    }
                    if (!profileAvatarPath.isNullOrBlank()) {
                        BouncyOutlinedButton(onClick = onRemovePhoto) {
                            Text(stringResource(R.string.profile_remove_photo))
                        }
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(stringResource(R.string.settings_your_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            BouncyButton(onClick = {
                if (nameInput.trim() != userName) onSaveName(nameInput.trim())
                onDismiss()
            }) {
                Text(stringResource(R.string.settings_save_name))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

/**
 * Bloque de saludo + timer. Se usa en landscape y en portrait.
 *
 * Animación pasiva:
 *   - Fade-in + slide-in al aparecer (una sola vez, vía `visible`).
 *   - Cuando isRecording && !isPaused, el timer pill hace un pulse muy sutil
 *     (~1.4s, ±3% de escala) para dar feedback de "está vivo" sin ser molesto.
 */
@Composable
private fun RecordScreenGreetingBlock(
    greetingText: androidx.compose.ui.text.AnnotatedString,
    timeString: String,
    isRecording: Boolean,
    isPaused: Boolean,
    onGreetingTap: () -> Unit,
    userName: String,
    profileAvatarPath: String?,
    onProfileClick: () -> Unit,
    horizontalPadding: Dp = 24.dp
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60)
        visible = true
    }

    val greetingAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "greetingAlpha"
    )
    val greetingOffset by animateFloatAsState(
        targetValue = if (visible) 0f else -16f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "greetingOffset"
    )

    val infinite = rememberInfiniteTransition(label = "greeting_pulse")
    val timerPulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording && !isPaused) 1.03f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "timerPulseScale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = greetingAlpha
                translationY = greetingOffset
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isRecording) {
                    val ringTransition = rememberInfiniteTransition(label = "avatar_recording_ring")
                    val ringRotation by ringTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1600, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "ringRotation"
                    )
                    val ringScale by ringTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(900, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "ringScale"
                    )
                    val ringColor = MaterialTheme.colorScheme.tertiary
                    Canvas(
                        modifier = Modifier
                            .size(84.dp)
                            .graphicsLayer {
                                rotationZ = ringRotation
                                scaleX = ringScale
                                scaleY = ringScale
                            }
                    ) {
                        drawArc(
                            color = ringColor,
                            startAngle = 0f,
                            sweepAngle = 260f,
                            useCenter = false,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .bouncyClickable(pressedScale = 0.94f) { onProfileClick() }
                ) {
                    ProfileAvatar(
                        imagePath = profileAvatarPath,
                        userName = userName,
                        size = 68.dp
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = greetingText,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onGreetingTap() })
                    }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = CircleShape,
            color = when {
                isPaused -> MaterialTheme.colorScheme.tertiaryContainer
                isRecording -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            },
            modifier = Modifier
                .padding(start = horizontalPadding, bottom = 16.dp)
                .graphicsLayer {
                    scaleX = timerPulseScale
                    scaleY = timerPulseScale
                }
        ) {
            AnimatedContent(targetState = timeString, label = "timeAnimation") { time ->
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        isPaused -> MaterialTheme.colorScheme.onTertiaryContainer
                        isRecording -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/**
 * Bloque de botones de acción (record/pause/resume/stop/import).
 * Se usa en landscape y en portrait.
 *
 * Animación pasiva:
 *   - Cuando el botón principal está en estado "Record" (idle), hace un
 *     breathing muy sutil (~2.4s, ±1.5%) para llamar la atención sin ser
 *     invasivo. Se apaga apenas el usuario toca o empieza a grabar.
 */
@Composable
private fun RecordScreenActionButtons(
    isRecording: Boolean,
    isPaused: Boolean,
    hasPermission: Boolean,
    recordMode: Int,
    aiProvider: Int,
    onRequestPermission: () -> Unit,
    onToggleRecording: () -> Unit,
    onPauseRecording: () -> Unit,
    onResumeRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onImportClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isSplit = isRecording || isPaused
    val totalAreaWidth = 280.dp
    val importButtonSize = 64.dp
    val gapBetweenButtons = 12.dp

    Box(
        modifier = Modifier
            .widthIn(min = totalAreaWidth)
            .height(80.dp),
        contentAlignment = Alignment.Center
    ) {
        var isLeftPressed by remember { mutableStateOf(false) }
        var isStopPressed by remember { mutableStateOf(false) }
        var isImportPressed by remember { mutableStateOf(false) }

        val leftTargetWidth = when {
            isStopPressed && isSplit -> 88.dp
            isLeftPressed && isSplit -> 152.dp
            isLeftPressed            -> totalAreaWidth + 56.dp
            isSplit                  -> 120.dp
            else                     -> totalAreaWidth
        }
        val rightTargetWidth = when {
            !isSplit                  -> 0.dp
            isStopPressed              -> 152.dp
            isLeftPressed               -> 88.dp
            else                        -> 120.dp
        }
        val gapTarget = if (isSplit) 16.dp else 0.dp

        val leftButtonWidth by animateDpAsState(targetValue = leftTargetWidth, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "leftWidth")
        val rightButtonWidth by animateDpAsState(targetValue = rightTargetWidth, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "rightWidth")
        val rightButtonAlpha by animateFloatAsState(targetValue = if (isSplit) 1f else 0f, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "rightAlpha")
        val gapWidth by animateDpAsState(targetValue = gapTarget, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "gap")
        val leftIconScale by animateFloatAsState(targetValue = if (isLeftPressed && !isSplit) 1.12f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "leftIconScale")
        val importAlpha by animateFloatAsState(targetValue = if (isSplit) 0f else 1f, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "importAlpha")
        val importScale by animateFloatAsState(targetValue = if (isImportPressed) 0.90f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "importScale")

        Row(
            horizontalArrangement = Arrangement.spacedBy(if (isSplit) gapWidth else gapBetweenButtons),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.wrapContentWidth()
        ) {
            Box(
                modifier = Modifier
                    .width(leftButtonWidth)
                    .height(80.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSplit && !isPaused -> MaterialTheme.colorScheme.secondaryContainer
                            isSplit && isPaused  -> MaterialTheme.colorScheme.primaryContainer
                            else                 -> MaterialTheme.colorScheme.primary
                        }
                    )
                    .pointerInput(isSplit, isPaused) {
                        detectTapGestures(
                            onPress = {
                                isLeftPressed = true
                                tryAwaitRelease()
                                isLeftPressed = false
                                when {
                                    !isSplit -> {
                                        if (!hasPermission) onRequestPermission()
                                        else onToggleRecording()
                                    }
                                    isPaused -> onResumeRecording()
                                    else     -> onPauseRecording()
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val pauseCd = stringResource(R.string.record_pause_cd)
                val resumeCd = stringResource(R.string.record_resume_cd)
                val recordCd = stringResource(R.string.record_record_cd)
                val recordLabel = stringResource(R.string.record_record_button)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when {
                            isSplit && isPaused -> Icons.Default.PlayArrow
                            isSplit            -> Icons.Default.Pause
                            else               -> Icons.Default.Mic
                        },
                        contentDescription = when {
                            isSplit && isPaused -> resumeCd
                            isSplit            -> pauseCd
                            else               -> recordCd
                        },
                        tint = when {
                            isSplit && !isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
                            isSplit && isPaused  -> MaterialTheme.colorScheme.onPrimaryContainer
                            else                 -> MaterialTheme.colorScheme.onPrimary
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .scale(leftIconScale)
                    )
                    if (!isSplit) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = recordLabel,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            if (rightButtonWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .width(rightButtonWidth)
                        .height(80.dp)
                        .alpha(rightButtonAlpha)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isStopPressed = true
                                    tryAwaitRelease()
                                    isStopPressed = false
                                    onStopRecording()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isStopPressed && recordMode == 1) {
                        LoadingIndicator(
                            color = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = stringResource(R.string.record_stop_cd),
                            tint = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            if (!isSplit) {
                Box(
                    modifier = Modifier
                        .size(importButtonSize)
                        .graphicsLayer {
                            scaleX = importScale
                            scaleY = importScale
                            alpha = importAlpha
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isImportPressed = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    tryAwaitRelease()
                                    isImportPressed = false
                                    onImportClick()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Audiotrack,
                        contentDescription = stringResource(R.string.record_import_audio_cd),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

/**
 * Fondo con dos círculos radiales (primary + secondary).
 *
 * Animación pasiva: un drift lento (~14s, ida y vuelta) desplaza sutilmente
 * los centros de los círculos. Esto da una sensación de "respiración" muy
 * tenue que evita que la pantalla se vea estática cuando el usuario no
 * interactúa. El desplazamiento es de ~5% del tamaño de la pantalla, muy
 * sutil para no distraer.
 */
/**
 * Fondo con dos burbujas de color (primary + tertiary) que driftean
 * lentamente.
 *
 * Alphas por modo: dark mode necesita un valor mucho más alto porque la
 * superficie base es oscura y el contraste entre primary y surface es
 * bajo — con alpha chica el tinte se pierde completamente.
 *
 * El radio es 1.0w (el ancho completo de la pantalla) para que cada
 * burbuja cubra una zona amplia. Con radios más chicos quedaba un borde
 * "limpio" visible entre burbuja y burbuja que se veía raro.
 *
 * El drift horizontal es ±15% del ancho (antes era ±4%), así el
 * movimiento se percibe aunque el usuario no mire fijo. El vertical es
 * más sutil para no marear.
 */
/**
 * Fondo con dos burbujas de color que driftean lentamente.
 *
 * Decisión de diseño:
 *   - Los colores son `secondary` y `tertiary`, no `primary`. El surface
 *     base ya está derivado de primary, así que una burbuja primary casi
 *     no se distingue del fondo (ese era el bug original: no se veía nada
 *     porque el color no contrastaba). Secondary/tertiary tienen hue
 *     distinto al primary → siempre se ven.
 *   - El radio es 0.5 × min(w, h). Chico a propósito: la burbuja nunca
 *     llega al borde del canvas, así no hay "corte" visible ni en el nav
 *     bar inferior ni en landscape. Es un glow contenido, no un wash.
 *   - El gradiente usa 3 stops (color, color*0.3, transparente) en vez
 *     de 2. Esto alarga la zona de fade y hace que el borde sea
 *     imperceptible.
 *   - Alphas más bajos que la iteración anterior. Los colores correctos
 *     hacen el trabajo; no hace falta subir la intensidad.
 *
 * Animación:
 *   - Una sola animación continua (0..1) que mapea a un ángulo 0..2π.
 *   - Cada burbuja recorre un círculo (cos/sin) con radios distintos.
 *   - Los períodos son 14s y 18s, así las dos burbujas se desincronizan
 *     solas y el patrón nunca se repite igual.
 *   - Velocidad percibida: alta al principio/medio/final, baja en los
 *     extremos del círculo — eso la hace sentir "orgánica" en vez de
 *     robótica.
 */
@Composable
private fun M3ExpressiveBackground() {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isDuoMode = LocalIsDuoMode.current
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val coralColor = if (isDark) DuoCoralDark else DuoCoralLight
    val sparkleColor = if (isDuoMode) secondaryColor else MaterialTheme.colorScheme.primary

    val blurEnabled = com.obinot.app.ui.components.LocalBlurEnabled.current

    // Duo Mode: más energía cromática en el glow ambiental sin tocar las
    // superficies estructurales (que siguen siendo B&W).
    val secondaryAlpha = when {
        isDuoMode && isDark -> 0.42f
        isDuoMode -> 0.24f
        isDark -> 0.18f
        else -> 0.10f
    }
    val tertiaryAlpha = when {
        isDuoMode && isDark -> 0.34f
        isDuoMode -> 0.18f
        isDark -> 0.14f
        else -> 0.08f
    }
    val coralAlpha = if (isDuoMode) (if (isDark) 0.22f else 0.12f) else 0f

    val infinite = rememberInfiniteTransition(label = "bg_drift")
    val phaseA by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase_a"
    )
    val phaseB by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_phase_b"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseRadius = 0.5f * minOf(w, h)

        if (isDuoMode) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                        Color.Transparent,
                        tertiaryColor.copy(alpha = if (isDark) 0.14f else 0.08f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
        }

        val ampAx = w * 0.25f
        val ampAy = h * 0.15f
        val baseCxA = w * 0.55f
        val baseCyA = h * 0.30f
        val cxA = baseCxA + kotlin.math.cos(phaseA) * ampAx
        val cyA = baseCyA + kotlin.math.sin(phaseA) * ampAy
        val radiusA = baseRadius * 1.15f

        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to secondaryColor.copy(alpha = secondaryAlpha),
                    0.55f to secondaryColor.copy(alpha = secondaryAlpha * 0.30f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cxA, cyA),
                radius = radiusA
            ),
            center = Offset(cxA, cyA),
            radius = radiusA
        )

        val ampBx = w * 0.20f
        val ampBy = h * 0.18f
        val baseCxB = w * 0.35f
        val baseCyB = h * 0.70f
        val cxB = baseCxB + kotlin.math.cos(phaseB) * ampBx
        val cyB = baseCyB + kotlin.math.sin(phaseB) * ampBy
        val radiusB = baseRadius * 1.0f

        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to tertiaryColor.copy(alpha = tertiaryAlpha),
                    0.55f to tertiaryColor.copy(alpha = tertiaryAlpha * 0.30f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cxB, cyB),
                radius = radiusB
            ),
            center = Offset(cxB, cyB),
            radius = radiusB
        )

        // Tercer glow (coral) solo en Duo Mode para dar más vida al fondo.
        if (isDuoMode && coralAlpha > 0f) {
            val cxC = w * 0.80f + kotlin.math.cos(phaseB * 0.85f) * (w * 0.16f)
            val cyC = h * 0.52f + kotlin.math.sin(phaseA * 0.75f) * (h * 0.20f)
            val radiusC = baseRadius * 0.85f
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to coralColor.copy(alpha = coralAlpha),
                        0.55f to coralColor.copy(alpha = coralAlpha * 0.30f),
                        1.0f to Color.Transparent
                    ),
                    center = Offset(cxC, cyC),
                    radius = radiusC
                ),
                center = Offset(cxC, cyC),
                radius = radiusC
            )
        }

        // Sparkles sutiles. Solo se activan con blur on, así apagar el blur
        // para performance también apaga el costo de las partículas.
        if (blurEnabled) {
            drawRecordSparkles(
                color = sparkleColor,
                count = if (isDuoMode) 42 else 30,
                timePhase = phaseA / (2 * Math.PI).toFloat()
            )
        }
    }
}

/**
 * Partículas tipo sparkle para RecordScreen. Menos intensas que las del
 * final del onboarding (30 vs 60, alpha pico 0.32 vs 0.7, drift más lento)
 * para que se sientan "vivas" sin distraer del gesto de grabar.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRecordSparkles(
    color: Color,
    count: Int,
    timePhase: Float
) {
    val w = size.width
    val h = size.height
    val rng = kotlin.random.Random(7)
    val baseRadius = size.minDimension * 0.0018f
    repeat(count) { i ->
        val bx = rng.nextFloat()
        val by = rng.nextFloat()
        val drift = rng.nextFloat() * 0.03f + 0.01f
        val twinkleSpeed = 0.4f + rng.nextFloat() * 0.8f
        val phase = rng.nextFloat()

        val x = ((bx + timePhase * drift) % 1f) * w
        val y = ((by + timePhase * drift * 0.6f) % 1f) * h
        val twinkle = (kotlin.math.sin((timePhase * twinkleSpeed + phase) * 2f * Math.PI.toFloat()) + 1f) * 0.5f
        val alpha = (0.08f + 0.24f * twinkle).coerceIn(0f, 0.32f)

        drawCircle(
            color = color.copy(alpha = alpha),
            radius = baseRadius * (0.55f + rng.nextFloat() * 0.9f),
            center = Offset(x, y)
        )
    }
}