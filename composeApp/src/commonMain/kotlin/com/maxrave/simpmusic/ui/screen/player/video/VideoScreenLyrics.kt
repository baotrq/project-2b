package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.domain.data.model.metadata.Line
import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.simpmusic.extension.parseRichSyncWords
import com.maxrave.simpmusic.ui.component.AppleMusicActiveLineGlow
import com.maxrave.simpmusic.ui.component.AppleMusicLyricFontSize
import com.maxrave.simpmusic.ui.component.AppleMusicLyricLineHeight
import com.maxrave.simpmusic.ui.component.AppleMusicPendingWordColor
import com.maxrave.simpmusic.ui.component.AppleMusicSubLineFontSize
import com.maxrave.simpmusic.ui.component.AppleMusicSubLineHeight
import com.maxrave.simpmusic.ui.component.AppleMusicTranslatedColor
import com.maxrave.simpmusic.ui.component.AppleMusicWrappedLineSpacing
import com.maxrave.simpmusic.ui.component.LyricText
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.component.RichSyncLyricsLineItem
import com.maxrave.simpmusic.ui.component.TimedLineIndex
import com.maxrave.simpmusic.ui.component.activeIndexAt
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.NowPlayingScreenData
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

// The lyrics page's own lines, smaller: a sideways phone is as short as an upright one is narrow.
private const val LYRIC_SCALE = 0.74f

private const val LINE_CHANGE_MS = 420

// A line whose end is known leaves the corner once the singing has been over this long.
private const val LINE_LINGER_MS = 1_500L

private val CONTROLS_LIFT = 62.dp
private const val CONTROLS_DIM = 0.5f

private const val SHADE_ALPHA = 0.42f

private const val PANE_RAMP = 0.34f

// Upright the lyrics cover the picture, and this much of it is gone under them.
private const val PANE_COVER = 0.92f

/** Which line belongs in the corner at [nowMs]: the one being sung, or none in the gaps between them. */
internal fun cornerLineIndex(
    lines: List<Line>,
    starts: List<TimedLineIndex>,
    nowMs: Long,
): Int {
    val index = starts.activeIndexAt(nowMs)
    val line = lines.getOrNull(index) ?: return -1
    if (line.words.isBlank() || line.words.trim() == "♫") return -1
    val start = line.startTimeMs.toLongOrNull() ?: return index
    val end = line.endTimeMs.toLongOrNull()?.takeIf { it > start && it != Long.MAX_VALUE } ?: return index
    return if (nowMs > end + LINE_LINGER_MS) -1 else index
}

/**
 * The line being sung, in the bottom left corner over a soft shade, lighting up word by word when the
 * lyrics are timed that way. Steps up and back for the controls, and gives way to the lyrics panel.
 */
