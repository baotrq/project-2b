package com.maxrave.simpmusic

import com.maxrave.data.player.IosStreamRelay
import com.maxrave.data.player.handleBackgroundDownloadEvents
import com.maxrave.ktorext.network.secureDnsHook
import com.maxrave.domain.data.player.AppOnScreen
import com.maxrave.domain.utils.Telemetry
import com.maxrave.domain.utils.TelemetrySink
import com.maxrave.data.io.migrateIosStorage
import com.maxrave.logger.Logger
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import com.maxrave.simpmusic.background.IosBackgroundWork
import org.koin.mp.KoinPlatform
import platform.WebKit.WKNavigationDelegateProtocol
import kotlin.experimental.ExperimentalObjCName
import kotlin.native.ObjCName

/**
 * From SimpMusicApp.init(): background tasks must be registered before launch finishes. The storage
 * move runs first, since this is the earliest Kotlin code of a launch and a background refresh or a
 * download session can touch the app's files before the UI exists.
 */
fun iosAppDidLaunch() {
    migrateIosStorage()
    IosBackgroundWork.register()
}

/** Every time the scene becomes active, as Android's MainActivity.onStart. */
fun iosAppDidBecomeActive() {
    AppOnScreen.set(true)
    // Again on return: a link handed out in the background may have used up the background hook's
    // check before iOS suspended the app and took the socket back.
    IosStreamRelay.checkOnNextUse()
    if (KoinPlatform.getKoinOrNull() == null) return
    IosBackgroundWork.onForeground()
}

/**
 * Nothing is drawn until the next activation; audio keeps playing. iOS may suspend the app from here
 * and take the stream relay's socket back, so the relay checks it on its next use.
 */
fun iosAppDidEnterBackground() {
    AppOnScreen.set(false)
    IosStreamRelay.checkOnNextUse()
}

/** From the app delegate, for downloads that finished while the app was suspended or not running. */
fun iosHandleBackgroundSessionEvents(
    identifier: String,
    completion: () -> Unit,
) = handleBackgroundDownloadEvents(identifier, completion)

/** From the app delegate, before anything starts Koin, where the widget feed begins. */
fun iosSetWidgetBridge(bridge: com.maxrave.simpmusic.widget.WidgetBridge) =
    com.maxrave.simpmusic.widget.installWidgetBridge(bridge)

/**
 * A widget button or the Control Center toggle, from the intent's perform() in the app's process. iOS may
 * have launched the app in the background just for this, with no UI, so the app is set up first.
 * [completion] runs when the command has taken effect.
 */
fun iosWidgetCommand(
    name: String,
    completion: () -> Unit,
) {
    MainScope().launch {
        try {
            initializeIosApp()
            com.maxrave.simpmusic.widget.IosWidgets.command(name)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w("Widget", "Command $name failed: ${e.message}")
        } finally {
            completion()
        }
    }
}

/** From the app delegate once GoogleCast's context exists. */
fun iosSetCastBridge(bridge: com.maxrave.simpmusic.cast.CastBridge) = com.maxrave.simpmusic.cast.installCastBridge(bridge)

/**
 * Secure DNS, implemented in Swift (SimpMusicApp.swift) with Network's privacy context: its C API cannot be
 * used from Kotlin/Native (see ktorExt's [secureDnsHook]). Called on whichever thread the settings change on.
 */
@OptIn(ExperimentalObjCName::class)
@ObjCName("SecureDnsBridge", exact = true)
interface SecureDnsBridge {
    /** A null [url] turns the requirement off. */
    fun apply(
        url: String?,
        serverAddresses: List<String>,
    )
}

/** From the app delegate, before Koin starts: the hook only hears of changes made after it is set. */
fun iosSetSecureDnsBridge(bridge: SecureDnsBridge) {
    secureDnsHook = bridge::apply
}

/**
 * Usage statistics, implemented in Swift (SimpMusicApp.swift): Sentry's metrics API is Swift-only, with no
 * Objective-C side Kotlin/Native could call. What is sent and when stays in common code (Telemetry).
 * Exported through :iosFramework under this exact name, as [com.maxrave.simpmusic.cast.CastBridge] is.
 */
@OptIn(ExperimentalObjCName::class)
@ObjCName("MetricsBridge", exact = true)
interface MetricsBridge {
    fun count(
        name: String,
        attributes: Map<String, String>,
    )

    fun add(
        name: String,
        value: Double,
        attributes: Map<String, String>,
    )

    /** Blocking: Telemetry calls it off the main thread. */
    fun flush()

    /** The `app.open` launch transaction Android and Desktop send; Sentry KMP has no transaction API. */
    fun appOpen()
}

/** Set by the app delegate, which runs before [initializeIosApp] starts Sentry and sends `app.open` through it. */
internal var sentryBridge: MetricsBridge? = null

/** From the app delegate. Only when this build reports to Sentry, as Android and Desktop install their sink. */
fun iosSetMetricsBridge(bridge: MetricsBridge) {
    if (BuildKonfig.sentryDsnIos.isEmpty()) return
    sentryBridge = bridge
    Telemetry.sink =
        object : TelemetrySink {
            override fun count(
                name: String,
                attributes: Map<String, String>,
            ) = bridge.count(name, attributes)

            override fun add(
                name: String,
                value: Double,
                attributes: Map<String, String>,
            ) = bridge.add(name, value, attributes)

            override fun flush() = bridge.flush()
        }
}

/**
 * Keeps the in-app login WebViews (Cookies.ios.kt) from handing universal links to installed apps: after
 * Google's sign-in, `www.youtube.com/signin` opened the YouTube app and left the WebView blank. Implemented
 * in Swift (SimpMusicApp.swift) because the fix is WebKit's `_WKNavigationActionPolicyAllowWithoutTryingAppLink`
 * (`WKNavigationActionPolicyAllow + 2`, WKNavigationDelegatePrivate.h), and Kotlin/Native imports
 * WKNavigationActionPolicy as a strict enum that cannot carry that value. [wrap] returns a delegate that answers
 * every navigation with it and forwards every other callback to [delegate] unchanged.
 */
@OptIn(ExperimentalObjCName::class)
@ObjCName("WebViewLinkBridge", exact = true)
interface WebViewLinkBridge {
    fun wrap(delegate: WKNavigationDelegateProtocol): WKNavigationDelegateProtocol
}

/** Set by the app delegate before any screen exists; without it the WebViews use their own delegate. */
internal var webViewLinkBridge: WebViewLinkBridge? = null

/** From the app delegate. */
fun iosSetWebViewLinkBridge(bridge: WebViewLinkBridge) {
    webViewLinkBridge = bridge
}
