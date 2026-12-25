package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import com.maxrave.simpmusic.expect.DesktopFullscreen
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first

@Composable
actual fun VideoWindow(
    sideways: Boolean,
    onLeave: () -> Unit,
) {
    val leave by rememberUpdatedState(onLeave)
    DisposableEffect(Unit) {
        // A window that was full screen already stays so afterwards.
        val entered = !DesktopFullscreen.isFullscreen
        if (entered) DesktopFullscreen.toggle()
        // Esc belongs to this screen while it shows, or it would only take the window out of full screen.
        DesktopFullscreen.onEscape = { leave() }
        onDispose {
            DesktopFullscreen.onEscape = null
            if (entered && DesktopFullscreen.isFullscreen) DesktopFullscreen.toggle()
        }
    }
    // F11, or the green button on macOS, leaves the video along with full screen.
    LaunchedEffect(Unit) {
        snapshotFlow { DesktopFullscreen.isFullscreen }.dropWhile { !it }.first { !it }
        leave()
    }
}

@Composable
actual fun WatchPhoneTilt(
    enabled: Boolean,
    onSideways: () -> Unit,
    onUpright: () -> Unit,
) = Unit

@Composable
actual fun isPhoneScreen(): Boolean = false
