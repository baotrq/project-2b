package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

// Not supported on iOS yet: no QR scanner. Closes at once instead of leaving the caller's flag set.
@Composable
actual fun PlaybackSyncScanSheet(
    title: String,
    hint: String,
    onScanned: (String) -> Boolean,
    onDismiss: () -> Unit,
    secondary: Pair<String, () -> Unit>?,
) {
    LaunchedEffect(Unit) { onDismiss() }
}
