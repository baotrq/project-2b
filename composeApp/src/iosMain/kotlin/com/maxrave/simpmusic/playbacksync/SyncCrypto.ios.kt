package com.maxrave.simpmusic.playbacksync

// Not supported on iOS yet: AES-GCM needs CryptoKit, which Kotlin/Native cannot call.
// Playback sync is off until a server is saved, so nothing reaches these on a fresh install.

internal actual fun sha256(data: ByteArray): ByteArray = throw UnsupportedOperationException("sha256 is not supported on iOS yet")

internal actual fun aesGcmSeal(
    key: ByteArray,
    plain: ByteArray,
    aad: ByteArray?,
): ByteArray = throw UnsupportedOperationException("AES-GCM is not supported on iOS yet")

internal actual fun aesGcmOpen(
    key: ByteArray,
    sealed: ByteArray,
    aad: ByteArray?,
): ByteArray = throw UnsupportedOperationException("AES-GCM is not supported on iOS yet")
