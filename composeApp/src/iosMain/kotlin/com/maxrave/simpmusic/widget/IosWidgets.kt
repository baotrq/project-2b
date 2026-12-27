package com.maxrave.simpmusic.widget

import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.logger.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform.getKoin
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIApplication
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.experimental.ExperimentalObjCName
import kotlin.native.ObjCName

/**
 * WidgetKit, implemented in Swift (WidgetSupport.swift): its API is Swift-only. The app keeps no App
 * Group (people sign the IPA themselves), so Swift also serves the feed's files to the widget extension
 * over a loopback-only server, which [reload] keeps alive. Exported through :iosFramework under this
 * exact name, as [com.maxrave.simpmusic.cast.CastBridge] is.
 */
@OptIn(ExperimentalObjCName::class)
@ObjCName("WidgetBridge", exact = true)
interface WidgetBridge {
    /** Reload the timelines and controls of these widget kinds. Called from a background thread. */
    fun reload(kinds: List<String>)
}

private var widgetBridge: WidgetBridge? = null

/** From the app delegate, before anything starts Koin. */
fun installWidgetBridge(bridge: WidgetBridge) {
    widgetBridge = bridge
}

/** The feed of this Koin generation: an in-process restart stops it and starts another. */
internal object IosWidgets {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var feed: WidgetFeed? = null

    fun start() {
        stop()
        feed =
            WidgetFeed(widgetDirectory()) { kinds -> widgetBridge?.reload(kinds.toList()) }
                .also { it.start() }
    }

    fun stop() {
        feed?.stop()
        feed = null
    }

    suspend fun command(name: String) {
        val command = WidgetCommand.of(name)
        if (command == null) {
            Logger.w("Widget", "Unknown command $name")
            return
        }
        val handler = getKoin().get<MediaPlayerHandler>()
        feed?.publishAfter(command) {
            // The intent returns before the song has loaded; iOS must not suspend the app until it plays.
            val task = withContext(Dispatchers.Main) { UIApplication.sharedApplication.beginBackgroundTaskWithExpirationHandler(null) }
            sendWidgetCommand(scope, handler, command) {
                dispatch_async(dispatch_get_main_queue()) { UIApplication.sharedApplication.endBackgroundTask(task) }
            }
        }
    }
}

/** Caches: everything in it can be rebuilt. Swift reads the same path (WidgetSupport.swift). */
private fun widgetDirectory(): String =
    (NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String) + "/Widgets"
