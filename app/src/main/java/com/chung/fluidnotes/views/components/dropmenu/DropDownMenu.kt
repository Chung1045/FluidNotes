package com.chung.fluidnotes.views.components.dropmenu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.Utils
import com.chung.fluidnotes.utils.getUIScale
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import kotlin.math.roundToInt

/**
 * Optional anchor offsets (distance from the top/end edge of the menu's container to the
 * top-right corner of the anchor button). When provided, AppDropdownMenu aligns its top-right
 * corner to it; when null, the legacy default offsets are used.
 */
data class DropdownAnchor(val top: Dp, val end: Dp)

val LocalDropdownAnchor = compositionLocalOf<DropdownAnchor?> { null }

@Composable
fun AppDropdownMenu(
    isContextMenu: Boolean = false,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    anchorOffset: Offset? = null,
    hazeState: HazeState? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val isLowEnd = remember(context) { Utils.isLowEndDevice(context) }
    val blurTexture = AppTheme.frostedTexture

    val menuFocusRequester = remember { FocusRequester() }

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(animationSpec = tween(250)),
        exit = fadeOut(animationSpec = tween(200)),
        modifier = modifier.zIndex(10f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        onDismissRequest()
                        true
                    } else false
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onDismissRequest() })
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onDismissRequest() })
                }
        ) {
            LaunchedEffect(Unit) {
                withFrameNanos { }          // wait until the menu is laid out
                menuFocusRequester.requestFocus()
            }

            val anchor = LocalDropdownAnchor.current
            val menuShape = RoundedCornerShape(26.dp)
            val containerColor = if (isContextMenu) {
                Color.Black.copy(alpha = 0.05f)
                    .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .copy(alpha = 0.95f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f)
            }
            val origin = if (anchorOffset != null) TransformOrigin(0f, 0f) else TransformOrigin(1f, 0f)

            val edgeMarginPx = with(LocalDensity.current) { 8.dp.roundToPx() }

            val positionModifier = if (anchorOffset != null) {
                Modifier
                    .align(Alignment.TopStart)
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val maxW = constraints.maxWidth
                        val maxH = constraints.maxHeight

                        var x = anchorOffset.x.roundToInt()
                        var y = anchorOffset.y.roundToInt()

                        // Flip to the left of / above the cursor when it would overflow
                        if (x + placeable.width + edgeMarginPx > maxW) x -= placeable.width
                        if (y + placeable.height + edgeMarginPx > maxH) y -= placeable.height

                        // Final safety clamp (tiny windows, cursor near a corner)
                        x = x.coerceIn(
                            edgeMarginPx,
                            (maxW - placeable.width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                        )
                        y = y.coerceIn(
                            edgeMarginPx,
                            (maxH - placeable.height - edgeMarginPx).coerceAtLeast(edgeMarginPx)
                        )

                        layout(maxW, maxH) { placeable.place(x, y) }
                    }
            } else {
                val topPadding = anchor?.top ?: (46 * getUIScale()).dp
                val horizontalPadding = anchor?.end ?: (16 * getUIScale()).dp
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = topPadding, end = horizontalPadding)
            }

            Surface(
                modifier = Modifier
                    .then(positionModifier)
                    .width(IntrinsicSize.Max)
                    .widthIn(min = 200.dp)
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.85f,
                            transformOrigin = origin,
                            animationSpec = tween(250)
                        ),
                        exit = scaleOut(
                            targetScale = 0.90f,
                            transformOrigin = origin,
                            animationSpec = tween(200)
                        )
                    )
                    .clip(menuShape)
                    .then(
                        if (!isLowEnd && hazeState != null) {
                            Modifier.hazeBlur(
                                input = HazeInput.Sources(hazeState),
                                style = blurTexture.then { blurRadius(10.dp) },
                                performanceMode = HazePerformanceMode.Fixed(0.25f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = menuShape
                    ),
                shape = menuShape,
                color = containerColor,
            ) {
                Column(
                    modifier = Modifier
                        .focusRequester(menuFocusRequester)
                        .focusGroup(),
                    verticalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
    }
}

@Composable
fun AppDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val highlight by animateColorAsState(
        targetValue = if (isHovered || isFocused && enabled) AppTheme.controlsTint.copy(alpha = 0.4f)
            else Color.Transparent,
        animationSpec = tween(120)
    )

    DropdownMenuItem(
        text = { Text(text = text, fontSize = 14.sp) },
        onClick = onClick,
        modifier = modifier
            .background(highlight),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        interactionSource = interactionSource
    )
}