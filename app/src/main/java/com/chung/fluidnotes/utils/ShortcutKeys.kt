package com.chung.fluidnotes.utils

import android.view.KeyEvent

fun handleNewNoteShortcut(event: KeyEvent, action: () -> Unit = {}): Boolean {
    if (event.action == KeyEvent.ACTION_DOWN &&
        event.repeatCount == 0 &&
        event.keyCode == KeyEvent.KEYCODE_N &&
        (event.isCtrlPressed || event.isMetaPressed)
    ) {
        action()
        return true
    }
    return false
}

fun handleESCKey(event: KeyEvent, action: () -> Unit = {}): Boolean {
    if (event.action == KeyEvent.ACTION_DOWN &&
        event.repeatCount == 0 &&
        event.keyCode == KeyEvent.KEYCODE_ESCAPE
    ) {
        action()
        return true
    }
    return false
}

fun handleDelete(event: KeyEvent, action: () -> Unit = {}): Boolean {
    if (event.action == KeyEvent.ACTION_DOWN &&
        event.repeatCount == 0 &&
        event.keyCode == KeyEvent.KEYCODE_FORWARD_DEL
    ) {
        action()
        return true
    }
    return false
}