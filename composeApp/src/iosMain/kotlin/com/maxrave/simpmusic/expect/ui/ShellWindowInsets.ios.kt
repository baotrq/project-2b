package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import platform.Foundation.NSNotificationCenter

@Composable
actual fun ShellWindowInsets(
    enabled: Boolean,
    color: Color,
) {
    // The bars are taken off above Compose, as on Android: SimpMusicApp.swift keeps the Compose view
    // inside the safe area while this is on, and paints the strips around it in the window colour.
    DisposableEffect(enabled, color) {
        post(enabled, color)
        onDispose { if (enabled) post(false, color) }
    }
}

private fun post(
    enabled: Boolean,
    color: Color,
) {
    NSNotificationCenter.defaultCenter.postNotificationName(
        aName = "SimpMusicShellInsets",
        `object` = null,
        userInfo =
            mapOf<Any?, Any>(
                "enabled" to enabled,
                "red" to color.red.toDouble(),
                "green" to color.green.toDouble(),
                "blue" to color.blue.toDouble(),
            ),
    )
}
