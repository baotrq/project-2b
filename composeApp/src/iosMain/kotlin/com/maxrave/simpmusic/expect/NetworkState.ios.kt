package com.maxrave.simpmusic.expect

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_queue_create

// Emits when the path goes from unsatisfied to satisfied; the first report only sets the baseline.
actual fun networkBecameAvailable(): Flow<Unit> =
    callbackFlow {
        val monitor = nw_path_monitor_create()
        val queue = dispatch_queue_create("org.simpmusic.network", null)
        var wasSatisfied: Boolean? = null
        nw_path_monitor_set_update_handler(monitor) { path ->
            val satisfied = nw_path_get_status(path) == nw_path_status_satisfied
            if (wasSatisfied == false && satisfied) trySend(Unit)
            wasSatisfied = satisfied
        }
        nw_path_monitor_set_queue(monitor, queue)
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }
