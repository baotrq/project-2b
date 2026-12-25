@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.maxrave.simpmusic.expect.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CValue
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.get
import kotlinx.cinterop.plus
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemVideoOutput
import platform.AVFoundation.addOutput
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.presentationSize
import platform.AVFoundation.removeOutput
import platform.CoreFoundation.CFRetain
import platform.CoreMedia.CMTime
import platform.CoreVideo.CVPixelBufferGetBaseAddress
import platform.CoreVideo.CVPixelBufferGetBytesPerRow
import platform.CoreVideo.CVPixelBufferGetHeight
import platform.CoreVideo.CVPixelBufferGetWidth
import platform.CoreVideo.CVPixelBufferLockBaseAddress
import platform.CoreVideo.CVPixelBufferRef
import platform.CoreVideo.CVPixelBufferRelease
import platform.CoreVideo.CVPixelBufferUnlockBaseAddress
import platform.CoreVideo.kCVPixelBufferHeightKey
import platform.CoreVideo.kCVPixelBufferLock_ReadOnly
import platform.CoreVideo.kCVPixelBufferPixelFormatTypeKey
import platform.CoreVideo.kCVPixelBufferWidthKey
import platform.CoreVideo.kCVPixelFormatType_32BGRA
import platform.Foundation.CFBridgingRelease
import platform.QuartzCore.CACurrentMediaTime
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationState
import platform.posix.memcpy
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

// The same small copy of the picture, at the same pace, as Android's SampleVideoFrames (media3-ui).
private const val SAMPLE_WIDTH = 96
private const val SAMPLE_HEIGHT = 108
private val SAMPLE_EVERY = 300.milliseconds
private const val FIRST_SAMPLE_EVERY_MS = 100L

// The player is asked for up to 720 lines, as much as a phone shows of a picture without costing too
// much to copy.
private const val DRAWN_SHORT_SIDE = 720.0

// A bitmap is let go once this many newer ones have replaced it: Kotlin's collector does not see what
// they hold.
private const val KEPT_BITMAPS = 4

// How often a kept picture looks for the player's next video.
private const val FOLLOW_EVERY_MS = 500L

/**
 * The picture one player is showing. Its output stays on whatever item the player holds, so a view that
 * appears has the current frame to draw at once rather than the cover first.
 */
private class PictureTap(
    private val player: AVPlayer,
) {
    /** The newest frame read, or null until the player's item has given one. */
    val picture = mutableStateOf<ImageBitmap?>(null)

    private var item: AVPlayerItem? = null
    private var output: AVPlayerItemVideoOutput? = null
    private var size: Pair<Int, Int>? = null
    private var bytes = ByteArray(0)
    private val bitmaps = ArrayDeque<Bitmap>()

    /** Puts the output on the player's item, sized for its picture. */
    fun follow(): AVPlayerItemVideoOutput? {
        val current = player.currentItem
        if (current != item) {
            detach()
            item = current
            picture.value = null
        }
        if (current == null) return null
        // Zero until the stream has said what it is; a stream that steps up in quality says so again.
        val wanted = current.presentationSize.useContents { drawnSize(width, height) }
        if (output == null || (wanted != null && wanted != size)) {
            output?.let { current.removeOutput(it) }
            output = frameOutput(wanted).also { current.addOutput(it) }
            size = wanted
        }
        return output
    }

    fun detach() {
        output?.let { item?.removeOutput(it) }
        output = null
        size = null
        item = null
    }

    /**
     * Reads the frame at [time]: kept as [picture] with [draw], and copied small into [pixels] for
     * [onFrame]. False when the player had none to give.
     */
    fun read(
        time: CValue<CMTime>,
        draw: Boolean,
        pixels: IntArray? = null,
        onFrame: ((pixels: IntArray, width: Int, height: Int) -> Unit)? = null,
    ): Boolean {
        val buffer = output?.copyPixelBufferForItemTime(time, null) ?: return false
        try {
            buffer.locked { base, stride, width, height ->
                if (pixels != null && onFrame != null) {
                    for (y in 0 until SAMPLE_HEIGHT) {
                        val row = (base + stride.toLong() * (y * height / SAMPLE_HEIGHT))!!.reinterpret<IntVar>()
                        // A BGRA pixel read as a little-endian Int is the ARGB the caller takes.
                        for (x in 0 until SAMPLE_WIDTH) pixels[y * SAMPLE_WIDTH + x] = row[x * width / SAMPLE_WIDTH]
                    }
                    onFrame(pixels, SAMPLE_WIDTH, SAMPLE_HEIGHT)
                }
                if (draw) {
                    if (bytes.size != stride * height) bytes = ByteArray(stride * height)
                    bytes.usePinned { memcpy(it.addressOf(0), base, bytes.size.convert()) }
                    val bitmap = Bitmap()
                    bitmap.installPixels(ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.OPAQUE), bytes, stride)
                    // Skia copies a bitmap that may still change every time it is drawn.
                    bitmap.setImmutable()
                    picture.value = bitmap.asComposeImageBitmap()
                    bitmaps.addLast(bitmap)
                    while (bitmaps.size > KEPT_BITMAPS) bitmaps.removeFirst().close()
                }
            }
        } finally {
            CVPixelBufferRelease(buffer)
        }
        return true
    }

    /** The frame the player stands on now, for a view about to appear. */
    fun readNow() {
        if (follow() == null) return
        val current = item ?: return
        read(current.currentTime(), draw = true)
    }
}

