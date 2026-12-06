package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable

// Not supported on iOS yet: the system volume is the hardware buttons' job.
@Composable
actual fun rememberDeviceVolumeController(): DeviceVolumeController? = null