@Composable
internal fun BoxScope.VideoCornerLyric(
    lyricsData: NowPlayingScreenData.LyricsData?,
    timeline: StateFlow<TimeLine>,
    offsetMs: Int,
    frame: VideoFrame,
    state: VideoScreenState,
    controls: () -> Float,
) {
    val lyrics = lyricsData?.lyrics
    val lines = lyrics?.lines.orEmpty()
    val synced = lines.isNotEmpty() && lyrics?.syncType != null && lyrics.syncType != "UNSYNCED"
    val starts =
        remember(lines) {
            lines
                .mapIndexedNotNull { index, line -> line.startTimeMs.toLongOrNull()?.let { TimedLineIndex(index, it) } }
                .sortedBy { it.startTimeMs }
        }
    val timelineState = timeline.collectAsStateWithLifecycle()
    // Only the line comes out of the clock here, so this recomposes once a line.
    val index by remember(lines, starts, synced, offsetMs) {
        derivedStateOf { if (synced) cornerLineIndex(lines, starts, timelineState.value.current - offsetMs) else -1 }
    }
    val shade by animateFloatAsState(
        targetValue = if (index >= 0) 1f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "videoLyricShade",
    )

    Box(
        Modifier.fillMaxSize().drawBehind {
            val strength = shade * (1f - state.pane.value * 1.6f).coerceIn(0f, 1f)
            if (strength < 0.01f) return@drawBehind
            // One round light squashed flat: darkest in the corner, gone up and across from it.
            val radius = size.width * (if (frame.upright) 1.1f else 0.66f)
            val corner = Offset(0f, size.height)
            scale(scaleX = 1f, scaleY = size.height * (if (frame.upright) 0.32f else 0.56f) / radius, pivot = corner) {
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            0f to Color.Black.copy(alpha = SHADE_ALPHA * strength),
                            0.45f to Color.Black.copy(alpha = SHADE_ALPHA * 0.55f * strength),
                            1f to Color.Transparent,
                            center = corner,
                            radius = radius,
                        ),
                    radius = radius,
                    center = corner,
                )
            }
        },
    )
    AnimatedContent(
        targetState = index.takeIf { it >= 0 }?.let { lines.getOrNull(it) },
        transitionSpec = {
            // Rises into place as the old one rises away, the way the lyrics page moves.
            val spec = tween<Float>(LINE_CHANGE_MS, easing = FastOutSlowInEasing)
            val enter = fadeIn(spec) + slideInVertically(tween(LINE_CHANGE_MS, easing = FastOutSlowInEasing)) { (it * 0.4f).toInt() }
            val exit = fadeOut(tween(LINE_CHANGE_MS / 2)) + slideOutVertically(tween(LINE_CHANGE_MS, easing = FastOutSlowInEasing)) { -(it * 0.4f).toInt() }
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        contentAlignment = Alignment.BottomStart,
        label = "videoCornerLyric",
        modifier =
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = frame.edge, end = 20.dp, bottom = 14.dp)
                .width(if (frame.upright) frame.width - frame.edge * 2 else frame.width * 0.56f)
                .graphicsLayer {
                    val shown = controls()
                    translationY = -CONTROLS_LIFT.toPx() * shown
                    alpha = (1f - (1f - CONTROLS_DIM) * shown) * (1f - state.pane.value * 1.6f).coerceIn(0f, 1f)
                },
    ) { line ->
        if (line == null) {
            Box(Modifier.fillMaxWidth())
            return@AnimatedContent
        }
        ScaledLyrics {
            Box(
                Modifier.fillMaxWidth().clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { state.openPane() },
                ),
            ) {
                CornerLine(
                    line = line,
                    richSynced = lyrics?.syncType == "RICH_SYNCED",
                    translation = remember(line, lyricsData) { lyricsData?.translationOf(line) },
                    nowMs = { timelineState.value.current - offsetMs },
                )
            }
        }
    }
}

@Composable
private fun CornerLine(
    line: Line,
    richSynced: Boolean,
    translation: String?,
    nowMs: () -> Long,
) {
    val parsed = remember(line, richSynced) { if (richSynced) parseRichSyncWords(line.words, line.startTimeMs, line.endTimeMs) else null }
    if (parsed == null) {
        Column(Modifier.fillMaxWidth()) {
            LyricText(
                text = line.words,
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                style = typo().headlineLarge.copy(fontSize = AppleMusicLyricFontSize, lineHeight = AppleMusicLyricLineHeight),
            )
            if (translation != null) {
                LyricText(
                    text = translation,
                    alignmentText = line.words,
                    modifier = Modifier.fillMaxWidth(),
                    color = AppleMusicTranslatedColor,
                    style = typo().bodyMedium.copy(fontSize = AppleMusicSubLineFontSize, lineHeight = AppleMusicSubLineHeight),
                )
            }
        }
        return
    }
    RichSyncLyricsLineItem(
        parsedLine = parsed,
        translatedWords = translation,
        currentTimeMs = nowMs(),
        isCurrent = true,
        customFontSize = AppleMusicLyricFontSize,
        customPadding = 0.dp,
        glow = AppleMusicActiveLineGlow,
        pendingColorOverride = AppleMusicPendingWordColor,
        translatedColorOverride = AppleMusicTranslatedColor,
        translatedStyleOverride = typo().bodyMedium.copy(fontSize = AppleMusicSubLineFontSize, lineHeight = AppleMusicSubLineHeight),
        wrappedLineSpacing = AppleMusicWrappedLineSpacing,
    )
}

