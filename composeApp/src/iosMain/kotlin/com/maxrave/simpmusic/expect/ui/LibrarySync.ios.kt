package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

// Not supported on iOS yet: closes at once instead of leaving the caller's flag set.
@Composable
actual fun LibrarySyncDialog(onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { onDismiss() }
}

actual fun restartAfterSyncedSettings() = Unit
