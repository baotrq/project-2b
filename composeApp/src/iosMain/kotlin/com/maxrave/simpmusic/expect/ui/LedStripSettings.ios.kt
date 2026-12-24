package com.maxrave.simpmusic.expect.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable

// Not supported on iOS: the LED strip is an Android Bluetooth feature.
@Composable
actual fun ColumnScope.LedStripSettingItems() = Unit
