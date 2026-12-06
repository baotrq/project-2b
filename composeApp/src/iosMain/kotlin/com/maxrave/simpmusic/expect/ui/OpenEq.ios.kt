package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

// Not supported on iOS: there is no system equalizer to open.
@Composable
actual fun openEqResult(audioSessionId: Int): OpenEqLauncher =
    object : OpenEqLauncher {
        override fun launch() = Unit
    }
