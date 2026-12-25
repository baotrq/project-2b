package com.maxrave.simpmusic.viewModel

import kotlinx.serialization.json.Json
import kotlinx.coroutines.coroutineScope
import com.maxrave.domain.data.model.metadata.LyricsCredit
import com.maxrave.domain.data.model.lyrics.LyricsPicker
import com.maxrave.domain.data.model.lyrics.LyricsAnswer
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.ui.screen.player.content.NOW_PLAYING_STYLE_NHAC_NHEO
import com.maxrave.domain.data.model.genre.SongGenre
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.viewModelScope
import com.maxrave.common.AppIdentity
import com.maxrave.common.Config
import com.maxrave.common.Config.ALBUM_CLICK
import com.maxrave.common.Config.DOWNLOAD_CACHE
import com.maxrave.common.Config.PLAYLIST_CLICK
import com.maxrave.common.Config.RECOVER_TRACK_QUEUE
import com.maxrave.common.Config.SHARE
import com.maxrave.common.Config.SONG_CLICK
import com.maxrave.common.Config.VIDEO_CLICK
import com.maxrave.common.LibraryChipType
import com.maxrave.common.MERGING_DATA_TYPE
import com.maxrave.common.STATUS_DONE
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.DownloadState
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.LyricsEntity
import com.maxrave.domain.data.entities.NewFormatEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.entities.SongInfoEntity
import com.maxrave.domain.data.entities.TranslatedLyricsEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.canvas.CanvasResult
import com.maxrave.domain.data.model.download.DownloadProgress
import com.maxrave.domain.data.model.intent.GenericIntent
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.domain.data.model.metadata.YouTubeCaptionTrack
import com.maxrave.domain.data.model.promo.Promo
import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.domain.data.model.update.UpdateData
import com.maxrave.domain.data.player.GenericCastState
import com.maxrave.domain.data.player.LiveStreamRegistry
import com.maxrave.domain.extension.decodeHtmlEntities
import com.maxrave.domain.extension.isSong
import com.maxrave.domain.extension.isVideo
import com.maxrave.domain.extension.toGenericMediaItem
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.manager.NetworkPrefs
import com.maxrave.domain.data.model.lyrics.LyricsCandidate
import com.maxrave.domain.data.model.lyrics.LyricsSource
import com.maxrave.domain.data.model.lyrics.RomanizationLanguage
import com.maxrave.domain.manager.DataStoreManager.Values.FALSE
import com.maxrave.domain.manager.DataStoreManager.Values.TRUE
import com.maxrave.domain.mediaservice.handler.ControlState
import com.maxrave.domain.mediaservice.handler.DownloadHandler
import com.maxrave.domain.mediaservice.handler.NowPlayingTrackState
import com.maxrave.domain.mediaservice.handler.PlayerEvent
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.domain.mediaservice.handler.SimpleMediaState
import com.maxrave.domain.mediaservice.handler.SleepTimerState
import com.maxrave.domain.mediaservice.handler.addToQueueBlock
import com.maxrave.domain.repository.AlbumRepository
import com.maxrave.domain.repository.CacheRepository
import com.maxrave.domain.repository.DiscordRepository
import com.maxrave.domain.repository.LibrarySyncRepository
import com.maxrave.domain.repository.UsageStatisticsRepository
import com.maxrave.domain.repository.LocalPlaylistRepository
import com.maxrave.domain.repository.LyricsCanvasRepository
import com.maxrave.domain.repository.PlaylistRepository
import com.maxrave.domain.repository.SongRepository
import com.maxrave.domain.repository.StreamRepository
import com.maxrave.domain.repository.UpdateRepository
import com.maxrave.domain.utils.Resource
import com.maxrave.domain.utils.YouTubeLikeStatus
import com.maxrave.domain.utils.isEndlessQueueId
import com.maxrave.domain.utils.toLyrics
import com.maxrave.domain.utils.toLyricsEntity
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toSyncedLyrics
import com.maxrave.domain.utils.toTrack
import com.maxrave.logger.LogLevel
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.currentAppIcon
import com.maxrave.simpmusic.expect.getDownloadFolderPath
import com.maxrave.simpmusic.expect.isOnUnmeteredNetwork
import com.maxrave.simpmusic.expect.ui.toByteArray
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.playbacksync.SettingsSync
import com.maxrave.simpmusic.lyricsfix.LyricsFixes
import com.maxrave.simpmusic.playbacksync.SongLyricsSync
import com.maxrave.simpmusic.utils.CustomLyrics
import com.maxrave.simpmusic.ui.theme.TEXT_SIZE_KEY
import com.maxrave.simpmusic.ui.theme.TextSize
import com.maxrave.simpmusic.ui.theme.toTextSize
import com.maxrave.simpmusic.utils.LyricsPromo
import com.maxrave.simpmusic.utils.UnreachableProxy
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.utils.decodeLyricsPromos
import com.maxrave.simpmusic.utils.decodePromos
import com.maxrave.simpmusic.utils.findUnreachableProxy
import com.maxrave.simpmusic.utils.isEnglishOrVietnamese
import com.maxrave.simpmusic.utils.shownPromoIds
import com.maxrave.simpmusic.utils.withShownPromo
import com.maxrave.simpmusic.viewModel.base.BaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.cancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jetbrains.compose.resources.getString
import org.koin.core.component.inject
import org.simpmusic.lastfm.completeLogin
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.added_local_playlist
import simpmusic.composeapp.generated.resources.added_to_queue
import simpmusic.composeapp.generated.resources.added_to_youtube_liked
import simpmusic.composeapp.generated.resources.dislike_removed
import simpmusic.composeapp.generated.resources.disliked
import simpmusic.composeapp.generated.resources.error
import simpmusic.composeapp.generated.resources.lyrics_fix_failed
import simpmusic.composeapp.generated.resources.lyrics_fix_published
import simpmusic.composeapp.generated.resources.lyrics_fix_removed
import simpmusic.composeapp.generated.resources.discord_login_failed
import simpmusic.composeapp.generated.resources.lastfm_login_failed
import simpmusic.composeapp.generated.resources.login_success
import simpmusic.composeapp.generated.resources.no_update
import simpmusic.composeapp.generated.resources.play_next
import simpmusic.composeapp.generated.resources.removed_from_youtube_liked
import simpmusic.composeapp.generated.resources.shared
import simpmusic.composeapp.generated.resources.updated
import simpmusic.composeapp.generated.resources.vote_submitted
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.reflect.KClass
import kotlin.time.Clock
import com.maxrave.domain.utils.Telemetry
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import com.maxrave.ktorext.network.AppNetwork
import com.maxrave.simpmusic.utils.SmallerArtwork
import kotlin.time.Duration.Companion.hours
import kotlinx.coroutines.delay
import com.maxrave.simpmusic.ui.screen.player.video.MusicVideos

// DataStore key for the kotlin-footguns star prompt. Cleared on every version bump,
// so the ask comes back after an update - same policy as OPEN_APP_TIME.
const val FOOTGUNS_STAR_KEY = "footguns_starred"
private const val PLAYER_VIDEO_TALL_KEY = "nhacnheo_video_tall"
private const val PLAYER_SHOWS_VIDEO_KEY = "player_shows_video"
private const val FULLSCREEN_VIDEO_WHOLE_KEY = "fullscreen_video_whole"

// Bump when the translation prompt changes; see aiTranslationCacheKey.
private const val AI_TRANSLATION_PROMPT_VERSION = "#p2"
/** How long one lyrics source may take. */
private val LYRICS_SOURCE_TIMEOUT = 12.seconds

/** No further source is asked after this long: on a connection that answers nothing, the saved copy is better. */
private val LYRICS_FETCH_LIMIT = 25.seconds

/** A source that takes longer than this no longer holds up the one below it; both are then asked at once. */
private val LYRICS_HEAD_START = 3.seconds

/** Beside a song's saved lyrics: the credit they have to be shown with, as JSON. */
private fun lyricsCreditKey(videoId: String) = "lyrics_credit_song_$videoId"

/** TRUE while the user's own lyrics for a song are set aside for a source they chose since. This device only. */
private fun ownLyricsAsideKey(videoId: String) = "lyrics_own_aside_song_$videoId"

