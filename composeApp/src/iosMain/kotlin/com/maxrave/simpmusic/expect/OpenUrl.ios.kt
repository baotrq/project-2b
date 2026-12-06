package com.maxrave.simpmusic.expect

import com.maxrave.simpmusic.ui.topViewController
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.popoverPresentationController

actual fun openUrl(url: String) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    UIApplication.sharedApplication.openURL(nsUrl, options = emptyMap<Any?, Any>(), completionHandler = null)
}

actual fun shareUrl(
    title: String,
    url: String,
) {
    val nsUrl = NSURL.URLWithString(url) ?: return
    val sheet = UIActivityViewController(activityItems = listOf(nsUrl), applicationActivities = null)
    val top = topViewController() ?: return
    // On iPad a share sheet is a popover and crashes unless it is anchored to a view.
    sheet.popoverPresentationController?.sourceView = top.view
    top.presentViewController(sheet, animated = true, completion = null)
}
