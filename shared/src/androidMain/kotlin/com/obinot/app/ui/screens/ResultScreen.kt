package com.obinot.app.ui.screens

import com.obinot.app.ui.components.FrostedModalBottomSheet
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.obinot.core.R
import com.obinot.app.ui.components.AudioFilePickerSheet
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyCapsule
import com.obinot.app.ui.components.BouncyChip
import com.obinot.app.ui.components.BouncyIconButton
import com.obinot.app.ui.components.BouncySegmentedRow
import com.obinot.app.ui.components.ChatSheet
import com.obinot.app.ui.components.MarkdownText
import com.obinot.app.ui.components.NoteImagesSection
import com.obinot.app.ui.components.SummaryEditorSheet
import com.obinot.app.ui.components.observeBouncyPress
import com.obinot.app.ui.theme.resolveLabelColors
import com.obinot.app.utils.AudioRecorderManager
import com.obinot.app.viewmodel.ResultViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ResultScreen(
    viewModel: ResultViewModel,
    noteId: Int,
    animatedVisibilityScope: AnimatedVisibilityScope,
    sharedTransitionScope: SharedTransitionScope,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val note by viewModel.note.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val loadingMessage by viewModel.loadingMessage.collectAsState()
    val error by viewModel.error.collectAsState()

    val allLabels by viewModel.allLabels.collectAsState()
    val labelColors by viewModel.labelColors.collectAsState()
    val showAnalyzeChip by viewModel.showAnalyzeChip.collectAsState()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val hasPhoneTranscription = remember(note?.rawText) {
        note?.rawText?.startsWith(AudioRecorderManager.PHONE_TRANSCRIPTION_MARKER) == true
    }

    var showSidePanel by remember { mutableStateOf(false) }
    var showNewLabelDialog by remember { mutableStateOf(false) }
    var showAudioPicker by remember { mutableStateOf(false) }

    var isEditMode by remember { mutableStateOf(false) }
    // Cuando una nota tiene summary + rawText, el usuario puede alternar
    // entre ambos sin perder el summary. forceTranscript = true fuerza
    // mostrar el rawText aunque exista summary.
    var forceTranscript by remember(note?.id) { mutableStateOf(false) }
    var textValue by remember(note?.id) { mutableStateOf(TextFieldValue(note?.rawText ?: "")) }
    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var showDestructiveConfirmDialog by remember { mutableStateOf(false) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(textValue.text, note?.rawText) {
        hasUnsavedChanges = textValue.text != (note?.rawText ?: "")
    }

    var newLabelInput by remember { mutableStateOf("") }
    var searchHighlightQuery by remember { mutableStateOf("") }
    var temporaryHighlight by remember { mutableStateOf("") }
    val readingFontIndex by viewModel.readingFont.collectAsState()
    val noteImagesEnabled by viewModel.noteImagesEnabled.collectAsState()
    val appLanguage by viewModel.appLanguage.collectAsState()
    val selectedFont: FontFamily = when (readingFontIndex) {
        1 -> FontFamily.Serif
        2 -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }

    var showHighlightDialog by remember { mutableStateOf(false) }
    var currentHighlightWord by remember { mutableStateOf("") }
    var highlightNoteInput by remember { mutableStateOf("") }
    var pendingHighlightLine by remember { mutableStateOf(-1) }
    var pendingHighlightStart by remember { mutableStateOf(-1) }
    var pendingHighlightEnd by remember { mutableStateOf(-1) }

    var resolveMarkdownSelection by remember { mutableStateOf<((Rect, String) -> Triple<Int, Int, Int>?)?>(null) }
    var rawTextLayoutResult by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    var rawTextWindowBounds by remember { mutableStateOf<Rect?>(null) }

    var showChatSheet by remember { mutableStateOf(false) }
    var showChatTooltip by remember { mutableStateOf(false) }
    var showSummaryEditor by remember { mutableStateOf(false) }
    var showEmojiDialog by remember { mutableStateOf(false) }

    val aiChatTooltipShown by viewModel.aiChatTooltipShown.collectAsState()

    var selectionRect by remember { mutableStateOf(Rect.Zero) }
    var showCustomMenu by remember { mutableStateOf(false) }
    var isTextSelected by remember { mutableStateOf(false) }
    var copyAction by remember { mutableStateOf<() -> Unit>({}) }
    var selectAllAction by remember { mutableStateOf<() -> Unit>({}) }
    var selectionResetKey by remember { mutableStateOf(0) }

    val clearSelection: () -> Unit = {
        if (showCustomMenu) showCustomMenu = false
        isTextSelected = false
        selectionResetKey++
    }

    val markdownScrollState = rememberScrollState()
    val markdownLinePositions: SnapshotStateMap<Int, Int> = remember { mutableStateMapOf() }

    val rawTextScrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectionContentBounds by remember { mutableStateOf<Rect?>(null) }
    var dragPointerWindowY by remember { mutableStateOf<Float?>(null) }
    var isPointerDown by remember { mutableStateOf(false) }

    LaunchedEffect(isPointerDown) {
        if (!isPointerDown) return@LaunchedEffect
        val edgeThreshold = 72f
        val maxScrollSpeedPx = 28f
        while (isPointerDown) {
            val pointerY = dragPointerWindowY
            val bounds = selectionContentBounds
            if (pointerY != null && bounds != null) {
                val distanceFromTop = pointerY - bounds.top
                val distanceFromBottom = bounds.bottom - pointerY
                val usingMarkdown = note?.summary.isNullOrEmpty() == false
                when {
                    distanceFromTop in 0f..edgeThreshold -> {
                        val speed = maxScrollSpeedPx * (1f - distanceFromTop / edgeThreshold)
                        if (usingMarkdown) markdownScrollState.scrollBy(-speed) else rawTextScrollState.scrollBy(-speed)
                    }
                    distanceFromBottom in 0f..edgeThreshold -> {
                        val speed = maxScrollSpeedPx * (1f - distanceFromBottom / edgeThreshold)
                        if (usingMarkdown) markdownScrollState.scrollBy(speed) else rawTextScrollState.scrollBy(speed)
                    }
                }
            }
            delay(16L)
        }
    }

    val focusManager = LocalFocusManager.current
    val clipboardManager = LocalClipboardManager.current
    val deviceLanguage = java.util.Locale.getDefault().displayLanguage

    var isTitleFocused by remember { mutableStateOf(false) }
    val titleFocusRequester = remember { FocusRequester() }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())

    val exportAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { uri ->
        uri?.let {
            viewModel.exportAudio(context, it) { msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        uri?.let {
            viewModel.exportMarkdownToUri(context, it) { _, msg ->
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            }
        }
    }

    var showContent by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(60)
        showContent = true
    }

    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    val closeNote: () -> Unit = {
        showContent = false
        onNavigateBack()
    }

    val hasTransientState = isTextSelected || showCustomMenu || showCancelConfirmDialog ||
        (showSidePanel && !isLandscape) || isEditMode || isTitleFocused ||
        showChatSheet || showChatTooltip || showSummaryEditor

    BackHandler(enabled = hasTransientState) {
        when {
            isTextSelected || showCustomMenu -> clearSelection()
            showCancelConfirmDialog -> showCancelConfirmDialog = false
            showSidePanel && !isLandscape -> showSidePanel = false
            isEditMode -> if (hasUnsavedChanges) showCancelConfirmDialog = true else isEditMode = false
            isTitleFocused -> focusManager.clearFocus()
            showChatSheet -> showChatSheet = false
            showChatTooltip -> showChatTooltip = false
            showSummaryEditor -> showSummaryEditor = false
        }
    }

    PredictiveBackHandler(enabled = !hasTransientState) { progress ->
        try {
            progress.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            closeNote()
        } finally {
            predictiveBackProgress = 0f
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            showCustomMenu = false
            isTextSelected = false
        }
    }

    val customTextToolbar = remember {
        object : TextToolbar {
            override var status: TextToolbarStatus = TextToolbarStatus.Hidden
            override fun hide() {
                status = TextToolbarStatus.Hidden
                showCustomMenu = false
            }
            override fun showMenu(
                rect: Rect,
                onCopyRequested: (() -> Unit)?,
                onPasteRequested: (() -> Unit)?,
                onCutRequested: (() -> Unit)?,
                onSelectAllRequested: (() -> Unit)?
            ) {
                selectionRect = rect
                copyAction = onCopyRequested ?: {}
                selectAllAction = onSelectAllRequested ?: {}
                status = TextToolbarStatus.Shown
                showCustomMenu = true
                isTextSelected = true
            }
        }
    }

    fun extractSelectedTextAndExecute(action: (String) -> Unit) {
        val oldClip = clipboardManager.getText()
        copyAction()
        val newClip = clipboardManager.getText()?.text ?: ""
        if (oldClip != null) {
            clipboardManager.setText(oldClip)
        } else {
            clipboardManager.setText(AnnotatedString(""))
        }
        clearSelection()
        action(newClip.trim())
    }

    val topInsets = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopMargin = if (topInsets < 24.dp) 24.dp else topInsets

    // ============================================================
    // SIDE PANEL — Cards agrupadas (mismo lenguaje visual que Settings).
    //
    // Se extrajo a una lambda @Composable para reutilizarlo en los dos
    // layouts: portrait (ModalBottomSheet) y landscape (columna fija).
    // ============================================================
    val sidePanelContent: @Composable (Modifier) -> Unit = { modifier ->
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ============ Card: Organización (Labels) ============
            SidePanelCard(
                icon = Icons.AutoMirrored.Filled.Label,
                title = stringResource(R.string.result_section_labels)
            ) {
                val visibleLabels = allLabels.filter { it.isNotBlank() }
                if (visibleLabels.isEmpty()) {
                    Text(
                        text = stringResource(R.string.result_no_labels_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(visibleLabels) { label ->
                        val activeLabels = note!!.label?.split("|")?.map { it.trim() } ?: emptyList()
                        val isSelected = activeLabels.contains(label)
                        val assignedHex = labelColors[label]
                        val (chipColor, chipTextColor) = resolveLabelColors(assignedHex, isSelected)

                        BouncyChip(
                            onClick = { viewModel.toggleLabel(label) },
                            containerColor = chipColor,
                            contentColor = chipTextColor
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Label, null, tint = chipTextColor, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                label,
                                color = chipTextColor,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    item {
                        BouncyChip(
                            onClick = { showNewLabelDialog = true },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_new_label_chip),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // ============ Card: IA (Chat + acciones del summary) ============
            SidePanelCard(
                icon = Icons.Default.AutoAwesome,
                title = stringResource(R.string.result_section_ai)
            ) {
                BouncyButton(
                    onClick = {
                        showSidePanel = false
                        showChatSheet = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.chat_menu_item),
                        fontWeight = FontWeight.Bold
                    )
                }

                if (note!!.summary != null) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BouncyCapsule(
                            onClick = {
                                showSummaryEditor = true
                                showSidePanel = false
                            },
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_edit_summary),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BouncyCapsule(
                            onClick = {
                                viewModel.restoreRawText()
                                forceTranscript = true
                                coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.result_summary_removed)) }
                                showSidePanel = false
                            },
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Restore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_restore_original),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // ============ Card: Búsqueda y lectura ============
            SidePanelCard(
                icon = Icons.Default.Search,
                title = stringResource(R.string.result_section_find_format)
            ) {
                OutlinedTextField(
                    value = searchHighlightQuery,
                    onValueChange = { searchHighlightQuery = it },
                    label = { Text(stringResource(R.string.result_find_placeholder)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.common_search), modifier = Modifier.size(18.dp)) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val cleanSummaryForSearch = remember(note!!.summary) {
                    note!!.summary?.replace(Regex("<!--BINOT_META:.*?-->"), "")?.trimEnd()
                }
                val textToSearch = cleanSummaryForSearch ?: note!!.rawText
                val lines = remember(textToSearch) { textToSearch.split("\n") }
                val searchResults = remember(lines, searchHighlightQuery) {
                    if (searchHighlightQuery.isBlank()) emptyList()
                    else lines.mapIndexedNotNull { index, line ->
                        if (line.contains(searchHighlightQuery, ignoreCase = true)) {
                            index to line.trim()
                        } else null
                    }
                }

                if (searchHighlightQuery.isNotBlank() && searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    androidx.compose.foundation.lazy.LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                    ) {
                        items(searchResults) { (index, line) ->
                            Text(
                                text = line,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        coroutineScope.launch {
                                            temporaryHighlight = searchHighlightQuery
                                            if (note!!.summary != null) {
                                                val target = markdownLinePositions[index]
                                                    ?: markdownLinePositions.keys.filter { it <= index }.maxOrNull()?.let { markdownLinePositions[it] }
                                                if (target != null) {
                                                    markdownScrollState.animateScrollTo(target)
                                                }
                                            } else {
                                                rawTextScrollState.animateScrollTo(index * 60)
                                            }
                                            showSidePanel = false
                                            delay(4000)
                                            temporaryHighlight = ""
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp)
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    stringResource(R.string.result_section_reading_font),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                val selectedFontIndex = when (selectedFont) {
                    FontFamily.Serif -> 1
                    FontFamily.Monospace -> 2
                    else -> 0
                }
                BouncySegmentedRow(
                    selectedIndex = selectedFontIndex,
                    onSelect = { viewModel.saveReadingFont(it) },
                    count = 3,
                    modifier = Modifier.fillMaxWidth()
                ) { index, _ ->
                    Text(
                        text = stringResource(
                            when (index) {
                                1 -> R.string.result_font_serif
                                2 -> R.string.result_font_mono
                                else -> R.string.result_font_sans
                            }
                        ),
                        fontFamily = when (index) {
                            1 -> FontFamily.Serif
                            2 -> FontFamily.Monospace
                            else -> FontFamily.SansSerif
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ============ Card: Exportar y multimedia ============
            SidePanelCard(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.result_section_export_media)
            ) {
                if (note!!.audioPath == null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.result_no_audio_info),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        BouncyCapsule(
                            onClick = {
                                showSidePanel = false
                                showAudioPicker = true
                            },
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (note!!.audioPath == null) stringResource(R.string.result_add_audio)
                                else stringResource(R.string.result_replace_audio),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    item {
                        BouncyCapsule(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val cleanSummaryToCopy = note!!.summary?.replace(Regex("<!--BINOT_META:.*?-->"), "")?.trimEnd()
                                clipboard.setPrimaryClip(ClipData.newPlainText("Obinot Note", cleanSummaryToCopy ?: note!!.rawText))
                                coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.result_text_copied)) }
                                showSidePanel = false
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_copy),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    item {
                        BouncyCapsule(
                            onClick = {
                                viewModel.shareBinotToDocuments(context) { uri, msg ->
                                    coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    if (uri != null) {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/zip"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.result_share_text, note!!.title))
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            clipData = ClipData.newRawUri("", uri)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.result_share_chooser)))
                                    }
                                }
                                showSidePanel = false
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_share_binot),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    item {
                        BouncyCapsule(
                            onClick = {
                                val safeTitle = note!!.title
                                    .ifBlank { "Obinot_Note" }
                                    .replace(Regex("[^a-zA-Z0-9.-]"), "_")
                                exportMarkdownLauncher.launch("${safeTitle}.md")
                                showSidePanel = false
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.result_export_markdown),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    if (note!!.audioPath != null) {
                        item {
                            BouncyCapsule(
                                onClick = { exportAudioLauncher.launch("Obinot_Audio_${note!!.id}.mp4") },
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Icon(
                                    Icons.Default.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.result_save_audio_button),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    // ============================================================
    // MAIN LAYOUT
    // ============================================================
    with(sharedTransitionScope) {
        Scaffold(
            snackbarHost = {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(bottom = com.obinot.app.ui.components.LocalBottomBarInset.current)
    )
},
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .graphicsLayer {
                    val p = predictiveBackProgress
                    val scale = 1f - p * 0.12f
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - p * 0.5f
                }
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                TopAppBar(
                    windowInsets = WindowInsets(top = safeTopMargin),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        if (note != null && showContent) {
                            BasicTextField(
                                value = note!!.title,
                                onValueChange = { viewModel.updateTitle(it) },
                                textStyle = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                                    .focusRequester(titleFocusRequester)
                                    .onFocusChanged { isTitleFocused = it.isFocused },
                                decorationBox = { innerTextField ->
                                    if (!isTitleFocused) {
                                        if (note!!.title.isBlank()) {
                                            Text(
                                                text = stringResource(R.string.result_title_placeholder),
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Text(
                                                text = note!!.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        innerTextField()
                                    }
                                }
                            )
                        } else if (note != null) {
                            if (note!!.title.isNotBlank()) {
                                Text(
                                    text = note!!.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        BouncyIconButton(
                            onClick = {
                                if (isTitleFocused) focusManager.clearFocus()
                                else if (isEditMode) {
                                    if (hasUnsavedChanges) showCancelConfirmDialog = true else isEditMode = false
                                }
                                else closeNote()
                            },
                            expandOnPress = 3.dp
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.result_cd_back))
                        }
                    },
                    actions = {
                        if (note != null && showContent) {
                            val emoji = note!!.emoji
                            BouncyIconButton(
                                onClick = { showEmojiDialog = true },
                                expandOnPress = 3.dp
                            ) {
                                if (!emoji.isNullOrBlank()) {
                                    Text(
                                        text = emoji,
                                        fontSize = 22.sp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.AddReaction,
                                        contentDescription = stringResource(R.string.note_emoji_add),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = !isTitleFocused && showContent && note?.rawText != AudioRecorderManager.PENDING_TRANSCRIPTION,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            if (isEditMode) {
                                Row {
                                    BouncyIconButton(
                                        onClick = {
                                            if (undoStack.isNotEmpty()) {
                                                redoStack.add(textValue)
                                                textValue = undoStack.removeLast()
                                            }
                                        },
                                        enabled = undoStack.isNotEmpty()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = stringResource(R.string.result_cd_undo),
                                            tint = if (undoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                        )
                                    }
                                    BouncyIconButton(
                                        onClick = {
                                            if (redoStack.isNotEmpty()) {
                                                undoStack.add(textValue)
                                                textValue = redoStack.removeLast()
                                            }
                                        },
                                        enabled = redoStack.isNotEmpty()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Redo,
                                            contentDescription = stringResource(R.string.result_cd_redo),
                                            tint = if (redoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                        )
                                    }
                                }
                            } else if (!isLandscape) {
                                ChatOptionsButton(
                                    onClick = { showSidePanel = true },
                                    onLongPress = {
                                        if (!aiChatTooltipShown) {
                                            showChatTooltip = true
                                        } else {
                                            showChatSheet = true
                                        }
                                    }
                                )
                            }
                        }
                    },
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {
                if (note != null && note!!.summary.isNullOrEmpty() && !isLoading && showContent && note!!.rawText != AudioRecorderManager.PENDING_TRANSCRIPTION) {
                    val isFabExpanded by remember { derivedStateOf { rawTextScrollState.value == 0 || isEditMode } }
                    val fabInteraction = remember { MutableInteractionSource() }
                    val fabScale = remember { Animatable(1f) }
                    LaunchedEffect(fabInteraction) {
                        fabInteraction.interactions.collect { interaction ->
                            when (interaction) {
                                is PressInteraction.Press -> fabScale.animateTo(
                                    0.94f,
                                    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium)
                                )
                                is PressInteraction.Release, is PressInteraction.Cancel -> fabScale.animateTo(
                                    1f,
                                    spring(0.40f, Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    }

                    with(sharedTransitionScope) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                if (isEditMode) {
                                    showDestructiveConfirmDialog = true
                                } else {
                                    textValue = TextFieldValue(note!!.rawText)
                                    undoStack.clear()
                                    redoStack.clear()
                                    isEditMode = true
                                    // Al entrar a editar el rawText, forzamos
                                    // el modo Transcript.
                                    forceTranscript = true
                                }
                            },
                            expanded = isFabExpanded,
                            icon = {
                                Icon(
                                    if (isEditMode) Icons.Default.Check else Icons.Default.Edit,
                                    contentDescription = if (isEditMode) stringResource(R.string.result_process) else stringResource(R.string.result_edit)
                                )
                            },
                            text = {
                                Text(if (isEditMode) stringResource(R.string.result_process) else stringResource(R.string.result_edit))
                            },
                            containerColor = if (isEditMode) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isEditMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            interactionSource = fabInteraction,
                            modifier = Modifier
                                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
                                .alpha(if (animatedVisibilityScope.transition.targetState == EnterExitState.Visible) 1f else 0f)
                                .graphicsLayer {
                                    scaleX = fabScale.value
                                    scaleY = fabScale.value
                                }
                                .then(with(animatedVisibilityScope) {
                                    Modifier.animateEnterExit(
                                        enter = scaleIn(initialScale = 0f, animationSpec = tween(300)),
                                        exit = scaleOut(targetScale = 0f, animationSpec = tween(300))
                                    )
                                })
                                .padding(end = if (isLandscape) 360.dp else 0.dp)
                        )
                    }
                }
            }
        ) { paddingValues ->
            if (note == null || !showContent) {
                Box(modifier = Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    AiThinkingAnimation(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .imePadding()
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "note-$noteId"),
                            animatedVisibilityScope = animatedVisibilityScope,
                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                            boundsTransform = { _, _ -> tween(300) }
                        )
                        .onGloballyPositioned { coordinates ->
                            selectionContentBounds = coordinates.boundsInWindow()
                        }
                        .pointerInput(isTextSelected) {
                            awaitEachGesture {
                                val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                isPointerDown = true
                                dragPointerWindowY = down.position.y + (selectionContentBounds?.top ?: 0f)
                                var totalMovement = 0f
                                var lastPosition = down.position
                                do {
                                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change != null) {
                                        dragPointerWindowY = change.position.y + (selectionContentBounds?.top ?: 0f)
                                        totalMovement += (change.position - lastPosition).getDistance()
                                        lastPosition = change.position
                                    }
                                } while (event.changes.any { it.pressed })
                                isPointerDown = false
                                dragPointerWindowY = null

                                if (isTextSelected && totalMovement < 24f) {
                                    clearSelection()
                                }
                            }
                        }
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = if (isLandscape) {
                                Modifier.weight(1f).fillMaxHeight()
                            } else {
                                Modifier.fillMaxSize()
                            }
                        ) {
                            // ============ HEADER DINÁMICO ============
                            var headerHeightPx by remember { androidx.compose.runtime.mutableIntStateOf(0) }
                            val headerHeightDp = with(androidx.compose.ui.platform.LocalDensity.current) { headerHeightPx.toDp() }
                            // Hero + analyze + segmented + audio player. Es una capa
                            // que se desplaza 1:1 con el scroll del contenido (sin
                            // fades ni animaciones); el contenido reserva su altura
                            // arriba con un espacio, así que al subir se ve "dentro
                            // de la página" y al bajar no deja ningún hueco.
                            val headerScrollState =
                                if (!note!!.summary.isNullOrEmpty() && !forceTranscript && !isLoading) markdownScrollState
                                else rawTextScrollState

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(1f)
                                    .onSizeChanged { headerHeightPx = it.height }
                                    .graphicsLayer {
                                        translationY = -headerScrollState.value
                                            .coerceAtMost(headerHeightPx).toFloat()
                                    }
                            ) {
                                Column {
                                        if (!isEditMode) {
                                            ResultHeroHeader(
                                                note = note!!,
                                                hasPhoneTranscription = hasPhoneTranscription
                                            )
                                        }

                                        if (showAnalyzeChip) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                            ) {
                                                BouncyChip(
                                                    onClick = {
                                                        forceTranscript = false
                                                        viewModel.analyzeManually()
                                                    },
                                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.AutoAwesome,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = stringResource(R.string.result_analyze_chip),
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }

                                        val hasSummary = !note!!.summary.isNullOrEmpty()
                                        val hasRawText = note!!.rawText.isNotBlank()
                                            && note!!.rawText != AudioRecorderManager.PENDING_TRANSCRIPTION
                                        if (hasSummary && hasRawText && !isLoading && !isEditMode) {
                                            BouncySegmentedRow(
                                                selectedIndex = if (forceTranscript) 1 else 0,
                                                onSelect = { forceTranscript = it == 1 },
                                                count = 2,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                            ) { index, _ ->
                                                Icon(
                                                    imageVector = if (index == 0) Icons.Default.AutoAwesome else Icons.Default.Description,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = stringResource(
                                                        if (index == 0) R.string.result_tab_summary else R.string.result_tab_transcript
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                    if (note!!.audioPath != null && !isLoading) {
                                        ResultAudioPlayer(
                                            viewModel = viewModel,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                            // ============ LOADING ============
                            if (isLoading) {
                                val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
                                val alpha by infiniteTransition.animateFloat(
                                    initialValue = 0.2f,
                                    targetValue = 0.6f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(800, easing = LinearEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "shimmer_alpha"
                                )
                                val skeletonColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)

                                Column(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                    Spacer(modifier = Modifier.height(headerHeightDp))
                                    Box(modifier = Modifier.fillMaxWidth(0.6f).height(28.dp).clip(RoundedCornerShape(8.dp)).background(skeletonColor))
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(skeletonColor))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(modifier = Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(skeletonColor))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(skeletonColor))
                                    Spacer(modifier = Modifier.height(24.dp))
                                    Box(modifier = Modifier.fillMaxWidth(0.4f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(skeletonColor))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(modifier = Modifier.fillMaxWidth(0.9f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(skeletonColor))

                                    Spacer(modifier = Modifier.height(48.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        val compressingText = stringResource(R.string.loading_compressing)
                                        val loadPhase = when {
                                            loadingMessage.contains('%') || loadingMessage == compressingText -> com.obinot.app.ui.components.LoadPhase.COMPRESSING
                                            loadingMessage == stringResource(R.string.loading_transcribing_groq) ||
                                                loadingMessage == stringResource(R.string.loading_uploading_google) -> com.obinot.app.ui.components.LoadPhase.TRANSCRIBING
                                            else -> com.obinot.app.ui.components.LoadPhase.PROCESSING
                                        }
                                        androidx.compose.animation.Crossfade(targetState = loadPhase, label = "phase_swap") { ph ->
                                            com.obinot.app.ui.components.PhaseLoader(phase = ph, size = 40.dp)
                                        }
                                        Spacer(modifier = Modifier.width(16.dp))
                                        Text(
                                            text = loadingMessage.ifBlank { stringResource(R.string.result_processing) },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // ============ ERROR (pending transcription) ============
                            if (error != null && note!!.rawText == AudioRecorderManager.PENDING_TRANSCRIPTION && note!!.audioPath != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(stringResource(R.string.result_error_api_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(error!!, color = MaterialTheme.colorScheme.onErrorContainer, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(modifier = Modifier.height(32.dp))

                                        BouncyCapsule(
                                            onClick = { exportAudioLauncher.launch("Obinot_Audio_Fallback_${note!!.id}.mp4") },
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Icon(Icons.Default.Download, contentDescription = stringResource(R.string.result_save_audio), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(stringResource(R.string.result_save_audio), color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            } else if (error != null) {
                                Text(
                                    text = error!!,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }

                            // ============ CONTENT ============
                            val hasSummaryForContent = !note!!.summary.isNullOrEmpty()
                            val showSummary = hasSummaryForContent && !forceTranscript

                            // AnimatedContent para transición sutil entre
                            // Summary y Transcript.
                            AnimatedContent(
                                targetState = when {
                                    isLoading -> "loading"
                                    showSummary -> "summary"
                                    isEditMode -> "edit"
                                    note!!.rawText != AudioRecorderManager.PENDING_TRANSCRIPTION -> "raw"
                                    else -> "empty"
                                },
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically { it / 20 })
                                        .togetherWith(fadeOut(tween(150)))
                                },
                                label = "content_mode"
                            ) { mode ->
                                when (mode) {
                                    "summary" -> {
                                        CompositionLocalProvider(LocalTextToolbar provides customTextToolbar) {
                                            key(selectionResetKey) {
                                                SelectionContainer(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null
                                                        ) {
                                                            if (isTitleFocused) focusManager.clearFocus()
                                                        }
                                                ) {
                                                    val cleanSummary = remember(note!!.summary) {
                                                        note!!.summary!!.replace(Regex("<!--BINOT_META:.*?-->"), "").trimEnd()
                                                    }
                                                    MarkdownText(
                                                        text = cleanSummary,
                                                        scrollState = markdownScrollState,
                                                        highlightsInfo = note!!.highlightsInfo,
                                                        onSavedHighlightClick = { word, noteText, line, start, end ->
                                                            currentHighlightWord = word
                                                            highlightNoteInput = noteText
                                                            pendingHighlightLine = line
                                                            pendingHighlightStart = start
                                                            pendingHighlightEnd = end
                                                            showHighlightDialog = true
                                                        },
                                                        onResolveSelection = { resolver -> resolveMarkdownSelection = resolver },
                                                        highlightQuery = temporaryHighlight,
                                                        onCheckboxToggle = { lineIndex -> viewModel.toggleCheckbox(lineIndex) },
                                                        onMathCopy = { latex ->
                                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                            clipboard.setPrimaryClip(ClipData.newPlainText("LaTeX", latex))
                                                            coroutineScope.launch {
                                                                snackbarHostState.showSnackbar(context.getString(R.string.result_math_copied))
                                                            }
                                                        },
                                                        fontFamily = selectedFont,
                                                        linePositions = markdownLinePositions,
                                                        topPadding = headerHeightDp,
                                                        footer = if (noteImagesEnabled) {
                                                            {
                                                                NoteImagesSection(
                                                                    title = note!!.title,
                                                                    labels = note!!.label
                                                                        ?.split("|")
                                                                        ?.map { it.trim() }
                                                                        ?.filter { it.isNotBlank() }
                                                                        ?: emptyList(),
                                                                    language = appLanguage,
                                                                    snackbarHostState = snackbarHostState,
                                                                    summary = note!!.summary.orEmpty()
                                                                )
                                                            }
                                                        } else null,
                                                        modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    "edit" -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 16.dp)
                                                .padding(top = headerHeightDp, bottom = 16.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                    .padding(16.dp)
                                            ) {
                                                BasicTextField(
                                                    value = textValue,
                                                    onValueChange = { newValue ->
                                                        if (newValue.text != textValue.text) {
                                                            undoStack.add(textValue)
                                                            redoStack.clear()
                                                        }
                                                        textValue = newValue
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        fontFamily = selectedFont
                                                    ),
                                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }

                                    "raw" -> {
                                        RawTranscriptView(
                                            note = note!!,
                                            hasPhoneTranscription = hasPhoneTranscription,
                                            selectedFont = selectedFont,
                                            rawTextScrollState = rawTextScrollState,
                                            topPadding = headerHeightDp,
                                            temporaryHighlight = temporaryHighlight,
                                            onReanalyze = { viewModel.reanalyzeWithAI() },
                                            onRawTextLayout = { rawTextLayoutResult = it },
                                            onRawTextBounds = { rawTextWindowBounds = it },
                                            onHighlightClick = { word, noteText, line, start, end ->
                                                currentHighlightWord = word
                                                highlightNoteInput = noteText
                                                pendingHighlightLine = line
                                                pendingHighlightStart = start
                                                pendingHighlightEnd = end
                                                showHighlightDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                            }
                        }

                        // ============ SIDE PANEL (landscape) ============
                        if (isLandscape) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            )
                            Box(
                                modifier = Modifier
                                    .width(360.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                sidePanelContent(Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }

    // ============================================================
    // DIALOGS & SHEETS
    // ============================================================

    if (showEmojiDialog && note != null) {
        NoteEmojiDialog(
            currentEmoji = note!!.emoji,
            onSave = { emoji ->
                viewModel.updateNoteEmoji(note!!.id, emoji)
                showEmojiDialog = false
            },
            onDismiss = { showEmojiDialog = false }
        )
    }

    if (showChatTooltip) {
        AlertDialog(
            onDismissRequest = { showChatTooltip = false },
            title = { Text(stringResource(R.string.chat_tooltip_title)) },
            text = { Text(stringResource(R.string.chat_tooltip_body)) },
            confirmButton = {
                BouncyButton(onClick = {
                    viewModel.markChatTooltipShown()
                    showChatTooltip = false
                }) {
                    Text(stringResource(R.string.chat_tooltip_got_it))
                }
            }
        )
    }

    if (showChatSheet) {
        ChatSheet(
            viewModel = viewModel,
            onDismiss = { showChatSheet = false }
        )
    }

    if (showSummaryEditor && !note?.summary.isNullOrEmpty()) {
        SummaryEditorSheet(
            initialSummary = remember(note?.summary) {
                note?.summary?.replace(Regex("<!--BINOT_META:.*?-->"), "")?.trimEnd() ?: ""
            },
            onSave = { newSummary ->
                viewModel.updateSummary(newSummary)
                showSummaryEditor = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.summary_editor_saved))
                }
            },
            onDismiss = { showSummaryEditor = false }
        )
    }

    if (showHighlightDialog) {
        fun closeHighlightDialog() {
            showHighlightDialog = false
            pendingHighlightLine = -1
            pendingHighlightStart = -1
            pendingHighlightEnd = -1
        }
        AlertDialog(
            onDismissRequest = { closeHighlightDialog() },
            title = { Text(stringResource(R.string.result_highlight_title)) },
            text = {
                Column {
                    Text(
                        "\"$currentHighlightWord\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = highlightNoteInput,
                        onValueChange = { highlightNoteInput = it },
                        label = { Text(stringResource(R.string.result_highlight_note)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                BouncyButton(onClick = {
                    viewModel.saveHighlightNote(
                        currentHighlightWord,
                        highlightNoteInput,
                        lineIndex = pendingHighlightLine,
                        startIndex = pendingHighlightStart,
                        endIndex = pendingHighlightEnd
                    )
                    closeHighlightDialog()
                }) {
                    Text(stringResource(R.string.history_save))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.removeHighlight(
                                currentHighlightWord,
                                lineIndex = pendingHighlightLine,
                                startIndex = pendingHighlightStart
                            )
                            closeHighlightDialog()
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.result_highlight_remove))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { closeHighlightDialog() }) {
                        Text(stringResource(R.string.common_cancel))
                    }
                }
            }
        )
    }

    if (showCustomMenu) {
        val density = LocalDensity.current
        Popup(
            popupPositionProvider = object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize
                ): IntOffset {
                    var x = selectionRect.left.toInt() - (popupContentSize.width / 2) + (selectionRect.width.toInt() / 2)
                    var y = selectionRect.top.toInt() - popupContentSize.height - with(density) { 8.dp.roundToPx() }

                    if (x < 16) x = 16
                    if (x + popupContentSize.width > windowSize.width - 16) {
                        x = windowSize.width - popupContentSize.width - 16
                    }
                    if (y < 16) {
                        y = selectionRect.bottom.toInt() + with(density) { 8.dp.roundToPx() }
                    }
                    return IntOffset(x, y)
                }
            },
            onDismissRequest = { showCustomMenu = false }
        ) {
            Card(
                shape = RoundedCornerShape(50),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.inverseSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BouncyIconButton(
                        onClick = {
                            val capturedRect = selectionRect
                            extractSelectedTextAndExecute { text ->
                                if (text.isNotBlank()) {
                                    currentHighlightWord = text
                                    highlightNoteInput = ""
                                    if (!note!!.summary.isNullOrEmpty()) {
                                        val resolved = resolveMarkdownSelection?.invoke(capturedRect, text)
                                        if (resolved != null) {
                                            pendingHighlightLine = resolved.first
                                            pendingHighlightStart = resolved.second
                                            pendingHighlightEnd = resolved.third
                                        } else {
                                            pendingHighlightLine = -1
                                            pendingHighlightStart = -1
                                            pendingHighlightEnd = -1
                                        }
                                    } else {
                                        val rawPrefix = "Raw Transcript:\n\n"
                                        val layoutResult = rawTextLayoutResult
                                        val bounds = rawTextWindowBounds
                                        if (layoutResult != null && bounds != null) {
                                            val localX = (capturedRect.left - bounds.left).coerceIn(0f, bounds.width)
                                            val localY = (capturedRect.center.y - bounds.top).coerceIn(0f, bounds.height)
                                            val approxOffset = try {
                                                layoutResult.getOffsetForPosition(androidx.compose.ui.geometry.Offset(localX, localY))
                                            } catch (e: Exception) { -1 }
                                            val fullText = rawPrefix + note!!.rawText
                                            val fullLower = fullText.lowercase()
                                            val textLower = text.lowercase()
                                            var bestStart = -1
                                            var bestDist = Int.MAX_VALUE
                                            var searchFrom = 0
                                            while (true) {
                                                val idx = fullLower.indexOf(textLower, searchFrom)
                                                if (idx == -1) break
                                                if (approxOffset >= 0) {
                                                    val dist = kotlin.math.abs(idx - approxOffset)
                                                    if (dist < bestDist) {
                                                        bestDist = dist
                                                        bestStart = idx
                                                    }
                                                } else if (bestStart == -1) {
                                                    bestStart = idx
                                                }
                                                searchFrom = idx + 1
                                            }
                                            if (bestStart >= rawPrefix.length) {
                                                pendingHighlightLine = -1
                                                pendingHighlightStart = bestStart - rawPrefix.length
                                                pendingHighlightEnd = bestStart - rawPrefix.length + text.length
                                            } else {
                                                pendingHighlightLine = -1
                                                pendingHighlightStart = -1
                                                pendingHighlightEnd = -1
                                            }
                                        } else {
                                            pendingHighlightLine = -1
                                            pendingHighlightStart = -1
                                            pendingHighlightEnd = -1
                                        }
                                    }
                                    showHighlightDialog = true
                                }
                            }
                        },
                        expandOnPress = 4.dp
                    ) {
                        Icon(Icons.Default.Brush, contentDescription = stringResource(R.string.result_cd_highlight), tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                    BouncyIconButton(
                        onClick = {
                            copyAction()
                            clearSelection()
                            coroutineScope.launch { snackbarHostState.showSnackbar(context.getString(R.string.result_copied_clipboard)) }
                        },
                        expandOnPress = 4.dp
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.result_cd_copy), tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                    BouncyIconButton(
                        onClick = { selectAllAction() },
                        expandOnPress = 4.dp
                    ) {
                        Icon(Icons.Default.SelectAll, contentDescription = stringResource(R.string.result_cd_select_all), tint = MaterialTheme.colorScheme.inverseOnSurface)
                    }
                }
            }
        }
    }

    if (showCancelConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConfirmDialog = false },
            title = { Text(stringResource(R.string.result_cancel_edit_title)) },
            text = { Text(stringResource(R.string.result_cancel_edit_body)) },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        showCancelConfirmDialog = false
                        hasUnsavedChanges = false
                        isEditMode = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.result_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirmDialog = false }) {
                    Text(stringResource(R.string.result_keep_editing))
                }
            }
        )
    }

    if (showDestructiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDestructiveConfirmDialog = false },
            title = { Text(stringResource(R.string.result_overwrite_title)) },
            text = { Text(stringResource(R.string.result_overwrite_body)) },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        viewModel.updateRawText(textValue.text)
                        hasUnsavedChanges = false
                        isEditMode = false
                        showDestructiveConfirmDialog = false
                        // Después de procesar, queremos ver el nuevo summary.
                        forceTranscript = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(context.getString(R.string.result_processing))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.result_process_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDestructiveConfirmDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showNewLabelDialog) {
        AlertDialog(
            onDismissRequest = { showNewLabelDialog = false },
            title = { Text(stringResource(R.string.result_new_label_title)) },
            text = {
                OutlinedTextField(
                    value = newLabelInput,
                    onValueChange = { newLabelInput = it },
                    label = { Text(stringResource(R.string.history_label_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                BouncyButton(onClick = {
                    if (newLabelInput.isNotBlank()) {
                        viewModel.toggleLabel(newLabelInput.trim())
                        showNewLabelDialog = false
                        newLabelInput = ""
                    }
                }) { Text(stringResource(R.string.result_create_assign)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewLabelDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (showAudioPicker) {
        AudioFilePickerSheet(
            onDismiss = { showAudioPicker = false },
            onFileSelected = { uri ->
                showAudioPicker = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.result_replacing_audio))
                }
                viewModel.replaceAudio(context, uri) { success ->
                    coroutineScope.launch {
                        if (success) {
                            snackbarHostState.showSnackbar(context.getString(R.string.result_replace_success))
                        } else {
                            snackbarHostState.showSnackbar(context.getString(R.string.result_replace_failed))
                        }
                    }
                }
            }
        )
    }

    // Side panel sheet — solo portrait.
    if (showSidePanel && note != null && !isLandscape) {
        FrostedModalBottomSheet(
            onDismissRequest = { showSidePanel = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            sidePanelContent(Modifier.fillMaxWidth())
        }
    }
}

// ============================================================
// NOTE EMOJI DIALOG
// ============================================================

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun NoteEmojiDialog(
    currentEmoji: String?,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentEmoji) { mutableStateOf(currentEmoji.orEmpty()) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(120)
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.note_emoji_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(stringResource(R.string.note_emoji_hint)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Text(
                    text = stringResource(R.string.note_emoji_hint_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            BouncyButton(
                onClick = { onSave(extractFirstGrapheme(input)) },
                enabled = input.isNotBlank()
            ) {
                Text(stringResource(R.string.note_emoji_save))
            }
        },
        dismissButton = {
            Row {
                if (!currentEmoji.isNullOrBlank() || input.isNotBlank()) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(stringResource(R.string.note_emoji_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        }
    )
}

/** Extrae el primer grafema (emoji con modificadores/ZWJ incluidos) del input. */
private fun extractFirstGrapheme(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    return try {
        val iterator = android.icu.text.BreakIterator.getCharacterInstance()
        iterator.setText(trimmed)
        val end = iterator.next()
        if (end > 0) trimmed.substring(0, end).trim().ifBlank { null } else trimmed.take(1)
    } catch (_: Exception) {
        trimmed.take(1)
    }
}

// ============================================================
// HERO HEADER — metadata chips
// ============================================================

/**
 * Fila de chips compactos con metadata de la nota:
 *   - Fecha de creación (formato local).
 *   - Cantidad de palabras del rawText.
 *   - Indicador de audio (si tiene) con "Audio" como texto.
 *
 * Los chips son pasivos (no clickeables). El objetivo es dar contexto
 * visual al usuario sin cargar la pantalla. Se muestra solo en modo
 * lectura (no en edit mode).
 */
@Composable
private fun ResultHeroHeader(
    note: com.obinot.app.data.NoteEntity,
    hasPhoneTranscription: Boolean
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }
    val wordCount = remember(note.rawText) {
        note.rawText
            .split(Regex("[\\s\\p{Punct}]+"))
            .count { it.isNotBlank() }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MetaChip(
                icon = Icons.Default.AccessTime,
                text = dateFormatter.format(Date(note.timestamp))
            )
            if (wordCount > 0) {
                MetaChip(
                    icon = Icons.Default.TextFields,
                    text = "$wordCount " + stringResource(R.string.result_meta_words)
                )
            }
            if (note.audioPath != null) {
                MetaChip(
                    icon = Icons.Default.PlayArrow,
                    text = stringResource(R.string.result_meta_audio),
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            if (hasPhoneTranscription) {
                MetaChip(
                    icon = Icons.Default.Info,
                    text = stringResource(R.string.result_meta_phone),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: ImageVector,
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ============================================================
// AUDIO PLAYER (compacto)
// ============================================================

/**
 * Wrapper que colecta isPlaying/playbackProgress de forma aislada.
 * Así las actualizaciones del reproductor (~2x/seg) no invalidan
 * toda la pantalla de la nota.
 */
@Composable
private fun ResultAudioPlayer(
    viewModel: ResultViewModel,
    modifier: Modifier = Modifier
) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackProgress by viewModel.playbackProgress.collectAsState()
    CompactAudioPlayer(
        isPlaying = isPlaying,
        progress = playbackProgress,
        onTogglePlay = { viewModel.toggleAudio() },
        onSeek = { viewModel.seekAudio(it) },
        modifier = modifier
    )
}

@Composable
private fun CompactAudioPlayer(
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val playInteraction = remember { MutableInteractionSource() }
    val playScale = remember { Animatable(1f) }
    LaunchedEffect(playInteraction) {
        observeBouncyPress(playInteraction, playScale, pressedScale = 0.90f)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = playScale.value
                        scaleY = playScale.value
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = null,
                        onClick = onTogglePlay
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.result_cd_play_pause),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Box(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                ExpressiveAudioBar(
                    progress = progress,
                    onSeek = onSeek,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ============================================================
// RAW TRANSCRIPT VIEW (extraído a composable)
// ============================================================

@Composable
private fun RawTranscriptView(
    note: com.obinot.app.data.NoteEntity,
    hasPhoneTranscription: Boolean,
    selectedFont: FontFamily,
    rawTextScrollState: androidx.compose.foundation.ScrollState,
    topPadding: androidx.compose.ui.unit.Dp = 0.dp,
    temporaryHighlight: String,
    onReanalyze: () -> Unit,
    onRawTextLayout: (androidx.compose.ui.text.TextLayoutResult) -> Unit,
    onRawTextBounds: (Rect) -> Unit,
    onHighlightClick: (String, String, Int, Int, Int) -> Unit
) {
    val savedRawHighlights = remember(note.highlightsInfo) {
        val list = mutableListOf<Triple<String, Int, Int>>()
        val json = note.highlightsInfo
        if (!json.isNullOrBlank() && json != "[]") {
            try {
                val array = org.json.JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    if (obj.optInt("line", -1) == -1 && obj.optInt("start", -1) >= 0) {
                        list.add(Triple(obj.getString("text"), obj.getInt("start"), obj.getInt("end")))
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        list
    }
    val rawHighlightNotesByKey = remember(note.highlightsInfo) {
        val map = mutableMapOf<String, String>()
        val json = note.highlightsInfo
        if (!json.isNullOrBlank() && json != "[]") {
            try {
                val array = org.json.JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val isRaw = obj.optInt("line", -1) == -1
                    if (!isRaw) continue
                    val start = obj.optInt("start", -1)
                    val key = if (start >= 0) "${obj.getInt("start")}:${obj.getInt("end")}" else "legacy:${obj.getString("text")}"
                    map[key] = obj.getString("note")
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        map
    }
    val legacyRawHighlights = remember(note.highlightsInfo) {
        val map = mutableMapOf<String, String>()
        val json = note.highlightsInfo
        if (!json.isNullOrBlank() && json != "[]") {
            try {
                val array = org.json.JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    if (obj.optInt("line", -1) == -1 && obj.optInt("start", -1) < 0) {
                        map[obj.getString("text")] = obj.getString("note")
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
        map
    }
    val rawSavedHighlightColor = MaterialTheme.colorScheme.tertiaryContainer
    val rawSavedHighlightTextColor = MaterialTheme.colorScheme.onTertiaryContainer
    val rawTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)

    val displayRawText = remember(note.rawText) {
        if (note.rawText.startsWith(AudioRecorderManager.PHONE_TRANSCRIPTION_MARKER)) {
            note.rawText
                .removePrefix(AudioRecorderManager.PHONE_TRANSCRIPTION_MARKER)
                .trimStart('\n', ' ')
        } else {
            note.rawText
        }
    }
    val rawAnnotatedString = remember(displayRawText, savedRawHighlights, legacyRawHighlights, temporaryHighlight, rawSavedHighlightColor, rawSavedHighlightTextColor, rawTextColor) {
        buildHighlightedString(
            prefix = "Raw Transcript:\n\n",
            text = displayRawText,
            query = temporaryHighlight,
            savedHighlights = savedRawHighlights,
            legacyHighlights = legacyRawHighlights,
            highlightColor = Color.Yellow.copy(alpha = 0.5f),
            savedHighlightColor = rawSavedHighlightColor,
            savedHighlightTextColor = rawSavedHighlightTextColor,
            textColor = rawTextColor
        )
    }

    var localLayoutResult by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rawTextScrollState)
    ) {
        Spacer(modifier = Modifier.height(topPadding))
        if (hasPhoneTranscription) {
            PhoneTranscriptionBanner(onReanalyze = onReanalyze)
            Spacer(modifier = Modifier.height(12.dp))
        }
        SelectionContainer {
            Text(
                text = rawAnnotatedString,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = selectedFont),
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        onRawTextBounds(coordinates.boundsInWindow())
                    }
                    .pointerInput(rawAnnotatedString) {
                        detectTapGestures { pos ->
                            localLayoutResult?.let { layoutResult ->
                                val offset = layoutResult.getOffsetForPosition(pos)
                                rawAnnotatedString.getStringAnnotations(tag = "SAVED_HIGHLIGHT", start = offset, end = offset)
                                    .firstOrNull()?.let { annotation ->
                                        val parts = annotation.item.split("@@KEY@@")
                                        val displayWord = parts.getOrElse(0) { "" }
                                        val key = parts.getOrNull(1) ?: "legacy:$displayWord"
                                        val noteText = rawHighlightNotesByKey[key] ?: ""
                                        if (key.startsWith("legacy:")) {
                                            onHighlightClick(displayWord, noteText, -1, -1, -1)
                                        } else {
                                            val (s, e) = key.split(":").map { it.toInt() }
                                            onHighlightClick(displayWord, noteText, -1, s, e)
                                        }
                                    }
                            }
                        }
                    },
                onTextLayout = {
                    localLayoutResult = it
                    onRawTextLayout(it)
                }
            )
        }
    }
}

// ============================================================
// SIDE PANEL — Card con header
// ============================================================

/**
 * Card de sección del side panel. Mismo lenguaje visual que las cards de
 * Settings: ícono en círculo primaryContainer + título, después contenido.
 */
@Composable
private fun SidePanelCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            content()
        }
    }
}

// ============================================================
// HELPERS LEGACY (mantenidos)
// ============================================================

@Composable
private fun PanelSectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SectionSpacer() {
    Spacer(modifier = Modifier.height(20.dp))
    HorizontalDivider(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
        modifier = Modifier.padding(horizontal = 4.dp)
    )
    Spacer(modifier = Modifier.height(20.dp))
}

@Composable
private fun PhoneTranscriptionBanner(
    onReanalyze: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.result_phone_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Text(
                text = stringResource(R.string.result_phone_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
            )
            BouncyButton(
                onClick = onReanalyze,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.result_phone_banner_button), fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun buildHighlightedString(
    prefix: String = "",
    text: String,
    query: String,
    savedHighlights: List<Triple<String, Int, Int>> = emptyList(),
    legacyHighlights: Map<String, String> = emptyMap(),
    highlightColor: Color,
    savedHighlightColor: Color = highlightColor,
    savedHighlightTextColor: Color = Color.Black,
    textColor: Color
) = buildAnnotatedString {
    withStyle(SpanStyle(color = textColor)) { append(prefix) }
    withStyle(SpanStyle(color = textColor)) { append(text) }

    val fullLength = prefix.length + text.length

    savedHighlights.forEach { (word, start, end) ->
        val localStart = start + prefix.length
        val localEnd = end + prefix.length
        if (localStart in 0 until fullLength && localEnd in (localStart + 1)..fullLength) {
            addStyle(
                style = SpanStyle(background = savedHighlightColor, color = savedHighlightTextColor, fontWeight = FontWeight.SemiBold),
                start = localStart,
                end = localEnd
            )
            addStringAnnotation(
                tag = "SAVED_HIGHLIGHT",
                annotation = "$word@@KEY@@$start:$end",
                start = localStart,
                end = localEnd
            )
        }
    }

    val fullLower = (prefix + text).lowercase()
    legacyHighlights.keys.forEach { word ->
        val wordLower = word.lowercase()
        if (wordLower.isBlank()) return@forEach
        var idx = fullLower.indexOf(wordLower)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(background = savedHighlightColor, color = savedHighlightTextColor, fontWeight = FontWeight.SemiBold),
                start = idx,
                end = idx + wordLower.length
            )
            addStringAnnotation(
                tag = "SAVED_HIGHLIGHT",
                annotation = "$word@@KEY@@legacy:$word",
                start = idx,
                end = idx + wordLower.length
            )
            idx = fullLower.indexOf(wordLower, idx + 1)
        }
    }

    if (query.isNotBlank()) {
        val queryLower = query.lowercase()
        var idx = fullLower.indexOf(queryLower)
        while (idx >= 0) {
            addStyle(
                style = SpanStyle(background = highlightColor, color = Color.Black),
                start = idx,
                end = idx + queryLower.length
            )
            idx = fullLower.indexOf(queryLower, idx + 1)
        }
    }
}

@Composable
private fun AiThinkingAnimation(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "ai_thinking")
    val heights = List(4) { index ->
        infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 400, delayMillis = index * 100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "height_$index"
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(32.dp)
    ) {
        heights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight(height.value)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ChatOptionsButton(
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale = remember { Animatable(1f) }

    LaunchedEffect(interactionSource) {
        observeBouncyPress(interactionSource, scale, pressedScale = 0.88f)
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongPress() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.result_cd_options),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ExpressiveAudioBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var barWidthPx by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onGloballyPositioned { coords ->
                barWidthPx = coords.size.width
            }
            .pointerInput(barWidthPx) {
                detectTapGestures { offset ->
                    if (barWidthPx > 0) {
                        val fraction = (offset.x / barWidthPx).coerceIn(0f, 1f)
                        onSeek(fraction)
                    }
                }
            }
            .pointerInput(barWidthPx) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (barWidthPx > 0) {
                            onSeek((offset.x / barWidthPx).coerceIn(0f, 1f))
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (barWidthPx > 0) {
                            onSeek((change.position.x / barWidthPx).coerceIn(0f, 1f))
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        LinearWavyProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            color = tint,
            trackColor = tint.copy(alpha = 0.20f),
            amplitude = { with(density) { 2.dp.toPx() } },
            wavelength = 28.dp
        )
    }
}