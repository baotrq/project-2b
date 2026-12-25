package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.maxrave.simpmusic.expect.ui.imageBitmapOf
import com.maxrave.simpmusic.extension.smoothScrimBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * The light a playing video throws on what is around it where the video cannot be mirrored (VideoMirror),
 * and beside it in full screen, after Mochy Music's ambient backdrop
 * (github.com/realidkroo/Mochy-Music, GPL-3.0).
 *
 * Each frame that arrives is cut into a small grid of its colours. The page takes them up quickly and lays them out from the video's own
 * edges: the colour right under the picture is the colour its bottom edge has, and the ones below it
 * come from further up the frame, flowing past each other the further they get.
 */

private const val COLS = 6
private const val ROWS = 6

// The page is worked out this small and stretched; the colours are soft pools, so nothing is lost.
private const val PAGE_WIDTH = 32
private const val PAGE_HEIGHT = 72

// The page is redrawn a little more often than frames arrive, so none of them waits for its turn.
private const val STEP_WAIT_MS = 16L

// How long the page takes to get most of the way to a new frame's colours.
private const val EASE_SECONDS = 0.3f

// Bars are told from frames this far apart, or a few frames of one dark shot would count as several.
private val BARS_EVERY = 250.milliseconds

// One slow round of the drift, in seconds.
private const val DRIFT_SECONDS = 48f

// White text sits on these colours, so none of them gets brighter than this (0..1).
private const val MAX_LUMA = 0.5f

// Averaging greys a colour; this gives back about what it took.
private const val VIBRANCE = 1.3f

@Stable
internal class VideoAmbient {
    /** The page as it is now, or null until the video has shown its first frame. */
    var page by mutableStateOf<ImageBitmap?>(null)
        private set

    /** The light at the picture's left and right edges, kept dark. */
    var left by mutableStateOf(Color.Black)
        private set
    var right by mutableStateOf(Color.Black)
        private set

    /** How bright the picture's top edge is, 0..1, for shading what sits on it. */
    var topLuma by mutableFloatStateOf(0f)
        private set

    /** The colour the video lays over its own mirror, or null before its first frame. */
    var veil by mutableStateOf<Color?>(null)
        private set

    /** Goes up with every frame taken, so a page at rest knows when to move again. */
    var frames by mutableIntStateOf(0)
        private set

    /** The black bars baked into this video, for whoever shows it to zoom past. */
    val bars = VideoBars()

    private var barsRead: TimeMark? = null
    private var target: FloatArray? = null
    private var shown: FloatArray? = null

    /**
     * Takes a frame in. Only its middle counts when the view crops the sides: [visible] is the share shown.
     * [skipBars] leaves out black bars baked into the video. Not for the light at its sides, where a bar
     * is what the light stands next to.
     */
    fun offer(
        pixels: IntArray,
        width: Int,
        height: Int,
        visible: Float,
        skipBars: Boolean = true,
    ) {
        target = videoColorGrid(pixels, width, height, visible, skipBars)
        veil = mirrorVeil(pixels, width, height)
        if (barsRead?.let { it.elapsedNow() >= BARS_EVERY } != false) {
            barsRead = TimeSource.Monotonic.markNow()
            bars.offer(pixels, width, height)
        }
        frames++
    }

    fun reset() {
        target = null
        shown = null
        page = null
        veil = null
    }

    /** Moves [seconds] closer to the last frame's colours; false once there is nowhere left to go. */
    fun ease(seconds: Float): Boolean {
        val to = target ?: return false
        val from = shown
        if (from == null) {
            shown = to.copyOf()
            publishEdges(to)
            return true
        }
        val share = 1f - exp(-seconds / EASE_SECONDS)
        var furthest = 0f
        for (index in from.indices) {
            val gap = to[index] - from[index]
            furthest = max(furthest, abs(gap))
            from[index] += gap * share
        }
        publishEdges(from)
        return furthest > 0.6f
    }

    private fun publishEdges(grid: FloatArray) {
        left = grid.edge(0)
        right = grid.edge(COLS - 1)
        var luma = 0f
        for (col in 0 until COLS) luma += lumaOf(grid[col * 3], grid[col * 3 + 1], grid[col * 3 + 2])
        topLuma = (luma / COLS / 255f).coerceIn(0f, 1f)
    }

