package com.chung.fluidnotes.activity

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.handleESCKey
import com.chung.fluidnotes.views.SettingsView

class SettingsActivity: ComponentActivity() {

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        handleESCKey(event) { finish() } || super.dispatchKeyEvent(event)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                SettingsView(
                    onClose = {
                        finish()
                    }
                )
            }
        }
    }
}