@OptIn(ExperimentalCoroutinesApi::class)
class SharedViewModel(
    private val dataStoreManager: DataStoreManager,
    private val streamRepository: StreamRepository,
    private val updateRepository: UpdateRepository,
    private val songRepository: SongRepository,
    private val albumRepository: AlbumRepository,
    private val localPlaylistRepository: LocalPlaylistRepository,
    private val playlistRepository: PlaylistRepository,
    private val lyricsCanvasRepository: LyricsCanvasRepository,
    private val cacheRepository: CacheRepository,
    private val discordRepository: DiscordRepository,
    private val librarySyncRepository: LibrarySyncRepository,
    private val usageStatisticsRepository: UsageStatisticsRepository,
) : BaseViewModel() {
    var isFirstLiked: Boolean = false
    var isFirstMiniplayer: Boolean = false
    var isFirstSuggestions: Boolean = false
    var showedUpdateDialog: Boolean = false

    private val appIdentity: AppIdentity by inject()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate

    private var _liked: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val liked: SharedFlow<Boolean> = _liked.asSharedFlow()

    var isServiceRunning: Boolean = false

    private var _sleepTimerState = MutableStateFlow(SleepTimerState(false, 0))
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState

    /** Set when a song failed while the proxy from Settings cannot be reached; App shows a dialog for it. */
    private val _unreachableProxy = MutableStateFlow<UnreachableProxy?>(null)
    val unreachableProxy: StateFlow<UnreachableProxy?> = _unreachableProxy.asStateFlow()

    /**
     * A player error. When the proxy is on and nothing answers on its address, that is the cause,
     * so the dialog that offers to turn it off replaces the generic [fallbackMessage] toast.
     */
    fun onPlayerError(fallbackMessage: String) {
        viewModelScope.launch {
            val proxy = runCatching { findUnreachableProxy(dataStoreManager) }.getOrNull()
            if (proxy != null) {
                Logger.w("Proxy", "Player error with the proxy at ${proxy.address} unreachable")
                _unreachableProxy.value = proxy
            } else {
                makeToast(fallbackMessage)
            }
        }
    }

    fun dismissUnreachableProxy() {
        _unreachableProxy.value = null
    }

    /** Turns the proxy off and tries the current song again. The player reads the setting per connection. */
    fun turnOffProxyAndRetry() {
        _unreachableProxy.value = null
        viewModelScope.launch {
            dataStoreManager.setUsingProxy(false)
            Logger.i("Proxy", "Turned off from the unreachable-proxy dialog")
            // The player's proxy selector follows the same setting from its own collector; give it a
            // moment to see the change before the retry opens a connection.
            dataStoreManager.usingProxy.first { it != DataStoreManager.TRUE }
            delay(300)
            val player = mediaPlayerHandler.player
            player.seekTo(player.currentMediaItemIndex, 0L)
            player.play()
        }
    }


    private var _format: MutableStateFlow<NewFormatEntity?> = MutableStateFlow(null)
    val format: SharedFlow<NewFormatEntity?> = _format.asSharedFlow()

    /**
     * Which extractor and cipher decoder produced the current track's URLs, shown in the info sheet.
     *
     * Read alongside the format rather than stored with it: the format row is cached and reused,
     * while this describes the extraction that happened in this run of the app.
     */
    private val _extractSource: MutableStateFlow<String?> = MutableStateFlow(null)
    val extractSource: StateFlow<String?> = _extractSource.asStateFlow()

    private var _canvas: MutableStateFlow<CanvasResult?> = MutableStateFlow(null)
    val canvas: StateFlow<CanvasResult?> = _canvas

    private var canvasJob: Job? = null

    private val _intent: MutableStateFlow<GenericIntent?> = MutableStateFlow(null)
    val intent: StateFlow<GenericIntent?> = _intent

    private val _showNotificationPermissionDialog = MutableStateFlow(false)
    val showNotificationPermissionDialog: StateFlow<Boolean> = _showNotificationPermissionDialog

    private val _isOfficialBuild = MutableStateFlow(true)
    val isOfficialBuild: StateFlow<Boolean> = _isOfficialBuild

    // One-shot: the Desktop capsule asks the Now Playing panel, which hosts the page, to open
    // full-screen lyrics. The panel consumes it once shown.
    private val _fullscreenLyricsRequest = MutableStateFlow(false)
    val fullscreenLyricsRequest: StateFlow<Boolean> = _fullscreenLyricsRequest

    fun requestFullscreenLyrics() {
        _fullscreenLyricsRequest.value = true
    }

    fun consumeFullscreenLyricsRequest() {
        _fullscreenLyricsRequest.value = false
    }

    private var getFormatFlowJob: Job? = null

    var playlistId: MutableStateFlow<String?> = MutableStateFlow(null)

    var isFullScreen: Boolean = false

    private var _nowPlayingState = MutableStateFlow<NowPlayingTrackState?>(null)
    val nowPlayingState: StateFlow<NowPlayingTrackState?> = _nowPlayingState

    // "videoId:seconds" the timeline job already asked lyrics and canvas for on the current track.
    // The timeline re-emits for every length the player reports and a fetch takes a second or two to
    // land, so without this every report in between started another fetch and AI translation.
    private val metadataRequested = mutableSetOf<String>()

    private var lyricsJob: Job? = null

    /** The translation running for each song, by video id: one skipped goes on, and is cancelled when its lyrics change. */
    private val lyricsTranslations = mutableMapOf<String, Job>()

    fun getQueueDataState() = mediaPlayerHandler.queueData

    val castState: StateFlow<GenericCastState> get() = mediaPlayerHandler.castState

    private var _controllerState =
        MutableStateFlow<ControlState>(
            ControlState(
                isPlaying = false,
                isShuffle = false,
                repeatState = RepeatState.None,
                isLiked = false,
                isNextAvailable = false,
                isPreviousAvailable = false,
                isCrossfading = false,
                volume = 1f,
            ),
        )
    val controllerState: StateFlow<ControlState> = _controllerState
    private val _getVideo: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val getVideo: StateFlow<Boolean> = _getVideo

    // Fork: the Song / Video switch on the player. Song by default: a song plays with its cover until the
    // listener picks Video, and the last pick then holds for every following track, across launches too.
    private val _playerShowsVideo = MutableStateFlow(false)
    val playerShowsVideo: StateFlow<Boolean> = _playerShowsVideo.asStateFlow()

    fun setPlayerShowsVideo(showVideo: Boolean) {
        _playerShowsVideo.value = showVideo
        viewModelScope.launch { dataStoreManager.putString(PLAYER_SHOWS_VIDEO_KEY, showVideo.toString()) }
    }

    // Fork: the music video of the song playing, shown in step with it.
    val musicVideos: MusicVideos by lazy {
        MusicVideos(
            scope = viewModelScope,
            nowPlaying = nowPlayingState,
            screen = nowPlayingScreenData,
            showsVideo = playerShowsVideo,
            repository = getKoin().get(),
            dataStoreManager = dataStoreManager,
            player = getKoin().getOrNull(),
        )
    }

    // Fork: how Nhạc Nhẽo shows a music video, tall and cropped (the default) or small and whole.
    // Kept across launches, and read here at start so the player never opens on the wrong one.
    private val _playerVideoTall = MutableStateFlow(true)
    val playerVideoTall: StateFlow<Boolean> = _playerVideoTall.asStateFlow()

    fun setPlayerVideoTall(tall: Boolean) {
        _playerVideoTall.value = tall
        viewModelScope.launch { dataStoreManager.putString(PLAYER_VIDEO_TALL_KEY, tall.toString()) }
    }

    // Fork: the full-screen video fills the screen (the default) or shows the whole picture. Kept the same way.
    private val _fullscreenVideoWhole = MutableStateFlow(false)
    val fullscreenVideoWhole: StateFlow<Boolean> = _fullscreenVideoWhole.asStateFlow()

    fun setFullscreenVideoWhole(whole: Boolean) {
        _fullscreenVideoWhole.value = whole
        viewModelScope.launch { dataStoreManager.putString(FULLSCREEN_VIDEO_WHOLE_KEY, whole.toString()) }
    }

    private var _timeline =
        MutableStateFlow<TimeLine>(
            TimeLine(
                current = -1L,
                total = -1L,
                bufferedPercent = 0,
                loading = true,
            ),
        )
    val timeline: StateFlow<TimeLine> = _timeline

    private var _nowPlayingScreenData =
        MutableStateFlow<NowPlayingScreenData>(
            NowPlayingScreenData.initial(),
        )
    val nowPlayingScreenData: StateFlow<NowPlayingScreenData> = _nowPlayingScreenData

    private var _likeStatus = MutableStateFlow(YouTubeLikeStatus.INDIFFERENT)
    val likeStatus: StateFlow<YouTubeLikeStatus> = _likeStatus
    private var likeStatusJob: Job? = null

    // The track whose dislike request is still waiting for YouTube. An id rather than a flag, so the
    // pending state belongs to that track only and the next one starts out dislikeable.
    private val _dislikingVideoId = MutableStateFlow<String?>(null)
    val isDislikePending: StateFlow<Boolean> =
        combine(_dislikingVideoId, mediaPlayerHandler.nowPlaying) { pending, now ->
            pending != null && pending == now?.mediaId
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // The tracks whose add-to/remove-from YouTube Liked request is still out. A set, not one id:
    // skipping away and tapping + on the next track must not forget the first request, or coming
    // back to that track would show no ring and let a second request go out for it.
    private val _youTubeLikingVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val isYouTubeLikePending: StateFlow<Boolean> =
        combine(_youTubeLikingVideoIds, mediaPlayerHandler.nowPlaying) { pending, now ->
            now?.mediaId in pending
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /**
     * Which body of the Apple Music player was open last — held by ENUM NAME so this class stays
     * ignorant of the UI enum, which is internal to the player package.
     *
     * It cannot live in the composable: that player is inside a ModalBottomSheet, so dismissing
     * the sheet disposes the whole tree and takes any rememberSaveable with it — the tab snapped
     * back to the artwork every single time it was reopened. This class is a Koin `single`, so it
     * outlives the sheet while still resetting on app restart, which is the right lifetime for
     * "where I was a moment ago".
     */
    private val _lastPlayerViewTab = MutableStateFlow<String?>(null)
    val lastPlayerViewTab: StateFlow<String?> = _lastPlayerViewTab

    fun setLastPlayerViewTab(tabName: String) {
        _lastPlayerViewTab.value = tabName
    }

    val openAppTime: StateFlow<Int> = dataStoreManager.openAppTime.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    private val _shareSavedLyrics: MutableStateFlow<Boolean> = MutableStateFlow(true)
    val shareSavedLyrics: StateFlow<Boolean> get() = _shareSavedLyrics

    // ---- Usage statistics (Full builds only: FOSS installs no sink). Every event is a log line; see Telemetry. ----

    private fun startUsageStatistics() {
        if (!Telemetry.isAvailable) return
        viewModelScope.launch(Dispatchers.IO) {
            val persona =
                combine(dataStoreManager.location, dataStoreManager.language, dataStoreManager.loggedIn) {
                    region,
                    language,
                    loggedIn,
                    ->
                    mapOf(
                        "channel" to if (appIdentity.isDevBuild) "dev" else "release",
                        // Ours, unlike the SDK's release: it rides the settings ledger, so an update mid-day takes the old version's row back.
                        "app_version" to VersionManager.getVersionName(),
                        "yt_region" to region,
                        "app_language" to language,
                        "signed_in" to (loggedIn == TRUE).toString(),
                    )
                }
            // Set before the switch opens, so no event leaves without it.
            Telemetry.appPersona = persona.first()
            launch { persona.collect { Telemetry.appPersona = it } }
            dataStoreManager
                .getString(USAGE_STATISTICS_KEY)
                .map { it != FALSE }
                .distinctUntilChanged()
                .collect { enabled ->
                    Telemetry.enabled = enabled
                    if (enabled) {
                        reportSettings()
                        Telemetry.flush()
                    }
                }
        }
    }

    /** Every setting on the Settings screen, one group each, checked once per launch (and when the switch is turned on). */
    private suspend fun reportSettings() {
        val d = dataStoreManager

        suspend fun Flow<String>.on() = (first() == TRUE).toString()

        // Typed or secret values: only whether one is set, never the value.
        suspend fun Flow<String>.isSet() = first().isNotEmpty().toString()

        suspend fun key(name: String) = (d.getString(name).first() == TRUE).toString()

        // shortcut: pairing loads from its own file and may not be read yet at launch, so wait up to 2 s for it.
        val syncPaired = withTimeoutOrNull(2.seconds) { librarySyncRepository.state.first { it.isPaired } } != null
        val crossfadeMs = d.crossfadeDuration.first()
        val crossfade =
            when {
                d.crossfadeEnabled.first() != TRUE -> "off"
                crossfadeMs == DataStoreManager.CROSSFADE_DURATION_AUTO -> "auto"
                else -> "manual"
            }
        val groups =
            listOf(
                "settings_ui" to
                    Telemetry.attributes(
                        "theme" to d.themeMode.first(),
                        "theme_color" to d.themeColorSource.first(),
                        "now_playing_style" to d.nowPlayingStyle.first(),
                        "lyrics_style" to d.lyricsStyle.first(),
                        "animated_lyrics_bg" to key(ANIMATED_LYRICS_BACKGROUND_KEY),
                        "lyrics_bg_pulse" to key(LYRICS_BACKGROUND_PULSE_KEY),
                        "liquid_glass" to d.enableLiquidGlass.on(),
                        // Rounded to tenths so a continuous slider still groups into a few values.
                        "liquid_glass_tint" to ((d.getString(LIQUID_GLASS_TINT_KEY).first().toLiquidGlassTint() * 10).roundToInt() / 10f).toString(),
                        "marquee" to (d.getString(TITLE_MARQUEE_KEY).first() != FALSE).toString(),
                        "system_font" to key(SYSTEM_FONT_KEY),
                        "text_size" to d.getString(TEXT_SIZE_KEY).first().toTextSize().name.lowercase(),
                        "romanization" to d.romanizationLanguages.first().ifEmpty { "none" },
                        *listOfNotNull(currentAppIcon()?.let { "app_icon" to it.name.lowercase() }).toTypedArray(),
                    ),
                "settings_content" to
                    Telemetry.attributes(
                        "audio_quality" to d.quality.first(),
                        "download_quality" to d.downloadQuality.first(),
                        "video_quality" to d.videoQuality.first(),
                        "video_download_quality" to d.videoDownloadQuality.first(),
                        "audio_language" to d.preferredAudioLanguage.first().ifEmpty { "original" },
                        "smart_downloads" to if (d.smartDownloadsEnabled.first() == TRUE) d.smartDownloadsCount.first().toString() else "off",
                        "auto_download_liked" to d.autoDownloadLikedSongs.on(),
                        "watch_video" to d.watchVideoInsteadOfPlayingAudio.on(),
                        "radio_audio_only" to d.radioAudioOnly.on(),
                        "skip_ai_artists" to d.skipAiArtists.on(),
                        "sync_follow_youtube" to d.syncFollowToYouTube.on(),
                        "send_back_google" to d.sendBackToGoogle.on(),
                        "explicit" to d.explicitContentEnabled.on(),
                        "keep_yt_playlist_offline" to d.keepYouTubePlaylistOffline.on(),
                        "combine_liked" to d.combineLocalAndYouTubeLiked.on(),
                        "proxy" to if (d.usingProxy.first() == TRUE) d.proxyType.first().name.removePrefix("PROXY_TYPE_").lowercase() else "off",
                        // The provider's id only; a custom URL is reported as "custom", never the URL.
                        "secure_dns" to d.getString(NetworkPrefs.DOH_PROVIDER).first().orEmpty().ifEmpty { "off" },
                        "offline_only" to key(NetworkPrefs.OFFLINE_ONLY),
                        "audio_quality_mobile" to d.getString(NetworkPrefs.MOBILE_QUALITY).first().orEmpty().ifEmpty { "same" },
                        "video_quality_mobile" to d.getString(NetworkPrefs.MOBILE_VIDEO_QUALITY).first().orEmpty().ifEmpty { "same" },
                        "smaller_artwork_mobile" to key(NetworkPrefs.SMALLER_ARTWORK_MOBILE),
                    ),
                "settings_playback" to
                    Telemetry.attributes(
                        "normalize_volume" to d.normalizeVolume.on(),
                        "skip_silent" to d.skipSilent.on(),
                        "save_playback_state" to d.saveStateOfPlayback.on(),
                        "skip_disliked_songs" to d.skipDislikedSongs.first().toString(),
                        "pause_when_muted" to d.pauseWhenMuted.first().toString(),
                        "resume_long_tracks" to d.resumeLongTracks.first().toString(),
                        "kill_service_on_exit" to d.killServiceOnExit.on(),
                        "equalizer_type" to d.equalizerType.first(),
                        "equalizer" to d.equalizerEnabled.on(),
                        "autoeq_profile" to d.equalizerAutoEqProfile.isSet(),
                        "delay" to d.delayEnabled.on(),
                        "reverb" to d.reverbEnabled.on(),
                        "reverb_preset" to d.reverbPreset.first(),
                        "eight_d" to d.eightDEnabled.on(),
                        "eight_d_direction" to d.eightDDirection.first(),
                        "eight_d_period" to d.eightDPeriodSeconds.first().toString(),
                        "crossfade" to crossfade,
                        *listOfNotNull(("crossfade_seconds" to (crossfadeMs / 1000).toString()).takeIf { crossfade == "manual" }).toTypedArray(),
                        "dj_mode" to d.crossfadeDjMode.on(),
                        "crossfade_skip_album" to d.crossfadeSkipAlbum.on(),
                        "endless_queue" to d.endlessQueue.on(),
                        "speed" to d.playbackSpeed.first().toString(),
                        "pitch" to d.pitch.first().toString(),
                    ),
                // Apart from the other playback settings so that neither event nears the ~2 KB one may hold.
                "settings_audio" to
                    Telemetry.attributes(
                        "equalizer_per_output" to d.equalizerPerOutput.first().toString(),
                        "modulation" to d.modulationEnabled.first().toString(),
                        "modulation_type" to d.modulationType.first().name,
                        "distortion" to d.distortionEnabled.first().toString(),
                        "crossfeed" to d.crossfeedEnabled.first().toString(),
                        "crossfeed_level" to d.crossfeedLevel.first().name,
                        "night_mode" to d.nightModeEnabled.first().toString(),
                        "night_mode_level" to d.nightModeLevel.first().name,
                        "mono_balance" to d.outputMixEnabled.first().toString(),
                        "mono" to d.outputMono.first().toString(),
                    ),
                "settings_lyrics" to
                    Telemetry.attributes(
                        // The sources that are on, in the order they are asked.
                        "lyrics_sources" to
                            d.lyricsSources
                                .first()
                                .filter { it.enabled }
                                .joinToString(",") { it.source.id },
                        "prefer_word_sync" to d.preferWordSyncedLyrics.first().toString(),
                        "youtube_transcript_for_videos" to d.youtubeTranscriptForVideos.first().toString(),
                        "youtube_auto_captions" to d.youtubeAutoCaptions.first().toString(),
                        "lyrics_offset_ms" to d.lyricsOffsetMs.first().toString(),
                        "translation_language" to d.translationLanguage.first(),
                        "subtitle_language" to d.youtubeSubtitleLanguage.first(),
                        "help_build_lyrics_db" to d.helpBuildLyricsDatabase.on(),
                    ),
                "settings_ai" to
                    Telemetry.attributes(
                        "ai_provider" to d.aiProvider.first(),
                        // A model name, not personal data; capped because it is typed by hand.
                        "ai_model" to d.customModelId.first().take(64).ifEmpty { "default" },
                        "ai_key_set" to d.aiApiKey.isSet(),
                        "ai_base_url_set" to d.customOpenAIBaseUrl.isSet(),
                        "ai_headers_set" to d.customOpenAIHeaders.isSet(),
                        "ai_translation" to d.useAITranslation.on(),
                    ),
                "settings_services" to
                    Telemetry.attributes(
                        "spotify_signed_in" to d.spdc.isSet(),
                        "spotify_lyrics" to d.spotifyLyrics.on(),
                        "canvas" to d.spotifyCanvas.on(),
                        "animated_artwork" to d.amAnimatedArtwork.on(),
                        "discord_signed_in" to discordRepository.loggedIn.first().toString(),
                        "rich_presence" to d.richPresenceEnabled.on(),
                        "lastfm_signed_in" to d.lastfmSessionKey.isSet(),
                        "lastfm_scrobble" to d.lastfmScrobbleEnabled.on(),
                        "listenbrainz_signed_in" to d.listenBrainzToken.isSet(),
                        "listenbrainz_scrobble" to d.listenBrainzScrobbleEnabled.on(),
                        "sponsorblock" to d.sponsorBlockEnabled.on(),
                        "sponsorblock_categories" to d.getSponsorBlockCategories().sorted().joinToString(","),
                        "local_tracking" to d.localTrackingEnabled.on(),
                    ),
                "settings_other" to
                    Telemetry.attributes(
                        *listOfNotNull(("cache_limit" to d.maxSongCacheSize.first().toString()).takeIf { getPlatform() == Platform.Android }).toTypedArray(),
                        "auto_backup" to if (d.autoBackupEnabled.first() == TRUE) d.autoBackupFrequency.first() else "off",
                        "keep_backups" to d.autoBackupMaxFiles.first().toString(),
                        "backup_downloaded" to d.backupDownloaded.on(),
                        "auto_check_update" to d.autoCheckForUpdates.on(),
                        "update_channel" to d.updateChannel.first(),
                        "blog_notification" to d.blogNotificationEnabled.on(),
                        "library_sync_paired" to syncPaired.toString(),
                    ),
            )
        usageStatisticsRepository.reportSettings(groups)
    }

    init {
        viewModelScope.launch {
            if (dataStoreManager.getString(PLAYER_SHOWS_VIDEO_KEY).first() == "true") _playerShowsVideo.value = true
            if (dataStoreManager.getString(PLAYER_VIDEO_TALL_KEY).first() == "false") _playerVideoTall.value = false
            if (dataStoreManager.getString(FULLSCREEN_VIDEO_WHOLE_KEY).first() == "true") _fullscreenVideoWhole.value = true
        }
        startUsageStatistics()
        if (getPlatform() == Platform.Desktop) {
            viewModelScope.launch {
                while (true) {
                    runPlaylistUpdatesIfDue()
                    delay(PLAYLIST_UPDATES_EVERY)
                }
            }
        }
        viewModelScope.launch {
            dataStoreManager.getString(NetworkPrefs.SMALLER_ARTWORK_MOBILE).collect { SmallerArtwork.enabled = it == TRUE }
        }
        viewModelScope.launch {
            log("SharedViewModel init")
            // Fork: Nhạc Nhẽo is the default where it can blur, and core's default can't say so: an unset
            // style reads as Classic. A stored "Apple Music" meant the redo before upstream's came back.
            if (dataStoreManager.getString("now_playing_style_default_done").first() != DataStoreManager.TRUE) {
                val stored = dataStoreManager.getString("now_playing_style").first()
                if ((stored == null && isLyricsBlurSupported()) || stored == DataStoreManager.NOW_PLAYING_STYLE_APPLE_MUSIC) {
                    dataStoreManager.setNowPlayingStyle(NOW_PLAYING_STYLE_NHAC_NHEO)
                }
                dataStoreManager.putString("now_playing_style_default_done", DataStoreManager.TRUE)
            }
            if (dataStoreManager.appVersion.first() != VersionManager.getVersionName()) {
                dataStoreManager.resetOpenAppTime()
                dataStoreManager.putString(FOOTGUNS_STAR_KEY, "false")
                dataStoreManager.setAppVersion(
                    VersionManager.getVersionName(),
                )
            }
            dataStoreManager.openApp()
            val timeLineJob =
                launch {
                    nowPlayingState
                        .filterNotNull()
                        .flatMapLatest { nowPlayingState ->
                            timeline.map { timeLine ->
                                Pair(timeLine, nowPlayingState)
                            }
                        }.distinctUntilChanged { old, new ->
                            // A live stream's "total" is the seek window mpv reports, and it grows with
                            // every new segment — not a new length, so it must not re-run what a new
                            // length triggers (this fired every few seconds for as long as one played).
                            val sameLiveStream = old.first.isLive && new.first.isLive
                            (old.first.total.toString() + old.second.songEntity?.videoId).hashCode() ==
                                (new.first.total.toString() + new.second.songEntity?.videoId).hashCode() ||
                                (sameLiveStream && old.second.songEntity?.videoId == new.second.songEntity?.videoId)
                        }.collectLatest {
                            val nowPlaying = it.second
                            val timeline = it.first
                            // Lyrics and canvas both key off the track's length, which a live stream has none of.
                            if (timeline.isLive) return@collectLatest
                            log("Timeline job ${(it.first.total.toString() + it.second.songEntity?.videoId).hashCode()}")
                            // In a crossfade the timeline turns to the incoming track while this state
                            // still holds the outgoing one until its row loads; that length is not its own.
                            if (nowPlaying.mediaItem.mediaId != mediaPlayerHandler.nowPlayingState.value.mediaItem.mediaId) return@collectLatest
                            val song = nowPlaying.songEntity
                            // On a skip the new item can come with the old song's row for a moment, and asking
                            // for that song's lyrics would cancel the new song's.
                            if (song != null && song.videoId != nowPlaying.mediaItem.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO)) return@collectLatest
                            if (timeline.total > 0 && song != null) {
                                // The row's own length first: it holds through the track, while the
                                // timeline reports a placeholder, then the player's exact length.
                                val durationSeconds = song.durationSeconds.takeIf { it > 0 } ?: (timeline.total / 1000).toInt()
                                if (!metadataRequested.add("${song.videoId}:$durationSeconds")) return@collectLatest
                                if (nowPlaying.mediaItem.isSong() && nowPlayingScreenData.value.canvasData == null) {
                                    Logger.w(tag, "Duration is ${timeline.total}")
                                    Logger.w(tag, "MediaId is ${nowPlaying.mediaItem.mediaId}")
                                    getCanvas(nowPlaying.mediaItem.mediaId, durationSeconds)
                                }
                                if (nowPlayingScreenData.value.lyricsData == null) {
                                    Logger.w(tag, "Get lyrics from format")
                                    getLyrics(song, durationSeconds)
                                }
                            }
                        }
                }
            val checkGetVideoJob =
                launch {
                    dataStoreManager.watchVideoInsteadOfPlayingAudio.collectLatest {
                        _getVideo.value = it == TRUE
                    }
                }
            val lyricsSourcesJob =
                launch {
                    combine(
                        dataStoreManager.lyricsSources,
                        dataStoreManager.preferWordSyncedLyrics,
                        dataStoreManager.youtubeAutoCaptions,
                        ::Triple,
                    ).collectLatest {
                        refetchLyrics()
                    }
                }
            val transcriptForVideosJob =
                launch {
                    // Only a video's lyrics depend on it; the first value is the one already in use.
                    dataStoreManager.youtubeTranscriptForVideos.drop(1).collectLatest {
                        if (nowPlayingState.value?.mediaItem?.isVideo() == true) refetchLyrics()
                    }
                }
            val shareSavedLyricsJob =
                launch {
                    dataStoreManager.helpBuildLyricsDatabase.distinctUntilChanged().collectLatest {
                        _shareSavedLyrics.value = it == TRUE
                    }
                }
//            val controllerStateJob =
//                launch {
//                    controllerState.map { it.isLiked }.distinctUntilChanged().collectLatest {
//                        if (dataStoreManager.combineLocalAndYouTubeLiked.first() == TRUE) {
//                            nowPlayingState.value?.mediaItem?.mediaId?.let {
//                                getLikeStatus(it)
//                            }
//                        }
//                    }
//                }
            timeLineJob.join()
            checkGetVideoJob.join()
            lyricsSourcesJob.join()
            shareSavedLyricsJob.join()
//            controllerStateJob.join()
        }

        // Off the main thread: the activity waits for this constructor before drawing anything.
        viewModelScope.launch {
            dataStoreManager.getString("miniplayer_guide").first().let {
                isFirstMiniplayer = it != STATUS_DONE
            }
            dataStoreManager.getString("suggest_guide").first().let {
                isFirstSuggestions = it != STATUS_DONE
            }
            dataStoreManager.getString("liked_guide").first().let {
                isFirstLiked = it != STATUS_DONE
            }
        }
        viewModelScope.launch {
            mediaPlayerHandler.nowPlayingState
                .distinctUntilChangedBy {
                    it.songEntity?.videoId
                }.collectLatest { state ->
                    canvasJob?.cancel()
                    metadataRequested.clear()
                    _nowPlayingState.value = state

                    // Seed the timeline from METADATA as soon as the track is known, instead of
                    // waiting for the player. SimpleMediaState.Ready carries a duration and only
                    // fires once the container is parsed; after a queue restore nothing plays, the
                    // position poll never starts (it runs only while isPlaying), and so nothing
                    // ever reports a length — which is why a restored queue showed no times at all.
                    // SongEntity has known the length since the song was first seen.
                    //
                    // Written on EVERY track change, not just when missing: leaving the old value
                    // in place would show the previous track's length over the new one.
                    // Order matters: metadata first because it is available immediately, then the
                    // player's own duration, and only -1 ("not known yet") when neither has one.
                    //
                    // Writing -1 whenever metadata is missing — which this did at first — makes
                    // every radio track and every first-time track flash --:-- on the clock until
                    // the container is parsed, because those rows have no durationSeconds stored.
                    // Asking the player before giving up covers exactly that case: on a normal
                    // track change it usually already knows.
                    val metadataDurationMs = (state.songEntity?.durationSeconds ?: 0).toLong() * 1000L
                    val seededTotal =
                        metadataDurationMs.takeIf { it > 0L }
                            ?: mediaPlayerHandler.getPlayerDuration().takeIf { it > 0L }
                            ?: -1L
                    _timeline.update { it.copy(total = seededTotal) }
                    state.songEntity?.let { track ->
                        _nowPlayingScreenData.value =
                            NowPlayingScreenData(
                                nowPlayingTitle = track.title,
                                artistName =
                                    track
                                        .artistName
                                        ?.joinToString(", ") ?: "",
                                isVideo = false,
                                thumbnailURL = null,
                                canvasData = null,
                                lyricsData = null,
                                songInfoData = null,
                                playlistName =
                                    mediaPlayerHandler.queueData.value
                                        ?.data
                                        ?.playlistName ?: "",
                                isRadioQueue =
                                    mediaPlayerHandler.queueData.value
                                        ?.data
                                        ?.playlistId
                                        ?.isEndlessQueueId() == true,
                            )
                    }
                    state.mediaItem.let { now ->
                        _canvas.value = null
                        getLikeStatus(now.mediaId)
                        getSongInfo(now.mediaId)
                        getFormat(now.mediaId)
                        _nowPlayingScreenData.update {
                            it.copy(
                                thumbnailURL = now.metadata.artworkUri,
                                isVideo = now.isVideo(),
                            )
                        }
                    }
                    state.songEntity?.let { song ->
                        _liked.value = song.liked == true
                        _nowPlayingScreenData.update {
                            it.copy(
                                isExplicit = song.isExplicit,
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            val job1 =
                launch {
                    mediaPlayerHandler.simpleMediaState.collect { mediaState ->
                        when (mediaState) {
                            is SimpleMediaState.Buffering -> {
                                _timeline.update {
                                    it.copy(
                                        loading = true,
                                    )
                                }
                            }

                            SimpleMediaState.Initial -> {
                                _timeline.update { it.copy(loading = true) }
                            }

                            SimpleMediaState.Ended -> {
                                // Park at the end of the track rather than at -1. The only formatter
                                // for these fields renders any negative as "--:--", and nothing here
                                // is guaranteed to follow: at the end of the queue the player simply
                                // stays ended, so a -1 written here stays on screen. Worse, the
                                // Progress branch below ignores negative values and the Loading
                                // branch restores `total` without touching `current`, which is how
                                // the player ends up showing a correct duration next to "--:--".
                                _timeline.update {
                                    it.copy(
                                        current = it.total.coerceAtLeast(0L),
                                        bufferedPercent = 0,
                                        loading = false,
                                    )
                                }
                            }

                            is SimpleMediaState.Progress -> {
                                if (mediaState.progress >= 0L && mediaState.progress != _timeline.value.current) {
                                    // A live stream never reports a length (ExoPlayer: C.TIME_UNSET), so
                                    // a missing one means "loading" for everything except a live stream.
                                    if (_timeline.value.total > 0L || _timeline.value.isLive) {
                                        _timeline.update {
                                            it.copy(
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                                current = mediaState.progress,
                                                loading = false,
                                            )
                                        }
                                    } else {
                                        _timeline.update {
                                            it.copy(
                                                current = mediaState.progress,
                                                loading = true,
                                                total = mediaPlayerHandler.getPlayerDuration().takeIf { d -> d > 0L } ?: it.total,
                                            )
                                        }
                                    }
                                }
                                // When progress hasn't changed (same value polled again) or is negative,
                                // don't modify loading state. The loading flag is already managed by
                                // Buffering/Ready/Loading state events. Setting loading=true here would
                                // cause rapid flickering whenever the same value arrives twice,
                                // which it can: the handler's ticker and the adapter's position
                                // poll both run at 50ms and are not in step, so a poll is sometimes
                                // read twice. A repeat is not evidence of a stall, and the loading
                                // flag belongs to the Buffering/Ready events rather than to a
                                // guess made here.
                            }

                            is SimpleMediaState.Loading -> {
                                _timeline.update {
                                    it.copy(
                                        bufferedPercent = mediaState.bufferedPercentage,
                                        total = mediaState.duration,
                                        loading = true,
                                    )
                                }
                            }

                            is SimpleMediaState.Ready -> {
                                _timeline.update {
                                    it.copy(
                                        current = mediaPlayerHandler.getProgress(),
                                        loading = false,
                                        // The player's own duration wins, but ONLY when it has one.
                                        // ExoPlayer answers C.TIME_UNSET (a large negative, not
                                        // null) until it has parsed the container, and Ready is
                                        // also published from onIsLoadingChanged — which fires
                                        // before STATE_READY. Writing that would throw away the
                                        // metadata duration seeded on the track change above.
                                        total = mediaState.duration.takeIf { d -> d > 0L } ?: it.total,
                                    )
                                }
                            }
                        }
                    }
                }
            val controllerJob =
                launch {
                    Logger.w(tag, "ControllerJob is running")
                    mediaPlayerHandler.controlState.collectLatest {
                        Logger.w(tag, "ControlState is $it")
                        _controllerState.value = it
                        // Propagate crossfade state to timeline so UI can react
                        _timeline.update { timeline ->
                            timeline.copy(isCrossfading = it.isCrossfading)
                        }
                    }
                }
            val sleepTimerJob =
                launch {
                    mediaPlayerHandler.sleepTimerState.collectLatest {
                        _sleepTimerState.value = it
                    }
                }
            val playlistNameJob =
                launch {
                    mediaPlayerHandler.queueData.collectLatest { queue ->
                        _nowPlayingScreenData.update {
                            it.copy(
                                playlistName = queue?.data?.playlistName ?: "",
                                isRadioQueue = queue?.data?.playlistId?.isEndlessQueueId() == true,
                            )
                        }
                    }
                }
            val liveStreamJob =
                launch {
                    // A track is only known to be live once its stream has been resolved, so this
                    // follows the registry as well as the track itself.
                    combine(mediaPlayerHandler.nowPlayingState, LiveStreamRegistry.liveVideoIds) { state, liveVideoIds ->
                        state.mediaItem.mediaId in liveVideoIds
                    }.distinctUntilChanged()
                        .collect { isLive -> _timeline.update { it.copy(isLive = isLive) } }
                }
            job1.join()
            controllerJob.join()
            sleepTimerJob.join()
            playlistNameJob.join()
            liveStreamJob.join()
        }
        // Reset downloading songs & playlists to not downloaded
        checkAllDownloadingSongs()
        checkAllDownloadingPlaylists()
        checkAllDownloadingLocalPlaylists()
    }

    fun setIntent(intent: GenericIntent?) {
        _intent.value = intent
    }

    /**
     * Finishes a Last.fm login from the `wordbyword://lastfm-auth` callback.
     *
     * It lands here, and not on the login screen, because the callback arrives at the app rather
     * than at any one screen: the user left for their browser, and the screen they left from may
     * not even exist any more if the process was killed. Routing the token onwards through
     * navigation would push a second copy of the login screen on top of the one already open.
     *
     * The screen learns it succeeded by watching the stored session key, not by being told.
     */
    fun completeLastfmLogin(token: String) {
        if (token.isEmpty()) return
        viewModelScope.launch {
            val session = completeLogin(token)
            if (session != null) {
                dataStoreManager.setLastfmSession(
                    sessionKey = session.sessionKey,
                    username = session.username,
                )
                makeToast(getString(Res.string.login_success))
            } else {
                makeToast(getString(Res.string.lastfm_login_failed))
            }
        }
    }

    /**
     * Finishes a Discord login from the `simpmusic://discord-auth` redirect (Full builds). Like the
     * Last.fm callback, the login screen is already open and closes itself once a login is stored.
     */
    fun completeDiscordLogin(callbackUrl: String) {
        viewModelScope.launch {
            if (discordRepository.completeLogin(callbackUrl)) {
                makeToast(getString(Res.string.login_success))
            } else {
                makeToast(getString(Res.string.discord_login_failed))
            }
        }
    }

    fun showNotificationPermissionDialog() {
        _showNotificationPermissionDialog.value = true
    }

    fun dismissNotificationPermissionDialog(doNotShowAgain: Boolean) {
        _showNotificationPermissionDialog.value = false
        if (doNotShowAgain) {
            putString("notification_permission_do_not_ask", "true")
        }
    }

    private fun getLikeStatus(videoId: String?) {
        // Only the latest track may write: a slower reply for the previous track would otherwise
        // land on this one.
        likeStatusJob?.cancel()
        likeStatusJob =
            viewModelScope.launch {
                if (videoId != null) {
                    _likeStatus.value = YouTubeLikeStatus.INDIFFERENT
                    songRepository.getLikeStatus(videoId).collectLatest { status ->
                        _likeStatus.value = status
                    }
                }
            }
    }

    private fun getCanvas(
        videoId: String,
        duration: Int,
    ) {
        Logger.w(tag, "Start getCanvas: $videoId $duration")
//        canvasJob?.cancel()
        viewModelScope.launch {
            // Both sources fill the same slot, so they are tried in order rather than raced:
            // animated artwork first, and a Spotify canvas only if that found nothing AND the user
            // has that switch on too. Neither switch touches the other — a track with no animated
            // artwork still gets its canvas, and turning Spotify off still means no canvas at all.
            val sources =
                buildList {
                    if (dataStoreManager.amAnimatedArtwork.first() == TRUE) {
                        add(lyricsCanvasRepository.getAMAnimatedArtwork(videoId))
                    }
                    if (dataStoreManager.spotifyCanvas.first() == TRUE) {
                        add(lyricsCanvasRepository.getCanvas(dataStoreManager, videoId, duration))
                    }
                }
            if (sources.isEmpty()) return@launch

            var resolved = false
            for (source in sources) {
                if (resolved) break
                source.cancellable().collect { response ->
                    val data = response.data
                    if (response is Resource.Success && data != null && nowPlayingState.value?.mediaItem?.mediaId == videoId) {
                        resolved = true
                        _canvas.value = data
                        _nowPlayingScreenData.update {
                            it.copy(
                                canvasData =
                                    NowPlayingScreenData.CanvasData(
                                        isVideo = data.isVideo,
                                        url = data.canvasUrl,
                                        thumbUrl = data.canvasThumbUrl,
                                    ),
                            )
                        }
                        // Save canvas video url
                        if (data.isVideo) lyricsCanvasRepository.updateCanvasUrl(videoId, data.canvasUrl)
                        // Save canvas thumb url
                        data.canvasThumbUrl?.let { lyricsCanvasRepository.updateCanvasThumbUrl(videoId, it) }
                    } else {
                        log("Get canvas miss from a source: ${response.message}")
                    }
                }
            }

            if (!resolved) {
                nowPlayingState.value?.songEntity?.canvasUrl?.let { url ->
                    _nowPlayingScreenData.update {
                        it.copy(
                            canvasData =
                                NowPlayingScreenData.CanvasData(
                                    isVideo = url.isCanvasVideoUrl(),
                                    url = url,
                                    thumbUrl = nowPlayingState.value?.songEntity?.canvasThumbUrl,
                                ),
                        )
                    }
                }
            }
        }
    }

    fun getString(key: String): String? = runBlocking { dataStoreManager.getString(key).first() }

    /**
     * The `promos` block the last config fetch saved, as it changes. Every DataStore write re-emits
     * the whole settings file (the playback position is saved every few seconds), so only a change
     * to this block's own text gets through.
     */
    fun cachedPromos(): Flow<List<Promo>> =
        dataStoreManager
            .getString(Promo.cacheKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map(::decodePromos)

    /** The same block's entries placed under the lyrics, as it changes. */
    fun cachedLyricsPromos(): Flow<List<LyricsPromo>> =
        dataStoreManager
            .getString(Promo.cacheKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map(::decodeLyricsPromos)

    /** The ids of the launch banners this app version has already shown. */
    suspend fun shownPromos(): Set<String> = shownPromosFlow().first()

    /** The same ids as they change: the lyrics line stays on screen, and on two pages at once. */
    fun shownPromosFlow(): Flow<Set<String>> =
        dataStoreManager
            .getString(Promo.shownKey(appIdentity.isDevBuild))
            .distinctUntilChanged()
            .map { shownPromoIds(stored = it, appVersion = VersionManager.getVersionName()) }

    /** Each banner once per app version, however it was closed. */
    fun markPromoShown(id: String) {
        viewModelScope.launch {
            val key = Promo.shownKey(appIdentity.isDevBuild)
            dataStoreManager.putString(
                key,
                withShownPromo(dataStoreManager.getString(key).first(), VersionManager.getVersionName(), id),
            )
        }
    }

    // A Library tab asked for from outside the Library screen (a deep link); the screen selects it
    // the next time it composes and clears the request.
    private val _libraryTabRequest = MutableStateFlow<LibraryChipType?>(null)
    val libraryTabRequest: StateFlow<LibraryChipType?> = _libraryTabRequest.asStateFlow()

    fun requestLibraryTab(tab: LibraryChipType?) {
        _libraryTabRequest.value = tab
    }

    // The song recognition sheet asked for from outside Search (simpmusic://recognize, the Quick
    // Settings tile); Search opens it the next time it composes and clears the request.
    private val _songRecognitionRequest = MutableStateFlow(false)
    val songRecognitionRequest: StateFlow<Boolean> = _songRecognitionRequest.asStateFlow()

    fun requestSongRecognition(requested: Boolean) {
        _songRecognitionRequest.value = requested
    }

    // A room code from a Listen Together link; that screen puts it in its form the next time it
    // composes and clears the request.
    private val _listenTogetherRoomRequest = MutableStateFlow<String?>(null)
    val listenTogetherRoomRequest: StateFlow<String?> = _listenTogetherRoomRequest.asStateFlow()

    fun requestListenTogetherRoom(roomCode: String?) {
        _listenTogetherRoomRequest.value = roomCode
    }

    fun putString(
        key: String,
        value: String,
    ) {
        runBlocking { dataStoreManager.putString(key, value) }
    }

    fun setSleepTimer(minutes: Int) {
        mediaPlayerHandler.sleepStart(minutes)
    }

    fun stopSleepTimer() {
        mediaPlayerHandler.sleepStop()
    }

    private var _downloadState: MutableStateFlow<DownloadHandler.Download?> = MutableStateFlow(null)
    var downloadState: StateFlow<DownloadHandler.Download?> = _downloadState.asStateFlow()

    fun checkIsRestoring() {
        viewModelScope.launch {
            val downloadedCacheKeys = cacheRepository.getAllCacheKeys(DOWNLOAD_CACHE)
            songRepository.getDownloadedSongs().first().let { songs ->
                songs?.forEach { song ->
                    if (!downloadedCacheKeys.contains(song.videoId)) {
                        songRepository.updateDownloadState(
                            song.videoId,
                            DownloadState.STATE_NOT_DOWNLOADED,
                        )
                    }
                }
            }
            playlistRepository.getAllDownloadedPlaylist().first().let { list ->
                for (data in list) {
                    when (data) {
                        is AlbumEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                albumRepository.updateAlbumDownloadState(
                                    data.browseId,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is PlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                playlistRepository.updatePlaylistDownloadState(
                                    data.id,
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                )
                            }
                        }

                        is LocalPlaylistEntity -> {
                            val tracks = data.tracks ?: emptyList()
                            if (tracks.isEmpty() ||
                                (
                                    !downloadedCacheKeys.containsAll(
                                        tracks,
                                    )
                                )
                            ) {
                                localPlaylistRepository.updateLocalPlaylistDownloadState(
                                    DownloadState.STATE_NOT_DOWNLOADED,
                                    data.id,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    fun insertLyrics(lyrics: LyricsEntity) {
        viewModelScope.launch {
            lyricsCanvasRepository.insertLyrics(lyrics)
        }
    }

    /** Every source came back empty: the copy saved the last time this song had lyrics, if there is one. */
    private suspend fun showSavedLyrics(
        videoId: String,
        duration: Int,
    ) {
        val saved = lyricsCanvasRepository.getSavedLyrics(videoId).first()
        if (saved != null) {
            val lyrics = saved.withCredit()
            updateLyrics(videoId, duration, lyrics, false, LyricsProvider.OFFLINE)
            translateLyrics(videoId, lyrics, LyricsProvider.OFFLINE)
        } else if (_nowPlayingState.value?.songEntity?.videoId == videoId) {
            // The one place the app knows this song has no lyrics, which is what offers Add lyrics.
            _nowPlayingScreenData.update { it.copy(lyricsNotFound = true) }
        }
    }

    /** Lyrics typed into Add lyrics; written for [videoId] even when that song has ended meanwhile. */
    fun saveUserLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        // Fork: saved as the song's own lyrics (CustomLyrics) instead of the OFFLINE cache, so they stay
        // local, win over every provider, are never uploaded and sync between the user's phones.
        viewModelScope.launch(Dispatchers.IO) {
            CustomLyrics.write(videoId, lyrics)
            setOwnLyricsAside(videoId, false)
            lyricsCanvasRepository.clearPickedLyrics(videoId)
            SongLyricsSync.push(videoId, dataStoreManager)
            if (nowPlayingState.value?.songEntity?.videoId == videoId) refetchLyrics()
            autoPublishLyricsFix(videoId)
        }
    }

    /**
     * On the owner's devices (admin key set), makes the shared fix for [videoId] match this device's
     * own: its lyrics, else its source pick; with neither (back to Automatic), the shared fix is taken
     * down. Does nothing elsewhere, where sharing stays a deliberate tap.
     */
    fun autoPublishLyricsFix(videoId: String) {
        viewModelScope.launch {
            if (!LyricsFixes.isAdmin(dataStoreManager)) return@launch
            val result = shareLyricsFix(videoId) ?: LyricsFixes.remove(dataStoreManager, videoId)
            when (result) {
                LyricsFixes.SendResult.PUBLISHED -> makeToast(getString(Res.string.lyrics_fix_published))
                LyricsFixes.SendResult.REMOVED -> makeToast(getString(Res.string.lyrics_fix_removed))
                else -> makeToast(getString(Res.string.lyrics_fix_failed))
            }
        }
    }

    /**
     * Shares this device's fix for [videoId] with every install: its own lyrics if it has them,
     * otherwise its source pick ("none" included). Null when there is no fix to share. Goes for the
     * owner's review, or live at once from a device holding the admin key.
     */
    suspend fun shareLyricsFix(videoId: String): LyricsFixes.SendResult? {
        val own = ownLyrics(videoId)
        val pick = songLyricsProvider(videoId).first().orEmpty()
        val (kind, source) =
            when {
                own != null -> LyricsFixes.KIND_LYRICS to null
                pick == SongLyricsSync.NO_LYRICS -> LyricsFixes.KIND_NONE to null
                pick.isNotEmpty() -> LyricsFixes.KIND_SOURCE to pick
                else -> return null
            }
        val song = _nowPlayingState.value?.songEntity?.takeIf { it.videoId == videoId }
        // With a source pick, what is on screen goes along so the owner can judge it before approving.
        val preview = if (song != null && kind == LyricsFixes.KIND_SOURCE) _nowPlayingScreenData.value.lyricsData?.lyrics else null
        return LyricsFixes.send(
            dataStore = dataStoreManager,
            videoId = videoId,
            kind = kind,
            source = source,
            lyrics = own ?: preview,
            title = song?.title,
            artist = song?.artistName?.joinToString(", "),
            duration = if (song != null) (_timeline.value.total / 1000).toInt() else null,
        )
    }

    /**
     * Use these lyrics in Find other lyrics. The copy is saved with where it came from, and shown on every
     * later play of the song without asking any source, until the user picks another one, goes back to
     * automatic lyrics or deletes it.
     */
    fun pickLyrics(
        videoId: String,
        candidate: LyricsCandidate,
    ) {
        viewModelScope.launch {
            stopFetchingLyrics(videoId)
            val provider = candidate.source.provider
            lyricsCanvasRepository.insertPickedLyrics(
                candidate.lyrics.toLyricsEntity(videoId).copy(pickedFrom = candidate.source.id, pickedId = candidate.lyrics.id),
            )
            saveCredit(videoId, candidate.lyrics.credit)
            if (_nowPlayingState.value?.songEntity?.videoId == videoId) resetLyricsVoteState()
            updateLyrics(videoId, (timeline.value.total / 1000).toInt(), candidate.lyrics, false, provider, isPicked = true)
            translateLyrics(videoId, candidate.lyrics, provider)
        }
    }

    /** Back to automatic lyrics: the sources are asked for this song again. */
    fun useAutomaticLyrics(videoId: String) {
        viewModelScope.launch {
            stopFetchingLyrics(videoId)
            lyricsCanvasRepository.clearPickedLyrics(videoId)
            // Off the screen as well: when no source has lyrics, nothing else would take the pick's place.
            _nowPlayingScreenData.update { data -> data.copy(lyricsData = data.lyricsData?.takeIf { it.videoId != videoId }) }
            if (_nowPlayingState.value?.songEntity?.videoId == videoId) refetchLyrics()
        }
    }

    /** The genres stored for [videoId] as they change (null until looked up), for the Info sheet. */
    fun songGenres(videoId: String): Flow<List<SongGenre>?> = songRepository.getSongGenres(videoId)

    /** Looks [videoId]'s genres up when its row has none; the Info sheet asks even with local tracking off. */
    suspend fun lookUpGenres(videoId: String): Boolean = songRepository.lookUpGenres(videoId)

    /** The radio a genre chip opens. */
    fun genreRadioId(genre: SongGenre): String? = songRepository.genreRadioId(genre)

    /**
     * Delete lyrics in the song menu, for [shown], the lyrics on screen when it was tapped, with the song and
     * the ids they carry. They go from this device with their saved translation, and from the screen if it
     * still shows them. SimpMusic lyrics, and a SimpMusic translation shown with them, are also taken off the
     * server on their own, with nothing waiting for it; see [removeFromSimpMusic].
     */
    fun deleteLyrics(shown: NowPlayingScreenData.LyricsData) {
        val videoId = shown.videoId
        val onScreen = _nowPlayingScreenData.value.lyricsData
        if (onScreen != null && onScreen.videoId == videoId && onScreen.lyrics == shown.lyrics) {
            // With "Prefer word by word" further sources can still be answering for this song.
            lyricsJob?.cancel()
            resetLyricsVoteState()
            _nowPlayingScreenData.update { it.copy(lyricsData = null, lyricsNotFound = true) }
        }
        // Fork: the user's own lyrics live in a file of their own, and their removal syncs.
        if (shown.lyricsProvider == LyricsProvider.CUSTOM) {
            deleteCustomLyrics(videoId)
            return
        }
        val translatedId = shown.translatedLyrics?.takeIf { it.second == LyricsProvider.SIMPMUSIC }?.first?.simpMusicLyrics?.id
        viewModelScope.launch {
            // A provider's copy is remembered by its id, and so is a SimpMusic translation, which would otherwise
            // come back under other lyrics; the offline copy only has to go from the cache.
            lyricsCanvasRepository.deleteLyrics(
                videoId,
                listOfNotNull(
                    shown.lyrics.id
                        ?.takeIf { shown.lyricsProvider != LyricsProvider.OFFLINE }
                        ?.let { shown.lyricsProvider.name to it },
                    translatedId?.let { LyricsProvider.SIMPMUSIC.name to it },
                ),
            )
        }
        val lyricsId = shown.lyrics.simpMusicLyrics?.id ?: shown.lyrics.id
        if (shown.lyricsProvider == LyricsProvider.SIMPMUSIC && lyricsId != null) {
            viewModelScope.launch { removeFromSimpMusic(lyricsId, translated = false) }
        }
        if (translatedId != null) {
            viewModelScope.launch { removeFromSimpMusic(translatedId, translated = true) }
        }
    }

    /**
     * Deletes SimpMusic lyrics or a translation [id] on the server under the contributor email, which the server
     * checks against the one it was contributed with. Without an email, or when the server refuses (someone
     * else's), it is voted down instead.
     */
    private suspend fun removeFromSimpMusic(
        id: String,
        translated: Boolean,
    ) {
        val email = dataStoreManager.contributorEmail.first().trim()
        val deleted =
            email.isNotEmpty() &&
                (
                    if (translated) {
                        lyricsCanvasRepository.deleteSimpMusicTranslatedLyrics(id, email)
                    } else {
                        lyricsCanvasRepository.deleteSimpMusicLyrics(id, email)
                    }
                ).first() is Resource.Success
        if (!deleted) {
            if (translated) {
                lyricsCanvasRepository.voteSimpMusicTranslatedLyrics(id, false).first()
            } else {
                lyricsCanvasRepository.voteSimpMusicLyrics(id, false).first()
            }
        }
    }

    fun loadSharedMediaItem(videoId: String) {
        viewModelScope.launch {
            val localSong = songRepository.getSongById(videoId).firstOrNull()
            if (localSong != null) {
                val track = localSong.toTrack()
                mediaPlayerHandler.setQueueData(
                    QueueData.Data(
                        listTracks = arrayListOf(track),
                        firstPlayedTrack = track,
                        playlistId = "RDAMVM$videoId",
                        playlistName = getString(Res.string.shared),
                        playlistType = PlaylistType.RADIO,
                        continuation = null,
                    ),
                )
                loadMediaItemFromTrack(track, SONG_CLICK)
            } else {
                streamRepository.getFullMetadata(videoId).collectLatest { response ->
                    val track = response.data
                    when (response) {
                        is Resource.Success if (track != null) -> {
                            mediaPlayerHandler.setQueueData(
                                QueueData.Data(
                                    listTracks = arrayListOf(track),
                                    firstPlayedTrack = track,
                                    playlistId = "RDAMVM$videoId",
                                    playlistName = getString(Res.string.shared),
                                    playlistType = PlaylistType.RADIO,
                                    continuation = null,
                                ),
                            )
                            loadMediaItemFromTrack(track, SONG_CLICK)
                        }

                        else -> {
                            log("Load shared media item error: ${response.message}", LogLevel.WARN)
                            makeToast("${getString(Res.string.error)}: ${response.message}")
                        }
                    }
                }
            }
        }
    }

    fun loadMediaItemFromTrack(
        track: Track,
        type: String,
        index: Int? = null,
    ) {
        viewModelScope.launch {
            mediaPlayerHandler.clearMediaItems()
            mediaPlayerHandler.onSongChosen(track.videoId)
            songRepository.insertSong(track.toSongEntity()).lastOrNull()?.let {
                println("insertSong: $it")
                songRepository
                    .getSongById(track.videoId)
                    .collect { songEntity ->
                        if (songEntity != null) {
                            Logger.w("Check like", "loadMediaItemFromTrack ${songEntity.liked}")
                            _liked.value = songEntity.liked
                        }
                    }
            }
            track.durationSeconds?.let {
                songRepository.updateDurationSeconds(
                    it,
                    track.videoId,
                )
            }
            withContext(Dispatchers.Main) {
                mediaPlayerHandler.addMediaItem(track.toGenericMediaItem(), playWhenReady = type != RECOVER_TRACK_QUEUE)
            }

            when (type) {
                SONG_CLICK -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                VIDEO_CLICK -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                SHARE -> {
                    mediaPlayerHandler.getRelated(track.videoId)
                }

                PLAYLIST_CLICK -> {
                    if (index == null) {
//                                        fetchSourceFromQueue(downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = 0)
                    } else {
//                                        fetchSourceFromQueue(index!!, downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = index)
                    }
                }

                ALBUM_CLICK -> {
                    if (index == null) {
//                                        fetchSourceFromQueue(downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = 0)
                    } else {
//                                        fetchSourceFromQueue(index!!, downloaded = downloaded ?: 0)
                        loadPlaylistOrAlbum(index = index)
                    }
                }
            }
        }
    }

    fun onUIEvent(uiEvent: UIEvent) =
        viewModelScope.launch {
            when (uiEvent) {
                UIEvent.Backward -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Backward,
                    )
                }

                UIEvent.Forward -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Forward)
                }

                UIEvent.PlayPause -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.PlayPause,
                    )
                }

                UIEvent.Next -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Next)
                }

                UIEvent.Previous -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.Previous,
                    )
                }

                UIEvent.SkipToPrevious -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.SkipToPrevious,
                    )
                }

                UIEvent.Stop -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Stop)
                }

                is UIEvent.UpdateProgress -> {
                    mediaPlayerHandler.onPlayerEvent(
                        PlayerEvent.UpdateProgress(
                            uiEvent.newProgress,
                        ),
                    )
                }

                UIEvent.Repeat -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Repeat)
                }

                UIEvent.Shuffle -> {
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.Shuffle)
                }

                UIEvent.ToggleLike -> {
                    Logger.w(tag, "ToggleLike")
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.ToggleLike)
                }

                is UIEvent.UpdateVolume -> {
                    val newVolume = uiEvent.newVolume
                    // Apply to the player first: persisting to DataStore is a suspending disk write
                    // and must not sit between the user's gesture and the audible change.
                    mediaPlayerHandler.onPlayerEvent(PlayerEvent.UpdateVolume(newVolume))
                    dataStoreManager.setPlayerVolume(newVolume)
                }
            }
        }

    override fun onCleared() {
        Logger.w("Check onCleared", "onCleared")
    }

    private fun checkAllDownloadingLocalPlaylists() {
        viewModelScope.launch {
            localPlaylistRepository.getAllDownloadingLocalPlaylists().collectLatest { playlists ->
                playlists.forEach { playlist ->
                    localPlaylistRepository.updateDownloadState(playlist.id, 0, successMessage = getString(Res.string.updated)).lastOrNull()
                }
            }
        }
    }

    private fun checkAllDownloadingPlaylists() {
        viewModelScope.launch {
            playlistRepository.getAllDownloadingPlaylist().collectLatest { list ->
                list.forEach { data ->
                    when (data) {
                        is AlbumEntity -> {
                            albumRepository.updateAlbumDownloadState(data.browseId, 0)
                        }

                        is PlaylistEntity -> {
                            playlistRepository.updatePlaylistDownloadState(data.id, 0)
                        }

                        else -> {
                            // Skip
                        }
                    }
                }
            }
        }
    }

    private fun checkAllDownloadingSongs() {
        viewModelScope.launch {
            songRepository.getDownloadingSongs().collect { songs ->
                songs?.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
            songRepository.getPreparingSongs().collect { songs ->
                songs.forEach { song ->
                    songRepository.updateDownloadState(
                        song.videoId,
                        DownloadState.STATE_NOT_DOWNLOADED,
                    )
                }
            }
        }
    }

    private var smartDownloadsJob: Job? = null

    /**
     * Smart downloads, asked for by MainActivity.onStart: every time the app comes onto the screen,
     * the only moment Android lets it start the download service. Not from init: the Glance widgets
     * create this ViewModel with the app in the background. Opening the app many times a day stays
     * cheap: three settings are read, the pass itself runs at most once a day (the run is stamped
     * before it starts), and never twice at once. iOS asks from IosBackgroundWork.onForeground.
     */
    fun runSmartDownloadsIfDue() {
        if (getPlatform() != Platform.Android && getPlatform() != Platform.iOS) return
        if (smartDownloadsJob?.isActive == true) return
        smartDownloadsJob =
            viewModelScope.launch {
                if (dataStoreManager.smartDownloadsEnabled.first() != TRUE) return@launch
                if (dataStoreManager.localTrackingEnabled.first() != TRUE) return@launch
                // Downloaded music only pauses every automatic download until it is turned off.
                if (AppNetwork.current.offlineOnly) return@launch
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val sinceLastRun = nowMillis - dataStoreManager.smartDownloadsLastRun.first()
                // A last run stamped in the future (the clock was moved back) does not block the pass.
                if (sinceLastRun in 0 until 1.days.inWholeMilliseconds) return@launch
                if (!isOnUnmeteredNetwork()) return@launch
                // Stamped first: a pass that fails is not retried at every launch, and a call arriving
                // while this one runs finds the day already done.
                dataStoreManager.setSmartDownloadsLastRun(nowMillis)
                songRepository.runSmartDownloads(dataStoreManager.smartDownloadsCount.first())
            }
    }

    private var playlistUpdatesJob: Job? = null

    /**
     * Downloaded playlists pick up their new songs without being opened: at most every 6 hours, on
     * Wi-Fi (any network on Desktop, which has no mobile data), never while Downloaded music only is
     * on. Android and iOS ask when the app comes to the front, the only time Android lets a download
     * service start; Desktop asks at launch and every 6 hours while it runs.
     */
    /** Returns the pass (or the one already running), so a background task can wait for it to end. */
    fun runPlaylistUpdatesIfDue(): Job {
        playlistUpdatesJob?.takeIf { it.isActive }?.let { return it }
        return viewModelScope
            .launch {
                if (AppNetwork.current.offlineOnly) return@launch
                val nowMillis = Clock.System.now().toEpochMilliseconds()
                val lastRun = dataStoreManager.getString(PLAYLIST_UPDATES_LAST_RUN_KEY).first()?.toLongOrNull() ?: 0L
                // A run stamped in the future (the clock was moved back) does not block the pass.
                if (nowMillis - lastRun in 0 until PLAYLIST_UPDATES_EVERY.inWholeMilliseconds) return@launch
                if (getPlatform() != Platform.Desktop && !isOnUnmeteredNetwork()) return@launch
                // Stamped first, as Smart downloads does: a failing pass is not retried at every launch.
                dataStoreManager.putString(PLAYLIST_UPDATES_LAST_RUN_KEY, nowMillis.toString())
                playlistRepository.updateDownloadedPlaylists()
            }.also { playlistUpdatesJob = it }
    }

    private fun getFormat(mediaId: String?) {
        if (mediaId != _format.value?.videoId && !mediaId.isNullOrEmpty()) {
            _format.value = null
            _extractSource.value = streamRepository.getExtractSource(mediaId)
            getFormatFlowJob?.cancel()
            getFormatFlowJob =
                viewModelScope.launch {
                    streamRepository.getFormatFlow(mediaId).cancellable().collectLatest { f ->
                        Logger.d(tag, "Get format for $mediaId: itag ${f?.itag}, expires ${f?.expiredTime}")
                        if (f != null) {
                            _format.emit(f)
                        } else {
                            _format.emit(null)
                        }
                        // Re-read on every emission: the first one usually lands before the
                        // extractor has finished, so the source is only known on a later pass.
                        _extractSource.value = streamRepository.getExtractSource(mediaId)
                    }
                }
        }
    }

    private var songInfoJob: Job? = null

    fun getSongInfo(mediaId: String?) {
        // Before a queue is restored the current item is an empty one: nothing to ask about.
        if (mediaId?.isEmpty() == true) return
        songInfoJob?.cancel()
        songInfoJob =
            viewModelScope.launch {
                if (mediaId != null) {
                    songRepository.getSongInfo(mediaId).collect { song ->
                        _nowPlayingScreenData.update {
                            it.copy(
                                songInfoData = song,
                            )
                        }
                    }
                }
            }
    }

    private var _updateResponse = MutableStateFlow<UpdateData?>(null)
    val updateResponse: StateFlow<UpdateData?> = _updateResponse

    fun checkForUpdate() {
        // Raised before the coroutine starts, so Home's launch banner, which reads it right after
        // startup, can never miss a check that is already under way but not yet marked.
        _isCheckingUpdate.value = true
        viewModelScope.launch {
            dataStoreManager.putString(
                "CheckForUpdateAt",
                com.maxrave.simpmusic.extension.currentTimeMillisNow().toString(),
            )
            // Fork: always upstream's GitHub releases — the check only tells me there is something new to merge.
                updateRepository.checkForGithubReleaseUpdate().collectLatest { response ->
                    val data = response.data
                    when (response) {
                        is Resource.Success if (data != null) -> {
                            _updateResponse.value = data
                            showedUpdateDialog = true
                        // Fork: only ever run from Settings now, so "nothing newer" needs saying.
                        if (!VersionManager.isBehind(data.tagName)) makeToast(getString(Res.string.no_update))
                        }

                        else -> {
                            log("Check for update error: ${response.message}", LogLevel.WARN)
                        makeToast(response.message ?: getString(Res.string.error))
                    }
                }
                _isCheckingUpdate.value = false
            }
        }.invokeOnCompletion {
            // Also for a channel neither branch handles, and for a check that throws: the launch
            // banner waits for this flag, so it must never stay raised.
            _isCheckingUpdate.value = false
        }
    }

    /**
     * [signingCerts]: SHA-256 hex of each certificate this APK is signed with. A failed fetch leaves
     * the app usable — it plays offline, and an unknown answer must not lock out our own users.
     */
    fun checkOfficialBuild(
        packageName: String,
        signingCerts: List<String>,
    ) {
        if (packageName !in Config.OFFICIAL_PACKAGE_NAMES) {
            _isOfficialBuild.value = false
            return
        }
        viewModelScope.launch {
            updateRepository.getFdroidSigningKeys().collect { response ->
                val keys = response.data
                // No certificate read at all is an unknown answer, and unknown never blocks.
                if (response is Resource.Success && keys != null && signingCerts.isNotEmpty() && keys.none { it in signingCerts }) {
                    _isOfficialBuild.value = false
                }
            }
        }
    }

    fun stopPlayer() {
        _nowPlayingScreenData.value = NowPlayingScreenData.initial()
        _nowPlayingState.value = null
        mediaPlayerHandler.resetSongAndQueue()
        onUIEvent(UIEvent.Stop)
    }

    fun createLocalPlaylist(title: String) {
        viewModelScope.launch {
            localPlaylistRepository
                .insertLocalPlaylist(
                    LocalPlaylistEntity(title = title),
                    getString(Res.string.added_local_playlist),
                ).lastOrNull()
            makeToast(getString(Res.string.added_local_playlist))
        }
    }

    private fun loadPlaylistOrAlbum(index: Int? = null) {
        mediaPlayerHandler.loadPlaylistOrAlbum(index)
    }

    private fun updateLyrics(
        videoId: String,
        duration: Int, // 0 if translated lyrics
        inputLyrics: Lyrics?,
        isTranslatedLyrics: Boolean,
        lyricsProvider: LyricsProvider = LyricsProvider.SIMPMUSIC,
        isPicked: Boolean = false, // the user chose them in Find other lyrics
        contribute: Boolean = true, // false while better ones may still come, and for a pick already contributed
    ) {
        if (inputLyrics == null) {
            _nowPlayingScreenData.update {
                it.copy(
                    lyricsData = null,
                )
            }
            return
        }

        val lyrics =
            inputLyrics.copy(
                lines =
                    inputLyrics.lines?.map { line ->
                        line.copy(
                            words = decodeHtmlEntities(line.words),
                        )
                    },
            )

        // Fork: English and Vietnamese lyrics are never shown translated, whichever provider sent the
        // translation (YouTube's captions bring their own).
        if (isTranslatedLyrics && _nowPlayingScreenData.value.lyricsData?.lyrics?.isEnglishOrVietnamese() == true) {
            Logger.d(tag, "Lyrics are English or Vietnamese, dropping the translation for $videoId")
            return
        }

        if (isTranslatedLyrics && lyricsProvider != LyricsProvider.AI) {
            // Skip sync validation for AI translations — timestamps are copied programmatically
            // Only against this song's own lyrics: by now the screen can show another song's.
            val originalLyrics =
                _nowPlayingScreenData.value.lyricsData
                    ?.takeIf { it.videoId == videoId }
                    ?.lyrics
            val originalLines = originalLyrics?.lines
            val lyricsLines = lyrics.lines
            if (originalLyrics != null && originalLines != null && lyricsLines != null) {
                var timeSyncErrorCount = 0
                val totalLines = originalLines.size

                if (originalLines.size == lyricsLines.size) {
                    // Line counts match: compare by index (1:1 mapping)
                    originalLines.forEachIndexed { index, originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        val translatedLine = lyricsLines[index]
                        val translatedTime = translatedLine.startTimeMs.toLongOrNull() ?: 0L
                        val timeDiff = abs(originalTime - translatedTime)

                        if (timeDiff > 1000L) {
                            timeSyncErrorCount++
                        }
                    }
                } else {
                    // Line count mismatch: use timestamp-based matching with used-line tracking
                    val usedIndices = mutableSetOf<Int>()
                    originalLines.forEach { originalLine ->
                        val originalTime = originalLine.startTimeMs.toLongOrNull() ?: 0L
                        var bestIndex = -1
                        var bestDiff = Long.MAX_VALUE
                        lyricsLines.forEachIndexed { index, line ->
                            if (index !in usedIndices) {
                                val diff = abs((line.startTimeMs.toLongOrNull() ?: 0L) - originalTime)
                                if (diff < bestDiff) {
                                    bestDiff = diff
                                    bestIndex = index
                                }
                            }
                        }
                        if (bestIndex >= 0) {
                            usedIndices.add(bestIndex)
                            if (bestDiff > 1000L) {
                                timeSyncErrorCount++
                            }
                        } else {
                            timeSyncErrorCount++
                        }
                    }
                }

                // Use percentage-based threshold: reject if >25% of lines are out of sync
                val syncErrorRatio = if (totalLines > 0) timeSyncErrorCount.toFloat() / totalLines else 0f
                if (syncErrorRatio > 0.25f || (totalLines > 0 && timeSyncErrorCount > totalLines / 2)) {
                    Logger.w(
                        tag,
                        "Translated lyrics out of sync: $timeSyncErrorCount/$totalLines lines with time diff > 1s (${(syncErrorRatio * 100).toInt()}%)",
                    )

                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = null,
                                ),
                        )
                    }

                    val fallback = viewModelScope.launch {
                        lyricsCanvasRepository.removeTranslatedLyrics(
                            videoId,
                            aiTranslationCacheKey(),
                        )
                        log("Removed out-of-sync translated lyrics for $videoId")
                        val simpMusicLyricsId = lyrics.simpMusicLyrics?.id
                        if (lyricsProvider == LyricsProvider.SIMPMUSIC && !simpMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .voteSimpMusicTranslatedLyrics(
                                        translatedLyricsId = simpMusicLyricsId,
                                        false,
                                    ).collectLatest {
                                        when (it) {
                                            is Resource.Error -> {
                                                Logger.w(tag, "Vote SimpMusic Translated Lyrics Error ${it.message}")
                                            }

                                            is Resource.Success -> {
                                                Logger.d(tag, "Vote SimpMusic Translated Lyrics Success")
                                            }
                                        }
                                    }
                            }
                        }
                        getAITranslationLyrics(videoId, originalLyrics)
                    }
                    lyricsTranslations.put(videoId, fallback)?.cancel()
                    return
                }
            }
        }

        val shouldSendLyricsToSimpMusic =
            runBlocking {
                dataStoreManager.helpBuildLyricsDatabase.first() == TRUE
            } &&
                contribute &&
                lyricsProvider != LyricsProvider.SIMPMUSIC &&
                // Tap-along timing is personal and stays on the device.
                lyricsProvider != LyricsProvider.CUSTOM &&
                // Already shared, through Nhạc Nhẽo's own server.
                lyricsProvider != LyricsProvider.COMMUNITY &&
                // A copy of Apple's lyrics, not something to republish in the community database.
                lyricsProvider != LyricsProvider.LRC_RED &&
                // Mostly Apple's and Musixmatch's.
                lyricsProvider != LyricsProvider.YOULYPLUS &&
                // Their submitters' work, shared under Unison's own terms.
                lyricsProvider != LyricsProvider.UNISON
        if (_nowPlayingState.value?.songEntity?.videoId == videoId) {
            val track = _nowPlayingState.value?.track
            when (isTranslatedLyrics) {
                true -> {
                    if (lyricsProvider == LyricsProvider.SIMPMUSIC) {
                        _translatedVoteState.value =
                            VoteData(
                                id = lyrics.simpMusicLyrics?.id ?: "",
                                vote = lyrics.simpMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                it.lyricsData?.copy(
                                    translatedLyrics = lyrics to lyricsProvider,
                                ),
                        )
                    }
                    if (shouldSendLyricsToSimpMusic && track != null) {
                        viewModelScope.launch {
                            lyricsCanvasRepository
                                .insertSimpMusicTranslatedLyrics(
                                    dataStoreManager,
                                    track,
                                    lyrics,
                                    dataStoreManager.translationLanguage.first(),
                                ).collect {
                                    when (it) {
                                        is Resource.Error -> {
                                            log("Insert SimpMusic Translated Lyrics Error ${it.message}", LogLevel.WARN)
                                        }

                                        is Resource.Success -> {
                                            log("Insert SimpMusic Translated Lyrics Success")
                                        }
                                    }
                                }
                        }
                    }
                }

                false -> {
                    if (lyricsProvider == LyricsProvider.SIMPMUSIC) {
                        _lyricsVoteState.value =
                            VoteData(
                                id = lyrics.simpMusicLyrics?.id ?: "",
                                vote = lyrics.simpMusicLyrics?.vote ?: 0,
                                state = VoteState.Idle,
                            )
                    }
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                NowPlayingScreenData.LyricsData(
                                    videoId = videoId,
                                    lyrics = lyrics,
                                    lyricsProvider = lyricsProvider,
                                    isPicked = isPicked,
                                ),
                        )
                    }
                    // Save lyrics to database
                    viewModelScope.launch {
                        lyricsCanvasRepository.insertLyrics(
                            LyricsEntity(
                                videoId = videoId,
                                error = false,
                                lines = lyrics.lines,
                                syncType = lyrics.syncType,
                            ),
                        )
                        saveCredit(videoId, lyrics.credit)
                    }
                    if (shouldSendLyricsToSimpMusic && track != null) {
                        viewModelScope.launch {
                            lyricsCanvasRepository
                                .insertSimpMusicLyrics(
                                    dataStoreManager,
                                    track,
                                    duration,
                                    lyrics,
                                ).collect {
                                    when (it) {
                                        is Resource.Error -> {
                                            Logger.w(tag, "Insert SimpMusic Lyrics Error ${it.message}")
                                        }

                                        is Resource.Success -> {
                                            Logger.d(tag, "Insert SimpMusic Lyrics Success")
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        }
    }

    /**
     * The lyrics of [song]. A copy the user picked is shown as it is. Otherwise the sources are asked in the
     * user's order until one has timed lyrics in the song's own language ([LyricsPicker]); with "Prefer word by
     * word" until one has times for every word. What has come so far is shown meanwhile, unless it looks to be in
     * another language, and the best of it all stays. When none has any, the saved copy.
     * With "Always use YouTube transcript for video" a video asks YouTube first, even with that source off, and
     * its transcript is shown as it is; the list is asked only when the video has none.
     *
     * One fetch at a time: the next song's takes over from this one.
     */
    private fun getLyrics(
        song: SongEntity,
        duration: Int,
    ) {
        lyricsJob?.cancel()
        // A live broadcast has nothing to sync lyrics to — the "duration" mpv reports for it is only
        // its seek window — so no provider is asked. Every caller comes through here.
        if (LiveStreamRegistry.isLive(song.videoId)) return
        // A fetch in flight is not "no lyrics": changing the sources re-fetches the same song, and
        // Add lyrics offered meanwhile could be saved over the lyrics the new sources find.
        _nowPlayingScreenData.update { it.copy(lyricsNotFound = false) }
        lyricsJob =
            viewModelScope.launch {
                val videoId = song.videoId
                log("Get lyrics for $videoId", LogLevel.WARN)
                resetLyricsVoteState()
                // A copy picked in Find other lyrics is the newest choice made here: saving lyrics of one's own
                // or choosing a source for the song clears it, so it goes first.
                val saved = lyricsCanvasRepository.getSavedLyrics(videoId).first()
                if (saved?.pickedFrom != null) {
                    val provider = LyricsSource.entries.firstOrNull { it.id == saved.pickedFrom }?.provider ?: LyricsProvider.OFFLINE
                    val lyrics = saved.withCredit()
                    updateLyrics(videoId, duration, lyrics, false, provider, isPicked = true, contribute = false)
                }
                // Fork: fixes made for this song on another device (its source, the user's own lyrics).
                // A newer one replaces a copy picked here.
                val newerElsewhere = SongLyricsSync.pull(videoId, dataStoreManager)
                if (newerElsewhere) setOwnLyricsAside(videoId, false)
                if (saved?.pickedFrom != null) {
                    if (!newerElsewhere) {
                        val provider = LyricsSource.entries.firstOrNull { it.id == saved.pickedFrom }?.provider ?: LyricsProvider.OFFLINE
                        translateLyrics(videoId, saved.toLyrics(), provider)
                        return@launch
                    }
                    lyricsCanvasRepository.clearPickedLyrics(videoId)
                }
                // Lyrics the user made for this song win over everything but a source chosen since.
                ownLyrics(videoId)?.let { custom ->
                    updateLyrics(videoId, duration, custom, false, LyricsProvider.CUSTOM)
                    translateLyrics(videoId, custom, LyricsProvider.CUSTOM)
                    return@launch
                }
                // Lyrics turned off for this song, because every source had them wrong.
                val songPick = songLyricsProvider(videoId).first()?.takeIf { it.isNotEmpty() }
                if (songPick == SongLyricsSync.NO_LYRICS) {
                    hideLyrics(videoId)
                    return@launch
                }
                // Fork: the saved copy shows at once, and the lookup below replaces it. Waiting for every
                // source to fail first takes a long while without signal. Set directly: updateLyrics would
                // save it again and may upload it to the community database.
                if (saved != null && _nowPlayingState.value?.songEntity?.videoId == videoId && _nowPlayingScreenData.value.lyricsData == null) {
                    _nowPlayingScreenData.update {
                        it.copy(
                            lyricsData =
                                NowPlayingScreenData.LyricsData(
                                    videoId = videoId,
                                    lyrics = saved.withCredit(),
                                    lyricsProvider = LyricsProvider.OFFLINE,
                                ),
                        )
                    }
                }
                // Fork: a fix shared with every install. This device's own pick for the song still wins.
                val fix = if (songPick == null) LyricsFixes.fetch(videoId, dataStoreManager) else null
                if (fix?.kind == LyricsFixes.KIND_NONE) {
                    hideLyrics(videoId)
                    return@launch
                }
                fix?.lyrics?.takeIf { fix.kind == LyricsFixes.KIND_LYRICS && !it.lines.isNullOrEmpty() }?.let { shared ->
                    updateLyrics(videoId, duration, shared, false, LyricsProvider.COMMUNITY)
                    translateLyrics(videoId, shared, LyricsProvider.COMMUNITY)
                    return@launch
                }
                val chosenId = songPick ?: fix?.source?.takeIf { fix.kind == LyricsFixes.KIND_SOURCE }
                val chosenSource = LyricsSource.entries.firstOrNull { it.id == chosenId }
                val artist = lyricsArtist(song)
                val preferWordSynced = dataStoreManager.preferWordSyncedLyrics.first()
                // "Video" as the player has it: the item it plays as a video when video playback is on.
                // Its media id carries the video prefix, so it is matched without it.
                val transcriptFirst =
                    chosenId == null &&
                        dataStoreManager.youtubeTranscriptForVideos.first() &&
                        nowPlayingState.value
                            ?.mediaItem
                            ?.takeIf { it.mediaId.removePrefix(MERGING_DATA_TYPE.VIDEO) == videoId }
                            ?.isVideo() == true
                val transcript = if (transcriptFirst) askForLyrics(LyricsSource.YOUTUBE, song, artist, duration) else null
                // Fork: the source chosen for this song is asked first, whether or not the list has it on, and what
                // it has is used as it is: the sheet it was chosen in says what each source has. A miss goes on
                // down the list.
                val fromChosen =
                    when {
                        chosenId == null -> null
                        chosenSource != null -> askForLyrics(chosenSource, song, artist, duration, chosen = true)
                        else -> askExtraSource(chosenId, song, artist, duration)
                    }
                val picker = LyricsPicker(song.title, artist, song.albumName)
                val answers = ArrayList<LyricsAnswer<SourceLyrics>>()
                // A transcript settles a video's lyrics, and a video without one is not asked again.
                val settled = transcript ?: fromChosen
                if (settled == null) {
                    val sources =
                        dataStoreManager.lyricsSources
                            .first()
                            .filter { it.enabled && it.source != chosenSource && !(transcriptFirst && it.source == LyricsSource.YOUTUBE) }
                            .map { it.source }
                    // The saved copy is on screen by now: only better timing is worth replacing it with on the way.
                    val savedTiming = saved?.let { LyricsAnswer("", it.toLyrics(), 0, Unit).timing } ?: -1
                    var shown: LyricsAnswer<SourceLyrics>? = null
                    askFromTheTop(sources, { askForLyrics(it, song, artist, duration) }) { order, source, found ->
                        val answer = LyricsAnswer(source.id, found.lyrics, order, found)
                        answers.add(answer)
                        val best = picker.best(answers)
                        if (best != null && best !== shown && best.timing > savedTiming && picker.fits(best)) {
                            shown = best
                            updateLyrics(videoId, duration, best.lyrics, false, best.value.provider, contribute = false)
                        }
                        when {
                            !picker.settles(answer, everyWord = preferWordSynced) -> LyricsSearchStep.GO_ON
                            answer.timing == 2 -> LyricsSearchStep.STOP
                            else -> LyricsSearchStep.ONLY_ABOVE
                        }
                    }
                }
                // Fork: the last two sources before giving up. YouTube Music's lyrics have no times, so they
                // are only worth asking for when nothing else in the song's language was found.
                if (settled == null && answers.none { it.timing > 0 && picker.fits(it) }) {
                    for ((index, extra) in EXTRA_LYRICS_SOURCES.withIndex()) {
                        if (extra == chosenId || (extra == DataStoreManager.YOUTUBE_MUSIC && answers.any { picker.fits(it) })) continue
                        val found = askExtraSource(extra, song, artist, duration) ?: continue
                        val answer = LyricsAnswer(extra, found.lyrics, order = LyricsSource.entries.size + index, value = found)
                        answers.add(answer)
                        if (picker.settles(answer, everyWord = false)) break
                    }
                }
                val best = settled ?: picker.best(answers)?.value
                if (best == null) {
                    showSavedLyrics(videoId, duration)
                    return@launch
                }
                settleLyrics(videoId, duration, saved, best)
            }
    }

    /**
     * Asks [sources] from the top, each once the one above it has answered or has taken [LYRICS_HEAD_START].
     * [onAnswer] gets the source's place in the list and says how to go on; sources it leaves running are waited for.
     */
    private suspend fun askFromTheTop(
        sources: List<LyricsSource>,
        ask: suspend (LyricsSource) -> SourceLyrics?,
        onAnswer: (Int, LyricsSource, SourceLyrics) -> LyricsSearchStep,
    ) = coroutineScope {
        val started = TimeSource.Monotonic.markNow()
        val asked = ArrayList<Job>()
        var goingOn = true
        for ((index, source) in sources.withIndex()) {
            if (!goingOn || started.elapsedNow() > LYRICS_FETCH_LIMIT) break
            val job =
                launch {
                    val found = ask(source) ?: return@launch
                    val step = onAnswer(index, source, found)
                    if (step == LyricsSearchStep.GO_ON) return@launch
                    goingOn = false
                    asked.forEachIndexed { other, running ->
                        if (other > index || (other < index && step == LyricsSearchStep.STOP)) running.cancel()
                    }
                }
            asked.add(job)
            withTimeoutOrNull(LYRICS_HEAD_START) { job.join() }
        }
    }

    private enum class LyricsSearchStep {
        GO_ON,

        /** Good enough, but a source higher up that is still answering may have better. */
        ONLY_ABOVE,
        STOP,
    }

    /** Shows and saves [best] as the lyrics of a song, with its translation. [saved] is the row it replaces. */
    private suspend fun settleLyrics(
        videoId: String,
        duration: Int,
        saved: LyricsEntity?,
        best: SourceLyrics,
    ) {
        // The saved AI translations are kept per video, not per text: lyrics other than the ones saved
        // (the transcript switch turned, or another source answering) would show them under the wrong
        // lines. Only the final lyrics count: a line-synced copy shown on the way to a word-synced one
        // must not cost the word-synced one its translation on every play.
        val savedLines = saved?.toLyrics()?.lines?.map { it.startTimeMs to it.words }
        if (savedLines != null && savedLines != best.lyrics.lines?.map { it.startTimeMs to it.words }) {
            lyricsCanvasRepository.removeAllTranslatedLyrics(videoId)
        }
        // A translation still running was made for the lyrics shown before; it must not land on these.
        lyricsTranslations.remove(videoId)?.cancel()
        resetLyricsVoteState()
        updateLyrics(videoId, duration, best.lyrics, false, best.provider)
        // updateLyrics saves only the song still playing; this keeps them for one that just ended.
        insertLyrics(best.lyrics.toLyricsEntity(videoId))
        saveCredit(videoId, best.lyrics.credit)
        if (best.translated != null) {
            updateLyrics(videoId, duration, best.translated, true, best.provider)
        } else {
            translateLyrics(videoId, best.lyrics, best.provider)
        }
    }

    private suspend fun lyricsArtist(song: SongEntity): String =
        song.artistName?.firstOrNull()?.takeIf { !it.contains("Various Artists") }
            ?: mediaPlayerHandler.nowPlaying
                .first()
                ?.metadata
                ?.artist
            ?: ""

    private fun lyricsDuration(song: SongEntity): Int = song.durationSeconds.takeIf { it > 0 } ?: (timeline.value.total / 1000).toInt()

    /** Asks [source] for the lyrics of [song]. Null when it has none, or only a copy the user deleted. */
    private suspend fun askForLyrics(
        source: LyricsSource,
        song: SongEntity,
        artist: String,
        duration: Int,
        chosen: Boolean = false, // picked for this very song, so YouTube's own captions will do too
    ): SourceLyrics? {
        var translated: Lyrics? = null
        val lyrics =
            withTimeoutOrNull(LYRICS_SOURCE_TIMEOUT) {
                withContext(Dispatchers.IO) {
                    if (source == LyricsSource.YOUTUBE) {
                        val captions =
                            lyricsCanvasRepository
                                .getYouTubeCaption(
                                    dataStoreManager.youtubeSubtitleLanguage.first(),
                                    song.videoId,
                                    // Captions YouTube generated itself only with "Allow auto-generated captions".
                                    chosen || dataStoreManager.youtubeAutoCaptions.first(),
                                    songCaptionTrack(song.videoId).first()?.takeIf { it.isNotEmpty() },
                                )
                                .firstOrNull()
                                ?.data
                        translated = captions?.second
                        captions?.first
                    } else {
                        requestLyrics(source, song, artist, duration).firstOrNull { it is Resource.Success }?.data
                    }
                }
            }?.takeIf { !it.lines.isNullOrEmpty() }
        Logger.d(tag, "Lyrics from ${source.id} for ${song.videoId}: ${lyrics?.syncType}")
        if (lyrics == null || lyrics.isDeleted(song.videoId, source.provider)) return null
        return SourceLyrics(lyrics, translated, source.provider)
    }

    /** Fork: Megalobiz and YouTube Music's own Lyrics tab, which upstream's list does not have. */
    private suspend fun askExtraSource(
        id: String,
        song: SongEntity,
        artist: String,
        duration: Int,
    ): SourceLyrics? {
        val provider =
            when (id) {
                DataStoreManager.MEGALOBIZ -> LyricsProvider.MEGALOBIZ
                DataStoreManager.YOUTUBE_MUSIC -> LyricsProvider.YOUTUBE_MUSIC
                else -> return null
            }
        val lyrics =
            withTimeoutOrNull(LYRICS_SOURCE_TIMEOUT) {
                withContext(Dispatchers.IO) {
                    lyricsCanvasRepository.getExtraLyrics(id, song.videoId, artist, song.title, duration).firstOrNull { it is Resource.Success }?.data
                }
            }?.takeIf { !it.lines.isNullOrEmpty() }
        if (lyrics == null || lyrics.isDeleted(song.videoId, provider)) return null
        return SourceLyrics(lyrics, null, provider)
    }

    private fun hideLyrics(videoId: String) {
        if (_nowPlayingState.value?.songEntity?.videoId != videoId) return
        _nowPlayingScreenData.update { it.copy(lyricsData = null) }
    }

    private fun requestLyrics(
        source: LyricsSource,
        song: SongEntity,
        artist: String,
        duration: Int,
    ): Flow<Resource<Lyrics>> =
        when (source) {
            LyricsSource.SIMPMUSIC -> lyricsCanvasRepository.getSimpMusicLyrics(song.videoId)

            LyricsSource.SPOTIFY ->
                lyricsCanvasRepository.getSpotifyLyrics(
                    dataStoreManager,
                    "${song.title} $artist",
                    duration,
                    song.title,
                    song.artistName?.joinToString(", ").orEmpty(),
                )

            LyricsSource.LRCLIB -> lyricsCanvasRepository.getLrclibLyricsData(artist, song.title, duration)

            LyricsSource.BETTER_LYRICS -> lyricsCanvasRepository.getBetterLyrics(artist, song.title, duration)

            else -> lyricsCanvasRepository.getLyricsFrom(source, song.title, artist, duration, song.videoId)
        }

    /** A pick or a return to automatic lyrics settles the lyrics of this song: nothing on its way may replace them. */
    private fun stopFetchingLyrics(videoId: String) {
        if (_nowPlayingState.value?.songEntity?.videoId == videoId) lyricsJob?.cancel()
        lyricsTranslations.remove(videoId)?.cancel()
    }

    /** On a job of its own: a song skipped while its lyrics are being translated still gets them saved. */
    private fun translateLyrics(
        videoId: String,
        lyrics: Lyrics,
        provider: LyricsProvider,
    ) {
        lyricsTranslations.remove(videoId)?.cancel()
        lyricsTranslations.values.removeAll { it.isCompleted }
        lyricsTranslations[videoId] =
            viewModelScope.launch {
                if (provider == LyricsProvider.SIMPMUSIC) {
                    getSimpMusicTranslatedLyrics(videoId, lyrics)
                } else {
                    getAITranslationLyrics(videoId, lyrics)
                }
            }
    }

    /** Lyrics the user deleted from this provider are passed over, as if the provider had none. */
    private suspend fun Lyrics.isDeleted(
        videoId: String,
        provider: LyricsProvider,
    ): Boolean = id?.let { lyricsCanvasRepository.isLyricsDeleted(videoId, provider.name, it) } == true

    private suspend fun getSimpMusicTranslatedLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        // Fork: nothing to fetch for English or Vietnamese lyrics — they are never translated.
        if (lyrics.isEnglishOrVietnamese()) return
        val translationLanguage =
            dataStoreManager.translationLanguage.first()
        lyricsCanvasRepository.getSimpMusicTranslatedLyrics(videoId, translationLanguage).collectLatest { response ->
            val data = response.data
            when (response) {
                is Resource.Success if (data != null && !data.isDeleted(videoId, LyricsProvider.SIMPMUSIC)) -> {
                    // If SimpMusic translated lyrics are RICH_SYNCED (word-by-word),
                    // convert to LINE_SYNCED, downvote, and fallback to AI translation
                    if (data.syncType == "RICH_SYNCED") {
                        Logger.w(tag, "SimpMusic translated lyrics are RICH_SYNCED, downvoting and falling back to AI")
                        val simpMusicLyricsId = data.simpMusicLyrics?.id
                        if (!simpMusicLyricsId.isNullOrEmpty()) {
                            viewModelScope.launch {
                                lyricsCanvasRepository
                                    .voteSimpMusicTranslatedLyrics(simpMusicLyricsId, false)
                                    .collectLatest { voteResult ->
                                        when (voteResult) {
                                            is Resource.Error -> Logger.w(tag, "Downvote RICH_SYNCED translated lyrics error: ${voteResult.message}")
                                            is Resource.Success -> Logger.d(tag, "Downvote RICH_SYNCED translated lyrics success")
                                        }
                                    }
                            }
                        }
                        // Fallback to AI translation
                        getAITranslationLyrics(videoId, lyrics)
                    } else {
                        Logger.d(tag, "Get SimpMusic Translated Lyrics Success")
                        updateLyrics(
                            videoId,
                            0,
                            data,
                            true,
                            LyricsProvider.SIMPMUSIC,
                        )
                    }
                }

                else -> {
                    Logger.d(tag, "Get SimpMusic Translated Lyrics Error: ${response.message}")
                    getAITranslationLyrics(
                        videoId,
                        lyrics,
                    )
                }
            }
        }
    }

    // Fork: AI translations are saved under the language plus a prompt version, so changing the
    // prompt makes every song translate again once instead of keeping the old wording forever.
    private suspend fun aiTranslationCacheKey(): String = dataStoreManager.translationLanguage.first() + AI_TRANSLATION_PROMPT_VERSION

    private suspend fun getAITranslationLyrics(
        videoId: String,
        lyrics: Lyrics,
    ) {
        Logger.d(tag, "Get AI Translation Lyrics for $videoId")
        // Fork: no AI call for English or Vietnamese lyrics — they are never translated.
        if (lyrics.isEnglishOrVietnamese()) return
        if (dataStoreManager.useAITranslation.first() == TRUE &&
            // Kilo is the one provider that translates without a key.
            (
                dataStoreManager.aiApiKey.first().isNotEmpty() ||
                    dataStoreManager.aiProvider.first() == DataStoreManager.AI_PROVIDER_KILO
            ) &&
            dataStoreManager.enableTranslateLyric.first() == FALSE
        ) {
            val savedTranslatedLyrics =
                lyricsCanvasRepository
                    .getSavedTranslatedLyrics(
                        videoId,
                        aiTranslationCacheKey(),
                    ).firstOrNull()
            if (savedTranslatedLyrics != null) {
                Logger.d(tag, "Get Saved Translated Lyrics")
                updateLyrics(
                    videoId,
                    0,
                    savedTranslatedLyrics.toLyrics(),
                    true,
                    LyricsProvider.AI,
                )
            } else {
                // Fork: another device may already have paid for this translation.
                val shared = SettingsSync.fetchTranslation(videoId, aiTranslationCacheKey())
                if (shared != null) {
                    lyricsCanvasRepository.insertTranslatedLyrics(shared)
                    updateLyrics(videoId, 0, shared.toLyrics(), true, LyricsProvider.AI)
                    return
                }
                // Convert RICH_SYNCED to LINE_SYNCED before sending to AI
                // AI should only work with line-level or plain lyrics
                val lyricsForAi =
                    if (lyrics.syncType == "RICH_SYNCED") {
                        lyrics.toSyncedLyrics()
                    } else {
                        lyrics
                    }
                lyricsCanvasRepository
                    .getAITranslationLyrics(
                        lyricsForAi,
                        dataStoreManager.translationLanguage.first(),
                    ).cancellable()
                    .collectLatest {
                        val data = it.data
                        when (it) {
                            is Resource.Success if (data != null) -> {
                                Logger.d(tag, "Get AI Translate Lyrics Success")
                                // Lyrics deleted while the AI was translating them are gone from the cache; their
                                // translation is dropped, or it would be cached and shown under the next lyrics.
                                if (lyricsCanvasRepository.getSavedLyrics(videoId).first() == null) return@collectLatest
                                lyricsCanvasRepository.insertTranslatedLyrics(
                                    TranslatedLyricsEntity(
                                        videoId = videoId,
                                        language = aiTranslationCacheKey(),
                                        error = false,
                                        lines = data.lines,
                                        syncType = data.syncType,
                                    ),
                                )
                                data.lines?.let { SettingsSync.shareTranslation(videoId, aiTranslationCacheKey(), it, data.syncType) }
                                updateLyrics(
                                    videoId,
                                    0,
                                    data,
                                    true,
                                    LyricsProvider.AI,
                                )
                            }

                            else -> {
                                Logger.w(tag, "Get AI Translate Lyrics Error: ${it.message}")
                            }
                        }
                    }
            }
        }
    }

    /**
     * The lyrics source chosen for one song, overriding the main provider for that song only — for
     * a track whose usual source is wrong (lyrics timed to the music video, a different take).
     * Empty or null means the main provider.
     */
    fun songLyricsProvider(videoId: String): Flow<String?> = dataStoreManager.getString(SongLyricsSync.providerKey(videoId))

    fun setSongLyricsProvider(
        videoId: String,
        provider: String,
    ) {
        viewModelScope.launch {
            chooseLyricsSource(videoId, provider)
            if (nowPlayingState.value?.songEntity?.videoId == videoId) {
                // Cleared so the words on screen, and the source named for them, are never the old pick's.
                _nowPlayingScreenData.update { it.copy(lyricsData = null) }
                refetchLyrics()
            }
        }
    }

    private suspend fun chooseLyricsSource(
        videoId: String,
        provider: String,
    ) {
        // The newest choice wins over lyrics of the user's own, which are kept and have a row to go back to them,
        // and over a copy picked in Find other lyrics.
        setOwnLyricsAside(videoId, withContext(Dispatchers.IO) { CustomLyrics.exists(videoId) })
        dataStoreManager.putString(SongLyricsSync.providerKey(videoId), provider)
        lyricsCanvasRepository.clearPickedLyrics(videoId)
        SongLyricsSync.push(videoId, dataStoreManager)
    }

    /**
     * What [sourceId] has for the song playing, for the Lyrics provider sheet. Null when it has nothing, cannot
     * be reached, or [videoId] is no longer playing.
     */
    suspend fun lyricsFromSource(
        videoId: String,
        sourceId: String,
    ): SourceLyrics? {
        val song = _nowPlayingState.value?.songEntity?.takeIf { it.videoId == videoId } ?: return null
        val artist = lyricsArtist(song)
        val source = LyricsSource.entries.firstOrNull { it.id == sourceId }
        return if (source != null) {
            askForLyrics(source, song, artist, lyricsDuration(song), chosen = true)
        } else {
            askExtraSource(sourceId, song, artist, lyricsDuration(song))
        }
    }

    /** Makes [sourceId] this song's source and shows [found], what it has for the song, without asking it again. */
    fun useLyricsFrom(
        videoId: String,
        sourceId: String,
        found: SourceLyrics,
    ) {
        viewModelScope.launch {
            stopFetchingLyrics(videoId)
            chooseLyricsSource(videoId, sourceId)
            val song = _nowPlayingState.value?.songEntity?.takeIf { it.videoId == videoId }
            val saved = lyricsCanvasRepository.getSavedLyrics(videoId).first()
            settleLyrics(videoId, song?.let(::lyricsDuration) ?: 0, saved, found)
        }
    }

    /** Back to the lyrics the user made for this song, from a source chosen since. */
    fun useOwnLyrics(videoId: String) {
        viewModelScope.launch {
            dataStoreManager.putString(SongLyricsSync.providerKey(videoId), "")
            setOwnLyricsAside(videoId, false)
            lyricsCanvasRepository.clearPickedLyrics(videoId)
            SongLyricsSync.push(videoId, dataStoreManager)
            if (_nowPlayingState.value?.songEntity?.videoId == videoId) refetchLyrics()
        }
    }

    suspend fun hasOwnLyrics(videoId: String): Boolean = withContext(Dispatchers.IO) { CustomLyrics.exists(videoId) }

    /** The user's own lyrics for a song; null when there are none, or a source chosen since is used instead. */
    private suspend fun ownLyrics(videoId: String): Lyrics? {
        if (dataStoreManager.getString(ownLyricsAsideKey(videoId)).first() == TRUE) return null
        return withContext(Dispatchers.IO) { CustomLyrics.load(videoId) }
    }

    private suspend fun setOwnLyricsAside(
        videoId: String,
        aside: Boolean,
    ) = putSongString(ownLyricsAsideKey(videoId), if (aside) TRUE else "")

    /** The saved row has no room for a credit, so it is kept beside it and goes with the lyrics that had it. */
    private suspend fun saveCredit(
        videoId: String,
        credit: LyricsCredit?,
    ) = putSongString(lyricsCreditKey(videoId), credit?.let { Json.encodeToString(it) }.orEmpty())

    private suspend fun LyricsEntity.withCredit(): Lyrics {
        val credit = dataStoreManager.getString(lyricsCreditKey(videoId)).first()?.takeIf { it.isNotEmpty() }
        return toLyrics().copy(credit = credit?.let { runCatching { Json.decodeFromString<LyricsCredit>(it) }.getOrNull() })
    }

    /** Writes only a change: most songs never have either of these, and settings should not fill up with blanks. */
    private suspend fun putSongString(
        key: String,
        value: String,
    ) {
        if (dataStoreManager.getString(key).first().orEmpty() != value) dataStoreManager.putString(key, value)
    }

    /** The YouTube transcript picked for one song (its id); empty or null = the one in the sung language. */
    fun songCaptionTrack(videoId: String): Flow<String?> = dataStoreManager.getString(SongLyricsSync.captionTrackKey(videoId))

    /** The transcripts YouTube has for [videoId], for the per-song picker. */
    suspend fun youTubeCaptionTracks(videoId: String): List<YouTubeCaptionTrack> = lyricsCanvasRepository.getYouTubeCaptionTracks(videoId)

    /**
     * Picks the YouTube transcript for one song ("" = the sung language). Picking one also makes
     * YouTube that song's source, since the pick means nothing for any other source.
     */
    fun setSongCaptionTrack(
        videoId: String,
        trackId: String,
    ) {
        viewModelScope.launch {
            dataStoreManager.putString(SongLyricsSync.captionTrackKey(videoId), trackId)
            setSongLyricsProvider(videoId, DataStoreManager.YOUTUBE)
        }
    }

    /** Saves the user's own lyrics for [videoId] (tap-along or edited) and shows them at once if that song is playing. */
    fun saveCustomLyrics(
        videoId: String,
        lines: List<Pair<Long, String>>,
        timed: Boolean = true,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            CustomLyrics.save(videoId, lines, timed)
            setOwnLyricsAside(videoId, false)
            lyricsCanvasRepository.clearPickedLyrics(videoId)
            SongLyricsSync.push(videoId, dataStoreManager)
            if (nowPlayingState.value?.songEntity?.videoId == videoId) refetchLyrics()
            autoPublishLyricsFix(videoId)
        }
    }

    fun deleteCustomLyrics(videoId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            CustomLyrics.delete(videoId)
            setOwnLyricsAside(videoId, false)
            SongLyricsSync.push(videoId, dataStoreManager, lyricsRemoved = true)
            if (nowPlayingState.value?.songEntity?.videoId == videoId) refetchLyrics()
            autoPublishLyricsFix(videoId)
        }
    }

    /**
     * Where the playhead is right now, for stamping a tap. Android asks the player itself, since
     * the published timeline lags it by up to a tick; Desktop's player moves in 250-500 ms steps,
     * so the published (smoothed) timeline is the finer of the two there.
     */
    fun playerPositionMs(): Long =
        if (getPlatform() == Platform.Desktop) timeline.value.current else mediaPlayerHandler.getProgress()

    fun seekToMs(positionMs: Long) {
        val total = timeline.value.total
        if (total <= 0) return
        onUIEvent(UIEvent.UpdateProgress(positionMs.coerceIn(0, total) * 100f / total))
    }

    /**
     * Keeps the player on the current song while Tap along is open: crossfade would start the next
     * song seconds before this one ends. Returns the call that puts the previous value back, since
     * Listen Together also writes this flag. Call on the main thread.
     */
    fun holdCurrentTrack(): () -> Unit {
        val player = mediaPlayerHandler.player
        val previous = player.crossfadeSuppressed
        player.crossfadeSuppressed = true
        return { player.crossfadeSuppressed = previous }
    }

    /** The sources changed, or the user's pick is gone: the song playing is asked for again. */
    private fun refetchLyrics() {
        val song = nowPlayingState.value?.songEntity ?: return
        getLyrics(song, lyricsDuration(song))
    }

    private var _recreateActivity: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val recreateActivity: StateFlow<Boolean> = _recreateActivity

    fun activityRecreate() {
        _recreateActivity.value = true
    }

    fun activityRecreateDone() {
        _recreateActivity.value = false
    }

    fun addListToQueue(listTrack: ArrayList<Track>) {
        viewModelScope.launch {
            // A radio, a mix or an Endless queue has no end to append to, so a single song (the swipe
            // on a song row) goes right after the current one instead.
            val endlessQueue = dataStoreManager.endlessQueue.first() == TRUE
            if (listTrack.size == 1 && mediaPlayerHandler.queueData.value.addToQueueBlock(endlessQueue) != null) {
                mediaPlayerHandler.playNext(listTrack.first())
                makeToast(getString(Res.string.play_next))
            } else {
                mediaPlayerHandler.loadMoreCatalog(listTrack)
                makeToast(getString(Res.string.added_to_queue))
            }
        }
    }

    fun addToYouTubeLiked() {
        val videoId = mediaPlayerHandler.nowPlaying.value?.mediaId
        if (videoId.isNullOrEmpty() || videoId in _youTubeLikingVideoIds.value) return
        _youTubeLikingVideoIds.update { it + videoId }
        viewModelScope.launch {
            try {
                val like = likeStatus.value == YouTubeLikeStatus.LIKE
                val request =
                    if (!like) {
                        songRepository.addToYouTubeLiked(videoId)
                    } else {
                        songRepository.removeFromYouTubeLiked(videoId)
                    }
                request.collect { response ->
                    if (response == 200) {
                        setYouTubeLikeStatusFor(videoId, if (!like) YouTubeLikeStatus.LIKE else YouTubeLikeStatus.INDIFFERENT)
                        makeToast(getString(if (!like) Res.string.added_to_youtube_liked else Res.string.removed_from_youtube_liked))
                    } else {
                        makeToast(getString(Res.string.error))
                    }
                }
            } finally {
                _youTubeLikingVideoIds.update { it - videoId }
            }
        }
    }

    /**
     * Sets the like status from YouTube's answer, as [toggleYouTubeDislike] does, rather than reading
     * it back: the read-back can still return the old state for a moment, which left the + showing
     * after "Added to YouTube Liked". Only while [videoId] is still playing, and a status load still
     * running for it is cancelled so it cannot overwrite the answer.
     */
    private fun setYouTubeLikeStatusFor(
        videoId: String,
        status: YouTubeLikeStatus,
    ) {
        if (mediaPlayerHandler.nowPlaying.value?.mediaId == videoId) {
            likeStatusJob?.cancel()
            _likeStatus.value = status
        }
    }

    /**
     * Dislikes [videoId], the track the sheet was opened for, or takes its dislike back. While the
     * request is out the action reads "Disliking…" and cannot be pressed again; a failure puts it
     * back as it was.
     */
    fun toggleYouTubeDislike(videoId: String) {
        if (videoId.isEmpty() || _dislikingVideoId.value == videoId) return
        val dislike = likeStatus.value != YouTubeLikeStatus.DISLIKE
        _dislikingVideoId.value = videoId
        // "Skip disliked songs" keeps a song the user picked; one they dislike now may go.
        if (dislike) mediaPlayerHandler.onSongDisliked(videoId)
        viewModelScope.launch {
            try {
                val request =
                    if (dislike) songRepository.addToYouTubeDisliked(videoId) else songRepository.removeFromYouTubeLiked(videoId)
                request.collect { response ->
                    if (response == 200) {
                        // The reply can arrive after the player moved on; it belongs to the
                        // track it was sent for, so it only shows if that track is still playing.
                        setYouTubeLikeStatusFor(videoId, if (dislike) YouTubeLikeStatus.DISLIKE else YouTubeLikeStatus.INDIFFERENT)
                        makeToast(getString(if (dislike) Res.string.disliked else Res.string.dislike_removed))
                    } else {
                        makeToast(getString(Res.string.error))
                    }
                }
            } finally {
                _dislikingVideoId.compareAndSet(videoId, null)
            }
        }
    }

    fun getEnableLiquidGlass() = dataStoreManager.enableLiquidGlass

    /** "Scroll long text": on unless the user turned it off, so a fresh install keeps scrolling. */
    fun getTitleMarquee(): Flow<Boolean> = dataStoreManager.getString(TITLE_MARQUEE_KEY).map { it != DataStoreManager.FALSE }

    /** "Liquid glass look": the middle of the slider until the user moves it. */
    fun getLiquidGlassTint(): Flow<Float> = dataStoreManager.getString(LIQUID_GLASS_TINT_KEY).map { it.toLiquidGlassTint() }

    fun getSystemFont(): Flow<Boolean> = dataStoreManager.getString(SYSTEM_FONT_KEY).map { it == DataStoreManager.TRUE }

    fun getTextSize(): Flow<TextSize> = dataStoreManager.getString(TEXT_SIZE_KEY).map { it.toTextSize() }

    fun getLocalTrackingEnabled() = dataStoreManager.localTrackingEnabled

    // Drives the Mix for you tab: YouTube hands an anonymous session no mixes at all.
    fun getYouTubeLoggedIn() = dataStoreManager.loggedIn

    fun getThemeMode() = dataStoreManager.themeMode

    fun getNowPlayingStyle() = dataStoreManager.nowPlayingStyle

    fun getLyricsStyle() = dataStoreManager.lyricsStyle

    fun getLyricsOffsetMs() = dataStoreManager.lyricsOffsetMs

    fun setLyricsOffsetMs(offsetMs: Int) {
        viewModelScope.launch {
            dataStoreManager.setLyricsOffsetMs(offsetMs)
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            dataStoreManager.setThemeMode(mode)
        }
    }

    fun setNowPlayingStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setNowPlayingStyle(style)
        }
    }

    fun setLyricsStyle(style: String) {
        viewModelScope.launch {
            dataStoreManager.setLyricsStyle(style)
        }
    }

    fun getRomanizationLanguages() = dataStoreManager.romanizationLanguages

    fun setRomanizationLanguages(languages: Set<RomanizationLanguage>) {
        viewModelScope.launch {
            // Sorted by name so the stored string is stable: an unsorted Set writes a different
            // value for the same selection depending on iteration order, which makes the DataStore
            // flow emit on a change that did not happen.
            dataStoreManager.setRomanizationLanguages(languages.map { it.name }.sorted().joinToString(","))
        }
    }

    private val _reloadDestination: MutableStateFlow<KClass<*>?> = MutableStateFlow(null)
    val reloadDestination: StateFlow<KClass<*>?> = _reloadDestination.asStateFlow()

    fun reloadDestination(destination: KClass<*>) {
        _reloadDestination.value = destination
    }

    fun reloadDestinationDone() {
        _reloadDestination.value = null
    }

    fun shouldCheckForUpdate(): Boolean = runBlocking { dataStoreManager.autoCheckForUpdates.first() == TRUE }

    private var _downloadFileProgress = MutableStateFlow<DownloadProgress>(DownloadProgress.INIT)
    val downloadFileProgress: StateFlow<DownloadProgress> get() = _downloadFileProgress

    fun downloadFile(bitmap: ImageBitmap) {
        val fileName =
            "${nowPlayingScreenData.value.nowPlayingTitle} - ${nowPlayingScreenData.value.artistName}"
                .replace(Regex("""[|\\?*<":>]"""), "")
                .replace(" ", "_")
        val path =
            "${getDownloadFolderPath()}/$fileName"
        viewModelScope.launch {
            nowPlayingState.value?.track?.let { track ->
                val bytesArray = bitmap.toByteArray()
                try {
                    com.maxrave.simpmusic.extension.writeBytesToFile("$path.jpg", bytesArray)
                    Logger.d(tag, "Thumbnail saved to $path.jpg")
                } catch (e: Exception) {
                    throw RuntimeException(e)
                }
                songRepository
                    .downloadToFile(
                        track = track,
                        videoId = track.videoId,
                        path = path,
                        isVideo = nowPlayingScreenData.value.isVideo && getVideo.value,
                    ).collectLatest {
                        _downloadFileProgress.value = it
                    }
            }
        }
    }

    fun downloadFileDone() {
        _downloadFileProgress.value = DownloadProgress.INIT
    }

    /** An app open for an activity created after the first in this process; init counts the first. */
    fun countAppOpen() {
        viewModelScope.launch { dataStoreManager.openApp() }
    }

    fun onDoneReview(isDismissOnly: Boolean = true) {
        viewModelScope.launch {
            if (!isDismissOnly) {
                dataStoreManager.doneOpenAppTime()
            } else {
                dataStoreManager.openApp()
            }
        }
    }

    fun onDoneRequestingShareLyrics(contributor: Pair<String, String>? = null) {
        viewModelScope.launch {
            dataStoreManager.setHelpBuildLyricsDatabase(true)
            dataStoreManager.setContributorLyricsDatabase(
                contributor,
            )
        }
    }

    fun setBitmap(bitmap: ImageBitmap?) {
        _nowPlayingScreenData.update {
            it.copy(bitmap = bitmap)
        }
    }

    // Vote state for translated lyrics
    private val _translatedVoteState = MutableStateFlow<VoteData?>(null)
    val translatedVoteState: StateFlow<VoteData?> = _translatedVoteState.asStateFlow()

    // Vote state for original lyrics
    private val _lyricsVoteState = MutableStateFlow<VoteData?>(null)
    val lyricsVoteState: StateFlow<VoteData?> = _lyricsVoteState.asStateFlow()

    /**
     * Vote for SimpMusic original lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteLyrics(upvote: Boolean) {
        val lyricsData = _nowPlayingScreenData.value.lyricsData
        val lyricsProvider = lyricsData?.lyricsProvider
        val simpMusicLyricsId = lyricsData?.lyrics?.simpMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.SIMPMUSIC || simpMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a SimpMusic lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _lyricsVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .voteSimpMusicLyrics(
                    lyricsId = simpMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote SimpMusic Lyrics Error ${result.message}")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote SimpMusic Lyrics Success")
                            _lyricsVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    private fun resetLyricsVoteState() {
        _lyricsVoteState.value = null
        _translatedVoteState.value = null
    }

    /**
     * Vote for SimpMusic translated lyrics (upvote or downvote)
     * @param upvote true for upvote, false for downvote
     */
    fun voteTranslatedLyrics(upvote: Boolean) {
        val translatedLyrics = _nowPlayingScreenData.value.lyricsData?.translatedLyrics
        val lyricsProvider = translatedLyrics?.second
        val simpMusicLyricsId = translatedLyrics?.first?.simpMusicLyrics?.id ?: return

        if (lyricsProvider != LyricsProvider.SIMPMUSIC || simpMusicLyricsId.isEmpty()) {
            Logger.w(tag, "Cannot vote: not a SimpMusic translated lyrics or missing ID")
            return
        }

        viewModelScope.launch {
            _translatedVoteState.update {
                it?.copy(
                    state = VoteState.Loading,
                )
            }
            lyricsCanvasRepository
                .voteSimpMusicTranslatedLyrics(
                    translatedLyricsId = simpMusicLyricsId,
                    upvote = upvote,
                ).collectLatest { result ->
                    when (result) {
                        is Resource.Error -> {
                            Logger.w(tag, "Vote SimpMusic Translated Lyrics Error ${result.message}")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Error(result.message ?: "Unknown error"),
                                )
                            }
                        }

                        is Resource.Success -> {
                            Logger.d(tag, "Vote SimpMusic Translated Lyrics Success")
                            _translatedVoteState.update {
                                it?.copy(
                                    state = VoteState.Success(upvote),
                                    vote = it.vote + if (upvote) 1 else -1,
                                )
                            }
                            makeToast(getString(Res.string.vote_submitted))
                        }
                    }
                }
        }
    }

    fun shouldStopMusicService(): Boolean = runBlocking { dataStoreManager.killServiceOnExit.first() == TRUE }

    fun isUserLoggedIn(): Boolean = runBlocking { dataStoreManager.cookie.first().isNotEmpty() }

    // Flow-based variant of [isUserLoggedIn] so composables can collect login state once
    // instead of calling runBlocking inside composition (used by NowPlayingScreenContent).
    fun isUserLoggedInFlow(): Flow<Boolean> = dataStoreManager.cookie.map { it.isNotEmpty() }

    fun isCombineFavoriteAndYTLiked(): Boolean = runBlocking { dataStoreManager.combineLocalAndYouTubeLiked.first() == TRUE }
}

