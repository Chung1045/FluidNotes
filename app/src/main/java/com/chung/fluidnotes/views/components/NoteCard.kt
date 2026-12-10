package com.chung.fluidnotes.views.components

import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.chung.fluidnotes.activity.NoteEditViewActivity
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.OpenNoteState
import com.chung.fluidnotes.utils.Utils
import com.chung.fluidnotes.utils.isLargeDevice
import kotlinx.coroutines.flow.map

@Composable
fun NoteCard(
    noteId: Int = 0,
    noteTitle: String = "",
    noteContent: String = "",
    noteLastEditTimestamp: Long = -1,
    isSelecting: Boolean = false,
    isSelected: Boolean = false,
    isTrashed: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onCheckedChange: (() -> Unit)? = null,
    onSecondaryClick: ((Offset) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnSecondaryClick by rememberUpdatedState(onSecondaryClick)
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val isActive by remember(noteId) {
        OpenNoteState.openNoteId.map { noteId != 0 && it == noteId }
    }.collectAsState(initial = noteId != 0 && OpenNoteState.openNoteId.collectAsState().value == noteId)
    val showAsOpen = isActive && isLargeDevice()
    val highlighted = isSelected || showAsOpen

    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val openNote = {
        if (!showAsOpen) {
            context.startActivity(
                Intent(context, NoteEditViewActivity::class.java).apply {
                    putExtra("note_id", noteId)
                    putExtra("is_existing_note", true)
                    putExtra("is_trashed_view", isTrashed)
                }
            )
        }
    }

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        border = BorderStroke(
            width = if (highlighted || isHovered) 3.dp else 1.dp,
            color = if (highlighted) AppTheme.controlsTint
            else if (isHovered) AppTheme.controlsTint.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .onGloballyPositioned { cardCoordinates = it }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            val handler = currentOnSecondaryClick
                            if (handler != null) {
                                val localPos = event.changes.firstOrNull()?.position ?: Offset.Zero
                                val rootPos = cardCoordinates?.positionInRoot()?.plus(localPos) ?: localPos
                                event.changes.forEach { it.consume() }
                                handler(rootPos)
                            }
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = onClick ?: openNote,
                onLongClick = onLongClick
            )
            .hoverable(interactionSource = interactionSource)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                if (noteTitle.isNotEmpty()) {
                    // Note Title
                    Text(
                        text = noteTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (noteContent.isNotEmpty()) {
                    // Body Preview
                    Text(
                        text = noteContent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (noteLastEditTimestamp != -1L) {
                    // Timestamp
                    Text(
                        text = Utils.formatRelativeTime(noteLastEditTimestamp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelecting || isHovered,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(6.dp),
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onCheckedChange?.invoke() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = AppTheme.controlsTint,
                            uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkmarkColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCardPreviewContent() {
    val now = System.currentTimeMillis()

    Column(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Normal: title + body + timestamp
        NoteCard(
            noteTitle = "Grocery list",
            noteContent = "Eggs, oat milk, spinach, rice, soy sauce, green onions",
            noteLastEditTimestamp = now - 5 * 60_000L
        )

        // Title only
        NoteCard(
            noteTitle = "Call dentist",
            noteLastEditTimestamp = now - 3 * 60 * 60_000L
        )

        // Body only, no timestamp
        NoteCard(
            noteContent = "Quick thought without a title. Checking how the card looks when the title is missing."
        )

        // Long content: tests the 2-line title / 6-line body ellipsis
        NoteCard(
            noteTitle = "A very long note title that should wrap onto a second line and then get cut off with an ellipsis",
            noteContent = List(12) { "This is a long line of body text." }.joinToString(" "),
            noteLastEditTimestamp = now - 2 * 24 * 60 * 60_000L
        )

        // Selection mode, unselected
        NoteCard(
            noteTitle = "Selection mode",
            noteContent = "Checkbox visible, not selected",
            noteLastEditTimestamp = now - 60_000L,
            isSelecting = true
        )

        // Selected: highlighted border + checked box
        NoteCard(
            noteTitle = "Selected note",
            noteContent = "Thick tinted border, checkbox checked",
            noteLastEditTimestamp = now - 10 * 60_000L,
            isSelecting = true,
            isSelected = true
        )
    }
}

@PreviewLightDark
@Composable
fun NoteCardPreview() {
    // Replace with your app's theme composable so AppTheme.controlsTint etc. resolve properly
    AppTheme {
        NoteCardPreviewContent()
    }
}