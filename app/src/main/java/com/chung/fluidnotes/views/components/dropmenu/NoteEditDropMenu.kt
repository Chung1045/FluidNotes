package com.chung.fluidnotes.views.components.dropmenu

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import com.chung.fluidnotes.R
import com.chung.fluidnotes.ui.theme.AppTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@Composable
internal fun NoteEditDropMenu(
    hazeState: HazeState,
    isTrashedView: Boolean = false,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteClick: () -> Unit = {},
    onRecoverClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onTrashClick: () -> Unit = {},
) {
    AppDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        hazeState = hazeState,
        modifier = modifier
    ) {
        if (!isTrashedView) {
            AppDropdownMenuItem(
                text = "Share",
                onClick = {
                    onDismissRequest()
                    onShareClick()
                }
            )

            AppDropdownMenuItem(
                text = "Trash",
                onClick = {
                    onDismissRequest()
                    onTrashClick()
                }
            )
        } else {
            AppDropdownMenuItem(
                text = "Recover",
                onClick = {
                    onDismissRequest()
                    onRecoverClick()
                }
            )
            AppDropdownMenuItem(
                text = "Delete",
                onClick = {
                    onDismissRequest()
                    onDeleteClick()
                }
            )
        }
    }
}

@Composable
@Preview
private fun PreviewNoteEditDropMenu() {
    val hazeState = rememberHazeState()

    AppTheme {
        Box {
            Image(
                painter = painterResource(id = R.drawable.test_photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            NoteEditDropMenu(
                hazeState = hazeState,
                expanded = true,
                onDismissRequest = {},
                onTrashClick = {}
            )
        }
    }
}