package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.common.Config.MAIN_PLAYER
import com.maxrave.common.MERGING_DATA_TYPE
import com.maxrave.simpmusic.expect.ui.MediaPlayerViewWithSubtitle
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.expect.ui.VideoWindow
import com.maxrave.simpmusic.expect.ui.WatchPhoneTilt
import com.maxrave.simpmusic.expect.ui.isPhoneScreen
import com.maxrave.simpmusic.expect.ui.rememberVideoAspectRatio
import com.maxrave.simpmusic.extension.rememberIsInPipMode
import com.maxrave.simpmusic.ui.component.AddLyricsSheet
import com.maxrave.simpmusic.ui.component.FindLyricsSheet
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.theme.LocalDesktopShell
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.runtime.key
import com.maxrave.common.Config.MUSIC_VIDEO_PLAYER

private const val CONTROLS_FADE_MS = 260
private const val CONTROLS_HIDE_MS = 3_500L
private const val MOUSE_TOUCH_EVERY_MS = 500L
private const val FIT_MS = 520

// Filling the screen may cut this much of the picture away; a video that would lose more stays whole.
private const val MAX_FILL_LOSS = 0.3f

// The panel follows the finger over this share of the screen's height, and a pull down this far leaves.
private const val PANE_DRAG_SHARE = 0.7f
private val EXIT_PULL = 56.dp

// The longest to wait for the window to stand up again before going back to the player.
private const val TURN_BACK_MS = 700L

// The player rising over the video on the way out.
private const val PLAYER_BACK_MS = 520L

