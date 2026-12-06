package com.maxrave.simpmusic.playbacksync

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal actual fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

internal actual fun aesGcmSeal(
    key: ByteArray,
    plain: ByteArray,
    aad: ByteArray?,
): ByteArray {
    val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
    if (aad != null) cipher.updateAAD(aad)
    return nonce + cipher.doFinal(plain)
}

internal actual fun aesGcmOpen(
    key: ByteArray,
    sealed: ByteArray,
    aad: ByteArray?,
): ByteArray {
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, 12))
    if (aad != null) cipher.updateAAD(aad)
    return cipher.doFinal(sealed, 12, sealed.size - 12)
}
