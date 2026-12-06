package com.maxrave.simpmusic

actual fun getPlatform(): Platform = Platform.Android
actual fun jvmOsName(): String = System.getProperty("os.name") ?: "jvm"
