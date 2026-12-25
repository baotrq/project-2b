package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Black bars baked into a video, as the share of its width at each side and of its height at each end. */
internal data class VideoInsets(
    val x: Float,
    val y: Float,
) {
    /** The shape of the picture between the bars of a video shaped [ratio]. */
    fun pictureRatio(ratio: Float): Float = ratio * (1f - 2f * x) / (1f - 2f * y)

    companion object {
        val None = VideoInsets(0f, 0f)
    }
}

// A line this dark, all of it, may be a bar.
private const val BAR_LUMA = 18

// No bar is deeper than this; dark further in is a dark scene.
internal const val BAR_MAX_SHARE = 0.26f

// A bar thinner than this is not worth cutting off.
private const val BAR_MIN_SHARE = 0.025f

// This many frames have to agree before the picture is zoomed for it.
private const val BAR_FRAMES = 5

/**
 * How many dark rows (or columns) [pixels] has from its edges in, the same both ends; null when the
 * frame cannot say, because it is dark almost to its middle.
 */
internal fun darkEdge(
    pixels: IntArray,
    width: Int,
    height: Int,
    columns: Boolean,
): Int? {
    fun dark(pixel: Int) = max(max((pixel shr 16) and 0xFF, (pixel shr 8) and 0xFF), pixel and 0xFF) < BAR_LUMA

    val lines = if (columns) width else height

    fun darkLine(at: Int) =
        if (columns) {
            (0 until height).all { dark(pixels[it * width + at]) }
        } else {
            (0 until width).all { dark(pixels[at * width + it]) }
        }

    val most = (lines * BAR_MAX_SHARE).toInt()
    var first = 0
    while (first <= most && darkLine(first)) first++
    var last = 0
    while (last <= most && darkLine(lines - 1 - last)) last++
    return if (first > most || last > most) null else min(first, last)
}

/**
 * Learns a video's bars from its frames. A dark scene makes a bar look deeper than it is but nothing
 * makes one look shallower, so the shallowest edge seen is the bar, once enough frames have shown it.
 */
@Stable
internal class VideoBars {
    var insets by mutableStateOf(VideoInsets.None)
        private set

    private var key: Any? = null
    private val rows = Edge()
    private val columns = Edge()

    /** Starts over for another video, or picks up what an earlier look at this one learned. */
    fun follow(video: Any?) {
        if (video == key) return
        key = video
        rows.clear()
        columns.clear()
        insets = known[video] ?: VideoInsets.None
    }

    fun offer(
        pixels: IntArray,
        width: Int,
        height: Int,
    ) {
        val y = darkEdge(pixels, width, height, columns = false)
        val x = darkEdge(pixels, width, height, columns = true)
        // Dark to the middle one way says nothing about the other way either.
        if (y == null || x == null) return
        val next = VideoInsets(columns.seen(x, width) ?: insets.x, rows.seen(y, height) ?: insets.y)
        if (next == insets) return
        insets = next
        key?.let {
            if (known.size > KNOWN_VIDEOS) known.clear()
            known[it] = next
        }
    }

    private class Edge {
        private var least = Int.MAX_VALUE
        private var frames = 0

        fun clear() {
            least = Int.MAX_VALUE
            frames = 0
        }

        // The bar's share of the video once it is certain, else null.
        fun seen(
            dark: Int,
            lines: Int,
        ): Float? {
            when {
                dark < least -> {
                    // One line of difference is the picture's own edge flickering.
                    if (abs(least - dark) > 1) frames = 0
                    least = dark
                    frames++
                }
                dark <= least + 1 -> frames++
            }
            if (least.toFloat() / lines < BAR_MIN_SHARE) return 0f
            // Two lines more, for the half-dark ones where bar and picture meet.
            return if (frames >= BAR_FRAMES) (least + 2f) / lines else null
        }
    }

    private companion object {
        const val KNOWN_VIDEOS = 32

        // For the way between the player and full screen, which each look for themselves.
        val known = mutableMapOf<Any?, VideoInsets>()
    }
}
