package com.maxrave.simpmusic.widget

import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.ArtistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.player.AppOnScreen
import com.maxrave.domain.data.type.RecentlyType
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.repository.AnalyticsRepository
import com.maxrave.domain.repository.ArtistRepository
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.ktorext.getEngine
import com.maxrave.logger.Logger
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.encodeUtf8
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import org.koin.mp.KoinPlatform.getKoin
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** The widget kinds, the same strings Swift gives WidgetKit (appleWidgets/Shared). */
object WidgetKinds {
    const val COVER = "NhacNheoCover"
    const val NOW_PLAYING = "NhacNheoNowPlaying"
    const val PLAYLISTS = "NhacNheoPlaylists"
    const val INSIGHTS = "NhacNheoInsights"
    const val LOCK_SCREEN = "NhacNheoLock"
    const val CONTROL = "NhacNheoPlayPause"

    val playback = setOf(COVER, NOW_PLAYING, PLAYLISTS, LOCK_SCREEN, CONTROL)
    val all = playback + INSIGHTS
}

@Serializable
data class WidgetStateFile(
    val version: Int = 1,
    /** False once the app has quit: nothing is playing, whatever [playback] last said. */
    val running: Boolean = true,
    val playback: PlaybackSection = PlaybackSection(),
    val recents: List<ItemSection> = emptyList(),
    val insights: InsightsSection = InsightsSection(),
) {
    @Serializable
    data class SongSection(
        val videoId: String,
        val title: String,
        val artist: String,
        /** A file name in the same directory, absent until the cover has been fetched. */
        val cover: String? = null,
    )

    @Serializable
    data class PlaybackSection(
        val song: SongSection? = null,
        val isPlaying: Boolean = false,
    )

    @Serializable
    data class ItemSection(
        val title: String,
        val cover: String? = null,
        val link: String,
    )

    @Serializable
    data class InsightsSection(
        val listeningSeconds: Long = 0,
        val plays: Long = 0,
        val topSongs: List<ItemSection> = emptyList(),
        val topArtists: List<ItemSection> = emptyList(),
    )
}

/**
 * Writes what the widgets draw, `state.json` and the cover files it names, into [directory], then
 * calls [reload] with the widget kinds whose content changed. Position ticks never get here, and an
 * unchanged state is never written, since each write costs a widget reload.
 *
 * One instance per Koin generation: iOS rebuilds the app in process after a backup restore, so
 * [stop] the old one and start a new one.
 */
