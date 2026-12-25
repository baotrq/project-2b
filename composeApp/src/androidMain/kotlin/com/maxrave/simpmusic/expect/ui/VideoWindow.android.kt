package com.maxrave.simpmusic.expect.ui

import android.content.pm.ActivityInfo
import android.os.SystemClock
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.maxrave.simpmusic.extension.findActivity
import com.maxrave.simpmusic.extension.holdOrientation
import com.maxrave.simpmusic.extension.isPhoneSizedScreen

@Composable
actual fun VideoWindow(
    sideways: Boolean,
    onLeave: () -> Unit,
) {
    val activity = LocalContext.current.findActivity()
    LaunchedEffect(activity, sideways) {
        activity.holdOrientation(
            when {
                // Either way round, whichever the phone is held.
                sideways -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                activity.isPhoneSizedScreen -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            },
        )
    }
    DisposableEffect(activity) {
        val window = activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            bars.show(WindowInsetsCompat.Type.systemBars())
            activity.holdOrientation(null)
        }
    }
}

// How far off straight the phone may be held and still count, in degrees, and for how long.
private const val UPRIGHT_WITHIN = 25
private const val SIDEWAYS_WITHIN = 25
private const val HELD_FOR_MS = 250L

@Composable
actual fun WatchPhoneTilt(
    enabled: Boolean,
    onSideways: () -> Unit,
    onUpright: () -> Unit,
) {
    val context = LocalContext.current
    val sideways by rememberUpdatedState(onSideways)
    val upright by rememberUpdatedState(onUpright)
    if (!enabled || !isPhoneScreen()) return
    DisposableEffect(context) {
        val listener =
            object : OrientationEventListener(context) {
                private var settled: Boolean? = null
                private var candidate: Boolean? = null
                private var since = 0L

                override fun onOrientationChanged(degrees: Int) {
                    // Unknown is a phone lying flat: whatever it was before still holds.
                    if (degrees == ORIENTATION_UNKNOWN) return
                    val lying =
                        when {
                            degrees <= UPRIGHT_WITHIN || degrees >= 360 - UPRIGHT_WITHIN -> false
                            degrees in 90 - SIDEWAYS_WITHIN..90 + SIDEWAYS_WITHIN -> true
                            degrees in 270 - SIDEWAYS_WITHIN..270 + SIDEWAYS_WITHIN -> true
                            else -> null
                        }
                    val now = SystemClock.uptimeMillis()
                    if (lying != candidate) {
                        candidate = lying
                        since = now
                    }
                    if (lying == null || lying == settled || now - since < HELD_FOR_MS) return
                    val first = settled == null
                    settled = lying
                    if (first || !autoRotateOn()) return
                    if (lying) sideways() else upright()
                }

                private fun autoRotateOn(): Boolean =
                    Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
            }
        if (listener.canDetectOrientation()) listener.enable()
        onDispose { listener.disable() }
    }
}

@Composable
actual fun isPhoneScreen(): Boolean {
    val activity = LocalContext.current.findActivity()
    // The configuration is a key: opening a Fold makes it a large screen.
    val configuration = LocalConfiguration.current
    return remember(activity, configuration.smallestScreenWidthDp) { activity.isPhoneSizedScreen }
}
