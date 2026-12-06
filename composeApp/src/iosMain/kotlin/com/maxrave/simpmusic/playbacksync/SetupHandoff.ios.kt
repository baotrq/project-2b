package com.maxrave.simpmusic.playbacksync

// Not supported on iOS yet: no listening sockets; "no network" is what the dialog shows for null.
internal actual suspend fun openSetupReceiver(): SetupHandoff.Receiver? = null

internal actual suspend fun sendSetup(
    invite: SetupHandoff.Invite,
    plainSetup: ByteArray,
): Boolean = false
