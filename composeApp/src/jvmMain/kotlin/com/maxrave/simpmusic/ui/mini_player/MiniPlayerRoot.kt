package com.maxrave.simpmusic.ui.mini_player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.simpmusic.ui.component.MacWindowDrag
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Remove
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.nhacnheo.rememberAppleMusicCrossfadeDeckState
import com.maxrave.simpmusic.viewModel.SharedViewModel
import java.awt.Cursor
import java.awt.MouseInfo
import java.awt.Window

/**
 * Root composable for the mini player window content.
 * Automatically switches between layouts based on window width:
 * - < 260dp: Compact (controls only)
 * - 260-360dp: Medium (artwork + controls)
 * - > 360dp: Full (artwork + info + controls)
 *
 * Shows placeholder when no track is playing.
 * Includes close button and drag handle since window is frameless.
 */
@Composable
fun MiniPlayerRoot(
    sharedViewModel: SharedViewModel,
    onClose: () -> Unit,
    onOpenApp: () -> Unit,
    windowState: WindowState,
    window: Window,
) {
    val nowPlayingData by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val controllerState by sharedViewModel.controllerState.collectAsStateWithLifecycle()
    val timeline by sharedViewModel.timeline.collectAsStateWithLifecycle()

    val lyricsData by remember {
        derivedStateOf {
            nowPlayingData.lyricsData
        }
    }

    // Track mouse position for dragging
    var dragStartMousePos by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var dragStartWindowPos by remember { mutableStateOf<Pair<Float, Float>?>(null) }

    // Check if there's any track playing
    val hasTrack = nowPlayingData.nowPlayingTitle.isNotBlank()

    // The window is see-through: a gradient of the playing cover's own colours, darkened so white
    // text reads on any sleeve, lets the desktop show faintly behind the bar.
    val bitmap = nowPlayingData.bitmap
    val songColors = remember(bitmap) { bitmap?.let(::songGradient) } ?: (Color(0xFF2C2C30) to Color(0xFF1C1C1E))
    val gradientStart by animateColorAsState(songColors.first, tween(600), label = "miniGradientStart")
    val gradientEnd by animateColorAsState(songColors.second, tween(600), label = "miniGradientEnd")
    val clickSource = remember { MutableInteractionSource() }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    // While two songs fade into each other, the wide bar gives way to their two covers alone: the
    // background, outline and progress line step aside and come back once the new song has settled.
    val size = windowState.size
    val wideBar = size.width >= 360.dp && !(size.width.value / size.height.value <= 1.3f && size.height >= 200.dp)
    val deck =
        rememberAppleMusicCrossfadeDeckState(
            isCrossfading = timeline.isCrossfading,
            title = nowPlayingData.nowPlayingTitle,
            artist = nowPlayingData.artistName,
            coverUrl = nowPlayingData.thumbnailURL,
            enabled = hasTrack && wideBar,
        )
    val chromeAlpha by animateFloatAsState(if (deck.active) 0f else 1f, tween(300), label = "miniChrome")

    Surface(
        modifier = Modifier.fillMaxWidth().wrapContentHeight(),
        color = Color.Transparent,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f * chromeAlpha)),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .background(Color(0xFF141416).copy(alpha = chromeAlpha))
                    // The whole bar moves the window; the buttons and the progress line keep their own
                    // presses, and a press that does not move is still the click below.
                    .pointerInput(Unit) {
                            // True while macOS itself moves the window for the current drag (MacWindowDrag)
                            var nativeDrag = false
                            detectDragGestures(
                                onDragStart = {
                                    nativeDrag = MacWindowDrag.start(window)
                                    if (nativeDrag) return@detectDragGestures
                                    // Store initial mouse and window positions. Null while the pointer is on no
                                    // screen's bounds; that event is skipped, as Compose's WindowDraggableArea does.
                                    val mousePos = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                                    dragStartMousePos = Pair(mousePos.x, mousePos.y)
                                    val currentPos = windowState.position
                                    if (currentPos is androidx.compose.ui.window.WindowPosition.Absolute) {
                                        dragStartWindowPos = Pair(currentPos.x.value, currentPos.y.value)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (nativeDrag) return@detectDragGestures
                                    val startMouse = dragStartMousePos
                                    val startWindow = dragStartWindowPos
                                    if (startMouse != null && startWindow != null) {
                                        val currentMousePos = MouseInfo.getPointerInfo()?.location ?: return@detectDragGestures
                                        val deltaX = currentMousePos.x - startMouse.first
                                        val deltaY = currentMousePos.y - startMouse.second
                                        windowState.position =
                                            androidx.compose.ui.window.WindowPosition(
                                                (startWindow.first + deltaX).dp,
                                                (startWindow.second + deltaY).dp,
                                            )
                                    }
                                },
                                onDragEnd = {
                                    dragStartMousePos = null
                                    dragStartWindowPos = null
                                },
                            )
                        }
                    // A click anywhere that is not a control (cover, title, empty bar) brings the main
                    // window back; the buttons and the seek bar take their own clicks first.
                    .hoverable(hoverSource)
                    .clickable(interactionSource = clickSource, indication = null, onClick = onOpenApp),
        ) {
            // The cover itself, blown up and blurred until only its colours are left, under a wash
            // of those colours dark enough for white text: a solid surface that still belongs to the song.
            AsyncImage(
                model = nowPlayingData.thumbnailURL,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            // Past the edges, so the blur's soft rim falls outside the bar.
                            scaleX = 1.5f
                            scaleY = 1.5f
                            alpha = chromeAlpha
                        }.blur(48.dp),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = chromeAlpha }
                    .background(Brush.horizontalGradient(listOf(gradientStart.copy(alpha = 0.72f), gradientEnd.copy(alpha = 0.86f)))),
            )
            if (!hasTrack) {
                // Show empty state
                EmptyMiniPlayerState()
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    // Calculate aspect ratio to detect square/tall layout
                    val aspectRatio = maxWidth.value / maxHeight.value
                    val isSquareOrTall = aspectRatio <= 1.3f && maxHeight >= 200.dp

                    when {
                        isSquareOrTall -> {
                            SquareMiniLayout(
                                nowPlayingData = nowPlayingData,
                                controllerState = controllerState,
                                timeline = timeline,
                                lyricsData = lyricsData,
                                onUIEvent = sharedViewModel::onUIEvent,
                            )
                        }

                        maxWidth < 260.dp -> {
                            CompactMiniLayout(
                                controllerState = controllerState,
                                timeline = timeline,
                                onUIEvent = sharedViewModel::onUIEvent,
                            )
                        }

                        maxWidth < 360.dp -> {
                            MediumMiniLayout(
                                nowPlayingData = nowPlayingData,
                                controllerState = controllerState,
                                timeline = timeline,
                                lyricsData = lyricsData,
                                onUIEvent = sharedViewModel::onUIEvent,
                            )
                        }

                        else -> {
                            ExpandedMiniLayout(
                                nowPlayingData = nowPlayingData,
                                controllerState = controllerState,
                                timeline = timeline,
                                lyricsData = lyricsData,
                                hovered = hovered,
                                deck = deck,
                                onUIEvent = sharedViewModel::onUIEvent,
                            )
                        }
                    }
                }
            }

            // Minimize and close, in the top right corner, only while the pointer is over the window.
            AnimatedVisibility(
                visible = hovered,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        Triple(SimpIcons.Remove, "Minimize") { windowState.isMinimized = true },
                        Triple(SimpIcons.Close, "Close", onClose),
                    ).forEach { (icon, label, action) ->
                        IconButton(onClick = action, modifier = Modifier.size(22.dp)) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }

        }
    }
}
/**
 * Two colours for the bar's gradient: the mean of the cover's left half and of its right half, each
 * brought down to a dark tone. Null if the pixels cannot be read.
 */
private fun songGradient(bitmap: ImageBitmap): Pair<Color, Color>? =
    runCatching {
        val pixels = bitmap.toPixelMap()
        if (pixels.width < 2 || pixels.height < 2) return null

        fun mean(
            fromX: Int,
            toX: Int,
        ): Color {
            var r = 0f
            var g = 0f
            var b = 0f
            val steps = 8
            for (i in 0 until steps) {
                for (j in 0 until steps) {
                    val c = pixels[fromX + (toX - fromX - 1) * i / (steps - 1), (pixels.height - 1) * j / (steps - 1)]
                    r += c.red
                    g += c.green
                    b += c.blue
                }
            }
            val n = (steps * steps).toFloat()
            r /= n
            g /= n
            b /= n
            val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
            val dim = if (luminance > 0.26f) 0.26f / luminance else 1f
            return Color(r * dim, g * dim, b * dim)
        }
        mean(0, pixels.width / 2) to mean(pixels.width / 2, pixels.width)
    }.getOrNull()
