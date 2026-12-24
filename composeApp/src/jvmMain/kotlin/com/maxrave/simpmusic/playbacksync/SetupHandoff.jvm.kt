package com.maxrave.simpmusic.playbacksync

import com.maxrave.logger.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val TAG = "SetupHandoff"

private val AAD = "nhacnheo-sync-handoff/v1/setup".encodeToByteArray()
private const val MAX_BODY = 8 * 1024
private const val CONNECT_TIMEOUT_MS = 2_500
private const val READ_TIMEOUT_MS = 10_000
private const val OK: Int = 1

private class SocketReceiver(
    private val server: ServerSocket,
    private val key: ByteArray,
    override val hosts: List<String>,
) : SetupHandoff.Receiver {
    override val invite: String =
        SetupHandoff.PREFIX + hosts.joinToString(",") + ";" + server.localPort + ";" +
            Base64.getUrlEncoder().withoutPadding().encodeToString(key)

    override suspend fun receive(): PlaybackSyncSetup.Setup =
        withContext(Dispatchers.IO) {
            server.soTimeout = 500
            var received: PlaybackSyncSetup.Setup? = null
            while (received == null) {
                ensureActive()
                val socket =
                    try {
                        server.accept()
                    } catch (_: SocketTimeoutException) {
                        continue
                    }
                received =
                    socket.use { s ->
                        runCatching { handle(s) }
                            .onFailure { Logger.w(TAG, "Dropped a connection: ${it.message}") }
                            .getOrNull()
                    }
            }
            Logger.i(TAG, "Setup received")
            checkNotNull(received)
        }

    private fun handle(socket: Socket): PlaybackSyncSetup.Setup? {
        socket.soTimeout = READ_TIMEOUT_MS
        val input = DataInputStream(socket.getInputStream())
        val output = DataOutputStream(socket.getOutputStream())
        val length = input.readInt()
        if (length !in 13..MAX_BODY) return null
        val body = ByteArray(length).also { input.readFully(it) }
        val setup = openSetup(key, body)?.let { PlaybackSyncSetup.decode(it.decodeToString()) }
        output.writeByte(if (setup != null) OK else 0)
        output.flush()
        return setup
    }

    override fun close() {
        runCatching { server.close() }
    }
}

internal actual suspend fun openSetupReceiver(): SetupHandoff.Receiver? =
    withContext(Dispatchers.IO) {
        val hosts = localAddresses()
        if (hosts.isEmpty()) return@withContext null
        val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val server = ServerSocket().apply { bind(InetSocketAddress(0)) }
        Logger.i(TAG, "Waiting for a setup on port ${server.localPort}")
        SocketReceiver(server, key, hosts)
    }

internal actual suspend fun sendSetup(
    invite: SetupHandoff.Invite,
    plainSetup: ByteArray,
): Boolean =
    withContext(Dispatchers.IO) {
        val body = sealSetup(invite.key, plainSetup)
        for (host in invite.hosts) {
            ensureActive()
            val delivered =
                runCatching {
                    Socket().use { socket ->
                        socket.connect(InetSocketAddress(host, invite.port), CONNECT_TIMEOUT_MS)
                        socket.soTimeout = READ_TIMEOUT_MS
                        val output = DataOutputStream(socket.getOutputStream())
                        output.writeInt(body.size)
                        output.write(body)
                        output.flush()
                        DataInputStream(socket.getInputStream()).readByte().toInt() == OK
                    }
                }.onFailure { Logger.w(TAG, "Could not send to $host: ${it.message}") }
                    .getOrDefault(false)
            if (delivered) {
                Logger.i(TAG, "Setup sent to $host")
                return@withContext true
            }
        }
        false
    }

/**
 * Every up, non-loopback IPv4 address, minus container and hypervisor bridges, which exist only
 * inside this machine. Same rule as Login Sync's `reachableAddresses()`: private ranges are not
 * required, so a corporate LAN or a Tailscale address still works.
 */
private fun localAddresses(): List<String> =
    runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { runCatching { it.isUp && !it.isLoopback && !it.isVirtual }.getOrDefault(false) }
            .filterNot { nic -> BRIDGE_PREFIXES.any { nic.name.startsWith(it) } }
            .flatMap { it.inetAddresses.toList() }
            .filterIsInstance<Inet4Address>()
            .filterNot { it.isLoopbackAddress || it.isLinkLocalAddress }
            .map { it.hostAddress }
            .distinct()
    }.getOrDefault(emptyList())

private val BRIDGE_PREFIXES = listOf("docker", "br-", "veth", "virbr", "vboxnet", "vmnet", "podman", "cni")

private fun sealSetup(
    key: ByteArray,
    plain: ByteArray,
): ByteArray {
    val nonce = ByteArray(12).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
    cipher.updateAAD(AAD)
    return nonce + cipher.doFinal(plain)
}

private fun openSetup(
    key: ByteArray,
    sealed: ByteArray,
): ByteArray? =
    runCatching {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, sealed, 0, 12))
        cipher.updateAAD(AAD)
        cipher.doFinal(sealed, 12, sealed.size - 12)
    }.getOrNull()
