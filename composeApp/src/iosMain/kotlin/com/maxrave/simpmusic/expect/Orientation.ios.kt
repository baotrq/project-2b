package com.maxrave.simpmusic.expect

import kotlinx.cinterop.useContents
import platform.UIKit.UIScreen

actual fun currentOrientation(): Orientation =
    UIScreen.mainScreen.bounds.let { bounds ->
        // CGRect is a struct on K/N: read width and height through useContents.
        bounds.useContents { if (size.width > size.height) Orientation.LANDSCAPE else Orientation.PORTRAIT }
    }
