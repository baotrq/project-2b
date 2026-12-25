package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What the full-screen video is laid out from. Upright there is no room beside it, so the lyrics cover it. */
@Immutable
internal class VideoFrame(
    val width: Dp,
    val height: Dp,
) {
    val upright: Boolean = height > width

    val paneWidth: Dp = if (upright) width else (width * 0.42f).coerceIn(280.dp, 440.dp)

    /** How far the picture moves aside for the lyrics: part of their width, so its middle stays in view. */
    val videoSlide: Dp = if (upright) 0.dp else paneWidth * 0.4f

    /** Clear of the camera hole and the rounded corners. */
    val edge: Dp = if (upright) 20.dp else 48.dp

    val top: Dp = if (upright) 44.dp else 22.dp
}

/** Taps in a row on one side of the video, and how far they add up to. */
@Immutable
internal class SeekFlash(
    val forward: Boolean,
    val seconds: Int,
)

/** The lyrics panel, the controls and what a finger is doing to them. */
@Stable
internal class VideoScreenState(
    private val scope: CoroutineScope,
) {
    /** 0 with the lyrics away, 1 with them open; follows the finger while it is dragged. */
    val pane = Animatable(0f)

    var paneMounted by mutableStateOf(false)
        private set

    var paneDragging by mutableStateOf(false)
        private set

    var controlsShown by mutableStateOf(false)
        private set

    /** Goes up with every touch on the controls, which keeps them from hiding under the finger. */
    var touches by mutableIntStateOf(0)
        private set

    var seekFlash by mutableStateOf<SeekFlash?>(null)

    val paneOpen: Boolean get() = pane.targetValue > 0.5f

    private var paneJob: Job? = null
    private var dragged = 0f

    fun touched() {
        touches++
    }

    fun toggleControls() {
        controlsShown = !controlsShown
        touched()
    }

    fun showControls() {
        controlsShown = true
        touched()
    }

    fun hideControls() {
        controlsShown = false
    }

    fun flashSeek(forward: Boolean) {
        val last = seekFlash
        seekFlash = SeekFlash(forward, if (last != null && last.forward == forward) last.seconds + SEEK_SECONDS else SEEK_SECONDS)
    }

    fun openPane() {
        paneMounted = true
        controlsShown = false
        paneJob?.cancel()
        paneJob = scope.launch { pane.animateTo(1f, tween(PANE_OPEN_MS, easing = PaneEasing)) }
    }

    fun closePane() {
        paneJob?.cancel()
        paneJob =
            scope.launch {
                pane.animateTo(0f, tween(PANE_CLOSE_MS, easing = PaneEasing))
                paneMounted = false
            }
    }

    fun startPaneDrag() {
        paneJob?.cancel()
        paneMounted = true
        paneDragging = true
        dragged = pane.value
    }

    fun dragPaneBy(share: Float) {
        dragged = (dragged + share).coerceIn(0f, 1f)
        val to = dragged
        scope.launch { pane.snapTo(to) }
    }

    /** The finger left at [velocity], in whole panels a second, opening positive: a flick decides, else the nearer side. */
    fun settlePane(velocity: Float) {
        paneDragging = false
        val open = if (velocity > FLICK) true else if (velocity < -FLICK) false else dragged > 0.4f
        if (open) controlsShown = false
        paneJob?.cancel()
        paneJob =
            scope.launch {
                pane.animateTo(if (open) 1f else 0f, spring(dampingRatio = 1f, stiffness = 260f), initialVelocity = velocity)
                if (!open) paneMounted = false
            }
    }
}

// The player's own jump, which a double tap here makes too.
internal const val SEEK_SECONDS = 5

private const val FLICK = 0.8f
private const val PANE_OPEN_MS = 560
private const val PANE_CLOSE_MS = 420

// A quick start that settles softly: no bounce over a video.
private val PaneEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