class WidgetFeed(
    directory: String,
    private val reload: (Set<String>) -> Unit,
) {
    private val dir: Path = directory.toPath()
    private val fs = FileSystem.SYSTEM
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val handler: MediaPlayerHandler = getKoin().get()
    private val commonRepository: CommonRepository = getKoin().get()
    private val songRepository: SongRepository = getKoin().get()
    private val artistRepository: ArtistRepository = getKoin().get()
    private val analyticsRepository: AnalyticsRepository = getKoin().get()

    private val tracker = WidgetNowPlayingTracker(handler)
    private val covers = WidgetCovers(dir, scope) { requestPublish() }

    private val signal = Channel<Unit>(Channel.CONFLATED)
    private val writeLock = Mutex()
    private var written: WidgetStateFile? = null

    private var recents: List<Item> = emptyList()
    private var insights = Insights()
    private var nextCoverUrl: String? = null
    private var libraryReadAt: TimeMark? = null

    fun start() {
        fs.createDirectories(dir)
        tracker.start(scope)
        scope.launch { tracker.state.collect { requestPublish() } }
        scope.launch {
            // The launch restore takes a moment; publishing "nothing" first would blank a widget that
            // still shows the last song.
            withTimeoutOrNull(RESTORE_GRACE) { tracker.state.first { it.song != null } }
            publishLoop()
        }
        scope.launch { prefetchNext() }
        scope.launch {
            while (true) {
                refreshLibrary()
                delay(LIBRARY_EVERY)
            }
        }
        scope.launch {
            AppOnScreen.onScreen.drop(1).filter { it }.collect {
                // A quick app switch must not query the database each time.
                if (libraryReadAt?.let { read -> read.elapsedNow() < 1.minutes } != true) refreshLibrary()
            }
        }
    }

    fun stop() {
        scope.cancel()
    }

    /**
     * Runs a widget's command and returns once its result is on disk. The system redraws the tapped
     * widget the moment its intent returns, and may hold back a redraw the app asks for by seconds, so
     * that first one has to find the new state.
     */
    suspend fun publishAfter(
        command: WidgetCommand,
        send: suspend () -> Unit,
    ) {
        val before = tracker.state.value
        send()
        if (command != WidgetCommand.Pause) tracker.expectPlaying()
        withTimeoutOrNull(COMMAND_SHOWS) {
            tracker.state.first { it != before }
            delay(COMMAND_SETTLES)
        }
        publish(running = true)
    }

    /** On quit: the widgets must not go on showing a song as playing. Returns once it is on disk. */
    suspend fun publishStopped() {
        scope.cancel()
        publish(running = false)
    }

    private fun requestPublish() {
        signal.trySend(Unit)
    }

    private suspend fun publishLoop() {
        for (ignored in signal) {
            // Coalesces the burst a track change makes (media item, row, artwork, controls).
            delay(COALESCE)
            try {
                publish(running = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(TAG, "Publishing failed: ${e.message}")
            }
        }
    }

    private suspend fun publish(running: Boolean) =
        writeLock.withLock {
            val playback = tracker.state.value
            val recentItems = recents
            val stats = insights
            if (running) {
                // Only the song's covers hold the publish back; the tiles publish again as they land.
                covers.prefetch((recentItems + stats.topSongs + stats.topArtists).mapNotNull { it.coverUrl }, TILE_PX)
                covers.await(listOfNotNull(playback.song?.coverUrl), SONG_PX)
            }
            val state =
                WidgetStateFile(
                    running = running,
                    playback =
                        WidgetStateFile.PlaybackSection(
                            song = playback.song?.toSection(),
                            isPlaying = running && playback.isPlaying,
                        ),
                    recents = recentItems.map { it.toSection() },
                    insights =
                        WidgetStateFile.InsightsSection(
                            listeningSeconds = stats.listeningSeconds,
                            plays = stats.plays,
                            topSongs = stats.topSongs.map { it.toSection() },
                            topArtists = stats.topArtists.map { it.toSection() },
                        ),
                )
            val previous = written
            if (state == previous) return@withLock
            write(state)
            written = state
            prune(state, previous?.playback?.song?.cover)
            reload(changedKinds(previous, state))
            Logger.d(TAG, "Published: playing=${state.playback.isPlaying}")
        }

    private fun changedKinds(
        old: WidgetStateFile?,
        new: WidgetStateFile,
    ): Set<String> {
        if (old == null || old.running != new.running) return WidgetKinds.all
        val kinds = mutableSetOf<String>()
        if (old.playback != new.playback) kinds += WidgetKinds.playback
        if (old.recents != new.recents) kinds += WidgetKinds.PLAYLISTS
        if (old.insights != new.insights) kinds += WidgetKinds.INSIGHTS
        return kinds
    }

    // Temp file and rename, so a widget reading at the same moment never sees half a file.
    private fun write(state: WidgetStateFile) {
        val temp = dir / "state.json.tmp"
        fs.write(temp) { writeUtf8(Json.encodeToString(WidgetStateFile.serializer(), state)) }
        fs.atomicMove(temp, dir / STATE_FILE)
    }

    /** [lastCover] stays one song longer: a widget may still be reading the state that names it. */
    private fun prune(
        state: WidgetStateFile,
        lastCover: String?,
    ) {
        val used =
            buildSet {
                add(state.playback.song?.cover)
                add(lastCover)
                nextCoverUrl?.let { add(covers.fileName(it, SONG_PX)) }
                (state.recents + state.insights.topSongs + state.insights.topArtists).forEach { add(it.cover) }
            }
        runCatching {
            fs.list(dir).forEach { if (it.name.startsWith(WidgetCovers.PREFIX) && it.name !in used) fs.delete(it) }
        }
    }

    private fun WidgetSong.toSection() =
        WidgetStateFile.SongSection(
            videoId = videoId,
            title = title,
            artist = artist,
            cover = coverUrl?.let { covers.ready(it, SONG_PX) },
        )

    private fun Item.toSection() =
        WidgetStateFile.ItemSection(title = title, cover = coverUrl?.let { covers.ready(it, TILE_PX) }, link = link)

    /** The next song's cover is fetched early, so the widget changes song with its cover. */
    private suspend fun prefetchNext() {
        combine(handler.queueData, handler.nowPlayingState) { queue, playing ->
            val tracks = queue?.data?.listTracks.orEmpty()
            val id = playing.toWidgetSong()?.videoId
            // listTracks is in play order; the player's index is only a hint among repeated ids.
            val hint = handler.currentSongIndex.value
            val index = if (tracks.getOrNull(hint)?.videoId == id) hint else tracks.indexOfFirst { it.videoId == id }
            if (index < 0) null else tracks.getOrNull((index + 1) % tracks.size)?.thumbnails?.lastOrNull()?.url
        }.distinctUntilChanged()
            .collect { url ->
                nextCoverUrl = url
                if (url != null) covers.request(url, SONG_PX)
            }
    }

    private suspend fun refreshLibrary() {
        libraryReadAt = TimeSource.Monotonic.markNow()
        try {
            recents =
                commonRepository
                    .getAllRecentData()
                    .firstOrNull()
                    .orEmpty()
                    .take(TILE_COUNT)
                    .mapNotNull { it.toItem() }
            insights = readInsights()
            requestPublish()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(TAG, "Reading the library failed: ${e.message}")
        }
    }

    /** The same repository calls as Android's ListeningInsightsWidget. */
    private suspend fun readInsights(): Insights {
        val seconds = analyticsRepository.getTotalListeningTimeInSeconds().firstOrNull() ?: 0L
        val plays = analyticsRepository.getTotalPlaybackEventCount().firstOrNull() ?: 0L
        val ranked =
            analyticsRepository
                .queryTopPlayedSongsLastXDays(INSIGHTS_DAYS)
                .firstOrNull()
                .orEmpty()
                .take(INSIGHTS_DEPTH)
        val byId =
            if (ranked.isEmpty()) {
                emptyMap()
            } else {
                songRepository
                    .getSongsByListVideoId(ranked.map { it.videoId })
                    .firstOrNull()
                    .orEmpty()
                    .associateBy { it.videoId }
            }
        val songs = ranked.mapNotNull { byId[it.videoId] }.take(TILE_COUNT).mapNotNull { it.toItem() }
        val artists =
            analyticsRepository
                .queryTopArtistsLastXDays(INSIGHTS_DAYS)
                .firstOrNull()
                .orEmpty()
                .take(INSIGHTS_DEPTH)
                .mapNotNull { artistRepository.getArtistById(it.channelId).firstOrNull() }
                .take(TILE_COUNT)
                .mapNotNull { it.toItem() }
        return Insights(seconds, plays, songs, artists)
    }

    private fun RecentlyType.toItem(): Item? =
        when (this) {
            is SongEntity -> Item(title, thumbnails, "simpmusic://watch?v=$videoId")
            is AlbumEntity -> Item(title, thumbnails, "simpmusic://album?id=$browseId")
            is PlaylistEntity -> Item(title, thumbnails, "simpmusic://playlist?list=$id")
            is ArtistEntity -> Item(name, thumbnails, "simpmusic://channel/$channelId")
            else -> null
        }

    private data class Item(
        val title: String,
        val coverUrl: String?,
        val link: String,
    )

    private data class Insights(
        val listeningSeconds: Long = 0,
        val plays: Long = 0,
        val topSongs: List<Item> = emptyList(),
        val topArtists: List<Item> = emptyList(),
    )

    companion object {
        private const val TAG = "Widget"
        const val STATE_FILE = "state.json"
        private const val SONG_PX = 544
        private const val TILE_PX = 226
        private const val TILE_COUNT = 5
        private const val INSIGHTS_DAYS = 30
        private const val INSIGHTS_DEPTH = 12
        private val COALESCE = 250.milliseconds
        private val COMMAND_SHOWS = 700.milliseconds
        private val COMMAND_SETTLES = 40.milliseconds
        private val RESTORE_GRACE = 3.seconds
        private val LIBRARY_EVERY = 30.minutes

        /**
         * The app's image loader, set by the platform once it installs one, so covers already on disk
         * are not downloaded twice. Never create the singleton from here: iOS installs its own factory
         * only when the UI is first drawn, and a loader made earlier would win.
         */
        var imageLoader: ImageLoader? = null
    }
}

/** Cover files, named by a hash of their URL so an unchanged cover is never fetched twice. */
internal class WidgetCovers(
    private val dir: Path,
    private val scope: CoroutineScope,
    private val onLanded: () -> Unit,
) {
    private val fs = FileSystem.SYSTEM
    private val lock = Mutex()
    private val running = mutableMapOf<String, Deferred<Boolean>>()
    private val failed = mutableMapOf<String, TimeMark>()
    private val client by lazy { HttpClient(getEngine()) }

    fun fileName(
        url: String,
        px: Int,
    ): String = PREFIX + sized(url, px).encodeUtf8().sha1().hex() + ".img"

    /** The file name if the cover is on disk, else null. */
    fun ready(
        url: String,
        px: Int,
    ): String? = fileName(url, px).takeIf { fs.exists(dir / it) }

    /** Fetches what is missing and waits a little; what is not there yet is published when it lands. */
    suspend fun await(
        urls: List<String>,
        px: Int,
    ) {
        val pending = urls.mapNotNull { request(it, px) }
        if (pending.isEmpty()) return
        if (withTimeoutOrNull(WAIT) { pending.awaitAll() } == null) pending.forEach { publishWhenDone(it) }
    }

    /** Fetches what is missing without waiting. */
    suspend fun prefetch(
        urls: List<String>,
        px: Int,
    ) {
        urls.mapNotNull { request(it, px) }.forEach { publishWhenDone(it) }
    }

    private fun publishWhenDone(job: Deferred<Boolean>) {
        job.invokeOnCompletion { error -> if (error == null) onLanded() }
    }

    suspend fun request(
        url: String,
        px: Int,
    ): Deferred<Boolean>? {
        val name = fileName(url, px)
        if (fs.exists(dir / name)) return null
        return lock.withLock {
            running[name]?.let { return@withLock it }
            // A cover that just failed is not asked again for a while, or a publish would loop on it.
            if (failed[name]?.let { it.elapsedNow() < RETRY_AFTER } == true) return@withLock null
            scope
                .async {
                    val ok = fetch(url, px, name)
                    lock.withLock {
                        running.remove(name)
                        if (!ok) failed[name] = TimeSource.Monotonic.markNow() else failed.remove(name)
                    }
                    ok
                }.also { running[name] = it }
        }
    }

    private suspend fun fetch(
        url: String,
        px: Int,
        name: String,
    ): Boolean =
        try {
            val bytes = fromImageCache(sized(url, px)) ?: fromImageCache(url) ?: download(sized(url, px))
            if (bytes == null || bytes.isEmpty()) {
                false
            } else {
                val temp = dir / "$name.tmp"
                fs.write(temp) { write(bytes) }
                fs.atomicMove(temp, dir / name)
                true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.d(TAG, "Cover failed: ${e.message}")
            false
        }

    @OptIn(ExperimentalCoilApi::class)
    private fun fromImageCache(url: String): ByteArray? {
        val cache = WidgetFeed.imageLoader?.diskCache ?: return null
        // The player's covers are kept under a second key (see AppleMusicCrossfadeDeck).
        return listOf(url + "BIGGER", url).firstNotNullOfOrNull { key ->
            cache.openSnapshot(key)?.use { snapshot -> fs.read(snapshot.data) { readByteArray() } }
        }
    }

    private suspend fun download(url: String): ByteArray? {
        if (!url.startsWith("http")) return null
        val response = client.get(url)
        return if (response.status.isSuccess()) response.bodyAsBytes() else null
    }

    private fun sized(
        url: String,
        px: Int,
    ): String = SIZE.replace(url, "=w$px-h$px")

    companion object {
        const val PREFIX = "c_"
        private const val TAG = "Widget"
        private val SIZE = Regex("=w\\d+-h\\d+")
        private val WAIT = 3_000.milliseconds
        private val RETRY_AFTER = 1.minutes
    }
}
