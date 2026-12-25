package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

/**
 * Makes the window a video screen while composed: on Android no system bars, and held sideways while
 * [sideways] (upright otherwise); on Desktop the window goes full screen, as F11 does, and comes back as
 * it was. [onLeave] is called when the user asks Desktop to leave (Esc, F11).
 */
@Composable
expect fun VideoWindow(
    sideways: Boolean,
    onLeave: () -> Unit = {},
)

/**
 * Calls [onUpright] when the phone, once held on its side, is stood up again while [enabled]. Quiet
 * while Android's auto-rotate is off, and on anything but a phone. Laying the phone on its side does
 * nothing: full screen opens by its button alone.
 */
@Composable
expect fun WatchPhoneTilt(
    enabled: Boolean,
    onUpright: () -> Unit,
)

/**
 * Whether this is an Android phone, however its window is turned. Its window is wide only while the
 * full-screen video lies sideways, and is no tablet's even then.
 */
@Composable
expect fun isPhoneScreen(): Boolean
