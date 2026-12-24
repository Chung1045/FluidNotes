package com.chung.fluidnotes.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.Utils
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur

@Composable
fun FrostedFAB(
    modifier: Modifier = Modifier,
    hazeState: HazeState,
    onClick: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val context = LocalContext.current
    val fabShape = RoundedCornerShape(20.dp)
    val isLowEnd = remember(context) { Utils.isLowEndDevice(context) }
    val blurTexture = AppTheme.frostedTexture

    Box(modifier = modifier.size(56.dp)) {
        // Frosted background layer (blur + tint + border)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(fabShape)
                .then(
                    if (!isLowEnd) {
                        Modifier.hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = blurTexture.then { blurRadius(10.dp) },
                            performanceMode = HazePerformanceMode.Fixed(0.25f)
                        )
                    } else Modifier
                )
                .background(
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                    fabShape
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.2f),
                    fabShape
                )
        )

        // Clickable FAB on top: transparent, no blur on its own node
        FloatingActionButton(
            onClick = onClick,
            shape = fabShape,
            containerColor = Color.Transparent,
            contentColor = AppTheme.controlsForeground,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp,
                focusedElevation = 0.dp,
                hoveredElevation = 0.dp
            ),
            modifier = Modifier
                .matchParentSize()
                .focusable(interactionSource = interactionSource)
                .border(
                    width = if (isFocused) 3.dp else 1.dp,
                    color = if (isFocused) AppTheme.controlsTint.copy(alpha = 0.4f) else MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.2f),
                    shape = fabShape
                )
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add note",
                tint = AppTheme.controlsForeground
            )
        }
    }
}