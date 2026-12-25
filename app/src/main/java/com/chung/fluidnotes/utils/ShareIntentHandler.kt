package com.chung.fluidnotes.utils

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.chung.fluidnotes.data.NoteItem
import com.chung.fluidnotes.data.NotesDAO
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object ShareIntentHandler {
    fun shareNote(context: Context, noteId: Int?, notes: List<NoteItem>) {
        val note = noteId?.let { id -> notes.firstOrNull { it.id == id } }
        if (note == null) {
            Toast.makeText(context, "Note not found", Toast.LENGTH_SHORT).show()
            return
        }
        shareNote(context, note.title, note.content)
    }

    fun shareNote(context: Context, title: String, content: String) {
        if (title.isBlank() && content.isBlank()) {
            Toast.makeText(context, "Nothing to share", Toast.LENGTH_SHORT).show()
            return
        }

        val shareContent = buildString {
            if (title.isNotBlank()) {
                appendLine(title.trim())
                if (content.isNotBlank()) appendLine()
            }
            append(content.trim())
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (title.isNotBlank()) {
                putExtra(Intent.EXTRA_SUBJECT, title.trim())
            }
            putExtra(Intent.EXTRA_TEXT, shareContent)
        }

        try {
            context.startActivity(Intent.createChooser(shareIntent, "Share"))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "No application found to share note", Toast.LENGTH_SHORT).show()
        }
    }
}