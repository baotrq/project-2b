package com.maxrave.simpmusic

import com.maxrave.common.AppIdentity
import com.maxrave.data.di.loader.loadAllModules
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.di.viewModelModule
import org.koin.core.context.loadKoinModules
import org.koin.core.context.startKoin
import platform.Foundation.NSBundle
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIDevice

private var started = false

/**
 * Starts Koin and file logging, like Android's Application.onCreate and Desktop's runDesktopApp.
 * Called once from the Swift App's init; a second call does nothing.
 */
@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
fun initKoin() {
    if (started) return
    started = true

    val caches = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).firstOrNull() as? String
    if (caches != null) Logger.enableFileLogging("$caches/logs")

    val identity =
        AppIdentity(
            applicationId = NSBundle.mainBundle.bundleIdentifier ?: "com.baotrq.simpmusic",
            versionName = BuildKonfig.versionName,
            platform = "iOS ${UIDevice.currentDevice.systemVersion}",
            isDevBuild = kotlin.native.Platform.isDebugBinary,
        )
    startKoin {
        loadAllModules(identity)
        loadKoinModules(viewModelModule)
    }
}