// One for each player that outlives its views (the song's video and the music video), kept for the process.
private val keptTaps = mutableMapOf<AVPlayer, PictureTap>()
private val tapScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

private fun keptTap(player: AVPlayer): PictureTap =
    keptTaps.getOrPut(player) {
        PictureTap(player).also { tap ->
            tapScope.launch {
                while (isActive) {
                    if (appActive()) {
                        tap.follow()
                        // A video that is loaded and resting has its first frame read ahead of time.
                        if (tap.picture.value == null) tap.readNow()
                    }
                    delay(FOLLOW_EVERY_MS)
                }
            }
        }
    }

private fun appActive(): Boolean = UIApplication.sharedApplication.applicationState == UIApplicationState.UIApplicationStateActive

/** Has [player]'s picture kept at hand while nothing draws it, as behind the mini player. */
@Composable
internal fun KeepPicture(player: AVPlayer) {
    remember(player) { keptTap(player) }
}

/**
 * The frames of the picture [player] shows, while composed. With [draw] each one comes back as an image
 * for Compose to draw, which is what lets the page fade, blur and copy the video as Android's TextureView
 * does; otherwise there is none, whatever the tap has kept, or a still of it would cover the native view. [onFrame] is handed small ARGB copies a few times a second.
 * A player that goes away with its view passes [keep] false.
 */
@Composable
internal fun rememberVideoFrames(
    player: AVPlayer,
    draw: Boolean,
    onFrame: ((pixels: IntArray, width: Int, height: Int) -> Unit)?,
    keep: Boolean = true,
): State<ImageBitmap?> {
    val tap =
        remember(player, keep) {
            (if (keep) keptTap(player) else PictureTap(player)).also { if (draw && keep) it.readNow() }
        }
    if (!keep) DisposableEffect(tap) { onDispose { tap.detach() } }
    val latestOnFrame by rememberUpdatedState(onFrame)
    val sample = onFrame != null
    LaunchedEffect(tap, draw, sample) {
        if (!draw && !sample) return@LaunchedEffect
        val pixels = IntArray(SAMPLE_WIDTH * SAMPLE_HEIGHT)
        var sampledAt: TimeMark? = null
        var sampled: AVPlayerItem? = null
        while (isActive) {
            val frames = tap.follow()
            val current = player.currentItem
            if (current != sampled) {
                sampled = current
                sampledAt = null
            }
            if (frames != null && current != null && appActive()) {
                val time = if (draw) frames.itemTimeForHostTime(CACurrentMediaTime()) else current.currentTime()
                // A paused video has no new frame: it is drawn once, and sampled once for each view.
                val fresh = frames.hasNewPixelBufferForItemTime(time)
                val due = sample && sampledAt?.let { fresh && it.elapsedNow() >= SAMPLE_EVERY } != false
                if ((draw && fresh) || due) {
                    val read = tap.read(time, draw, pixels.takeIf { due }, latestOnFrame.takeIf { due })
                    if (due && read) sampledAt = TimeSource.Monotonic.markNow()
                }
            }
            when {
                draw -> withInfiniteAnimationFrameNanos { }
                sampledAt == null -> delay(FIRST_SAMPLE_EVERY_MS)
                else -> delay(SAMPLE_EVERY)
            }
        }
    }
    val none = remember { mutableStateOf<ImageBitmap?>(null) }
    return if (draw) tap.picture else none
}

private fun drawnSize(
    width: Double,
    height: Double,
): Pair<Int, Int>? {
    if (width <= 0 || height <= 0) return null
    val scale = minOf(1.0, DRAWN_SHORT_SIDE / minOf(width, height))
    return (width * scale).toInt().coerceAtLeast(2) to (height * scale).toInt().coerceAtLeast(2)
}

private fun frameOutput(size: Pair<Int, Int>?): AVPlayerItemVideoOutput {
    val attributes =
        mutableMapOf<Any?, Any?>(
            CFBridgingRelease(CFRetain(kCVPixelBufferPixelFormatTypeKey)) to kCVPixelFormatType_32BGRA.toInt(),
        )
    if (size != null) {
        attributes[CFBridgingRelease(CFRetain(kCVPixelBufferWidthKey))] = size.first
        attributes[CFBridgingRelease(CFRetain(kCVPixelBufferHeightKey))] = size.second
    }
    return AVPlayerItemVideoOutput(pixelBufferAttributes = attributes)
}

private inline fun CVPixelBufferRef.locked(read: (base: kotlinx.cinterop.CPointer<ByteVar>, stride: Int, width: Int, height: Int) -> Unit) {
    CVPixelBufferLockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    try {
        val base = CVPixelBufferGetBaseAddress(this)?.reinterpret<ByteVar>() ?: return
        read(base, CVPixelBufferGetBytesPerRow(this).toInt(), CVPixelBufferGetWidth(this).toInt(), CVPixelBufferGetHeight(this).toInt())
    } finally {
        CVPixelBufferUnlockBaseAddress(this, kCVPixelBufferLock_ReadOnly)
    }
}
