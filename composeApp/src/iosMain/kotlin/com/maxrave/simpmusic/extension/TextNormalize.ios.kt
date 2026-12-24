package com.maxrave.simpmusic.extension

import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCanonicalMapping

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun String.normalizeNfd(): String = (this as NSString).decomposedStringWithCanonicalMapping
