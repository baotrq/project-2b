package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.maxrave.simpmusic.expect.holdOrientations
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIDevice
import platform.UIKit.UIDeviceOrientation
import platform.UIKit.UIDeviceOrientationDidChangeNotification
import platform.UIKit.UIInterfaceOrientationMaskLandscape
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIUserInterfaceIdiomPhone

// Sideways, the phone hides its status bar by itself.
@Composable
actual fun VideoWindow(
    sideways: Boolean,
    onLeave: () -> Unit,
) {
    LaunchedEffect(sideways) {
        holdOrientations(
            when {
                sideways -> UIInterfaceOrientationMaskLandscape
                isPhone() -> UIInterfaceOrientationMaskPortrait
                else -> null
            },
        )
    }
    DisposableEffect(Unit) { onDispose { holdOrientations(null) } }
}

@Composable
actual fun WatchPhoneTilt(
    enabled: Boolean,
    onSideways: () -> Unit,
    onUpright: () -> Unit,
) {
    val sideways by rememberUpdatedState(onSideways)
    val upright by rememberUpdatedState(onUpright)
    if (!enabled || !isPhone()) return
    DisposableEffect(Unit) {
        val device = UIDevice.currentDevice
        device.beginGeneratingDeviceOrientationNotifications()
        // Null while it is not known yet; lying flat says nothing, so whatever was before still holds.
        var settled = lying()
        val observer =
            NSNotificationCenter.defaultCenter.addObserverForName(
                UIDeviceOrientationDidChangeNotification,
                null,
                NSOperationQueue.mainQueue,
            ) { _ ->
                val now = lying() ?: return@addObserverForName
                if (now == settled) return@addObserverForName
                val first = settled == null
                settled = now
                if (!first) {
                    if (now) sideways() else upright()
                }
            }
        onDispose {
            NSNotificationCenter.defaultCenter.removeObserver(observer)
            device.endGeneratingDeviceOrientationNotifications()
        }
    }
}

private fun lying(): Boolean? =
    when (UIDevice.currentDevice.orientation) {
        UIDeviceOrientation.UIDeviceOrientationLandscapeLeft, UIDeviceOrientation.UIDeviceOrientationLandscapeRight -> true
        UIDeviceOrientation.UIDeviceOrientationPortrait -> false
        else -> null
    }

private fun isPhone(): Boolean = UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPhone

@Composable
actual fun isPhoneScreen(): Boolean = isPhone()
