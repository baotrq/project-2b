package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.maxrave.simpmusic.expect.ui.toReadableBitmap
import com.maxrave.simpmusic.extension.smoothScrimBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/*
 * The page under a moving picture, after Mochy Music's flagship player (github.com/realidkroo/Mochy-Music,
 * GPL-3.0): the picture itself, drawn once more behind the sharp one and once mirrored below it, both
 * blurred in one pass, with its own colour rising over them toward the bottom. It is the same frame the
 * video is showing, so the page changes with the video and not after it.
 *
 * Only for a picture Compose can draw: the video has to be in the window (drawnInWindow), not on a
 * surface of its own, and the blur needs Android 12.
 */

// Mochy's blur, in pixels, and the size it is worked out at: a quarter, where a full-size blur of every
// frame would be the heaviest thing on the page and look the same.
private const val BLUR_PX = 120f
private const val DOWNSCALE = 4

// The picture's own colour over its mirror: none until here, this much at the bottom.
private const val VEIL_FROM = 0.3f
private const val VEIL_STRENGTH = 0.7f
private const val VEIL_FADE_MS = 1_400

/** How much of a tall picture's lower end melts into the blurred copy behind it. */
internal const val MIRROR_FADE_FRACTION = 0.13f

@Stable
internal class VideoMirror(
    internal val layer: GraphicsLayer,
) {
    /** Goes up with every frame the picture draws, so its mirror is drawn again too. */
    internal var frames by mutableIntStateOf(0)
}

@Composable
internal fun rememberVideoMirror(): VideoMirror {
    val layer = rememberGraphicsLayer()
    return remember(layer) { VideoMirror(layer) }
}

/**
 * Keeps what this draws for [mirror], and melts its edges: the last [bottomFade] and first [topFade] of
 * its height, as shares.
 *
 * A layer of its own on purpose. Each frame drawn here has the mirror drawn again, and sharing a layer
 * with it would draw this again in turn, without end.
 */
internal fun Modifier.mirroredBy(
    mirror: VideoMirror,
    bottomFade: Float,
    topFade: Float = 0f,
): Modifier =
    graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
        clip = true
    }.drawWithContent {
        mirror.layer.record(size = IntSize(size.width.toInt(), size.height.toInt())) { this@drawWithContent.drawContent() }
        drawLayer(mirror.layer)
        if (bottomFade > 0f) {
            drawRect(smoothScrimBrush(Color.Black, Color.Transparent, startFraction = 1f - bottomFade), blendMode = BlendMode.DstIn)
        }
        if (topFade > 0f) {
            drawRect(smoothScrimBrush(Color.Transparent, Color.Black, endFraction = topFade), blendMode = BlendMode.DstIn)
        }
        Snapshot.withoutReadObservation { mirror.frames++ }
    }

/**
 * The page for [mirror]'s picture, which stands between [top] and [bottom] (shares of the page's height).
 * [veil] is the picture's own colour, see [mirrorVeil].
 */
@Composable
internal fun VideoMirrorBackdrop(
    mirror: VideoMirror,
    top: () -> Float,
    bottom: () -> Float,
    veil: Color,
    modifier: Modifier = Modifier,
) {
    val shownVeil by animateColorAsState(veil, tween(VEIL_FADE_MS, easing = FastOutSlowInEasing), label = "mirrorVeil")
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                val color = shownVeil
                drawRect(
                    Brush.verticalGradient(
                        0f to color.copy(alpha = 0f),
                        VEIL_FROM to color.copy(alpha = 0f),
                        1f to color.copy(alpha = VEIL_STRENGTH),
                    ),
                )
            }.downscaledBlur()
            .drawBehind {
                // Read, so this is drawn again for each frame.
                mirror.frames
                val picture = mirror.layer.size
                if (picture.width <= 0 || picture.height <= 0) return@drawBehind
                val from = top() * size.height
                val to = bottom() * size.height
                if (to <= from) return@drawBehind
                val across = size.width / picture.width
                val down = (to - from) / picture.height

                fun copy(
                    edge: Float,
                    stretch: Float,
                ) = withTransform({
                    translate(0f, edge)
                    scale(across, stretch, Offset.Zero)
                }) { drawLayer(mirror.layer) }

                copy(from, down)
                // Flipped about the edge it hangs from, and stretched only when it would not reach the page's end.
                val below = max(down, (size.height - to) / picture.height)
                copy(to + picture.height * below, -below)
                if (from > 1f) copy(from, -max(down, from / picture.height))
            },
    )
}

