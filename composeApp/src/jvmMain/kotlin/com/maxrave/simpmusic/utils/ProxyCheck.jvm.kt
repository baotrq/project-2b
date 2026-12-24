package com.maxrave.simpmusic.utils

import java.net.InetSocketAddress
import java.net.Socket

internal actual fun canConnectTcp(
    host: String,
    port: Int,
    timeoutMs: Int,
): Boolean =
    runCatching {
        Socket().use { it.connect(InetSocketAddress(host, port), timeoutMs) }
    }.isSuccess
