package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

@Composable
actual fun VideoWindow(sideways: Boolean) = Unit

@Composable
actual fun WatchPhoneTilt(
    enabled: Boolean,
    onSideways: () -> Unit,
    onUpright: () -> Unit,
) = Unit

@Composable
actual fun isPhoneScreen(): Boolean = false