sealed class UIEvent {
    data object PlayPause : UIEvent()

    data object Backward : UIEvent()

    data object Forward : UIEvent()

    data object Next : UIEvent()

    data object Previous : UIEvent()

    /**
     * Always advances to the previous track — bypasses the 3-second
     * "seek to start of current track" rule used by [Previous]. Used by the
     * NowPlaying artwork pager swipe.
     */
    data object SkipToPrevious : UIEvent()

    data object Stop : UIEvent()

    data object Shuffle : UIEvent()

    data object Repeat : UIEvent()

    data class UpdateProgress(
        val newProgress: Float,
    ) : UIEvent()

    data class UpdateVolume(
        val newVolume: Float,
    ) : UIEvent()

    data object ToggleLike : UIEvent()
}

enum class LyricsProvider {
    SIMPMUSIC,
    YOUTUBE,
    SPOTIFY,
    LRCLIB,
    BETTER_LYRICS,
    LRC_RED,
    KUGOU,
    MEGALOBIZ,
    YOUTUBE_MUSIC,
    NETEASE,
    YOULYPLUS,
    UNISON,
    AI,
    OFFLINE,
    CUSTOM,

    /** A fix approved for every install (LyricsFixes). */
    COMMUNITY,
}

val LyricsSource.provider: LyricsProvider
    get() =
        when (this) {
            LyricsSource.SIMPMUSIC -> LyricsProvider.SIMPMUSIC
            LyricsSource.SPOTIFY -> LyricsProvider.SPOTIFY
            LyricsSource.LRCLIB -> LyricsProvider.LRCLIB
            LyricsSource.BETTER_LYRICS -> LyricsProvider.BETTER_LYRICS
            LyricsSource.LRC_RED -> LyricsProvider.LRC_RED
            LyricsSource.KUGOU -> LyricsProvider.KUGOU
            LyricsSource.NETEASE -> LyricsProvider.NETEASE
            LyricsSource.YOUTUBE -> LyricsProvider.YOUTUBE
            LyricsSource.YOULYPLUS -> LyricsProvider.YOULYPLUS
            LyricsSource.UNISON -> LyricsProvider.UNISON
        }