// The translated line that starts with this one; the two sheets are timed alike but not always to the millisecond.
private fun NowPlayingScreenData.LyricsData.translationOf(line: Line): String? {
    val start = line.startTimeMs.toLongOrNull() ?: return null
    return translatedLyrics
        ?.first
        ?.lines
        ?.minByOrNull { abs((it.startTimeMs.toLongOrNull() ?: Long.MAX_VALUE / 2) - start) }
        ?.takeIf { abs((it.startTimeMs.toLongOrNull() ?: Long.MAX_VALUE / 2) - start) < 1_000L }
        ?.words
        ?.takeIf { it.isNotBlank() }
}

@Composable
private fun ScaledLyrics(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale * LYRIC_SCALE), content = content)
}

/** All the lyrics beside the video (over it, upright), on the light of the picture's right edge. */
@Composable
internal fun BoxScope.VideoLyricsPane(
    lyricsData: NowPlayingScreenData.LyricsData?,
    timeline: StateFlow<TimeLine>,
    frame: VideoFrame,
    state: VideoScreenState,
    ambient: VideoAmbient,
    onSeek: (percent: Float) -> Unit,
) {
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .width(frame.paneWidth)
            .fillMaxHeight()
            .graphicsLayer { alpha = (state.pane.value * 1.4f).coerceIn(0f, 1f) }
            .drawBehind {
                val tint = ambient.right
                if (frame.upright) {
                    drawRect(tint.copy(alpha = PANE_COVER))
                } else {
                    drawRect(
                        Brush.horizontalGradient(
                            0f to tint.copy(alpha = 0f),
                            PANE_RAMP * 0.25f to tint.copy(alpha = 0.16f),
                            PANE_RAMP * 0.5f to tint.copy(alpha = 0.5f),
                            PANE_RAMP * 0.75f to tint.copy(alpha = 0.84f),
                            // Solid from here on: the picture, moved aside, ends somewhere under it.
                            PANE_RAMP to tint,
                            1f to tint,
                        ),
                    )
                }
            },
    )
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .width(frame.paneWidth)
            .fillMaxHeight()
            .padding(top = 34.dp, start = if (frame.upright) 0.dp else 24.dp, end = if (frame.upright) 0.dp else 20.dp)
            .graphicsLayer {
                val open = state.pane.value
                alpha = open
                translationY = (1f - open) * 56.dp.toPx()
            },
    ) {
        if (lyricsData != null) {
            ScaledLyrics {
                LyricsView(
                    lyricsData = lyricsData,
                    timeLine = timeline,
                    onLineClick = onSeek,
                    modifier = Modifier.fillMaxSize(),
                    backgroundColor = Color.Transparent,
                )
            }
        }
    }
}

/** The little bar the panel is pulled up by, and pushed away with once it is open. */
@Composable
internal fun BoxScope.VideoPaneHandle(
    frame: VideoFrame,
    state: VideoScreenState,
    controls: () -> Float,
) {
    Box(
        Modifier
            .align(Alignment.TopEnd)
            .padding(end = (frame.paneWidth - HANDLE_WIDTH) / 2, top = HANDLE_INSET)
            .graphicsLayer {
                translationY = (frame.height - HANDLE_INSET * 2 - HANDLE_HEIGHT).toPx() * (1f - state.pane.value)
                // At the bottom it would lie across the seek bar while that is up.
                alpha = (0.18f + 0.32f * state.pane.value) * (1f - controls() * (1f - state.pane.value))
            }.size(HANDLE_WIDTH, HANDLE_HEIGHT)
            .clip(CircleShape)
            .background(Color.White),
    )
}

private val HANDLE_WIDTH = 120.dp
private val HANDLE_HEIGHT = 4.dp
private val HANDLE_INSET = 12.dp
