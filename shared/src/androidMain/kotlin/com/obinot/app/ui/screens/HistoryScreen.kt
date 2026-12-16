package com.obinot.app.ui.screens

import com.obinot.app.ui.components.FrostedModalBottomSheet
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obinot.core.R
import com.obinot.app.data.LabelEntity
import com.obinot.app.data.NoteEntity
import com.obinot.app.ui.components.BouncyButton
import com.obinot.app.ui.components.BouncyIconButton
import com.obinot.app.ui.components.BouncyOutlinedButton
import com.obinot.app.ui.components.BouncyToggleButton
import com.obinot.app.ui.components.MarkdownText
import com.obinot.app.ui.components.bouncyClickable
import com.obinot.app.ui.components.observeBouncyPress
import com.obinot.app.ui.theme.isDynamicLabelColor
import com.obinot.app.ui.theme.resolveLabelColors
import com.obinot.app.ui.theme.resolveLabelDotColor
import com.obinot.app.utils.ImportExportHelper
import com.obinot.app.viewmodel.HistoryViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Stable
class MagneticSwipeState {
    var activeId by mutableStateOf<Int?>(null)
    var dragX by mutableFloatStateOf(0f)
    var isDismissing by mutableStateOf(false)

    /**
     * Columnas actuales del grid que contiene las cards.
     * 1 = lista simple (portrait, vista lista).
     * 2+ = grid (multi-columna).
     *
     * Lo usa DismissibleNoteCard para decidir el ripple de vecinos:
     *   - 1 columna: ripple sobre todos los vecinos verticales.
     *   - 2+ columnas: solo el vecino inmediato en la MISMA columna.
     *     Los vecinos de la misma fila (columnas adyacentes) NO se mueven,
     *     para evitar overlap horizontal.
     */
    var columnCount by mutableIntStateOf(1)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    animatedVisibilityScope: AnimatedVisibilityScope,
    sharedTransitionScope: SharedTransitionScope,
    onNoteClick: (Int) -> Unit,
    onTrashClick: () -> Unit,
    onImportFile: suspend (Uri) -> Int?,
    useNativePicker: Boolean = false
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val notes by viewModel.filteredNotes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val latestRelease by viewModel.latestRelease.collectAsState()
    val labelColors by viewModel.labelColors.collectAsState()

    val uniqueLabels by viewModel.uniqueLabels.collectAsState()
    val selectedLabels by viewModel.selectedLabels.collectAsState()
    val isMultiSelectLabelMode by viewModel.isMultiSelectLabelMode.collectAsState()
    val sortMode by viewModel.sortMode.collectAsState()

    var selectionMode by remember { mutableStateOf(false) }
    var selectedNotes by remember { mutableStateOf(setOf<Int>()) }
    var showSelectionMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showNewLabelDialog by remember { mutableStateOf(false) }
    var newLabelInput by remember { mutableStateOf("") }
    var newLabelColor by remember { mutableStateOf(LabelEntity.DEFAULT_COLOR) }

    var labelBeingManaged by remember { mutableStateOf<String?>(null) }
    var renameLabelInput by remember { mutableStateOf("") }
    var renameLabelColor by remember { mutableStateOf(LabelEntity.DEFAULT_COLOR) }
    var showDeleteMultipleLabelsDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    var isSearchFocused by remember { mutableStateOf(false) }

