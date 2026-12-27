package com.maxrave.simpmusic.widget

import com.maxrave.domain.mediaservice.handler.LaunchRestoreGate
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.PlayerEvent
import com.maxrave.logger.Logger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** What a widget button or the Control Center toggle asks for. The strings are the ones Swift sends. */
enum class WidgetCommand(
    val id: String,
) {
    PlayPause("playpause"),
    Play("play"),
    Pause("pause"),
    Next("next"),
    Previous("previous"),
    ;

    companion object {
        fun of(id: String): WidgetCommand? = entries.firstOrNull { it.id == id }
    }
}

private val RESTORE_WAIT = 6.seconds
private val START_WAIT = 3.seconds

// A restore cut off half way would leave a partial queue, so it outlives a command that stops waiting.
private val restoreScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

/**
 * Runs a widget's command. The app may have been launched just for it, with an empty player: the saved
 * queue is then restored first. [onSent] is called once the player has the command; the function itself
 * returns when a play command has started playing, or after a short wait.
 */
suspend fun runWidgetCommand(
    handler: MediaPlayerHandler,
    command: WidgetCommand,
    onSent: () -> Unit = {},
) = withContext(Dispatchers.Main) {
    val player = handler.player
    val wantsPlay =
        when (command) {
            WidgetCommand.Play -> true
            WidgetCommand.PlayPause -> !player.playWhenReady
            WidgetCommand.Next, WidgetCommand.Previous -> true
            WidgetCommand.Pause -> false
        }
    val cold = player.mediaItemCount == 0
    if (cold) {
        if (!wantsPlay) return@withContext
        // Restores and plays. It also waits for the launch restore already under way.
        val restore =
            restoreScope.async {
                LaunchRestoreGate.await()
                handler.restoreQueueAndPlay()
            }
        val restored = withTimeoutOrNull(RESTORE_WAIT) { restore.await() }
        if (restored != true || player.mediaItemCount == 0) {
            Logger.i("Widget", "No saved queue to play")
            return@withContext
        }
    }
    when (command) {
        WidgetCommand.Next -> handler.onPlayerEvent(PlayerEvent.Next)
        WidgetCommand.Previous -> handler.onPlayerEvent(PlayerEvent.Previous)
        // Cold, the restore has already started it.
        else ->
            if (wantsPlay) {
                if (!cold && !player.isPlaying) handler.onPlayerEvent(PlayerEvent.PlayPause)
            } else if (player.isPlaying) {
                handler.onPlayerEvent(PlayerEvent.PlayPause)
            } else {
                // Still loading: PlayPause would start it instead.
                player.pause()
            }
    }
    onSent()
    if (wantsPlay) {
        withTimeoutOrNull(START_WAIT) { while (!player.isPlaying) delay(100.milliseconds) }
    }
}

/** Hands the player [command] and returns as soon as it has it; [scope] sees the start through. */
internal suspend fun sendWidgetCommand(
    scope: CoroutineScope,
    handler: MediaPlayerHandler,
    command: WidgetCommand,
    onFinished: () -> Unit = {},
) {
    val sent = CompletableDeferred<Unit>()
    scope.launch {
        try {
            runWidgetCommand(handler, command) { sent.complete(Unit) }
        } finally {
            // Also when there was nothing to play.
            sent.complete(Unit)
            onFinished()
        }
    }
    sent.await()
}
