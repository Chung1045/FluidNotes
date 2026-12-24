package com.chung.fluidnotes.utils

import android.annotation.SuppressLint
import android.content.Context
import androidx.window.WindowSdkExtensions
import androidx.window.embedding.ActivityEmbeddingController
import androidx.window.embedding.SplitAttributes
import androidx.window.embedding.SplitAttributes.SplitType.Companion.SPLIT_TYPE_EXPAND
import androidx.window.embedding.SplitController
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object OpenNoteState {
    private val _openNoteId = MutableStateFlow<Int?>(null)
    val openNoteId: StateFlow<Int?> = _openNoteId.asStateFlow()
    @Volatile var wasInSplit = false

    private val _closeRequests = MutableSharedFlow<Set<Int>>(extraBufferCapacity = 1)
    val closeRequests: SharedFlow<Set<Int>> = _closeRequests.asSharedFlow()

    // ---- Expand the editor to fill the whole window (activity-embedding split) ----
    private val _editorExpanded = MutableStateFlow(false)
    val editorExpanded: StateFlow<Boolean> = _editorExpanded.asStateFlow()

    val isExpandSupported: Boolean
        get() = WindowSdkExtensions.getInstance().extensionVersion >= 3

    val drawerActive = MutableStateFlow(false)
    val drawerProgress = MutableStateFlow(0f)
    val drawerCloseRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Call once from Application.onCreate so the calculator is active before any split exists. */
    @SuppressLint("RequiresWindowSdkExtension", "RequiresWindowSdk")
    fun installSplitCalculator(context: Context) {
        if (!isExpandSupported) return
        SplitController.getInstance(context).setSplitAttributesCalculator { params ->
            when {
                // Screen too narrow / constraints not met (phone portrait): don't split
                !params.areDefaultConstraintsSatisfied ->
                    SplitAttributes.Builder().setSplitType(SPLIT_TYPE_EXPAND).build()

                // Wide enough to split, and the user expanded the editor
                _editorExpanded.value ->
                    SplitAttributes.Builder().setSplitType(SPLIT_TYPE_EXPAND).build()

                else -> params.defaultSplitAttributes
            }
        }
    }

    @SuppressLint("RequiresWindowSdkExtension", "RequiresWindowSdk")
    fun toggleEditorExpanded(context: Context) {
        if (!isExpandSupported) return
        _editorExpanded.value = !_editorExpanded.value
        ActivityEmbeddingController.getInstance(context).invalidateVisibleActivityStacks()
    }

    fun open(id: Int) { _openNoteId.value = id }

    /** Only clears if [id] is still the open note, so a replaced editor can't wipe the new one. */
    fun close(id: Int) {
        if (_openNoteId.value == id) {
            _openNoteId.value = null
            _editorExpanded.value = false   // next note opens as a normal pane
        }
    }

    /** Ask the editor to close (without saving) if its note is one of [ids]. */
    fun requestClose(ids: Collection<Int>) {
        _closeRequests.tryEmit(ids.toSet())
    }
}