/**
 * The full-screen video, after Mochy Music's video mode (github.com/realidkroo/Mochy-Music, GPL-3.0):
 * the phone turned sideways, the picture filling the screen, the line being sung in the corner, and all
 * the lyrics sliding in beside it. Where the picture leaves room, its own edge colours light it.
 *
 * Tap for the controls, double tap a side to jump, swipe up on the right (or tap the line) for the
 * lyrics, swipe down to leave. An upright video keeps the phone upright.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoScreen(
    navController: NavController,
    sharedViewModel: SharedViewModel,
    hideNavBar: () -> Unit,
    showNavBar: () -> Unit,
) {
    val screen by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val playing by sharedViewModel.nowPlayingState.collectAsStateWithLifecycle()
    val controller by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val offsetMs by sharedViewModel.getLyricsOffsetMs().collectAsStateWithLifecycle(0)
    val whole by sharedViewModel.fullscreenVideoWhole.collectAsStateWithLifecycle()
    val isInPip = rememberIsInPipMode()
    val phone = isPhoneScreen()
    // A DeX or other wide window is never turned. Settled on the way in: turning a tablet would widen
    // its window into the wide layout and turn it straight back.
    val wide = LocalDesktopShell.current
    val keepWindow = rememberSaveable { wide }

    // A song's music video plays beside it on a player of its own; a video plays on the main one.
    WatchMusicVideo(sharedViewModel.musicVideos)
    val musicVideo by sharedViewModel.musicVideos.shown.collectAsStateWithLifecycle()
    val playerName = if (musicVideo != null) MUSIC_VIDEO_PLAYER else MAIN_PLAYER

    // The shape of the video on screen, or of the last one while the next is still loading.
    val knownRatio = key(playerName) { rememberVideoAspectRatio(playerName) }
    var ratio by rememberSaveable { mutableFloatStateOf(knownRatio ?: (16f / 9f)) }
    LaunchedEffect(knownRatio) { if (knownRatio != null) ratio = knownRatio }

    // Leaving stands the window up, brings the player back over the video, and only then goes away
    // under it: the page this was opened from would show in between otherwise.
    var leaving by remember { mutableStateOf(false) }
    var paneToClose by remember { mutableStateOf<(() -> Boolean)?>(null) }
    val back = { if (paneToClose?.invoke() != true) leaving = true }
    if (!leaving) VideoWindow(sideways = ratio >= 1f && !keepWindow, onLeave = back)
    WatchPhoneTilt(enabled = ratio >= 1f && !leaving, onUpright = { leaving = true })

    val latestHideNavBar by rememberUpdatedState(hideNavBar)
    val latestShowNavBar by rememberUpdatedState(showNavBar)
    DisposableEffect(Unit) {
        latestHideNavBar()
        sharedViewModel.isFullScreen = true
        onDispose {
            sharedViewModel.isFullScreen = false
            latestShowNavBar()
        }
    }

    val scope = rememberCoroutineScope()
    val state = remember(scope) { VideoScreenState(scope) }
    LaunchedEffect(state) { paneToClose = { state.paneOpen.also { if (it) state.closePane() } } }
    var lyricShown by rememberSaveable { mutableStateOf(true) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    // The song Add lyrics was opened for, as its id, title and artist; see NowPlayingScreen.
    var addLyricsFor by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var findLyricsFor by rememberSaveable { mutableStateOf<List<String>?>(null) }

    val controlsFade = animateFloatAsState(if (state.controlsShown) 1f else 0f, tween(CONTROLS_FADE_MS), label = "videoControls")
    val controls = remember(controlsFade) { { controlsFade.value } }
    val controlsUp by remember { derivedStateOf { controlsFade.value > 0.01f } }
    LaunchedEffect(state.controlsShown, state.touches, controller.isPlaying, showMore) {
        if (state.controlsShown && controller.isPlaying && !showMore) {
            delay(CONTROLS_HIDE_MS)
            state.hideControls()
        }
    }
    PlatformBackHandler(enabled = !leaving) { back() }

    // The id the player knows it by: a video's media id carries a prefix, and with it the bars the
    // player had already found would be looked for all over again here.
    val videoId = musicVideo ?: playing?.mediaItem?.mediaId?.removePrefix(MERGING_DATA_TYPE.VIDEO)
    val ambient = rememberVideoAmbient(video = videoId, active = true, playing = controller.isPlaying)
    // Only the subtitles would read it, and this screen draws its own.
    val still = remember { sharedViewModel.timeline.value }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawBehind { drawRect(Brush.horizontalGradient(listOf(ambient.left, ambient.right))) },
    ) {
        val frame = remember(maxWidth, maxHeight) { VideoFrame(maxWidth, maxHeight) }
        val latestUpright by rememberUpdatedState(frame.upright)
        LaunchedEffect(leaving) {
            if (!leaving) return@LaunchedEffect
            if (phone) {
                withTimeoutOrNull(TURN_BACK_MS) { snapshotFlow { latestUpright }.first { it } }
                latestShowNavBar()
                delay(PLAYER_BACK_MS)
            }
            navController.navigateUp()
        }

        val screenRatio = maxWidth / maxHeight
        // Laid out by the picture between any black bars baked into the video, which end up off the screen.
        val barsX by animateFloatAsState(ambient.bars.insets.x, tween(FIT_MS, easing = FastOutSlowInEasing), label = "videoBarsX")
        val barsY by animateFloatAsState(ambient.bars.insets.y, tween(FIT_MS, easing = FastOutSlowInEasing), label = "videoBarsY")
        val pictureRatio = VideoInsets(barsX, barsY).pictureRatio(ratio)
        val canFill = 1f - min(pictureRatio / screenRatio, screenRatio / pictureRatio) <= MAX_FILL_LOSS
        val differs = max(pictureRatio / screenRatio, screenRatio / pictureRatio) > 1.02f
        val fill by animateFloatAsState(
            targetValue = if (canFill && !whole && !isInPip) 1f else 0f,
            animationSpec = tween(FIT_MS, easing = FastOutSlowInEasing),
            label = "videoFill",
        )
        val fitWidth = minOf(maxWidth, maxHeight * pictureRatio)
        val fillWidth = maxOf(maxWidth, maxHeight * pictureRatio)
        val videoWidth = lerp(fitWidth, fillWidth, fill) / (1f - 2f * barsX)
        val videoHeight = videoWidth / ratio

        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (isInPip || leaving) {
                        Modifier
                    } else {
                        Modifier.mouseControls(state, frame).videoGestures(
                            state = state,
                            frame = frame,
                            onExit = { leaving = true },
                            onSeek = { forward ->
                                sharedViewModel.onUIEvent(if (forward) UIEvent.Forward else UIEvent.Backward)
                                state.flashSeek(forward)
                            },
                        )
                    },
                ),
        ) {
            // Moved by its place on screen, not by a layer: the video is a surface of its own, which
            // follows its view and ignores what is drawn over or done to it.
            Box(
                Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(-(frame.videoSlide.toPx() * state.pane.value).roundToInt(), 0) }
                    // Larger than the screen where it is cut, which size() would not allow.
                    .requiredSize(videoWidth, videoHeight),
            ) {
                key(playerName) {
                MediaPlayerViewWithSubtitle(
                    modifier = Modifier.fillMaxSize(),
                    playerName = playerName,
                    shouldPip = true,
                    shouldShowSubtitle = false,
                    isInPipMode = isInPip,
                    timelineState = still,
                    mainTextStyle = typo().bodyLarge,
                    translatedTextStyle = typo().bodyMedium,
                    cropToFill = true,
                    onFrame = { pixels, width, height -> ambient.offer(pixels, width, height, visible = 1f, skipBars = false) },
                )
                }
            }
            if (!isInPip && !leaving) {
                VideoLoading(sharedViewModel)

                if (state.paneMounted) {
                    // The picture steps back a little for the lyrics beside it.
                    Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black.copy(alpha = 0.18f * state.pane.value)) })
                    VideoLyricsPane(
                        lyricsData = screen.lyricsData,
                        timeline = sharedViewModel.timeline,
                        frame = frame,
                        state = state,
                        ambient = ambient,
                        onSeek = { sharedViewModel.onUIEvent(UIEvent.UpdateProgress(it)) },
                    )
                }

                Box(
                    Modifier.fillMaxSize().drawBehind {
                        val shown = controls()
                        if (shown < 0.01f) return@drawBehind
                        drawRect(Color.Black.copy(alpha = 0.2f * shown))
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.45f * shown),
                                0.32f to Color.Transparent,
                                0.6f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.6f * shown),
                            ),
                        )
                    },
                )

                val timedLyrics = screen.lyricsData?.lyrics?.takeIf { !it.lines.isNullOrEmpty() && it.syncType != null && it.syncType != "UNSYNCED" }
                if (lyricShown && timedLyrics != null) {
                    VideoCornerLyric(
                        lyricsData = screen.lyricsData,
                        timeline = sharedViewModel.timeline,
                        offsetMs = offsetMs,
                        frame = frame,
                        state = state,
                        controls = controls,
                    )
                }
                VideoSeekFlash(frame = frame, state = state)

                if (controlsUp) {
                    // A press on what is already fading out brings it back instead.
                    fun pressed(action: () -> Unit): () -> Unit =
                        {
                            state.touched()
                            if (state.controlsShown) action() else state.toggleControls()
                        }
                    VideoTopBar(
                        frame = frame,
                        title = screen.nowPlayingTitle,
                        artist = screen.artistName,
                        coverUrl = screen.thumbnailURL,
                        fills = if (canFill && differs) !whole else null,
                        onFill = { fills -> pressed { sharedViewModel.setFullscreenVideoWhole(!fills) }() },
                        lyricShown = lyricShown.takeIf { timedLyrics != null },
                        onLyric = { shown -> pressed { lyricShown = shown }() },
                        // A phone swipes them up; a mouse has nothing to swipe with.
                        onAllLyrics = if (!phone && screen.lyricsData != null) pressed { state.openPane() } else null,
                        onMore = pressed { showMore = true },
                        onExit = pressed { leaving = true },
                        controls = controls,
                    )
                    VideoTransport(
                        isPlaying = controller.isPlaying,
                        hasPrevious = controller.isPreviousAvailable,
                        hasNext = controller.isNextAvailable,
                        onPrevious = pressed { sharedViewModel.onUIEvent(UIEvent.Previous) },
                        onPlayPause = pressed { sharedViewModel.onUIEvent(UIEvent.PlayPause) },
                        onNext = pressed { sharedViewModel.onUIEvent(UIEvent.Next) },
                        controls = controls,
                    )
                    VideoSeekRow(
                        frame = frame,
                        timeline = sharedViewModel.timeline,
                        onTouch = state::touched,
                        onSeek = { sharedViewModel.onUIEvent(UIEvent.UpdateProgress(it)) },
                        controls = controls,
                    )
                }
                if (screen.lyricsData != null) VideoPaneHandle(frame = frame, state = state, controls = controls)
            }
        }
    }

    if (showMore) {
        NowPlayingBottomSheet(
            onDismiss = { showMore = false },
            navController = navController,
            setSleepTimerEnable = true,
            changeMainLyricsProviderEnable = true,
            song = null,
            onFindLyrics = {
                sharedViewModel.nowPlayingState.value?.songEntity?.let { song ->
                    findLyricsFor = arrayListOf(song.videoId, song.title, song.artistName?.firstOrNull().orEmpty())
                }
            },
            onAddLyrics = {
                sharedViewModel.nowPlayingState.value?.songEntity?.let { song ->
                    addLyricsFor = arrayListOf(song.videoId, song.title, song.artistName?.joinToString(", ").orEmpty())
                }
            },
            onDeleteLyrics = screen.lyricsData?.let { shown -> { sharedViewModel.deleteLyrics(shown) } },
        )
    }
    addLyricsFor?.let { (videoId, title, artist) ->
        AddLyricsSheet(
            songTitle = title,
            artist = artist,
            onSave = { lyrics -> sharedViewModel.saveUserLyrics(videoId, lyrics) },
            onDismiss = { addLyricsFor = null },
        )
    }
    findLyricsFor?.let { (videoId, title, artist) ->
        FindLyricsSheet(
            videoId = videoId,
            songTitle = title,
            artist = artist,
            sharedViewModel = sharedViewModel,
            onDismiss = { findLyricsFor = null },
        )
    }
}

@Composable
private fun BoxScope.VideoLoading(sharedViewModel: SharedViewModel) {
    val timeline = sharedViewModel.timeline.collectAsStateWithLifecycle()
    val loading by remember { derivedStateOf { timeline.value.loading } }
    if (loading) {
        CircularProgressIndicator(
            color = Color.White.copy(alpha = 0.8f),
            strokeWidth = 3.dp,
            modifier = Modifier.align(Alignment.Center).size(84.dp),
        )
    }
}

// A mouse has no tap to spare: moving it brings the controls up, and they hide again by themselves.
private fun Modifier.mouseControls(
    state: VideoScreenState,
    frame: VideoFrame,
): Modifier =
    pointerInput(state, frame) {
        awaitPointerEventScope {
            var last = Offset.Unspecified
            var lastShown = 0L
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull() ?: continue
                if (change.type != PointerType.Mouse || event.type != PointerEventType.Move || change.position == last) continue
                last = change.position
                // Over the open lyrics the mouse is reading them.
                if (state.paneOpen && change.position.x >= size.width - frame.paneWidth.toPx()) continue
                // Every touch recomposes the screen, so a moving mouse only counts now and then.
                if (!state.controlsShown || change.uptimeMillis - lastShown >= MOUSE_TOUCH_EVERY_MS) {
                    lastShown = change.uptimeMillis
                    state.showControls()
                }
            }
        }
    }

private enum class VideoDrag { NONE, UNDECIDED, PANE, EXIT }

private fun Modifier.videoGestures(
    state: VideoScreenState,
    frame: VideoFrame,
    onExit: () -> Unit,
    onSeek: (forward: Boolean) -> Unit,
): Modifier =
    this
        .pointerInput(state, frame) {
            detectTapGestures(
                onDoubleTap = { at ->
                    // The part the panel leaves to the video.
                    val width = size.width - frame.paneWidth.toPx() * state.pane.value
                    if (at.x < width) {
                        state.touched()
                        onSeek(at.x > width / 2f)
                    }
                },
                onTap = { at -> if (state.paneOpen && inPaneTop(frame, at)) state.closePane() else state.toggleControls() },
            )
        }.pointerInput(state, frame) {
            val travel = size.height * PANE_DRAG_SHARE
            val exitAt = EXIT_PULL.toPx()
            val tracker = VelocityTracker()
            var drag = VideoDrag.NONE
            var pulled = 0f
            detectVerticalDragGestures(
                onDragStart = { at ->
                    tracker.resetTracking()
                    pulled = 0f
                    val onPaneSide = at.x >= size.width - frame.paneWidth.toPx()
                    drag =
                        when {
                            state.paneOpen && inPaneTop(frame, at) -> VideoDrag.PANE
                            // Beside the open lyrics the video only takes taps; the lyrics scroll themselves.
                            state.paneOpen -> VideoDrag.NONE
                            onPaneSide -> VideoDrag.UNDECIDED
                            else -> VideoDrag.EXIT
                        }
                    if (drag == VideoDrag.PANE) state.startPaneDrag()
                },
                onVerticalDrag = { change, by ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (drag == VideoDrag.UNDECIDED) {
                        drag = if (by < 0f) VideoDrag.PANE else VideoDrag.EXIT
                        if (drag == VideoDrag.PANE) state.startPaneDrag()
                    }
                    when (drag) {
                        VideoDrag.PANE -> {
                            change.consume()
                            state.dragPaneBy(-by / travel)
                        }
                        VideoDrag.EXIT -> {
                            change.consume()
                            pulled += by
                            if (pulled > exitAt) {
                                drag = VideoDrag.NONE
                                onExit()
                            }
                        }
                        else -> Unit
                    }
                },
                onDragEnd = {
                    if (drag == VideoDrag.PANE) state.settlePane(-tracker.calculateVelocity().y / travel)
                    drag = VideoDrag.NONE
                },
                onDragCancel = {
                    if (drag == VideoDrag.PANE) state.settlePane(0f)
                    drag = VideoDrag.NONE
                },
            )
        }

// The strip at the open panel's top, where its bar is.
private fun PointerInputScope.inPaneTop(
    frame: VideoFrame,
    at: Offset,
): Boolean = at.x >= size.width - frame.paneWidth.toPx() && at.y < 52.dp.toPx()
