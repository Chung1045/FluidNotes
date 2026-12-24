package com.chung.fluidnotes.views

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.chung.fluidnotes.activity.NoteEditViewActivity
import com.chung.fluidnotes.activity.SettingsActivity
import com.chung.fluidnotes.activity.TrashedNotesActivity
import com.chung.fluidnotes.data.NoteItem
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.OpenNoteState
import com.chung.fluidnotes.utils.ShareIntentHandler
import com.chung.fluidnotes.utils.handleDelete
import com.chung.fluidnotes.utils.handleESCKey
import com.chung.fluidnotes.utils.handleNewNoteShortcut
import com.chung.fluidnotes.utils.isLargeWindow
import com.chung.fluidnotes.utils.rememberLastNonEmpty
import com.chung.fluidnotes.views.components.AppNavDrawer
import com.chung.fluidnotes.views.components.BottomActionBar
import com.chung.fluidnotes.views.components.FrostedFAB
import com.chung.fluidnotes.views.components.GradientTopBar
import com.chung.fluidnotes.views.components.GradientTopBarMode
import com.chung.fluidnotes.views.components.NoteCard
import com.chung.fluidnotes.views.components.NoteCardSkeleton
import com.chung.fluidnotes.views.components.TopScrim
import com.chung.fluidnotes.views.components.dropmenu.CursorGeneralDropMenu
import com.chung.fluidnotes.views.components.gradientTopBarHeight
import com.chung.fluidnotes.views.components.selectiontoolbar.SelectedItemCountToolbar
import com.chung.fluidnotes.views.components.selectiontoolbar.rememberSelectionState
import com.chung.fluidnotes.views.dialogs.TrashDialog
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private enum class NotesContentState { Loading, Empty, Content }

