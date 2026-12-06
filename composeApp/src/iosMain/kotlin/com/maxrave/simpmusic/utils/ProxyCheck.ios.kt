package com.maxrave.simpmusic.utils

// Not supported on iOS yet: the player does not use the proxy there, so never report it unreachable.
internal actual fun canConnectTcp(
    host: String,
    port: Int,
    timeoutMs: Int,
): Boolean = true
