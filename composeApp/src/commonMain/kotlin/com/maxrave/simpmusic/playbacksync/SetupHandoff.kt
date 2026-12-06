package com.maxrave.simpmusic.playbacksync

import kotlin.io.encoding.Base64

/**
 * Fork: the other direction of [PlaybackSyncSetup], for a device that cannot scan (no camera, or a
 * broken one). The device that wants to JOIN shows a receive code — its own addresses, a port it has
 * just opened and a one-time key — and the device that already syncs scans it and sends its setup
 * over the local network, sealed with that key. The same shape as signing in on the laptop.
 *
 * The key only ever travels on the screen, so nothing on the network can read or forge the setup;
 * the receiver still asks before joining. Plain TCP with a length prefix, no HTTP: both ends are this
 * app. The sockets live in the platform actuals (Android and Desktop; iOS has none yet).
 */
object SetupHandoff {
    internal const val PREFIX = "nhacnheo-sync-recv:1:"

    class Invite(
        val hosts: List<String>,
        val port: Int,
        val key: ByteArray,
    )

    fun isInvite(text: String) = text.trim().startsWith(PREFIX)

    /** `PREFIX` + `host,host;port;base64url(key)`. */
    fun decodeInvite(text: String): Invite? {
        val parts = text.trim().takeIf { it.startsWith(PREFIX) }?.removePrefix(PREFIX)?.split(';') ?: return null
        if (parts.size != 3) return null
        val hosts = parts[0].split(',').filter { it.isNotBlank() }
        val port = parts[1].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        val key =
            runCatching { Base64.UrlSafe.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(parts[2]) }
                .getOrNull()
                ?.takeIf { it.size == 32 } ?: return null
        return if (hosts.isEmpty()) null else Invite(hosts, port, key)
    }

    /** A port held open while the receive code is on screen. Close it when the code goes away. */
    interface Receiver : AutoCloseable {
        val invite: String
        val hosts: List<String>

        /**
         * Waits for a valid setup and returns it. Connections that do not carry one (anything else on
         * the network poking the port) are dropped and the wait goes on. Cancellable.
         */
        suspend fun receive(): PlaybackSyncSetup.Setup

        companion object {
            /** Opens a port; null when this device has no address another device could reach. */
            suspend fun open(): Receiver? = openSetupReceiver()
        }
    }

    /** Sends [setup] to the device that showed [invite]. True once it has taken the setup. */
    suspend fun send(
        invite: Invite,
        setup: PlaybackSyncSetup.Setup,
    ): Boolean = sendSetup(invite, PlaybackSyncSetup.encode(setup).encodeToByteArray())
}

/** Platform sockets for [SetupHandoff.Receiver.open]; null where this device cannot listen. */
internal expect suspend fun openSetupReceiver(): SetupHandoff.Receiver?

/** Platform sockets for [SetupHandoff.send]: delivers [plainSetup] sealed under the invite's key. */
internal expect suspend fun sendSetup(
    invite: SetupHandoff.Invite,
    plainSetup: ByteArray,
): Boolean