    // Mean of one column, dark enough to sit beside a picture without competing with it.
    private fun FloatArray.edge(col: Int): Color {
        var r = 0f
        var g = 0f
        var b = 0f
        for (row in 0 until ROWS) {
            val at = (row * COLS + col) * 3
            r += this[at]
            g += this[at + 1]
            b += this[at + 2]
        }
        val luma = lumaOf(r, g, b) / ROWS / 255f
        val dim = if (luma > EDGE_LUMA) EDGE_LUMA / luma else 1f
        return Color(r / ROWS / 255f * dim, g / ROWS / 255f * dim, b / ROWS / 255f * dim)
    }

    /** Draws the page for a video standing between [top] and [bottom] (0..1 of the page's height). */
    suspend fun draw(
        top: Float,
        bottom: Float,
        seconds: Float,
    ) {
        val grid = shown ?: return
        page = withContext(Dispatchers.Default) { imageBitmapOf(videoAmbientPage(grid, top, bottom, seconds), PAGE_WIDTH, PAGE_HEIGHT) }
    }
}

private const val EDGE_LUMA = 0.18f

/**
 * Keeps a [VideoAmbient] moving while [active]: easing toward the frames it is offered and drifting
 * while [playing]. Paused, it comes to rest and nothing is drawn again until something changes. With
 * [top] and [bottom] null only its edge colours are kept.
 */
@Composable
internal fun rememberVideoAmbient(
    // Which video this is: its bars are its own.
    video: Any?,
    active: Boolean,
    playing: Boolean,
    top: (() -> Float)? = null,
    bottom: (() -> Float)? = null,
): VideoAmbient {
    val ambient = remember { VideoAmbient() }
    remember(video) { ambient.bars.follow(video) }
    val latestTop by rememberUpdatedState(top)
    val latestBottom by rememberUpdatedState(bottom)
    val latestPlaying by rememberUpdatedState(playing)
    LaunchedEffect(active) {
        if (!active) {
            ambient.reset()
            return@LaunchedEffect
        }
        var last = 0L
        var drift = 0f
        while (isActive) {
            val now = withInfiniteAnimationFrameNanos { it }
            val step = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
            last = now
            if (latestPlaying) drift = (drift + step) % DRIFT_SECONDS
            val moving = ambient.ease(step)
            val from = latestTop
            val to = latestBottom
            if (from != null && to != null) ambient.draw(from(), to(), drift)
            if (moving || latestPlaying) {
                delay(STEP_WAIT_MS)
            } else {
                snapshotFlow { listOf(latestPlaying, ambient.frames, latestTop?.invoke(), latestBottom?.invoke()) }.drop(1).first()
                last = 0L
            }
        }
    }
    return ambient
}

@Composable
internal fun VideoAmbientBackdrop(
    ambient: VideoAmbient,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.fillMaxSize()) {
        val page = ambient.page ?: return@Canvas
        drawImage(
            image = page,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            filterQuality = FilterQuality.Low,
        )
        // The same shade the still artwork's page has, for the white text on it.
        drawRect(smoothScrimBrush(from = Color.Black.copy(alpha = 0.06f), to = Color.Black.copy(alpha = 0.30f)))
    }
}

/**
 * The colours of a frame as [COLS] by [ROWS] cells, red, green and blue 0..255 each, top row first.
 * Black bars baked into the video are left out, or a film's page would only ever be black.
 */
internal fun videoColorGrid(
    pixels: IntArray,
    width: Int,
    height: Int,
    visible: Float,
    skipBars: Boolean = true,
): FloatArray {
    val barRows = if (skipBars) darkEdge(pixels, width, height, columns = false) ?: 0 else 0
    val top = barRows
    val bottom = height - barRows
    val crop = (width * (1f - visible.coerceIn(0.1f, 1f)) / 2f).toInt()
    val barColumns = if (skipBars) darkEdge(pixels, width, height, columns = true) ?: 0 else 0
    val left = max(crop, barColumns)
    val right = width - left

    val grid = FloatArray(COLS * ROWS * 3)
    for (row in 0 until ROWS) {
        val y0 = top + (bottom - top) * row / ROWS
        val y1 = max(y0 + 1, top + (bottom - top) * (row + 1) / ROWS)
        for (col in 0 until COLS) {
            val x0 = left + (right - left) * col / COLS
            val x1 = max(x0 + 1, left + (right - left) * (col + 1) / COLS)
            var r = 0L
            var g = 0L
            var b = 0L
            for (y in y0 until min(y1, height)) {
                for (x in x0 until min(x1, width)) {
                    val pixel = pixels[y * width + x]
                    r += (pixel shr 16) and 0xFF
                    g += (pixel shr 8) and 0xFF
                    b += pixel and 0xFF
                }
            }
            val count = ((min(y1, height) - y0) * (min(x1, width) - x0)).coerceAtLeast(1)
            grid.putTone((row * COLS + col) * 3, r.toFloat() / count, g.toFloat() / count, b.toFloat() / count)
        }
    }
    return grid
}

