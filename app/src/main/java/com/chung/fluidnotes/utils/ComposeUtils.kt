package com.chung.fluidnotes.utils

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.window.layout.WindowMetricsCalculator

private class LastRef<T>(var value: T)

/**
 * Returns [list] while it has items, and the last non-empty list once it becomes empty,
 * so an outgoing "content" animation still has something to draw while it fades out.
 */
@Composable
fun <T> rememberLastNonEmpty(list: List<T>): List<T> {
    val ref = remember { LastRef(list) }
    if (list.isNotEmpty()) ref.value = list
    return ref.value
}

@Composable
fun isLargeWindow(): Boolean {
    val configuration = LocalConfiguration.current
    // Use smallestScreenWidthDp to get a stable indicator of device class
    // (e.g., typically >= 600dp for tablets/foldables)
    val smallestWidth = configuration.smallestScreenWidthDp

    return smallestWidth >= 600
}

@Composable
fun getUIScale(): Float {
    val activity = LocalActivity.current ?: return 1f
    val configuration = LocalConfiguration.current
    val widthDp = remember(configuration) {
        val bounds = WindowMetricsCalculator.getOrCreate()
            .computeMaximumWindowMetrics(activity).bounds
        bounds.width() / activity.resources.displayMetrics.density
    }
    return if (widthDp >= 600f) 0.95f else 1f
}