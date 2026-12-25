package com.chung.fluidnotes.views.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp
import com.chung.fluidnotes.ui.theme.AppTheme
import com.chung.fluidnotes.utils.Utils
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.launch

@Composable
fun AppNavDrawer(
    drawerState: DrawerState,
    onSettingsClick: () -> Unit,
    onTrashedNotesClick: () -> Unit,
    hazeState: HazeState,
    gesturesEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val isLowEnd = remember(context) { Utils.isLowEndDevice(context) }
    val blurTexture = AppTheme.frostedTexture

    // Keyboard: move focus into the drawer when it opens (ignored in touch mode)
    val firstItemFocus = remember { FocusRequester() }
    val isOpening = drawerState.targetValue == DrawerValue.Open
    LaunchedEffect(isOpening) {
        if (isOpening) firstItemFocus.requestFocus()
    }

    fun navigate(action: () -> Unit) {
        scope.launch {
            action()
            drawerState.close()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = Color.Transparent,
                drawerTonalElevation = 0.dp,
                // Insets are handled inside the glass Column so the blur extends under the system bars
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (!isLowEnd) {
                                Modifier.hazeBlur(
                                    input = HazeInput.Sources(hazeState),
                                    style = blurTexture.then { blurRadius(35.dp) },
                                    performanceMode = HazePerformanceMode.Performance
                                )
                            } else {
                                Modifier.background(AppTheme.controlsBackground.copy(alpha = 1f))
                            }
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        // Keep Tab inside the drawer while it's open
                        .focusProperties {
                            onExit = {
                                if (drawerState.targetValue == DrawerValue.Open) cancelFocusChange()
                            }
                        }
                        .focusGroup()
                        // Esc closes the drawer
                        .onPreviewKeyEvent { event ->
                            if (event.key == Key.Escape && event.type == KeyEventType.KeyDown) {
                                scope.launch { drawerState.close() }
                                true
                            } else false
                        }
                        .verticalScroll(rememberScrollState())
                ) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Fluid Notes",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleLarge,
                        color = AppTheme.controlsForeground
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(Modifier.height(8.dp))

                    DrawerItem(
                        text = "Trashed Notes",
                        icon = Icons.Outlined.Delete,
                        onClick = { navigate(onTrashedNotesClick) },
                        modifier = Modifier
                            .focusRequester(firstItemFocus)
                            .focusProperties { canFocus = drawerState.targetValue == DrawerValue.Open }
                    )
                    DrawerItem(
                        text = "Settings",
                        icon = Icons.Outlined.Settings,
                        onClick = { navigate(onSettingsClick) },
                        modifier = Modifier
                            .focusProperties { canFocus = drawerState.targetValue == DrawerValue.Open }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        },
        // The root-level hazeBlur was removed: it wrapped the hazeSource it was sampling
        // (ancestor of its own source), so it either blurred nothing or fought the sheet's blur.
        content = content
    )
}

/** Drawer entry with its own focus state, so only the focused item draws the ring. */
@Composable
private fun DrawerItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    // Ring only while navigating by keyboard; touching or clicking hides it
    val showRing = isFocused && LocalInputModeManager.current.inputMode == InputMode.Keyboard

    NavigationDrawerItem(
        label = { Text(text) },
        selected = false,
        icon = { Icon(imageVector = icon, contentDescription = null) },
        // Transparent items so the glass shows through
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            selectedContainerColor = Color.Transparent
        ),
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        modifier = modifier.border(
            width = if (showRing) 3.dp else 0.dp,
            color = if (showRing) AppTheme.controlsTint.copy(alpha = 0.4f) else Color.Transparent,
            shape = CircleShape // match the item's pill shape
        )
    )
}