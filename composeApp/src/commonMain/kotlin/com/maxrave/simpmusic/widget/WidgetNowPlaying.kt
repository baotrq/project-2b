package com.maxrave.simpmusic.widget

import com.maxrave.common.MERGING_DATA_TYPE
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.NowPlayingTrackState
import com.maxrave.domain.utils.toListName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** A song as a widget draws it. */
data class WidgetSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val coverUrl: String?,
)

data class WidgetPlayback(
    val song: WidgetSong? = null,
    val isPlaying: Boolean = false,
)

/** Follows the player and publishes what widgets draw. Nothing here is platform specific. */
class WidgetNowPlayingTracker(
    private val handler: MediaPlayerHandler,
) {
    private val _state = MutableStateFlow(WidgetPlayback())
    val state: StateFlow<WidgetPlayback> = _state.asStateFlow()

    /** Counts play and skip commands from a widget: see [holdingThroughLoads]. */
    private val playRequests = MutableStateFlow(0)

    /** A widget's button asked for music: show it as playing now, not once the song has loaded. */
    fun expectPlaying() = playRequests.update { it + 1 }

    fun start(scope: CoroutineScope): Job =
        scope.launch {
            combine(
                handler.nowPlayingState.map { it.toWidgetSong() }.keepingCover(),
                handler.controlState.map { it.isPlaying }.holdingThroughLoads(playRequests) { handler.player.playWhenReady },
            ) { song, playing -> WidgetPlayback(song, playing && song != null) }
                .collect { _state.value = it }
        }
}

/**
 * Every player reports "not playing" while the next song loads, which drew a play button for a moment
 * on each skip. A song that stops while the player still [wantsToPlay] is therefore shown as playing
 * for up to [LOAD_LIMIT], and so is one a widget just asked for ([playRequests]).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<Boolean>.holdingThroughLoads(
    playRequests: Flow<Int> = flowOf(0),
    wantsToPlay: () -> Boolean,
): Flow<Boolean> =
    flow {
        var shown = false
        var answered = 0
        emitAll(
            combine(this@holdingThroughLoads, playRequests, ::Pair).distinctUntilChanged().transformLatest { (playing, request) ->
                val asked = request != answered
                answered = request
                if (!playing && (shown || asked)) {
                    // Some players report a pause, or start, just before they note that it was asked for.
                    delay(PAUSE_SETTLES)
                    if (wantsToPlay()) {
                        shown = true
                        emit(true)
                    }
                    withTimeoutOrNull(LOAD_LIMIT) { while (wantsToPlay()) delay(LOAD_POLL) }
                }
                shown = playing
                emit(playing)
            },
        )
    }.distinctUntilChanged()

/** The queue and the song's row can name different covers for one song; the first one stays. */
internal fun Flow<WidgetSong?>.keepingCover(): Flow<WidgetSong?> =
    runningReduce { before, now ->
        if (now != null && before?.videoId == now.videoId && before.coverUrl != null) {
            now.copy(coverUrl = before.coverUrl)
        } else {
            now
        }
    }.distinctUntilChanged()

private val PAUSE_SETTLES = 80.milliseconds
private val LOAD_POLL = 200.milliseconds
private val LOAD_LIMIT = 8.seconds

/**
 * The song the player is on. The media item switches first and its row loads a moment later, so a row
 * or queue entry counts only if it belongs to the current item (see WearPhoneLink.buildState); until
 * then the media item's own tags stand in.
 */
fun NowPlayingTrackState.toWidgetSong(): WidgetSong? {
    val videoId = mediaItem.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)
    if (videoId.isBlank()) return null
    val row = songEntity?.takeIf { it.videoId == videoId }
    if (row != null) {
        return WidgetSong(videoId, row.title, row.artistName?.joinToString(", ").orEmpty(), row.thumbnails)
    }
    val queued = track?.takeIf { it.videoId == videoId }
    if (queued != null) {
        return WidgetSong(
            videoId,
            queued.title,
            queued.artists.toListName().joinToString(", "),
            queued.thumbnails?.lastOrNull()?.url,
        )
    }
    val title = mediaItem.metadata.title ?: return null
    return WidgetSong(videoId, title, mediaItem.metadata.artist.orEmpty(), mediaItem.metadata.artworkUri)
}
