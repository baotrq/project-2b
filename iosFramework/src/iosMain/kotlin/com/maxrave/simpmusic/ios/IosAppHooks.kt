package com.maxrave.simpmusic.ios

import com.maxrave.simpmusic.MetricsBridge
import com.maxrave.simpmusic.SecureDnsBridge
import com.maxrave.simpmusic.WebViewLinkBridge
import com.maxrave.simpmusic.cast.CastBridge
import com.maxrave.simpmusic.widget.WidgetBridge

fun iosAppDidLaunch() = com.maxrave.simpmusic.iosAppDidLaunch()

fun iosAppDidBecomeActive() = com.maxrave.simpmusic.iosAppDidBecomeActive()

fun iosAppDidEnterBackground() = com.maxrave.simpmusic.iosAppDidEnterBackground()

fun iosHandleBackgroundSessionEvents(
    identifier: String,
    completion: () -> Unit,
) = com.maxrave.simpmusic.iosHandleBackgroundSessionEvents(identifier, completion)

fun iosSetCastBridge(bridge: CastBridge) = com.maxrave.simpmusic.iosSetCastBridge(bridge)

fun iosSetMetricsBridge(bridge: MetricsBridge) = com.maxrave.simpmusic.iosSetMetricsBridge(bridge)

fun iosSetWebViewLinkBridge(bridge: WebViewLinkBridge) = com.maxrave.simpmusic.iosSetWebViewLinkBridge(bridge)

fun iosSetSecureDnsBridge(bridge: SecureDnsBridge) = com.maxrave.simpmusic.iosSetSecureDnsBridge(bridge)

fun iosSetWidgetBridge(bridge: WidgetBridge) = com.maxrave.simpmusic.iosSetWidgetBridge(bridge)

fun iosWidgetCommand(
    name: String,
    completion: () -> Unit,
) = com.maxrave.simpmusic.iosWidgetCommand(name, completion)

fun iosSupportedOrientations(): ULong = com.maxrave.simpmusic.expect.iosSupportedOrientations()

/** What Swift's GoogleCast listeners report (CastBridge.swift); composeApp's own object is not exported. */
object CastEvents {
    fun devicesChanged(
        ids: List<String>,
        names: List<String>,
        connectedId: String?,
    ) = com.maxrave.simpmusic.cast.CastEvents.devicesChanged(ids, names, connectedId)

    fun sessionChanged(deviceName: String?) = com.maxrave.simpmusic.cast.CastEvents.sessionChanged(deviceName)

    fun statusChanged(
        playing: Boolean,
        buffering: Boolean,
        positionMs: Long,
        durationMs: Long,
        finished: Boolean,
    ) = com.maxrave.simpmusic.cast.CastEvents.statusChanged(playing, buffering, positionMs, durationMs, finished)
}
