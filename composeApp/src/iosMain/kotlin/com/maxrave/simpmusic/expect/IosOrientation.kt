package com.maxrave.simpmusic.expect

import com.maxrave.logger.Logger
import platform.UIKit.UIDevice
import platform.UIKit.UIInterfaceOrientationMask
import platform.UIKit.UIInterfaceOrientationMaskAll
import platform.UIKit.UIInterfaceOrientationMaskPortrait
import platform.UIKit.UIUserInterfaceIdiomPhone
import platform.UIKit.UIWindowSceneGeometryPreferencesIOS
import platform.UIKit.setNeedsUpdateOfSupportedInterfaceOrientations

// What the full-screen video asked for, or null while it is closed.
private var held: UIInterfaceOrientationMask? = null

/**
 * What the screen may turn to now, asked by the app delegate. As on Android (PhoneOrientationLock), a
 * phone stays in portrait unless a full-screen video holds another orientation; an iPad turns freely.
 */
fun iosSupportedOrientations(): ULong =
    held ?: if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPhone) {
        UIInterfaceOrientationMaskPortrait
    } else {
        UIInterfaceOrientationMaskAll
    }

/** Holds the screen at [mask] until called with null, which brings the usual rule back. */
internal fun holdOrientations(mask: UIInterfaceOrientationMask?) {
    held = mask
    val window = activeWindow() ?: return
    window.rootViewController?.setNeedsUpdateOfSupportedInterfaceOrientations()
    window.windowScene?.requestGeometryUpdateWithPreferences(
        UIWindowSceneGeometryPreferencesIOS(interfaceOrientations = iosSupportedOrientations()),
    ) { error -> Logger.w("Orientation", "Couldn't turn the screen: ${error?.localizedDescription}") }
}
