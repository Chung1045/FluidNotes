package com.chung.fluidnotes.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.Utils
import com.chung.fluidnotes.utils.getUIScale
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur

@Composable
fun FrostedIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    hazeState: HazeState?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backgroundColor: Color = AppTheme.controlsBackground,
    tint: Color = AppTheme.controlsForeground,
    buttonSize: Dp = (48 * getUIScale()).dp,
    iconSize: Dp = (24 * getUIScale()).dp   // same as the old default, not scaled
    // iconSize: Dp = 24.dp
) {
    val blurTexture = AppTheme.frostedTexture
    val context = LocalContext.current
    val isLowEnd = remember(context) { Utils.isLowEndDevice(context) }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier
                .requiredSize(buttonSize)
                .clip(CircleShape)
                .then(
                    if (!isLowEnd && hazeState != null) {
                        Modifier.hazeBlur(
                            input = HazeInput.Sources(hazeState),
                            style = blurTexture.then { blurRadius(10.dp) },
                            performanceMode = HazePerformanceMode.Performance
                        )
                    } else Modifier
                )
                .background(
                    if (isLowEnd || hazeState == null) backgroundColor.copy(alpha = 0.92f)
                    else backgroundColor
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}