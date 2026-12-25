package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

/**
 * Makes the window a video screen while composed: no system bars, and held sideways while [sideways]
 * (upright otherwise). Android only; elsewhere the window is the user's to size.
 */
@Composable
expect fun VideoWindow(sideways: Boolean)

/**
 * Tells when the phone itself is turned: [onSideways] when it goes from upright to lying on its side,
 * [onUpright] when it comes back. Only a turn made while [enabled] counts, never the way the phone was
 * held to begin with. Quiet while the system's auto-rotate is off, and on anything but an Android phone.
 */
@Composable
expect fun WatchPhoneTilt(
    enabled: Boolean,
    onSideways: () -> Unit = {},
    onUpright: () -> Unit = {},
)

/**
 * Whether this is an Android phone, however its window is turned. Its window is wide only while the
 * full-screen video lies sideways, and is no tablet's even then.
 */
@Composable
expect fun isPhoneScreen(): Boolean
