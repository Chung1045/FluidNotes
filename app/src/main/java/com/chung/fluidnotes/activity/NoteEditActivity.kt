package com.chung.fluidnotes.activity

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.chung.fluidnotes.FluidNotesApp
import com.chung.fluidnotes.data.NoteViewModel
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.OpenNoteState
import com.chung.fluidnotes.utils.handleESCKey
import com.chung.fluidnotes.utils.handleNewNoteShortcut
import com.chung.fluidnotes.views.EditViewScreen
import com.chung.fluidnotes.views.createNewNote
import kotlinx.coroutines.launch

class NoteEditViewActivity : ComponentActivity() {

    private var noteId = 0
    private lateinit var viewModel: NoteViewModel
    private var skipSaveOnStop = false

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        handleNewNoteShortcut(event) { startNewNoteFromEditor() } ||
                handleESCKey(event) { finish() } || super.dispatchKeyEvent(event)

    private fun startNewNoteFromEditor() {
        if (!::viewModel.isInitialized) return

        // Trashed notes are read-only: nothing to save, just hand over
        if (viewModel.isTrashed.value) {
            createNewNote(this)
            finish()
            return
        }

        viewModel.saveNote {
            WindowInsetsControllerCompat(window, window.decorView)
                .hide(WindowInsetsCompat.Type.ime())
            createNewNote(this)   // launch the new editor first so the pane never flashes empty
            finish()              // then close this one, so Back from the new note returns to the list
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        super.onCreate(savedInstanceState)

        val isExistingNote = intent.getBooleanExtra("is_existing_note", true)
        val noteId = intent.getIntExtra("note_id", 0)

        OpenNoteState.open(noteId)   // 0 = new note, still tracked so Trash can close it
        this.noteId = noteId

        lifecycleScope.launch {
            OpenNoteState.closeRequests.collect { ids ->
                if (noteId in ids) {
                    skipSaveOnStop = true
                    finish()
                }
            }
        }

        val dao = (application as FluidNotesApp).database.notesDao()

        viewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NoteViewModel(dao, noteId) as T
                }
            }
        )[NoteViewModel::class.java]

        setContent {
            AppTheme {
                val isDark = isSystemInDarkTheme()
                LaunchedEffect(isDark) {}

                val isTrashed by viewModel.isTrashed.collectAsState()
                val noteTitle by viewModel.title.collectAsState()
                val noteContent by viewModel.content.collectAsState()
                val noteLastEdit by viewModel.lastEdit.collectAsState()
                val isExpanded by OpenNoteState.editorExpanded.collectAsState()

                var showMenu by remember { mutableStateOf(false) }

                // Detect if the view is in split view
                val activity = this@NoteEditViewActivity

                EditViewScreen(
                    isExistingNote = isExistingNote,
                    isTrashedView = isTrashed,
                    noteTitle = noteTitle,
                    noteContent = noteContent,
                    noteLastEdit = noteLastEdit,
                    onTitleChange = viewModel::onTitleChange,
                    onContentChange = viewModel::onContentChange,
                    onBackPressed = {
                        if (isTrashed) finish()
                        else viewModel.saveNote {
                            WindowInsetsControllerCompat(window, window.decorView).hide(
                                WindowInsetsCompat.Type.ime())
                            finish()
                        }
                    },
                    onTrashConfirmed = { viewModel.trashNote { finish() } },
                    onDeleteConfirmed = {viewModel.deleteNote { finish() } },
                    onRecoverClick = { viewModel.restoreNote { finish() } },
                    onShowMenuChange = { showMenu = it },
                    showDrawer = showMenu,
                    isExpanded = isExpanded,
                    onToggleExpand = if (OpenNoteState.isExpandSupported) {
                        { OpenNoteState.toggleEditorExpanded(activity) }
                    } else null
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (skipSaveOnStop || !::viewModel.isInitialized) return
        if (!viewModel.isTrashed.value) viewModel.saveNote { }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) OpenNoteState.close(noteId)
    }
}