/** Fork: Megalobiz and YouTube Music's own Lyrics tab, asked only once the user's list has nothing timed. */
val EXTRA_LYRICS_SOURCES = listOf(DataStoreManager.MEGALOBIZ, DataStoreManager.YOUTUBE_MUSIC)

/** What a song's source is stored as; null for lyrics that did not come from a source. */
val LyricsProvider.sourceId: String?
    get() =
        when (this) {
            LyricsProvider.MEGALOBIZ -> DataStoreManager.MEGALOBIZ
            LyricsProvider.YOUTUBE_MUSIC -> DataStoreManager.YOUTUBE_MUSIC
            else -> LyricsSource.entries.firstOrNull { it.provider == this }?.id
        }

/** What one source has for a song. */
class SourceLyrics(
    val lyrics: Lyrics,
    /** YouTube's captions can come with a translation of their own. */
    val translated: Lyrics?,
    val provider: LyricsProvider,
)

data class NowPlayingScreenData(
    val playlistName: String,
    /** The queue plays from a radio or mix id, so the top bar says Radio/Mix instead of Now Playing. */
    val isRadioQueue: Boolean = false,
    val nowPlayingTitle: String,
    val artistName: String,
    val isVideo: Boolean,
    val isExplicit: Boolean = false,
    val thumbnailURL: String?,
    val canvasData: CanvasData? = null,
    val lyricsData: LyricsData? = null,
    /** Every provider and the offline cache came back empty for this song; offers Add lyrics. */
    val lyricsNotFound: Boolean = false,
    val songInfoData: SongInfoEntity? = null,
    val bitmap: ImageBitmap? = null,
) {
    data class CanvasData(
        val isVideo: Boolean,
        val url: String,
        // A still of the clip at the clip's own size — Apple Music's animated artwork sends one.
        // The Apple Music player shows it under the clip while that loads, and reads the clip's
        // proportions off it, so the frame is the right shape before the first video frame arrives.
        val thumbUrl: String? = null,
    )

    data class LyricsData(
        /** The song these lyrics belong to. */
        val videoId: String,
        val lyrics: Lyrics,
        val translatedLyrics: Pair<Lyrics, LyricsProvider>? = null,
        val lyricsProvider: LyricsProvider,
        /** The user chose them in Find other lyrics, so no source is asked for this song. */
        val isPicked: Boolean = false,
    )

    companion object {
        fun initial(): NowPlayingScreenData =
            NowPlayingScreenData(
                nowPlayingTitle = "",
                artistName = "",
                isVideo = false,
                thumbnailURL = null,
                canvasData = null,
                lyricsData = null,
                songInfoData = null,
                playlistName = "",
            )
    }
}

data class VoteData(
    val id: String,
    val vote: Int,
    val state: VoteState,
)

sealed class VoteState {
    data object Idle : VoteState()

    data object Loading : VoteState()

    data class Success(
        val upvote: Boolean,
    ) : VoteState()

    data class Error(
        val message: String,
    ) : VoteState()
}

/**
 * Whether a stored canvas url points at something a player should open rather than an image.
 *
 * The column holds whatever the active source wrote: a Spotify canvas is an `.mp4`, while AM
 * animated artwork is an HLS `.m3u8` master playlist. Testing only for `.mp4` — as this did before
 * AM existed — sends every AM artwork down the still-image branch, and because the branch that
 * reads this is the one that restores a *cached* url, the failure only appears from the second play
 * of a track onwards.
 */
private fun String.isCanvasVideoUrl(): Boolean = contains(".mp4") || contains(".m3u8")

/** When downloaded playlists were last checked for new songs (epoch millis), a single value. */
private const val PLAYLIST_UPDATES_LAST_RUN_KEY = "downloaded_playlists_last_check"
private val PLAYLIST_UPDATES_EVERY = 6.hours