@Composable
fun HomeScreenView(
    modifier: Modifier = Modifier,
    notes: List<NoteItem> = emptyList(),
    isLoading: Boolean = false,
    onTrashNotes: (List<Int>) -> Unit = {}
) {
    val displayedNotes = rememberLastNonEmpty(notes)
    val contentState = when {
        isLoading -> NotesContentState.Loading
        notes.isEmpty() -> NotesContentState.Empty
        else -> NotesContentState.Content
    }

    val gridFocusRequester = remember { FocusRequester() }

    LaunchedEffect(contentState) {
        if (contentState == NotesContentState.Content) {
            gridFocusRequester.requestFocus()
        }
    }

    val hazeState = rememberHazeState()
    // Separate state for the nav drawer's glass: its source is the WHOLE screen
    // (top bar, FAB, scrims included), not just the notes grid.
    val drawerHazeState = rememberHazeState()
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()
    val isLargeDevice = isLargeWindow()
    val columnCells = remember(context) {
        if (isLargeDevice) {
            StaggeredGridCells.Adaptive(200.dp)
        } else {
            StaggeredGridCells.Adaptive(160.dp)
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val density = LocalDensity.current
    val drawerWidthPx = with(density) { 300.dp.toPx() }
    val drawerActive by remember {
        derivedStateOf {
            drawerState.currentValue == DrawerValue.Open || drawerState.isAnimationRunning
        }
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    // Real-time progress (0.0f when closed -> 1.0f when open)
    val drawerProgress by remember {
        derivedStateOf {
            val offset = drawerState.currentOffset   // public; NaN until anchors are set
            if (!offset.isNaN() && drawerWidthPx > 0f) {
                // offset goes from -drawerWidth (closed) to 0 (open)
                (1f + offset / drawerWidthPx).coerceIn(0f, 1f)
            } else {
                if (drawerState.isOpen) 1f else 0f
            }
        }
    }

    // Stream real-time progress to OpenNoteState on every frame/gesture update
    LaunchedEffect(drawerProgress) {
        OpenNoteState.drawerProgress.value = drawerProgress
        OpenNoteState.drawerActive.value = drawerProgress > 0f
    }

    // Close drawer on tap from right pane
    LaunchedEffect(Unit) {
        OpenNoteState.drawerCloseRequests.collect {
            scope.launch { drawerState.close() }
        }
    }

    var trashTargetIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var contextMenuNoteId by remember { mutableStateOf<Int?>(null) }
    var contextMenuOffset by remember { mutableStateOf(Offset.Zero) }
    var hostCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val selection = rememberSelectionState()

    val onSettingsClick = {
        WindowInsetsControllerCompat(activity.window, activity.window.decorView)
            .hide(WindowInsetsCompat.Type.ime())
        context.startActivity(Intent(context, SettingsActivity::class.java))
    }

    val onTrashedNotesClick = {
        WindowInsetsControllerCompat(activity.window, activity.window.decorView)
            .hide(WindowInsetsCompat.Type.ime())
        // Ask the right-pane editor to close, but don't wait for its
        // onDestroy - launch Trash right away so there's no delay.
        OpenNoteState.openNoteId.value?.let { openId ->
            OpenNoteState.requestClose(listOf(openId))
        }
        context.startActivity(Intent(context, TrashedNotesActivity::class.java))
    }

    fun keyToggleSelectAll() {
        if (drawerActive) return
        val allNoteIds = displayedNotes.map { it.id }
        if (allNoteIds.isEmpty()) return

        val allSelected = selection.isSelecting && allNoteIds.all { it in selection.selectedIds }
        if (allSelected) {
            selection.deselectAll()
        } else {
            if (!selection.isSelecting) {
                selection.start(allNoteIds.first())
            }
            selection.selectAll(allNoteIds)
        }
    }

    LaunchedEffect(notes) {
        selection.retainOnly(notes.map { it.id })
    }

    val navBars = WindowInsets.navigationBarsIgnoringVisibility
    val navBarInset = navBars.asPaddingValues().calculateBottomPadding()
    val imeInsets = WindowInsets.ime
    val fabDensity = LocalDensity.current
    val baseScrimHeight = if (isLargeWindow()) 20.dp else 80.dp

    AppNavDrawer(
        hazeState = drawerHazeState,
        drawerState = drawerState,
        gesturesEnabled = !selection.isSelecting,
        onSettingsClick = onSettingsClick,
        onTrashedNotesClick = onTrashedNotesClick
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .onGloballyPositioned { hostCoordinates = it }
                .hazeSource(drawerHazeState)
                .background(MaterialTheme.colorScheme.background)
        ) {

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = !selection.isSelecting,
                        enter = fadeIn(animationSpec = tween(200)),
                        exit = fadeOut(animationSpec = tween(200))
                    ) {
                        FrostedFAB(
                            modifier = Modifier
                                // Read in the layout phase: follows the keyboard frame-by-frame
                                // without recomposing the whole screen.
                                .offset {
                                    val lift = maxOf(
                                        navBars.getBottom(fabDensity),
                                        imeInsets.getBottom(fabDensity)
                                    )
                                    IntOffset(0, -lift)
                                },
                            hazeState = hazeState,
                            onClick = {
                                createNewNote(context)
                            }
                        )
                    }
                }
            ) { _ ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(hazeState)
                        .focusRequester(gridFocusRequester)
                        .focusable()
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0) {
                                return@onPreviewKeyEvent false
                            }
                            when {
                                (event.isCtrlPressed || event.isMetaPressed) && event.key == Key.A -> {
                                    Log.d("FluidNotes", "Ctrl/Cmd+A pressed, notes=${displayedNotes.size}")
                                    keyToggleSelectAll()
                                    true
                                }
                                (event.isCtrlPressed || event.isMetaPressed) && event.key == Key.N -> {
                                    createNewNote(context)
                                    true
                                }
                                selection.isSelecting && !drawerActive &&
                                        handleDelete(event.nativeKeyEvent) {
                                            trashTargetIds = selection.selectedIds.toList()
                                        } -> true
                                else -> false
                            }
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentState = when {
                        isLoading -> NotesContentState.Loading
                        notes.isEmpty() -> NotesContentState.Empty
                        else -> NotesContentState.Content
                    }
                    Crossfade(
                        targetState = contentState,
                        modifier = Modifier.fillMaxSize(),
                        animationSpec = tween(300),
                        label = "notesContent"
                    ) { state ->
                        when (state) {
                            NotesContentState.Loading -> {
                                // Random card height for skeleton note cards
                                val skeletonHeights = remember {
                                    val random = kotlin.random.Random(System.currentTimeMillis())
                                    // Generates 12 random heights between 120.dp and 230.dp
                                    List(12) { random.nextInt(120, 231).dp }
                                }

                                // Display staggered grid with skeleton cards while loading
                                LazyVerticalStaggeredGrid(
                                    columns = columnCells,
                                    state = rememberLazyStaggeredGridState(),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = gradientTopBarHeight() + 8.dp,
                                        bottom = 80.dp + navBarInset
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalItemSpacing = 8.dp
                                ) {
                                    items(12) { index ->
                                        NoteCardSkeleton(
                                            modifier = Modifier.height(
                                                skeletonHeights[index % skeletonHeights.size]
                                            )
                                        )
                                    }
                                }
                            }

                            NotesContentState.Empty -> {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(
                                        8.dp,
                                        Alignment.CenterVertically
                                    )
                                ) {
                                    Text(
                                        text = "No notes",
                                        fontSize = 18.sp,
                                        color = AppTheme.controlsForeground,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = "Create new note",
                                        fontSize = 14.sp,
                                        color = AppTheme.controlsForeground.copy(alpha = 0.6f),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }

                            NotesContentState.Content -> {
                                LazyVerticalStaggeredGrid(
                                    columns = columnCells,
                                    state = rememberLazyStaggeredGridState(),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = gradientTopBarHeight() + 8.dp,
                                        bottom = 80.dp + navBarInset
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalItemSpacing = 8.dp
                                ) {
                                    items(
                                        items = displayedNotes,
                                        key = { it.id }
                                    ) { note ->
                                        NoteCard(
                                            noteId = note.id,
                                            noteTitle = note.title,
                                            noteContent = note.content,
                                            noteLastEditTimestamp = note.timestamp,
                                            isSelecting = selection.isSelecting,
                                            isSelected = note.id in selection.selectedIds,
                                            onClick = when {
                                                drawerActive -> ({})
                                                selection.isSelecting -> ({ selection.toggle(note.id) })
                                                else -> null
                                            },
                                            onLongClick = { if (!drawerActive) selection.start(note.id) },
                                            onCheckedChange = { if (!drawerActive) selection.start(note.id) },
                                            onSecondaryClick = { rootOffset ->
                                                if (!drawerActive) {
                                                    val hostRoot = hostCoordinates?.positionInRoot() ?: Offset.Zero
                                                    contextMenuOffset = rootOffset - hostRoot
                                                    contextMenuNoteId = note.id
                                                }
                                            },
                                            modifier = Modifier.animateItem()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom scrim
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(baseScrimHeight + navBarInset)
                            .align(Alignment.BottomCenter)
                            .background(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        MaterialTheme.colorScheme.surface.copy(alpha = 1f)
                                    )
                                )
                            )
                    )
                }
            }

            TopScrim(Modifier.align(Alignment.TopCenter))

            Crossfade(
                targetState = selection.isSelecting,
                modifier = Modifier.fillMaxWidth(),
                label = "topBarSwap"
            ) { selecting ->
                if (selecting) {
                    SelectedItemCountToolbar(
                        hazeState = hazeState,
                        count = selection.count,
                        isChecked = notes.isNotEmpty() && selection.count == notes.size,
                        onCheckedChange = { checked ->
                            if (checked) selection.selectAll(notes.map { it.id })
                            else selection.deselectAll()
                        },
                        onClose = { selection.clear() }
                    )
                } else {
                    GradientTopBar(
                        topBarMode = GradientTopBarMode.Actionless,
                        hazeState = hazeState,
                        showBackButton = false,
                        showDrawerButton = true,
                        onDrawerClick = { scope.launch { drawerState.open() } }
                    )
                }
            }

            if (trashTargetIds.isNotEmpty()) {
                TrashDialog(
                    count = trashTargetIds.size,
                    onDismissRequest = { trashTargetIds = emptyList() },
                    onConfirmation = {
                        val ids = trashTargetIds
                        trashTargetIds = emptyList()
                        onTrashNotes(ids)
                        // Only leave select mode if everything selected was just trashed
                        if (selection.selectedIds.all { it in ids }) selection.clear()
                    }
                )
            }

            // Right-click context menu (shown at screen level, not inside the card)
            CursorGeneralDropMenu(
                hazeState = hazeState,
                isInSelectMode = selection.isSelecting,
                isTrashedView = false,
                expanded = contextMenuNoteId != null,
                anchorOffset = contextMenuOffset,
                onDismissRequest = { contextMenuNoteId = null },
                onSelectClick = {
                    contextMenuNoteId?.let { id ->
                        if (!drawerActive) selection.start(id)
                    }
                    contextMenuNoteId = null
                },
                onShareClick = {
                    val noteId = contextMenuNoteId
                    contextMenuNoteId = null
                    ShareIntentHandler.shareNote(context, noteId, displayedNotes)
                },
                onTrashClick = {
                    val id = contextMenuNoteId
                    contextMenuNoteId = null
                    if (id != null) {
                        trashTargetIds =
                            if (selection.isSelecting && id in selection.selectedIds) {
                                selection.selectedIds.toList()   // right-clicked a selected note: trash the whole selection
                            } else {
                                listOf(id)                       // otherwise just that note
                            }
                    }
                },
                selectionCount = selection.count
            )

            BottomActionBar(
                hazeState = hazeState,
                selectedCount = selection.count,
                visible = selection.isSelecting,
                onShareClick = {
                    ShareIntentHandler.shareNote(context, selection.selectedIds.singleOrNull(), displayedNotes)
                },
                onTrashClick = {
                    trashTargetIds = selection.selectedIds.toList()
                }
            )
        }
    }
}


@Preview(showBackground = true)
@Composable
fun HomeScreenViewPreview() {
    val sampleNotes = listOf(
        NoteItem(
            id = 1,
            title = "First Note",
            content = "Lorem ipsum dolor sit amet, consectetur adipiscing elit.",
            timestamp = System.currentTimeMillis(),
            isTrashed = false
        ),
        NoteItem(
            id = 2,
            title = "Microsoft",
            content = "Where do you want to go today?",
            timestamp = System.currentTimeMillis(),
            isTrashed = false
        ),
        NoteItem(
            id = 3,
            title = "Xiaomi",
            content = "Always believe that something wonderful is about to happen",
            timestamp = System.currentTimeMillis(),
            isTrashed = false
        )
    )

    HomeScreenView(notes = sampleNotes)
}

fun createNewNote(context: Context) {
    val intent =
        Intent(context, NoteEditViewActivity::class.java).apply {
            putExtra("is_existing_note", false)
            putExtra("note_id", 0)
        }
    context.startActivity(intent)
}

@Preview(showBackground = true)
@Composable
fun HomeScreenViewLoadingPreview() {
    HomeScreenView(notes = emptyList(), isLoading = true)
}