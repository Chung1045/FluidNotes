package com.chung.fluidnotes.views.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.chung.fluidnotes.R
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.Utils
import com.chung.fluidnotes.utils.getUIScale
import com.chung.fluidnotes.utils.isLargeWindow
import com.chung.fluidnotes.views.components.dropmenu.DropdownAnchor
import com.chung.fluidnotes.views.components.dropmenu.LocalDropdownAnchor
import com.chung.fluidnotes.views.components.dropmenu.NoteEditDropMenu
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

enum class GradientTopBarMode {
    Default,
    Actionless,
    ViewerMode
}

@Composable
fun gradientTopBarHeight(): Dp = (120 * getUIScale()).dp

@Composable
private fun topScrimBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
        Color.Transparent
    )
)

/** Standalone top scrim. Draw it once outside any top-bar swap so it never cross-fades. */
@Composable
fun TopScrim(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(gradientTopBarHeight())
            .background(topScrimBrush())
    )
}

/** Standalone bottom scrim (same look as the one on the Home screen). */
@Composable
fun BottomScrim(modifier: Modifier = Modifier) {
    val navBarInset = WindowInsets.navigationBarsIgnoringVisibility
        .asPaddingValues()
        .calculateBottomPadding()
    val baseHeight = if (isLargeWindow()) 20.dp else 80.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(baseHeight + navBarInset)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface)
                )
            )
    )
}

@Composable
fun BoxScope.GradientTopBar(
    topBarMode: GradientTopBarMode = GradientTopBarMode.Default,
    hazeState: HazeState,
    isUiChromeVisible: Boolean = true,
    isInSplit: Boolean = false,
    useCloseIcon: Boolean = isInSplit,
    showBackButton: Boolean = true,
    showExpandIcon: Boolean = false,
    isExpanded: Boolean = false,
    showDrawerButton: Boolean = false,
    showScrim: Boolean = true,
    modifier: Modifier = Modifier,
    onDrawerClick: () -> Unit = {},
    onShowMenuChange: (Boolean) -> Unit = {},
    onClose: () -> Unit = {},
    onExpandClick: () -> Unit = {},
    menuContent: @Composable () -> Unit = {},
) {
    val buttonSize = (48 * getUIScale()).dp
    val horizontalPadding = (16 * getUIScale()).dp
    val topPadding = (8 * getUIScale()).dp

    val context = LocalContext.current
    val isLowEnd = remember(context) { Utils.isLowEndDevice(context) }

    val navBars = WindowInsets.navigationBarsIgnoringVisibility
    val navBarInset = navBars.asPaddingValues().calculateBottomPadding()
    val statusBarInset = WindowInsets.statusBarsIgnoringVisibility
        .asPaddingValues()
        .calculateTopPadding()

    AnimatedVisibility(
        visible = isUiChromeVisible,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(200)),
        modifier = modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .zIndex(3f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(gradientTopBarHeight())
        ) {
            if (showScrim) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(topScrimBrush())
                        .clearAndSetSemantics {}
                        .focusProperties { canFocus = false }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .padding(top = topPadding + statusBarInset)
                    .focusGroup(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showDrawerButton) {
                    FrostedIconButton(
                        onClick = onDrawerClick,
                        icon = Icons.Filled.Menu,
                        contentDescription = "Open Menu",
                        hazeState = if (isLowEnd) null else hazeState
                    )
                } else if (showBackButton) {
                    FrostedIconButton(
                        onClick = { onClose() },
                        icon = if (useCloseIcon) Icons.Filled.Close else Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (useCloseIcon) "Close Viewer" else "Navigate Back",
                        hazeState = if (isLowEnd) null else hazeState
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(buttonSize)
                            .clearAndSetSemantics {}
                            .focusProperties { canFocus = false }
                    )
                }

                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics {}
                )
                Spacer(
                    modifier = Modifier
                        .width(10.dp)
                        .clearAndSetSemantics {}
                )

                if (showExpandIcon) {
                    Spacer(
                        modifier = Modifier
                            .width(10.dp)
                            .clearAndSetSemantics {}
                    )
                    FrostedIconButton(
                        onClick = onExpandClick,
                        icon = if (isExpanded) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull,
                        contentDescription = if (isExpanded) "Collapse editor" else "Expand editor",
                        hazeState = if (isLowEnd) null else hazeState
                    )
                    Spacer(
                        modifier = Modifier
                            .width(10.dp)
                            .clearAndSetSemantics {}
                    )
                }

                if (topBarMode == GradientTopBarMode.Default || topBarMode == GradientTopBarMode.ViewerMode) {
                    FrostedIconButton(
                        onClick = { onShowMenuChange(true) },
                        icon = Icons.Filled.MoreVert,
                        contentDescription = "More Options",
                        hazeState = if (isLowEnd) null else hazeState
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(buttonSize)
                            .clearAndSetSemantics {}
                            .focusProperties { canFocus = false }
                    )
                }
            }
        }
    }

    // Overlay menu: lives in the parent Box (outside the top bar's AnimatedVisibility)
    // so its fillMaxSize covers the whole screen and tap-outside-to-dismiss works everywhere.
    // The anchor mirrors the top bar Row layout, so the menu's top-right corner lands exactly
    // in the top-right corner of the ⋮ button: status bar inset + topPadding from the top,
    // horizontalPadding from the end.
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    CompositionLocalProvider(
        LocalDropdownAnchor provides DropdownAnchor(
            top = statusBarTop + topPadding,
            end = horizontalPadding
        )
    ) {
        menuContent()
    }
}

@Composable
@Preview(name = "Phone - Default", showBackground = true, device = Devices.PIXEL_6)
fun PreviewTopBarPhone() {
    val hazeState = rememberHazeState()

    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.test_photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            GradientTopBar(
                topBarMode = GradientTopBarMode.Default,
                hazeState = hazeState,
                isUiChromeVisible = true,
                showDrawerButton = false,
                onShowMenuChange = {},
                onClose = {}
            )
        }
    }
}

// ----------------------------------------------------
// Expanded Screen Preview (Tablet - Embedded ActionBar)
// ----------------------------------------------------
@Composable
@Preview(name = "Tablet - Embedded Viewer ActionBar", showBackground = true, device = Devices.TABLET)
fun PreviewTopBarTabletWithActionBar() {
    val hazeState = rememberHazeState()

    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.test_photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            GradientTopBar(
                topBarMode = GradientTopBarMode.ViewerMode,
                hazeState = hazeState,
                isUiChromeVisible = true,
                showDrawerButton = false,
                onShowMenuChange = {},
                onClose = {}
            )
        }
    }
}

@Composable
@Preview(name = "Embedded Viewer ActionBar with Menu", showBackground = true, device = Devices.PIXEL_6)
fun PreviewTopBarWithActionBarMenu() {
    val hazeState = rememberHazeState()

    AppTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.test_photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            GradientTopBar(
                topBarMode = GradientTopBarMode.ViewerMode,
                hazeState = hazeState,
                isUiChromeVisible = true,
                showDrawerButton = true,
                onShowMenuChange = {},
                onClose = {},
                menuContent = {
                    NoteEditDropMenu(
                        hazeState = hazeState,
                        expanded = true,
                        onDismissRequest = { },
                        onTrashClick = { },
                    )
                }
            )
        }
    }
}