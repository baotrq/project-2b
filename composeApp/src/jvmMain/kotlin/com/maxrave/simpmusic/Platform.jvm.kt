package com.maxrave.simpmusic


actual fun getPlatform(): Platform = Platform.Desktop
actual fun jvmOsName(): String = System.getProperty("os.name") ?: "jvm"
