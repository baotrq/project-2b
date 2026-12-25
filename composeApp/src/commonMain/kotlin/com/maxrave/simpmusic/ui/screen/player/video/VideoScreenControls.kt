package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.streams.TimeLine
import com.maxrave.simpmusic.extension.LeftToRight
import com.maxrave.simpmusic.extension.elapsedLabel
import com.maxrave.simpmusic.extension.lengthLabel
import com.maxrave.simpmusic.ui.icon.Crop169
import com.maxrave.simpmusic.ui.icon.Fullscreen
import com.maxrave.simpmusic.ui.icon.FullscreenExit
import com.maxrave.simpmusic.ui.icon.KeyboardDoubleArrowLeft
import com.maxrave.simpmusic.ui.icon.KeyboardDoubleArrowRight
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SkipNext
import com.maxrave.simpmusic.ui.icon.SkipPrevious
import com.maxrave.simpmusic.ui.icon.Subtitles
import com.maxrave.simpmusic.ui.icon.SubtitlesOff
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.lyrics
import simpmusic.composeapp.generated.resources.video_exit_full_screen
import simpmusic.composeapp.generated.resources.video_fill_screen
import simpmusic.composeapp.generated.resources.video_hide_lyrics
import simpmusic.composeapp.generated.resources.video_more
import simpmusic.composeapp.generated.resources.video_next
import simpmusic.composeapp.generated.resources.video_play_pause
import simpmusic.composeapp.generated.resources.video_previous
import simpmusic.composeapp.generated.resources.video_show_lyrics
import simpmusic.composeapp.generated.resources.video_show_whole

private val COVER = 46.dp
private val ROUND_BUTTON = 34.dp

/** The song at the top left and the round buttons at the top right. */
@Composable
internal fun BoxScope.VideoTopBar(
    frame: VideoFrame,
    title: String,
    artist: String,
    coverUrl: String?,
    // Null when the video already fits or could not be made to: there is nothing to switch.
    fills: Boolean?,
    onFill: (Boolean) -> Unit,
    // Null for a song with no timed lyrics.
    lyricShown: Boolean?,
    onLyric: (Boolean) -> Unit,
    // Null where the lyrics have no button of their own.
    onAllLyrics: (() -> Unit)?,
    onMore: () -> Unit,
    onExit: () -> Unit,
    controls: () -> Float,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(start = frame.edge, end = frame.edge, top = frame.top)
                .graphicsLayer { alpha = controls() },
    ) {
        AsyncImage(
            model = coverUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(COVER).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.12f)),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .graphicsLayer { translationX = -(1f - controls()) * 12.dp.toPx() },
        ) {
            Text(
                text = title,
                style = typo().titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = typo().bodySmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (lyricShown != null) {
                RoundButton(
                    icon = if (lyricShown) SimpIcons.SubtitlesOff else SimpIcons.Subtitles,
                    label = stringResource(if (lyricShown) Res.string.video_hide_lyrics else Res.string.video_show_lyrics),
                    onClick = { onLyric(!lyricShown) },
                )
            }
            if (onAllLyrics != null) RoundButton(SimpIcons.Lyrics, stringResource(Res.string.lyrics), onAllLyrics)
            if (fills != null) {
                RoundButton(
                    icon = if (fills) SimpIcons.Crop169 else SimpIcons.Fullscreen,
                    label = stringResource(if (fills) Res.string.video_show_whole else Res.string.video_fill_screen),
                    onClick = { onFill(!fills) },
                )
            }
            RoundButton(SimpIcons.MoreVert, stringResource(Res.string.video_more), onMore)
            RoundButton(SimpIcons.FullscreenExit, stringResource(Res.string.video_exit_full_screen), onExit)
        }
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    PressButton(size = ROUND_BUTTON, background = Color.White.copy(alpha = 0.22f), onClick = onClick) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PressButton(
    size: Dp,
    background: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = if (pressed) 0.88f else 1f
                    scaleY = scaleX
                    alpha = if (enabled) 1f else 0.35f
                }.clip(CircleShape)
                .background(background)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
        content = content,
    )
}

