package com.maxrave.simpmusic.ui

import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/** The view controller on top of the key window's stack, or null before a window exists. */
@Suppress("DEPRECATION")
internal fun topViewController(): UIViewController? {
    var top = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (top?.presentedViewController != null) top = top.presentedViewController
    return top
}