    val sharedPreferences = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }
    var isGridView by remember { mutableStateOf(sharedPreferences.getBoolean("is_grid_view", true)) }

    val focusManager = LocalFocusManager.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val notesById = remember(notes) { notes.associateBy { it.id } }
    val isAllPinned = remember(selectedNotes, notesById) {
        selectedNotes.isNotEmpty() && selectedNotes.all { notesById[it]?.isPinned == true }
    }

    val pinnedNotes = remember(notes) { notes.filter { it.isPinned } }
    val unpinnedNotes = remember(notes) { notes.filter { !it.isPinned } }

    val gridState = rememberLazyStaggeredGridState()
    val isFabExpanded by remember { derivedStateOf { gridState.firstVisibleItemIndex == 0 } }

    val swipeState = remember { MagneticSwipeState() }
    val orderedNoteIds = remember(pinnedNotes, unpinnedNotes) {
        pinnedNotes.map { it.id } + unpinnedNotes.map { it.id }
    }

    // Número real de columnas del grid. Se computa acá (en vez de in-line
    // en el LazyVerticalStaggeredGrid) porque también lo consume
    // swipeState.columnCount para el ripple de vecinos.
    val gridColumnCount = when {
        !isGridView -> if (isLandscape) 2 else 1
        isLandscape -> 3
        else -> 2
    }

    LaunchedEffect(gridColumnCount) {
        swipeState.columnCount = gridColumnCount
    }

    val sortOptions = remember {
        listOf(
            Icons.Default.AccessTime to R.string.sort_newest,
            Icons.Default.History to R.string.sort_oldest,
            Icons.AutoMirrored.Filled.Sort to R.string.history_sort_alpha
        )
    }

    val currentVersion = remember {
        try { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0" }
        catch (e: Exception) { "1.0.0" }
    }

    val isTransitioning = animatedVisibilityScope.transition.currentState != animatedVisibilityScope.transition.targetState

    LaunchedEffect(Unit) {
        viewModel.checkForAppUpdate(currentVersion)
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(context.getString(R.string.snackbar_importing))
                val newId = onImportFile(it)
                if (newId != null) {
                    onNoteClick(newId)
                } else {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_import_failed))
                }
            }
        }
    }

    var showNativePickerSheet by remember { mutableStateOf(false) }

    fun launchImportPicker() {
        if (useNativePicker) {
            showNativePickerSheet = true
        } else {
            importLauncher.launch(arrayOf("*/*"))
        }
    }

    var isDragHovering by remember { mutableStateOf(false) }

    val dragAndDropCallback = remember(context, coroutineScope, snackbarHostState, onImportFile) {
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

                val uris = mutableListOf<Uri>()
                val clipData = androidEvent.clipData
                if (clipData != null) {
                    for (i in 0 until clipData.itemCount) {
                        clipData.getItemAt(i).uri?.let { uris.add(it) }
                    }
                }

                if (uris.isEmpty()) {
                    permission?.release()
                    return false
                }

                var firstImportedId: Int? = null
                var successCount = 0
                var failCount = 0
                coroutineScope.launch {
                    for (uri in uris) {
                        val newId = onImportFile(uri)
                        if (newId != null) {
                            successCount++
                            if (firstImportedId == null) firstImportedId = newId
                        } else {
                            failCount++
                        }
                    }
                    permission?.release()
                    val msg = when {
                        failCount == 0 && successCount > 1 -> context.getString(R.string.record_imported_multiple, successCount)
                        failCount == 0 -> context.getString(R.string.record_imported_success)
                        successCount == 0 -> context.getString(R.string.record_imported_none)
                        else -> context.getString(R.string.record_imported_partial, successCount, failCount)
                    }
                    snackbarHostState.showSnackbar(msg)
                    if (firstImportedId != null && uris.size == 1) {
                        onNoteClick(firstImportedId)
                    }
                }
                return true
            }
        }
    }

    BackHandler(enabled = isSearchFocused || searchQuery.isNotEmpty() || selectionMode || drawerState.isOpen) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else if (selectionMode) {
            selectionMode = false; selectedNotes = emptySet()
        } else if (isSearchFocused) {
            focusManager.clearFocus()
        } else {
            viewModel.updateSearchQuery("")
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isTransitioning,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(300.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(bottom = com.obinot.app.ui.components.LocalBottomBarInset.current)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(24.dp))

                    // ---------- Drawer header ----------
                    Text(
                        text = stringResource(R.string.history_drawer_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                    Text(
                        text = stringResource(R.string.history_drawer_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )

                    Spacer(Modifier.height(20.dp))

                    // ---------- Sort ----------
                    DrawerSectionHeader(
                        icon = Icons.AutoMirrored.Filled.Sort,
                        title = stringResource(R.string.history_sort_by)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        sortOptions.forEachIndexed { index, (icon, descriptionRes) ->
                            BouncyToggleButton(
                                checked = sortMode == index,
                                onCheckedChange = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.setSortMode(index)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = stringResource(descriptionRes),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(12.dp))

                    // ---------- Labels ----------
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Label,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.history_labels_header),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isMultiSelectLabelMode && selectedLabels.isNotEmpty()) {
                            BouncyIconButton(
                                onClick = { showDeleteMultipleLabelsDialog = true },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.history_labels_delete_cd),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        BouncyIconButton(
                            onClick = { viewModel.setMultiSelectLabelMode(!isMultiSelectLabelMode) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Checklist,
                                contentDescription = stringResource(R.string.history_labels_multiselect_cd),
                                tint = if (isMultiSelectLabelMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // All notes item
                    LabelDrawerItem(
                        text = stringResource(R.string.history_all_notes),
                        leadingContent = {
                            Icon(
                                Icons.Default.History,
                                contentDescription = null,
                                tint = if (selectedLabels.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        isSelected = selectedLabels.isEmpty(),
                        onClick = {
                            viewModel.clearLabelFilter()
                            if (!isMultiSelectLabelMode) coroutineScope.launch { drawerState.close() }
                        }
                    )

                    uniqueLabels.forEach { label ->
                        val isLabelSelected = label in selectedLabels
                        val assignedHex = labelColors[label]
                        val dotColor = resolveLabelDotColor(assignedHex)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isLabelSelected) MaterialTheme.colorScheme.secondaryContainer
                                    else Color.Transparent
                                )
                                .combinedClickable(
                                    onClick = {
                                        viewModel.toggleLabelFilter(label)
                                        if (!isMultiSelectLabelMode) coroutineScope.launch { drawerState.close() }
                                    },
                                    onLongClick = {
                                        labelBeingManaged = label
                                        renameLabelInput = label
                                        renameLabelColor = assignedHex ?: LabelEntity.DEFAULT_COLOR
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            if (isMultiSelectLabelMode) {
                                Checkbox(
                                    checked = isLabelSelected,
                                    onCheckedChange = { viewModel.toggleLabelFilter(label) }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                label,
                                color = if (isLabelSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (!isMultiSelectLabelMode) {
                                BouncyIconButton(
                                    onClick = {
                                        labelBeingManaged = label
                                        renameLabelInput = label
                                        renameLabelColor = assignedHex ?: LabelEntity.DEFAULT_COLOR
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.history_label_edit_cd),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Create label item
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .bouncyClickable(pressedScale = 0.97f) {
                                newLabelInput = ""
                                newLabelColor = LabelEntity.DEFAULT_COLOR
                                showNewLabelDialog = true
                                coroutineScope.launch { drawerState.close() }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(R.string.history_create_label),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(12.dp))

                    // ---------- Trash ----------
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 2.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .bouncyClickable(pressedScale = 0.97f) {
                                coroutineScope.launch { drawerState.close() }
                                onTrashClick()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(R.string.trash_title),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            snackbarHost = {
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.padding(bottom = com.obinot.app.ui.components.LocalBottomBarInset.current)
    )
},
            topBar = {
                if (selectionMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.displayCutout)
                    ) {
                        TopAppBar(
                            title = {
                                Text(
                                    stringResource(R.string.history_selected_count, selectedNotes.size),
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            navigationIcon = {
                                BouncyIconButton(onClick = { selectionMode = false; selectedNotes = emptySet() }) {
                                    Icon(Icons.Default.Close, stringResource(R.string.common_cancel))
                                }
                            },
                            actions = {
                                BouncyIconButton(onClick = { showSelectionMenu = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.common_options_cd))
                                }

                                SelectionDropdownMenu(
                                    expanded = showSelectionMenu,
                                    onDismissRequest = { showSelectionMenu = false },
                                    isAllPinned = isAllPinned,
                                    selectedCount = selectedNotes.size,
                                    onSelectAll = {
                                        selectedNotes = notes.map { it.id }.toSet()
                                        showSelectionMenu = false
                                    },
                                    onTogglePin = {
                                        viewModel.togglePinMultiple(selectedNotes, !isAllPinned)
                                        selectionMode = false
                                        selectedNotes = emptySet()
                                        showSelectionMenu = false
                                    },
                                    onClone = {
                                        viewModel.cloneMultiple(selectedNotes)
                                        selectionMode = false
                                        selectedNotes = emptySet()
                                        showSelectionMenu = false
                                    },
                                    onShare = {
                                        val noteId = selectedNotes.firstOrNull()
                                        val noteToShare = noteId?.let { id -> notesById[id] }
                                        if (noteToShare != null) {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(context.getString(R.string.snackbar_generating_binot))
                                                val uri = ImportExportHelper.exportNoteToBinot(context, noteToShare, labelColors)
                                                if (uri != null) {
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/zip"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_text_binot, noteToShare.title))
                                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.share_chooser_title)))
                                                } else {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_generate_failed))
                                                }
                                            }
                                        }
                                        selectionMode = false
                                        selectedNotes = emptySet()
                                        showSelectionMenu = false
                                    },
                                    onDelete = {
                                        showDeleteDialog = true
                                        showSelectionMenu = false
                                    }
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                        )
                    }
                } else {
                    with(animatedVisibilityScope) {
                        MorphingSearchBar(
                            query = searchQuery,
                            onQueryChange = { viewModel.updateSearchQuery(it) },
                            isFocused = isSearchFocused,
                            onFocusChange = { isSearchFocused = it },
                            onClearFocus = { focusManager.clearFocus() },
                            onMenuClick = {
                                if (!isTransitioning) {
                                    coroutineScope.launch { drawerState.open() }
                                }
                            },
                            isGridView = isGridView,
                            onToggleViewClick = {
                                isGridView = !isGridView
                                sharedPreferences.edit().putBoolean("is_grid_view", isGridView).apply()
                            },
                            modifier = Modifier.animateEnterExit(
                                enter = scaleIn(initialScale = 0.9f, animationSpec = tween(300)) + fadeIn(tween(300)),
                                exit = scaleOut(targetScale = 0.9f, animationSpec = tween(300)) + fadeOut(tween(300))
                            )
                        )
                    }
                }
            },
            floatingActionButton = {
                if (!selectionMode) {
                    with(sharedTransitionScope) {
                        val corner by animateDpAsState(
                            targetValue = if (isFabExpanded) 28.dp else 16.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "fabCorner"
                        )
                        val fabInteractionSource = remember { MutableInteractionSource() }
                        val fabScale = remember { Animatable(1f) }
                        LaunchedEffect(fabInteractionSource) {
                            observeBouncyPress(fabInteractionSource, fabScale, pressedScale = 0.92f)
                        }

                        FloatingActionButton(
                            onClick = { launchImportPicker() },
                            shape = RoundedCornerShape(corner),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp,
                                focusedElevation = 0.dp,
                                hoveredElevation = 0.dp
                            ),
                            interactionSource = fabInteractionSource,
                            modifier = Modifier
                                .padding(bottom = com.obinot.app.ui.components.LocalBottomBarInset.current)
                                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = 1f)
                                .alpha(if (animatedVisibilityScope.transition.targetState == EnterExitState.Visible) 1f else 0f)
                                .graphicsLayer {
                                    scaleX = fabScale.value
                                    scaleY = fabScale.value
                                }
                                .then(
                                    with(animatedVisibilityScope) {
                                        Modifier.animateEnterExit(
                                            enter = scaleIn(
                                                initialScale = 0f,
                                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
                                            ),
                                            exit = scaleOut(targetScale = 0f, animationSpec = tween(300))
                                        )
                                    }
                                )
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    alignment = Alignment.Center
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (isFabExpanded) 20.dp else 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Audiotrack, contentDescription = stringResource(R.string.history_fab_import))
                                AnimatedVisibility(
                                    visible = isFabExpanded,
                                    enter = expandHorizontally(expandFrom = Alignment.Start, animationSpec = spring()) + fadeIn(animationSpec = spring()),
                                    exit = shrinkHorizontally(shrinkTowards = Alignment.Start, animationSpec = spring()) + fadeOut(animationSpec = spring())
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(stringResource(R.string.history_fab_import), style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .dragAndDropTarget(
                        shouldStartDragAndDrop = { event ->
                            val types = event.mimeTypes()
                            types.isEmpty() ||
                            types.any { mimeType ->
                                mimeType.startsWith("audio/") ||
                                mimeType == "application/zip" ||
                                mimeType == "application/octet-stream" ||
                                mimeType.startsWith("application/") ||
                                mimeType == "*/*"
                            }
                        },
                        target = dragAndDropCallback
                    )
            ) {
                val isFiltered = searchQuery.isNotEmpty() || selectedLabels.isNotEmpty()

                if (notes.isEmpty()) {
                    if (isFiltered) {
                        HistoryEmptyState(
                            icon = Icons.Default.Search,
                            title = stringResource(R.string.history_no_results_title),
                            subtitle = stringResource(R.string.history_no_results_subtitle),
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        HistoryEmptyState(
                            icon = Icons.Default.Audiotrack,
                            title = stringResource(R.string.history_empty_title),
                            subtitle = stringResource(R.string.history_empty_subtitle),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Chip de filtro activo (solo si hay search o labels).
                        if (isFiltered) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                val resultCount = notes.size
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = context.resources.getQuantityString(
                                                R.plurals.history_results_count,
                                                resultCount,
                                                resultCount
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        with(animatedVisibilityScope) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(gridColumnCount),
                                state = gridState,
                                contentPadding = PaddingValues(bottom = com.obinot.app.ui.components.LocalBottomBarInset.current + 88.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                                    .animateEnterExit(
                                        enter = slideInVertically(initialOffsetY = { 100 }, animationSpec = tween(300)) + fadeIn(tween(300)),
                                        exit = slideOutVertically(targetOffsetY = { 100 }, animationSpec = tween(300)) + fadeOut(tween(300))
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalItemSpacing = 8.dp
                            ) {
                                if (pinnedNotes.isNotEmpty()) {
                                    item(span = StaggeredGridItemSpan.FullLine) {
                                        HistorySectionChip(
                                            icon = Icons.Default.PushPin,
                                            title = stringResource(R.string.history_section_pinned),
                                            count = pinnedNotes.size,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    staggeredItems(pinnedNotes, key = { it.id }) { note ->
                                        DismissibleNoteCard(
                                            note = note,
                                            modifier = Modifier.animateItem(),
                                            isSelected = selectedNotes.contains(note.id),
                                            selectedLabels = selectedLabels,
                                            labelColors = labelColors,
                                            selectionMode = selectionMode,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            viewModel = viewModel,
                                            parentScope = coroutineScope,
                                            snackbarHostState = snackbarHostState,
                                            swipeState = swipeState,
                                            orderedNoteIds = orderedNoteIds,
                                            onSelect = {
                                                if (selectionMode) {
                                                    selectedNotes = if (selectedNotes.contains(note.id)) selectedNotes - note.id else selectedNotes + note.id
                                                    if (selectedNotes.isEmpty()) selectionMode = false
                                                } else { onNoteClick(note.id) }
                                            },
                                            onLongSelect = { if (!selectionMode) { selectionMode = true; selectedNotes = setOf(note.id) } }
                                        )
                                    }
                                }

                                if (unpinnedNotes.isNotEmpty()) {
                                    item(span = StaggeredGridItemSpan.FullLine) {
                                        HistorySectionChip(
                                            icon = Icons.Default.History,
                                            title = stringResource(R.string.history_section_collection),
                                            count = unpinnedNotes.size,
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    staggeredItems(unpinnedNotes, key = { it.id }) { note ->
                                        DismissibleNoteCard(
                                            note = note,
                                            modifier = Modifier.animateItem(),
                                            isSelected = selectedNotes.contains(note.id),
                                            selectedLabels = selectedLabels,
                                            labelColors = labelColors,
                                            selectionMode = selectionMode,
                                            sharedTransitionScope = sharedTransitionScope,
                                            animatedVisibilityScope = animatedVisibilityScope,
                                            viewModel = viewModel,
                                            parentScope = coroutineScope,
                                            snackbarHostState = snackbarHostState,
                                            swipeState = swipeState,
                                            orderedNoteIds = orderedNoteIds,
                                            onSelect = {
                                                if (selectionMode) {
                                                    selectedNotes = if (selectedNotes.contains(note.id)) selectedNotes - note.id else selectedNotes + note.id
                                                    if (selectedNotes.isEmpty()) selectionMode = false
                                                } else { onNoteClick(note.id) }
                                            },
                                            onLongSelect = { if (!selectionMode) { selectionMode = true; selectedNotes = setOf(note.id) } }
                                        )
                                    }
                                }
                                item(span = StaggeredGridItemSpan.FullLine) { Spacer(modifier = Modifier.height(100.dp)) }
                            }
                        }
                    }
                }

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
                                .background(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .border(
                                    width = 3.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(20.dp)
                                )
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
                                stringResource(R.string.history_drop_to_import),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                stringResource(R.string.history_drop_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNativePickerSheet) {
        com.obinot.app.ui.components.ObinotFilePickerSheet(
            onDismiss = { showNativePickerSheet = false },
            onFileSelected = { uri ->
                showNativePickerSheet = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_importing))
                    val newId = onImportFile(uri)
                    if (newId != null) {
                        onNoteClick(newId)
                    } else {
                        snackbarHostState.showSnackbar(context.getString(R.string.snackbar_import_failed))
                    }
                }
            }
        )
    }

    if (showNewLabelDialog) {
        AlertDialog(
            onDismissRequest = { showNewLabelDialog = false },
            title = { Text(stringResource(R.string.history_create_label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = newLabelInput,
                        onValueChange = { newLabelInput = it },
                        label = { Text(stringResource(R.string.history_label_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(stringResource(R.string.history_label_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LabelColorPicker(
                        selectedHex = newLabelColor,
                        onSelect = { newLabelColor = it }
                    )
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        if (newLabelInput.isNotBlank()) {
                            viewModel.createIndependentLabel(newLabelInput.trim(), newLabelColor)
                            showNewLabelDialog = false
                            newLabelInput = ""
                            newLabelColor = LabelEntity.DEFAULT_COLOR
                        }
                    }
                ) { Text(stringResource(R.string.history_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewLabelDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    if (labelBeingManaged != null) {
        AlertDialog(
            onDismissRequest = { labelBeingManaged = null },
            title = { Text(stringResource(R.string.history_edit_label)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = renameLabelInput,
                        onValueChange = { renameLabelInput = it },
                        label = { Text(stringResource(R.string.history_label_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(stringResource(R.string.history_label_color), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    LabelColorPicker(
                        selectedHex = renameLabelColor,
                        onSelect = { renameLabelColor = it }
                    )
                    TextButton(
                        onClick = {
                            labelBeingManaged?.let { viewModel.deleteLabel(it) }
                            labelBeingManaged = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.history_delete_label))
                    }
                }
            },
            confirmButton = {
                BouncyButton(
                    onClick = {
                        val oldLabel = labelBeingManaged
                        if (oldLabel != null) {
                            if (renameLabelInput.isNotBlank() && renameLabelInput.trim() != oldLabel) {
                                viewModel.renameLabel(oldLabel, renameLabelInput.trim())
                                viewModel.setLabelColor(renameLabelInput.trim(), renameLabelColor)
                            } else {
                                viewModel.setLabelColor(oldLabel, renameLabelColor)
                            }
                        }
                        labelBeingManaged = null
                    }
                ) { Text(stringResource(R.string.history_save)) }
            },
            dismissButton = {
                TextButton(onClick = { labelBeingManaged = null }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }

    if (showDeleteMultipleLabelsDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteMultipleLabelsDialog = false },
            title = { Text(stringResource(R.string.history_delete_labels_title)) },
            text = { Text(stringResource(R.string.history_delete_labels_body, selectedLabels.size)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMultipleLabels(selectedLabels)
                    showDeleteMultipleLabelsDialog = false
                }) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteMultipleLabelsDialog = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.history_delete_notes_title)) },
            text = { Text(stringResource(R.string.history_delete_notes_body, selectedNotes.size)) },
            confirmButton = {
                TextButton(onClick = {
                    val idsToDelete = selectedNotes
                    viewModel.deleteMultiple(idsToDelete)
                    showDeleteDialog = false
                    selectionMode = false
                    selectedNotes = emptySet()
                    coroutineScope.launch {
                        val msg = context.resources.getQuantityString(
                            R.plurals.notes_moved_to_trash,
                            idsToDelete.size,
                            idsToDelete.size
                        )
                        val result = snackbarHostState.showSnackbar(
                            message = msg,
                            actionLabel = context.getString(R.string.common_undo),
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            viewModel.undoDelete()
                        } else {
                            viewModel.clearRecentlyDeleted()
                        }
                    }
                }) { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }

    if (latestRelease != null) {
        val scrollWall = remember {
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available
                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
            }
        }
        val updateScrollState = rememberScrollState()
        val updateSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden }
        )

        FrostedModalBottomSheet(
            // Intentionally non-dismissible: outside taps, back press and drag
            // gestures are ignored. The user closes it explicitly with "Later".
            onDismissRequest = {},
            sheetState = updateSheetState,
            sheetGesturesEnabled = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.84f)
                    .padding(horizontal = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.NewReleases,
                                contentDescription = stringResource(R.string.update_icon_cd),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.update_available_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = latestRelease!!.tag_name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            val releaseDate = remember(latestRelease!!.published_at) {
                                formatReleaseDate(latestRelease!!.published_at)
                            }
                            if (releaseDate != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.update_released_on, releaseDate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    stringResource(R.string.update_changelog_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .nestedScroll(scrollWall)
                ) {
                    MarkdownText(
                        text = latestRelease!!.body?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.update_default_body),
                        scrollState = updateScrollState,
                        highlightsInfo = null,
                        onSavedHighlightClick = { _, _, _, _, _ -> },
                        onResolveSelection = { null },
                        highlightQuery = "",
                        fontFamily = FontFamily.SansSerif,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp, vertical = 16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
                BouncyButton(
                    onClick = {
                        val apkUrl = latestRelease!!.assets?.firstOrNull()?.browser_download_url ?: latestRelease!!.html_url
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)))
                        viewModel.dismissUpdateNotification()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(stringResource(R.string.update_download_button)) }
                Spacer(modifier = Modifier.height(10.dp))
                BouncyOutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(latestRelease!!.html_url)))
                        viewModel.dismissUpdateNotification()
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(stringResource(R.string.update_view_github)) }
                Spacer(modifier = Modifier.height(10.dp))
                BouncyOutlinedButton(
                    onClick = { viewModel.dismissUpdateNotification() },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(stringResource(R.string.update_later)) }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/** Formats GitHub's ISO-8601 `published_at` into a short local date, or null if unavailable. */
private fun formatReleaseDate(isoDate: String?): String? {
    if (isoDate.isNullOrBlank()) return null
    return try {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }
        val parsed = parser.parse(isoDate) ?: return null
        java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(parsed)
    } catch (_: Exception) {
        isoDate.take(10).takeIf { it.isNotBlank() }
    }
}

// ============================================================
// Helper composables
// ============================================================

/**
 * Header de sección del drawer: ícono circular + título.
 */
@Composable
private fun DrawerSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Item de label en el drawer (All Notes y labels). Con dot + edit icon.
 */
@Composable
private fun LabelDrawerItem(
    text: String,
    leadingContent: @Composable () -> Unit,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            )
            .bouncyClickable(pressedScale = 0.97f) { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        leadingContent()
        Spacer(Modifier.width(12.dp))
        Text(
            text,
            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Chip de header de sección del grid (Pinned / Collection).
 */
@Composable
private fun HistorySectionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
    containerColor: Color,
    contentColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, top = 8.dp, bottom = 4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.7f)
                )
            }
        }
    }
}

/**
 * Empty state del History: ícono circular grande + título + subtítulo.
 * Consistente con el empty state del TrashScreen.
 */
@Composable
private fun HistoryEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(96.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ============================================================
// Selection dropdown
// ============================================================

@Composable
private fun SelectionDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    isAllPinned: Boolean,
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onTogglePin: () -> Unit,
    onClone: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.select_all)) },
            leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
            onClick = onSelectAll
        )
        DropdownMenuItem(
            text = { Text(if (isAllPinned) stringResource(R.string.unpin) else stringResource(R.string.pin)) },
            leadingIcon = { Icon(Icons.Default.PushPin, contentDescription = null) },
            onClick = onTogglePin
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.clone)) },
            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
            onClick = onClone
        )
        if (selectedCount == 1) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share)) },
                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                onClick = onShare
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error) },
            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            onClick = onDelete
        )
    }
}

// ============================================================
// Label color picker
// ============================================================

@Composable
private fun LabelColorPicker(
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        items(LabelEntity.FULL_PALETTE) { hex ->
            val dynamic = isDynamicLabelColor(hex)
            val color = if (dynamic) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                try { Color(AndroidColor.parseColor(hex)) } catch (e: Exception) { Color.Gray }
            }
            val isSelected = if (dynamic) isDynamicLabelColor(selectedHex)
                             else selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(
                        width = if (isSelected) 3.dp else 0.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = stringResource(R.string.common_selected_cd),
                        tint = if (color.luminance() > 0.5f) Color(0xFF1A1A1A) else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ============================================================
// Dismissible note card (con fix multi-columna)
// ============================================================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun DismissibleNoteCard(
    note: NoteEntity,
    modifier: Modifier = Modifier,
    isSelected: Boolean,
    selectedLabels: Set<String>,
    labelColors: Map<String, String>,
    selectionMode: Boolean,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: HistoryViewModel,
    parentScope: CoroutineScope,
    snackbarHostState: SnackbarHostState,
    swipeState: MagneticSwipeState,
    orderedNoteIds: List<Int>,
    onSelect: () -> Unit,
    onLongSelect: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val maxOffsetPx = with(density) { 300.dp.toPx() }
    val thresholdPx = with(density) { 130.dp.toPx() }

    var localOffsetX by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    val isActive = swipeState.activeId == note.id

    val myIndex = remember(orderedNoteIds, note.id) { orderedNoteIds.indexOf(note.id) }
    val activeIndex = remember(orderedNoteIds, swipeState.activeId) {
        swipeState.activeId?.let { orderedNoteIds.indexOf(it) } ?: -1
    }
    val distance = if (myIndex == -1 || activeIndex == -1) 0 else abs(myIndex - activeIndex)
    val columnCount = swipeState.columnCount.coerceAtLeast(1)

    val neighborFactor = when {
        isActive -> 1f
        distance == 0 -> 0f
        columnCount == 1 -> {
            // Vista lista (1 columna): ripple exponencial sobre vecinos
            // verticales. Comportamiento original, funciona perfecto.
            (1f / (distance.toFloat() * distance.toFloat())) * 0.30f
        }
        else -> {
            // Vista grid (multi-columna): solo el vecino inmediato en la
            // MISMA columna. Los vecinos de la misma fila NO se mueven,
            // porque el ripple horizontal causaba overlap entre cards.
            val myColumn = myIndex % columnCount
            val activeColumn = activeIndex % columnCount
            val sameColumn = myColumn == activeColumn
            val rowDistance = distance / columnCount
            if (sameColumn && rowDistance == 1) 0.20f else 0f
        }
    }

    val neighborTarget = swipeState.dragX * neighborFactor
    val animatedNeighborOffset by androidx.compose.animation.core.animateFloatAsState(
        targetValue = neighborTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "neighborOffset"
    )

    val displayOffset = if (isActive) localOffsetX else animatedNeighborOffset

    val dragProgress = (abs(displayOffset) / thresholdPx).coerceIn(0f, 1f)
    val deleteColor by animateColorAsState(
        targetValue = if (dragProgress > 0f && isActive)
            MaterialTheme.colorScheme.errorContainer.copy(alpha = dragProgress)
        else Color.Transparent,
        label = "deleteColor"
    )
    val iconScale = 0.75f + 0.4f * dragProgress
    val iconAlpha = (dragProgress * 1.7f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .matchParentSize()
                .background(deleteColor, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isActive && dragProgress > 0.03f) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.common_delete),
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                            alpha = iconAlpha
                        }
                )
            }
        }

        with(sharedTransitionScope) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(displayOffset.roundToInt(), 0) }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        enabled = !selectionMode,
                        state = rememberDraggableState { delta ->
                            if (swipeState.activeId != note.id) {
                                swipeState.activeId = note.id
                            }
                            val progress = (abs(localOffsetX) / maxOffsetPx).coerceIn(0f, 1f)
                            val friction = if (progress < 0.35f) {
                                0.78f
                            } else {
                                val t = (progress - 0.35f) / 0.65f
                                0.78f + t * 0.22f
                            }
                            localOffsetX = (localOffsetX + delta * friction)
                                .coerceIn(-maxOffsetPx, maxOffsetPx)
                            swipeState.dragX = localOffsetX
                        },
                        onDragStopped = { velocity ->
                            val currentOffset = localOffsetX
                            val shouldDismiss = abs(currentOffset) > thresholdPx || abs(velocity) > 1200f
                            if (shouldDismiss) {
                                val target = if (currentOffset > 0) maxOffsetPx * 1.6f else -maxOffsetPx * 1.6f
                                scope.launch {
                                    animate(
                                        initialValue = currentOffset,
                                        targetValue = target,
                                        animationSpec = spring(
                                            dampingRatio = 0.70f,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    ) { value, _ ->
                                        localOffsetX = value
                                        swipeState.dragX = value
                                    }

                                    swipeState.activeId = null
                                    swipeState.dragX = 0f

                                    viewModel.deleteMultiple(setOf(note.id))
                                    parentScope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = context.getString(R.string.snackbar_note_moved_to_trash),
                                            actionLabel = context.getString(R.string.common_undo),
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.undoDelete()
                                        } else {
                                            viewModel.clearRecentlyDeleted()
                                        }
                                    }
                                }
                            } else {
                                scope.launch {
                                    animate(
                                        initialValue = currentOffset,
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.30f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ) { value, _ ->
                                        localOffsetX = value
                                        swipeState.dragX = value
                                    }
                                    swipeState.activeId = null
                                    swipeState.dragX = 0f
                                }
                            }
                        }
                    )
            ) {
                NoteCard(
                    note = note,
                    isSelected = isSelected,
                    selectedLabels = selectedLabels,
                    labelColors = labelColors,
                    modifier = Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState("note-${note.id}"),
                        animatedVisibilityScope = animatedVisibilityScope,
                        resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                        boundsTransform = { _, _ -> tween(300) }
                    ),
                    onLongClick = onLongSelect,
                    onClick = onSelect,
                    onLabelClick = { label -> viewModel.toggleLabelFilter(label) }
                )
            }
        }
    }
}

// ============================================================
// Morphing search bar
// ============================================================

@Composable
fun MorphingSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    isFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onClearFocus: () -> Unit,
    onMenuClick: () -> Unit,
    isGridView: Boolean,
    onToggleViewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topInsets = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTopMargin = if (topInsets < 24.dp) 24.dp else topInsets

    val cornerRadius by animateDpAsState(targetValue = if (isFocused) 0.dp else 50.dp, animationSpec = spring(), label = "corner")
    val topMargin by animateDpAsState(targetValue = if (isFocused) 0.dp else safeTopMargin + 8.dp, animationSpec = spring(), label = "tMargin")
    val innerTopPadding by animateDpAsState(targetValue = if (isFocused) safeTopMargin + 16.dp else 12.dp, animationSpec = spring(), label = "innerTopPad")
    val outerHorizontalPadding by animateDpAsState(targetValue = if (isFocused) 0.dp else 8.dp, animationSpec = spring(), label = "outerHPad")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topMargin, bottom = 8.dp)
            .padding(horizontal = outerHorizontalPadding)
    ) {
        AnimatedVisibility(
            visible = !isFocused,
            enter = expandHorizontally(animationSpec = spring()) + fadeIn(animationSpec = spring()),
            exit = shrinkHorizontally(animationSpec = spring()) + fadeOut(animationSpec = spring())
        ) {
            BouncyIconButton(onClick = onMenuClick) {
                Icon(Icons.Default.Menu, stringResource(R.string.history_menu_cd), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(cornerRadius))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(start = 16.dp, end = 16.dp, top = innerTopPadding, bottom = 12.dp)
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Search, stringResource(R.string.common_search), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.history_search_placeholder),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().onFocusChanged { onFocusChange(it.isFocused) }
                    )
                }
                if (isFocused || query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(R.string.history_close_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.clickable { onQueryChange(""); onClearFocus() }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !isFocused,
            enter = expandHorizontally(animationSpec = spring()) + fadeIn(animationSpec = spring()),
            exit = shrinkHorizontally(animationSpec = spring()) + fadeOut(animationSpec = spring())
        ) {
            BouncyIconButton(onClick = onToggleViewClick) {
                Icon(
                    imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                    contentDescription = stringResource(R.string.history_toggle_view_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ============================================================
// Note card (revamped)
// ============================================================

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteCard(
    note: NoteEntity,
    isSelected: Boolean = false,
    selectedLabels: Set<String> = emptySet(),
    labelColors: Map<String, String> = emptyMap(),
    modifier: Modifier = Modifier,
    onLongClick: () -> Unit = {},
    onClick: () -> Unit = {},
    onLabelClick: (String) -> Unit = {}
) {
    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
    val formattedTimestamp = remember(note.timestamp) { formatter.format(Date(note.timestamp)) }
    val parsedLabels = remember(note.label) {
        note.label?.split("|")?.map { it.trim() }?.filter { it.isNotBlank() } ?: emptyList()
    }
    val rawDisplayText = remember(note.summary, note.rawText) {
        if (!note.summary.isNullOrEmpty()) note.summary
        else if (note.rawText.isNotBlank()) note.rawText
        else null
    }

    val interactionSource = remember { MutableInteractionSource() }
    val cardScale = remember { Animatable(1f) }
    LaunchedEffect(interactionSource) {
        observeBouncyPress(interactionSource, cardScale, pressedScale = 0.97f)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale.value
                scaleY = cardScale.value
            }
            .fillMaxWidth()
            .heightIn(max = 280.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Metadata chip: fecha. Con ícono de calendario.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = formattedTimestamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (note.audioPath != null) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Default.Audiotrack,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                if (!note.emoji.isNullOrBlank()) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = note.emoji,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 20.sp,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }

            // Labels: una sola fila con scroll horizontal.
            if (parsedLabels.isNotEmpty()) {
                val labels = parsedLabels
                if (labels.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        labels.forEach { label ->
                            val isLabelActive = label in selectedLabels
                            val assignedHex = labelColors[label]
                            val (chipColor, chipContentColor) = resolveLabelColors(assignedHex, isLabelActive)

                            Box(
                                modifier = Modifier
                                    .background(chipColor, RoundedCornerShape(50))
                                    .clickable { onLabelClick(label) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Label,
                                        contentDescription = null,
                                        tint = chipContentColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = chipContentColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (note.title.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (rawDisplayText != null) {
                Spacer(Modifier.height(6.dp))
                CardMarkdownPreview(
                    text = rawDisplayText,
                    maxLines = 6,
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.history_waiting_ai),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

// ============================================================
// Card markdown preview
// ============================================================

@Composable
fun CardMarkdownPreview(
    text: String,
    maxLines: Int = 7,
    modifier: Modifier = Modifier
) {
    val onSurface = MaterialTheme.colorScheme.onSurface

    val cleaned = remember(text) { cleanMarkdownForPreview(text) }

    val previewLines = remember(cleaned, maxLines) {
        cleaned.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(maxLines)
    }

    val annotated = remember(previewLines, onSurface) {
        buildAnnotatedString {
            previewLines.forEachIndexed { i, line ->
                when {
                    line.startsWith("# ") -> {
                        withStyle(SpanStyle(fontSize = 11.sp, color = onSurface.copy(alpha = 0.85f))) {
                            appendInlineMarkdown(line.removePrefix("# "))
                        }
                    }
                    line.startsWith("## ") -> {
                        withStyle(SpanStyle(fontSize = 11.sp, color = onSurface.copy(alpha = 0.75f))) {
                            appendInlineMarkdown(line.removePrefix("## "))
                        }
                    }
                    line.startsWith("### ") -> {
                        withStyle(SpanStyle(fontSize = 11.sp, color = onSurface.copy(alpha = 0.65f))) {
                            appendInlineMarkdown(line.removePrefix("### "))
                        }
                    }
                    line.startsWith("- ") || line.startsWith("* ") -> {
                        withStyle(SpanStyle(color = onSurface.copy(alpha = 0.7f), fontSize = 11.sp)) {
                            append("• ")
                            appendInlineMarkdown(line.drop(2))
                        }
                    }
                    CARD_ORDERED_LINE_REGEX.matches(line) -> {
                        withStyle(SpanStyle(color = onSurface.copy(alpha = 0.7f), fontSize = 11.sp)) {
                            appendInlineMarkdown(line.replace(NUMBERED_PREFIX_REGEX, ""))
                        }
                    }
                    else -> {
                        withStyle(SpanStyle(color = onSurface.copy(alpha = 0.7f), fontSize = 11.sp)) {
                            appendInlineMarkdown(line)
                        }
                    }
                }
                if (i < previewLines.lastIndex) append("\n")
            }
        }
    }

    Text(
        text = annotated,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        lineHeight = 17.sp,
        modifier = modifier
    )
}

// Regexes hoisteados: antes se creaban en cada recomposición y por cada línea.
private val BINOT_META_STRIP_REGEX = Regex("<!--BINOT_META:.*?-->")
private val MERMAID_BLOCK_STRIP_REGEX = Regex("```mermaid[\\s\\S]*?```", RegexOption.MULTILINE)
private val MATH_BLOCK_STRIP_REGEX = Regex("\\$\\$[\\s\\S]*?\\$\\$", RegexOption.MULTILINE)
private val INLINE_MATH_STRIP_REGEX = Regex("""\$[^$\n]+?\$""")
private val QUOTE_PREFIX_REGEX = Regex("^> ?", RegexOption.MULTILINE)
private val NUMBERED_PREFIX_REGEX = Regex("^\\d+\\. ")
private val CARD_ORDERED_LINE_REGEX = Regex("^\\d+\\. .*")
private val INLINE_MD_PREVIEW_REGEX = Regex("\\*\\*(.*?)\\*\\*|\\*(.*?)\\*|_(.*?)_")

private fun cleanMarkdownForPreview(text: String): String {
    var t = text
    t = t.replace(BINOT_META_STRIP_REGEX, "")
    t = t.replace(MERMAID_BLOCK_STRIP_REGEX, "")
    t = t.replace(MATH_BLOCK_STRIP_REGEX, "")
    t = t.replace(INLINE_MATH_STRIP_REGEX, "")
    t = t.replace(QUOTE_PREFIX_REGEX, "")
    return t.trim()
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.appendInlineMarkdown(text: String) {
    val pattern = INLINE_MD_PREVIEW_REGEX
    var cursor = 0
    for (match in pattern.findAll(text)) {
        if (match.range.first > cursor) append(text.substring(cursor, match.range.first))
        when {
            match.groups[1] != null -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.groups[1]!!.value) }
            match.groups[2] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groups[2]!!.value) }
            match.groups[3] != null -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(match.groups[3]!!.value) }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}