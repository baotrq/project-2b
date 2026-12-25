package com.maxrave.simpmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.domain.data.model.streams.TimeLine

@Composable
expect fun MediaPlayerView(
    url: String,
    modifier: Modifier,
    // When true, the video center scales-to-cover the given frame (ContentScale.Crop)
    // and clips the overflow. Default false keeps the legacy fit-height-by-screen
    // behavior used by NowPlaying / Fullscreen.
    cropToBounds: Boolean = false,
    // Called once the video has drawn its first frame. Until then the view shows a black shutter,
    // so a caller with a picture to show meanwhile keeps it on top until this fires.
    onFirstFrame: () -> Unit = {},
    // Draws the video as part of the page rather than on a surface of its own, so the page can fade, blur
    // and copy it (VideoMirror). Android and iOS only.
    drawnInWindow: Boolean = false,
)

@Composable
expect fun MediaPlayerViewWithSubtitle(
    modifier: Modifier,
    playerName: String,
    shouldPip: Boolean = false,
    shouldShowSubtitle: Boolean,
    shouldScaleDownSubtitle: Boolean = false,
    isInPipMode: Boolean,
    timelineState: TimeLine,
    lyricsData: Lyrics? = null,
    translatedLyricsData: Lyrics? = null,
    mainTextStyle: TextStyle,
    translatedTextStyle: TextStyle,
    // Fills the frame with the middle of the video, cutting the rest. Android and iOS only: Desktop
    // still shows the whole video, so don't ask for it there.
    cropToFill: Boolean = false,
    // Small copies of the picture on screen (ARGB pixels, width, height) a couple of times a second, for
    // colouring what is around it. Android and iOS only so far.
    onFrame: ((pixels: IntArray, width: Int, height: Int) -> Unit)? = null,
    // As for MediaPlayerView.
    drawnInWindow: Boolean = false,
)

/**
 * Aspect ratio (width / height) of the video [playerName] is showing, or null until the player
 * knows it. For laying out the frame around the video, so the frame takes the video's own shape
 * instead of assuming 16:9.
 */
@Composable
expect fun rememberVideoAspectRatio(playerName: String): Float?

/**
 * Has the picture of [playerName]'s video at hand while nothing draws it, so a player growing out of the
 * mini player shows the video from its first frame. Only iOS needs telling.
 */
@Composable
expect fun KeepVideoPictureReady(playerName: String)