@Composable
internal fun BoxScope.VideoTransport(
    isPlaying: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    controls: () -> Float,
) {
    LeftToRight {
        Row(
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier.align(Alignment.Center).graphicsLayer {
                    val shown = controls()
                    alpha = shown
                    scaleX = 0.92f + 0.08f * shown
                    scaleY = scaleX
                },
        ) {
            PressButton(size = 52.dp, background = Color.Transparent, onClick = onPrevious, enabled = hasPrevious) {
                Icon(SimpIcons.SkipPrevious, stringResource(Res.string.video_previous), tint = Color.White, modifier = Modifier.size(38.dp))
            }
            PressButton(size = 68.dp, background = Color.Black.copy(alpha = 0.3f), onClick = onPlayPause) {
                Crossfade(isPlaying, label = "videoPlayPause") { playing ->
                    Icon(
                        imageVector = if (playing) SimpIcons.Pause else SimpIcons.PlayArrow,
                        contentDescription = stringResource(Res.string.video_play_pause),
                        tint = Color.White,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            PressButton(size = 52.dp, background = Color.Transparent, onClick = onNext, enabled = hasNext) {
                Icon(SimpIcons.SkipNext, stringResource(Res.string.video_next), tint = Color.White, modifier = Modifier.size(38.dp))
            }
        }
    }
}

/** The times over a bar across the whole screen, dragged or tapped to move through the video. */
@Composable
internal fun BoxScope.VideoSeekRow(
    frame: VideoFrame,
    timeline: StateFlow<TimeLine>,
    onTouch: () -> Unit,
    onSeek: (percent: Float) -> Unit,
    controls: () -> Float,
) {
    val time by timeline.collectAsStateWithLifecycle()
    var dragged by remember { mutableStateOf<Float?>(null) }
    val played = if (time.total > 0L) (time.current.toFloat() / time.total).coerceIn(0f, 1f) else 0f
    val shown = dragged ?: played
    val touch by rememberUpdatedState(onTouch)
    val seek by rememberUpdatedState(onSeek)
    val canSeek = !time.isLive && time.total > 0L
    LeftToRight {
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = frame.edge, end = frame.edge, bottom = if (frame.upright) 28.dp else 10.dp)
                .graphicsLayer { alpha = controls() },
        ) {
            Row(Modifier.fillMaxWidth()) {
                TimeText(time.elapsedLabel(shown))
                Spacer(Modifier.weight(1f))
                TimeText(time.lengthLabel())
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .then(
                        if (!canSeek) {
                            Modifier
                        } else {
                            Modifier
                                .pointerInput(Unit) {
                                    fun share(x: Float) = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            touch()
                                            dragged = share(it.x)
                                        },
                                        onDragEnd = {
                                            dragged?.let { seek(it * 100f) }
                                            dragged = null
                                        },
                                        onDragCancel = { dragged = null },
                                    ) { change, _ ->
                                        change.consume()
                                        touch()
                                        dragged = share(change.position.x)
                                    }
                                }.pointerInput(Unit) {
                                    detectTapGestures {
                                        touch()
                                        seek((it.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * 100f)
                                    }
                                }
                        },
                    ).drawBehind {
                        val thickness = (if (dragged != null) 8.dp else 5.dp).toPx()
                        val y = (size.height - thickness) / 2f
                        val round = CornerRadius(thickness / 2f)
                        drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(0f, y), Size(size.width, thickness), round)
                        drawRoundRect(Color.White, Offset(0f, y), Size(size.width * shown, thickness), round)
                    },
            )
        }
    }
}

@Composable
private fun TimeText(text: String) {
    Text(text = text, style = typo().bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
}

/** What a double tap did: a soft light on that side with how far it went. */
@Composable
internal fun BoxScope.VideoSeekFlash(
    frame: VideoFrame,
    state: VideoScreenState,
) {
    val flash = state.seekFlash
    val glow = remember { Animatable(0f) }
    // The last one stays drawn while it fades.
    var last by remember { mutableStateOf<SeekFlash?>(null) }
    LaunchedEffect(flash) {
        if (flash == null) return@LaunchedEffect
        last = flash
        glow.animateTo(1f, tween(140))
        delay(FLASH_HOLD_MS)
        state.seekFlash = null
    }
    LaunchedEffect(flash == null) { if (flash == null) glow.animateTo(0f, tween(360)) }
    val shown = last ?: return
    LeftToRight {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .align(if (shown.forward) Alignment.CenterEnd else Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(frame.width * 0.32f)
                    .graphicsLayer { alpha = glow.value }
                    .drawBehind {
                        val radius = size.height * 0.95f
                        drawCircle(
                            Color.White.copy(alpha = 0.14f),
                            radius = radius,
                            center = Offset(if (shown.forward) size.width + radius * 0.35f else -radius * 0.35f, size.height / 2f),
                        )
                    },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (shown.forward) SimpIcons.KeyboardDoubleArrowRight else SimpIcons.KeyboardDoubleArrowLeft,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = (if (shown.forward) "+" else "\u2212") + shown.seconds,
                    style = typo().bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }
}

// Taps closer together than this add up into one jump.
private const val FLASH_HOLD_MS = 620L
