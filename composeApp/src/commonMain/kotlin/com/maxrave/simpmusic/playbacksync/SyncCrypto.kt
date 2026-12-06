package com.maxrave.simpmusic.playbacksync

// AES-256-GCM and SHA-256 for the sync key. Android and Desktop use the JDK; iOS has no AES-GCM
// without CryptoKit, so playback sync and setup handoff stay off there.

internal expect fun sha256(data: ByteArray): ByteArray

/** `nonce(12) || ciphertext || tag`. [key] is 32 bytes. */
internal expect fun aesGcmSeal(
    key: ByteArray,
    plain: ByteArray,
    aad: ByteArray?,
): ByteArray

/** Inverse of [aesGcmSeal]; throws when the tag does not match. */
internal expect fun aesGcmOpen(
    key: ByteArray,
    sealed: ByteArray,
    aad: ByteArray?,
): ByteArray