private fun lumaOf(
    r: Float,
    g: Float,
    b: Float,
): Float = 0.2126f * r + 0.7152f * g + 0.0722f * b

// A cell's mean with its colour brought back, and held under what white text can be read on.
private fun FloatArray.putTone(
    at: Int,
    r: Float,
    g: Float,
    b: Float,
) {
    val grey = lumaOf(r, g, b)
    var red = (grey + (r - grey) * VIBRANCE).coerceIn(0f, 255f)
    var green = (grey + (g - grey) * VIBRANCE).coerceIn(0f, 255f)
    var blue = (grey + (b - grey) * VIBRANCE).coerceIn(0f, 255f)
    val luma = lumaOf(red, green, blue) / 255f
    if (luma > MAX_LUMA) {
        val dim = MAX_LUMA / luma
        red *= dim
        green *= dim
        blue *= dim
    }
    this[at] = red
    this[at + 1] = green
    this[at + 2] = blue
}

/** The page's pixels: [grid] laid out from the video's edges at [top] and [bottom], [seconds] into the drift. */
internal fun videoAmbientPage(
    grid: FloatArray,
    top: Float,
    bottom: Float,
    seconds: Float,
    width: Int = PAGE_WIDTH,
    height: Int = PAGE_HEIGHT,
): IntArray {
    val turn = seconds / DRIFT_SECONDS * 2f * PI.toFloat()
    val out = IntArray(width * height)
    for (y in 0 until height) {
        val at = (y + 0.5f) / height
        // How far from the picture this row is, 0 at its edge, and the row of the frame it shows.
        val away: Float
        val from: Float
        when {
            at > bottom -> {
                away = (at - bottom) / (1f - bottom).coerceAtLeast(0.01f)
                from = 1f - away * 0.85f
            }
            at < top -> {
                away = (top - at) / top.coerceAtLeast(0.01f)
                from = away * 0.5f
            }
            else -> {
                away = 0f
                from = (at - top) / (bottom - top).coerceAtLeast(0.01f)
            }
        }
        // Still where it meets the picture, so the two match, and freer further out.
        val free = (away * 2.2f).coerceAtMost(1f)
        for (x in 0 until width) {
            val across = (x + 0.5f) / width
            val u =
                across +
                    free * (0.17f * sin(turn * 2f + from * 3.1f) + 0.09f * sin(turn * 5f + across * 5f + away * 4f))
            val v =
                from +
                    free * (0.14f * sin(turn * 3f + across * 4.4f) + 0.08f * cos(turn * 4f - across * 3f + away * 5f))
            out[y * width + x] = grid.at(u, v)
        }
    }
    return out
}

// The grid's colour at u, v (0..1), eased between cells so no edge of one shows; past the sides it turns back.
private fun FloatArray.at(
    u: Float,
    v: Float,
): Int {
    val gx = (mirrored(u) * COLS - 0.5f).coerceIn(0f, COLS - 1f)
    val gy = (mirrored(v) * ROWS - 0.5f).coerceIn(0f, ROWS - 1f)
    val x0 = floor(gx).toInt()
    val y0 = floor(gy).toInt()
    val x1 = min(x0 + 1, COLS - 1)
    val y1 = min(y0 + 1, ROWS - 1)
    val wx = eased(gx - x0)
    val wy = eased(gy - y0)
    var argb = 0xFF
    for (channel in 0 until 3) {
        val a = this[(y0 * COLS + x0) * 3 + channel]
        val b = this[(y0 * COLS + x1) * 3 + channel]
        val c = this[(y1 * COLS + x0) * 3 + channel]
        val d = this[(y1 * COLS + x1) * 3 + channel]
        val upper = a + (b - a) * wx
        val lower = c + (d - c) * wx
        argb = (argb shl 8) or (upper + (lower - upper) * wy).roundToInt().coerceIn(0, 255)
    }
    return argb
}

private fun mirrored(value: Float): Float {
    val folded = abs(value) % 2f
    return if (folded > 1f) 2f - folded else folded
}

private fun eased(t: Float): Float = t * t * (3f - 2f * t)