// Lays what it draws out at a quarter of the size, blurs that and stretches it back.
private fun Modifier.downscaledBlur(): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val small =
            measurable.measure(
                Constraints.fixed(
                    ((width + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1),
                    ((height + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1),
                ),
            )
        layout(width, height) {
            small.placeWithLayer(IntOffset.Zero) {
                scaleX = DOWNSCALE.toFloat()
                scaleY = DOWNSCALE.toFloat()
                transformOrigin = TransformOrigin(0f, 0f)
                compositingStrategy = CompositingStrategy.Offscreen
                clip = true
                renderEffect = BlurEffect(BLUR_PX / DOWNSCALE, BLUR_PX / DOWNSCALE, TileMode.Clamp)
            }
        }
    }

/**
 * The colour a picture lays over its own mirror: the mean of its lower 40%, never so bright that white
 * text is lost on it nor so dark that it reads as black.
 */
internal fun mirrorVeil(
    pixels: IntArray,
    width: Int,
    height: Int,
): Color {
    var r = 0L
    var g = 0L
    var b = 0L
    val from = (height * 0.6f).toInt()
    for (at in from * width until height * width) {
        r += (pixels[at] shr 16) and 0xFF
        g += (pixels[at] shr 8) and 0xFF
        b += pixels[at] and 0xFF
    }
    val count = ((height - from) * width).coerceAtLeast(1)
    val red = r / count / 255f
    val green = g / count / 255f
    val blue = b / count / 255f
    val high = maxOf(red, green, blue)
    val low = minOf(red, green, blue)
    val light = (high + low) / 2f
    val spread = high - low
    if (spread < 0.001f) return Color.hsl(0f, 0f, light.coerceIn(VEIL_MIN_LIGHT, VEIL_MAX_LIGHT))
    val saturation = spread / (1f - kotlin.math.abs(2f * light - 1f)).coerceAtLeast(0.001f)
    val hue =
        when (high) {
            red -> 60f * (((green - blue) / spread) % 6f)
            green -> 60f * ((blue - red) / spread + 2f)
            else -> 60f * ((red - green) / spread + 4f)
        }
    return Color.hsl(
        hue = (hue + 360f) % 360f,
        saturation = (saturation * 1.05f).coerceIn(0f, VEIL_MAX_SATURATION),
        lightness = light.coerceIn(VEIL_MIN_LIGHT, VEIL_MAX_LIGHT),
    )
}

private const val VEIL_MIN_LIGHT = 0.14f
private const val VEIL_MAX_LIGHT = 0.44f
private const val VEIL_MAX_SATURATION = 0.62f

/** [mirrorVeil] of a still picture, or black until it has been read. */
@Composable
internal fun rememberMirrorVeil(still: ImageBitmap?): Color {
    var veil by remember { mutableStateOf(Color.Black) }
    LaunchedEffect(still) {
        val picture = still ?: return@LaunchedEffect
        veil =
            withContext(Dispatchers.Default) {
                val pixels = IntArray(STILL_SIZE * STILL_SIZE)
                picture.toReadableBitmap(STILL_SIZE, STILL_SIZE).readPixels(pixels)
                mirrorVeil(pixels, STILL_SIZE, STILL_SIZE)
            }
    }
    return veil
}

private const val STILL_SIZE = 32
