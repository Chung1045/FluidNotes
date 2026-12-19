package com.chung.fluidnotes.views

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chung.fluidnotes.data.NoteItem
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.isLargeWindow
import com.chung.fluidnotes.utils.rememberLastNonEmpty
import com.chung.fluidnotes.views.components.ActionBarMode
import com.chung.fluidnotes.views.components.BottomActionBar
import com.chung.fluidnotes.views.components.BottomScrim
import com.chung.fluidnotes.views.components.GradientTopBar
import com.chung.fluidnotes.views.components.GradientTopBarMode
import com.chung.fluidnotes.views.components.NoteCard
import com.chung.fluidnotes.views.components.NoteCardSkeleton
import com.chung.fluidnotes.views.components.TopScrim
import com.chung.fluidnotes.views.components.dropmenu.CursorGeneralDropMenu
import com.chung.fluidnotes.views.components.selectiontoolbar.SelectedItemCountToolbar
import com.chung.fluidnotes.views.components.selectiontoolbar.rememberSelectionState
import com.chung.fluidnotes.views.dialogs.DeleteDialog
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private enum class TrashContentState { Loading, Empty, Content }

@Composable
fun TrashedNotesView(
    notes: List<NoteItem>?,
    onDeleteNotes: (List<Int>) -> Unit = {},
    onRestoreNotes: (List<Int>) -> Unit = {},
    onClose: () -> Unit
) {
    val displayedNotes = rememberLastNonEmpty(notes.orEmpty())
    val hazeState = rememberHazeState()
    val context = LocalContext.current
    val isLargeWindow = isLargeWindow()
    val columnCells = remember(context) {
        if (isLargeWindow) StaggeredGridCells.Adaptive(200.dp)
        else StaggeredGridCells.Adaptive(160.dp)
    }

    val skeletonHeights = remember {
        val random = kotlin.random.Random(System.currentTimeMillis())
        List(12) { random.nextInt(120, 231).dp }
    }

    var contextMenuNoteId by remember { mutableStateOf<Int?>(null) }
    var contextMenuOffset by remember { mutableStateOf(Offset.Zero) }
    var hostCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val selection = rememberSelectionState()

    var deleteTargetIds by remember { mutableStateOf<List<Int>>(emptyList()) }

    // Right-clicking a selected note acts on the whole selection; otherwise just that note
    fun targetsFor(id: Int): List<Int> =
        if (selection.isSelecting && id in selection.selectedIds) selection.selectedIds.toList()
        else listOf(id)

    LaunchedEffect(notes) {
        selection.retainOnly(notes.orEmpty().map { it.id })
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .onGloballyPositioned { hostCoordinates = it }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .hazeSource(state = hazeState)
            ) {
                val contentState = when {
                    notes == null -> TrashContentState.Loading
                    notes.isEmpty() -> TrashContentState.Empty
                    else -> TrashContentState.Content
                }
                Crossfade(
                    targetState = contentState,
                    modifier = Modifier.fillMaxSize(),
                    animationSpec = tween(300),
                    label = "notesContent"
                ) { state ->
                    when (state) {
                        TrashContentState.Loading -> {
                            LazyVerticalStaggeredGrid(
                                columns = columnCells,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalItemSpacing = 8.dp
                            ) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 135.dp, start = 8.dp, end = 8.dp, bottom = 16.dp)
                                    ) {
                                        Text(
                                            text = "Trash",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                items(12) { index ->
                                    NoteCardSkeleton(
                                        modifier = Modifier.height(
                                            skeletonHeights[index % skeletonHeights.size]
                                        )
                                    )
                                }
                            }
                        }
                        TrashContentState.Empty -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 135.dp, start = 24.dp, end = 24.dp, bottom = 16.dp)
                                ) {
                                    Text(
                                        text = "Trash",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Trash is empty",
                                        fontSize = 18.sp,
                                        color = AppTheme.controlsForeground
                                    )
                                }
                            }
                        }
                        TrashContentState.Content -> {
                            val safeNotes = displayedNotes
                            LazyVerticalStaggeredGrid(
                                columns = columnCells,
                                state = rememberLazyStaggeredGridState(),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 78.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalItemSpacing = 8.dp
                            ) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 135.dp, start = 8.dp, end = 8.dp, bottom = 16.dp)
                                    ) {
                                        Text(
                                            text = "Trash",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                items(safeNotes.size, key = { safeNotes[it].id }) { index ->
                                    val note = safeNotes[index]
                                    NoteCard(
                                        noteId = note.id,
                                        noteTitle = note.title,
                                        noteContent = note.content,
                                        noteLastEditTimestamp = note.timestamp,
                                        isSelecting = selection.isSelecting,
                                        isSelected = note.id in selection.selectedIds,
                                        onClick = if (selection.isSelecting) ({ selection.toggle(note.id) }) else null,
                                        onLongClick = { selection.start(note.id) },
                                        onCheckedChange = { selection.start(note.id) },
                                        onSecondaryClick = { rootOffset ->
                                            val hostRoot = hostCoordinates?.positionInRoot() ?: Offset.Zero
                                            contextMenuOffset = rootOffset - hostRoot
                                            contextMenuNoteId = note.id
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }

                BottomScrim(Modifier.align(Alignment.BottomCenter))
            }
        }

        TopScrim(Modifier.align(Alignment.TopCenter))

        AnimatedContent(
            targetState = selection.isSelecting,
            modifier = Modifier.fillMaxWidth(),
            label = "topBarSwap"
        ) { selecting ->
            if (selecting) {
                val safeNotes = notes.orEmpty()
                SelectedItemCountToolbar(
                    hazeState = hazeState,
                    count = selection.count,
                    isChecked = safeNotes.isNotEmpty() && selection.count == safeNotes.size,
                    onCheckedChange = { checked ->
                        if (checked) selection.selectAll(safeNotes.map { it.id })
                        else selection.deselectAll()
                    },
                    onClose = { selection.clear() }
                )
            } else {
                GradientTopBar(
                    topBarMode = GradientTopBarMode.Actionless,
                    hazeState = hazeState,
                    showScrim = false,
                    showBackButton = true,
                    onClose = onClose,
                    showDrawerButton = false,
                    onShowMenuChange = { }
                )
            }
        }

        if (deleteTargetIds.isNotEmpty()) {
            DeleteDialog(
                count = deleteTargetIds.size,
                onDismissRequest = { deleteTargetIds = emptyList() },
                onConfirmation = {
                    val ids = deleteTargetIds
                    deleteTargetIds = emptyList()
                    onDeleteNotes(ids)
                    if (selection.selectedIds.all { it in ids }) selection.clear()
                }
            )
        }

        CursorGeneralDropMenu(
            hazeState = hazeState,
            isInSelectMode = selection.isSelecting,
            isTrashedView = true,
            expanded = contextMenuNoteId != null,
            anchorOffset = contextMenuOffset,
            onDismissRequest = { contextMenuNoteId = null },
            onSelectClick = {
                contextMenuNoteId?.let { id ->
                    selection.start(id)
                }
                contextMenuNoteId = null
            },
            onRecoverClick = {
                val id = contextMenuNoteId
                contextMenuNoteId = null
                if (id != null) {
                    val ids = targetsFor(id)
                    onRestoreNotes(ids)
                    if (selection.selectedIds.all { it in ids }) selection.clear()
                }
            },
            onDeleteClick = {
                val id = contextMenuNoteId
                contextMenuNoteId = null
                if (id != null) deleteTargetIds = targetsFor(id)
            },
            selectionCount = selection.count
        )

        BottomActionBar(
            hazeState = hazeState,
            mode = ActionBarMode.TrashView,
            selectedCount = selection.count,
            visible = selection.isSelecting,
            onDeleteClick = {
                deleteTargetIds = selection.selectedIds.toList()
            },
            onRestoreClick = {
                onRestoreNotes(selection.selectedIds.toList())
                selection.clear()
            }
        )
    }
}

@Composable
@Preview
fun PreviewTrashedNotesView() {
    AppTheme {
        TrashedNotesView(notes = null, onClose = {})
    }
}