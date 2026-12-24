package com.maxrave.simpmusic.ui.component.detail

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.lerp
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.ui.component.taste.libraryCardColor
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.MoreHoriz
import com.maxrave.simpmusic.ui.icon.Pause
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.LocalForceDarkText
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.detail_back
import simpmusic.composeapp.generated.resources.detail_clear
import simpmusic.composeapp.generated.resources.detail_pause
import simpmusic.composeapp.generated.resources.detail_play

/*
 * The pages behind the Library: playlists, albums, Favorites, all playlists. One look for all of
 * them, after Mochy Music's (GPL-3.0, github.com/realidkroo/Mochy-Music): a cover that melts into
 * the page with the title over it, one grey Play pill with round buttons beside it, and a back
 * button that grows into a pill holding a small cover once the header has scrolled away.
 */

/** The side margin every one of these pages keeps, rows included. */
val DetailInset = 24.dp

/** The corner of a cover in a row. */
val RowCoverShape = RoundedCornerShape(10.dp)

private val ButtonSize = 38.dp

/** What is drawn in: white on the cover pages, which are always dark, the theme's own elsewhere. */
@Composable
private fun detailInk(): Color = if (LocalForceDarkText.current) Color.White else MaterialTheme.colorScheme.onBackground

/** The glyph on a button filled with [detailInk]. */
private fun glyphOn(ink: Color): Color = if (ink.luminance() > 0.5f) Color(0xFF262626) else Color.White

/**
 * The header of a page that has a cover: the picture fills the top of the window edge to edge and
 * sinks into [pageColor], and everything else stands on its lower end. It must be the list's first
 * item: the picture trails the scroll by reading [listState].
 */
@Composable
fun DetailCoverHeader(
    listState: LazyListState,
    pageColor: Color,
    title: String,
    stats: String,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onSubtitleClick: (() -> Unit)? = null,
    cover: @Composable (Modifier) -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val height = (getScreenSizeInfo().hDP * COVER_SHARE).dp
    Box(modifier.fillMaxWidth().heightIn(min = height), contentAlignment = Alignment.BottomStart) {
        Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(height).clipToBounds()) {
            cover(
                Modifier.fillMaxSize().graphicsLayer {
                    if (listState.firstVisibleItemIndex == 0) {
                        translationY = listState.firstVisibleItemScrollOffset * COVER_TRAIL
                    }
                },
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height * 0.24f)
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent))),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(smoothScrimBrush(from = pageColor.copy(alpha = 0f), to = pageColor, startFraction = 0.42f, endFraction = 0.97f)),
            )
        }
        DetailTitleBlock(
            title = title,
            subtitle = subtitle,
            onSubtitleClick = onSubtitleClick,
            stats = stats,
            large = false,
            isPlaying = isPlaying,
            onPlayClick = onPlayClick,
            actions = actions,
        )
    }
}

/** The header of a page without a cover of its own: a big title under the back button's row. */
@Composable
fun DetailCompactHeader(
    title: String,
    stats: String,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    /** Null for a page there is nothing to play on; the round buttons then lead the row. */
    onPlayClick: (() -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(top = 62.dp)) {
        DetailTitleBlock(
            title = title,
            subtitle = null,
            onSubtitleClick = null,
            stats = stats,
            large = true,
            isPlaying = isPlaying,
            onPlayClick = onPlayClick,
            actions = actions,
        )
        below?.invoke()
    }
}

@Composable
private fun DetailTitleBlock(
    title: String,
    subtitle: String?,
    onSubtitleClick: (() -> Unit)?,
    stats: String,
    large: Boolean,
    isPlaying: Boolean,
    onPlayClick: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
) {
    val ink = detailInk()
    Column(Modifier.fillMaxWidth().padding(start = DetailInset, end = DetailInset, bottom = 14.dp)) {
        Text(
            text = title,
            style =
                typo().titleLarge.copy(
                    fontSize = scaledSp(if (large) 32 else 26),
                    lineHeight = scaledSp(if (large) 37 else 31),
                    letterSpacing = (-0.03).em,
                ),
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = typo().labelSmall,
                color = ink.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .padding(top = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .then(if (onSubtitleClick != null) Modifier.clickable(onClick = onSubtitleClick) else Modifier),
            )
        }
        if (stats.isNotBlank()) {
            Text(
                text = stats,
                style = typo().bodySmall.copy(fontSize = scaledSp(12), fontWeight = FontWeight.Medium),
                color = ink.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onPlayClick != null) DetailPlayPill(isPlaying, onPlayClick)
            actions()
        }
    }
}

/** Play, or Pause while this list is what plays. */
@Composable
fun DetailPlayPill(
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val ink = detailInk()
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier =
            Modifier
                .pressScale(interaction)
                .height(ButtonSize)
                .clip(CircleShape)
                .background(ink.copy(alpha = FILL_ALPHA))
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                .padding(start = 18.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Crossfade(isPlaying, label = "detailPlay") { playing ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (playing) SimpIcons.Pause else SimpIcons.PlayArrow,
                    contentDescription = null,
                    tint = glyphOn(ink),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(if (playing) Res.string.detail_pause else Res.string.detail_play),
                    style = typo().labelMedium,
                    color = glyphOn(ink),
                )
            }
        }
    }
}

/** A round button beside the Play pill. [spin] turns the glyph once per press, for Shuffle. */
@Composable
fun DetailCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    spin: Boolean = false,
) {
    val turn = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    DetailCircle(
        onClick = {
            if (spin) {
                scope.launch {
                    turn.snapTo(0f)
                    turn.animateTo(360f, tween(520, easing = FastOutSlowInEasing))
                }
            }
            onClick()
        },
    ) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp).graphicsLayer { rotationZ = turn.value },
        )
    }
}

/** The round button's shell, for one that draws something of its own; it is handed the glyph's colour. */
@Composable
fun DetailCircle(
    onClick: () -> Unit,
    content: @Composable (tint: Color) -> Unit,
) {
    val ink = detailInk()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier =
            Modifier
                .pressScale(interaction)
                .size(ButtonSize)
                .clip(CircleShape)
                .background(ink.copy(alpha = FILL_ALPHA))
                .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content(glyphOn(ink)) }
}

@Composable
private fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "press")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** The ⋯ at the end of a row: small dots on a soft disc, with a full-size touch target. */
@Composable
fun RowMoreButton(
    tint: Color,
    contentDescription: String?,
    onClick: () -> Unit,
) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(tint.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SimpIcons.MoreHoriz, contentDescription = contentDescription, tint = tint.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * Drawn over the list, always there: Back at the start and [trailing] at the end. Once the header
 * has mostly scrolled by, Back grows into a pill, [cover] springs out of it as a small copy that
 * takes the list back up, and the page colour comes down behind the bar.
 */
@Composable
fun DetailTopBar(
    listState: LazyListState,
    pageColor: Color,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    cover: (@Composable (Modifier) -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val collapsed by remember(listState) {
        derivedStateOf {
            val header = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            listState.firstVisibleItemIndex > 0 ||
                (header != null && header.index == 0 && listState.firstVisibleItemScrollOffset > header.size * 0.55f)
        }
    }
    val morph =
        animateFloatAsState(
            targetValue = if (collapsed) 1f else 0f,
            animationSpec = spring(dampingRatio = if (collapsed) 0.68f else 0.9f, stiffness = 360f),
            label = "detailBar",
        )
    val scope = rememberCoroutineScope()
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val pillWidth = if (cover != null) 100.dp else 46.dp
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(statusBar + 84.dp)
                .graphicsLayer { alpha = morph.value.coerceIn(0f, 1f) }
                .background(smoothScrimBrush(from = pageColor, to = pageColor.copy(alpha = 0f), startFraction = 0.35f)),
        )
        Row(
            Modifier.fillMaxWidth().padding(top = statusBar + 6.dp, start = 16.dp, end = 18.dp).height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.width(pillWidth).height(46.dp).drawBehind {
                    val m = morph.value
                    if (m <= 0.01f) return@drawBehind
                    val w = lerp(ButtonSize, pillWidth, m).toPx().coerceAtMost(size.width)
                    val h = lerp(ButtonSize, 46.dp, m).toPx().coerceAtMost(size.height)
                    val top = (size.height - h) / 2f
                    val alpha = m.coerceIn(0f, 1f)
                    val radius = CornerRadius(h / 2f)
                    drawRoundRect(pageColor.copy(alpha = 0.86f * alpha), Offset(0f, top), Size(w, h), radius)
                    drawRoundRect(BarInk.copy(alpha = 0.12f * alpha), Offset(0f, top), Size(w, h), radius)
                    drawRoundRect(BarInk.copy(alpha = 0.14f * alpha), Offset(0f, top), Size(w, h), radius, style = Stroke(1.dp.toPx()))
                },
                contentAlignment = Alignment.CenterStart,
            ) {
                if (cover != null) {
                    val showCover by remember { derivedStateOf { morph.value > 0.02f } }
                    if (showCover) {
                        cover(
                            Modifier
                                .offset(x = 56.dp)
                                .graphicsLayer {
                                    val m = morph.value
                                    translationX = -44.dp.toPx() * (1f - m)
                                    val s = 0.35f + 0.65f * m
                                    scaleX = s
                                    scaleY = s
                                    alpha = m.coerceIn(0f, 1f)
                                }.size(36.dp)
                                .clip(CircleShape)
                                .clickable { scope.launch { listState.animateScrollToItem(0) } },
                        )
                    }
                }
                DetailBarButton(
                    icon = SimpIcons.ArrowBackIosNew,
                    contentDescription = stringResource(Res.string.detail_back),
                    iconSize = 18.dp,
                    modifier = Modifier.graphicsLayer { translationX = 4.dp.toPx() * morph.value },
                    onClick = onBack,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = trailing)
        }
    }
}

// The bar's buttons sit on artwork or on the page, so they carry a dark disc and white glyphs in
// either theme.
private val BarInk = Color.White

/** A round button in [DetailTopBar]. */
@Composable
fun DetailBarButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
    onClick: () -> Unit,
) {
    val dark = LocalForceDarkText.current || MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier
            .size(ButtonSize)
            .clip(CircleShape)
            .background(if (dark) BarDiscDark else BarDiscLight)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = BarInk, modifier = Modifier.size(iconSize))
    }
}

// On a black page a black disc is not there at all, so the dark one is a grey seen through.
private val BarDiscDark = Color(0x8C3A3A3C)
private val BarDiscLight = Color(0x73000000)

/** The library's search field: a plain capsule, an X once something is typed; Back clears it. */
@Composable
fun SearchCapsule(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
) {
    PlatformBackHandler(enabled = query.isNotEmpty()) { onQueryChange("") }
    val ink = detailInk()
    val container = if (LocalForceDarkText.current) Color.White.copy(alpha = 0.12f) else libraryCardColor()
    val style = typo().labelSmall.copy(color = ink)
    Row(
        modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(container).padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(placeholder, style = style, color = ink.copy(alpha = 0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(ink),
                modifier = fieldModifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).clickable(role = Role.Button) { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(SimpIcons.Close, stringResource(Res.string.detail_clear), tint = ink.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** How much of the window's height the cover takes. */
private const val COVER_SHARE = 0.56f

/** How far the cover lags behind the list, as a share of the scroll. */
private const val COVER_TRAIL = 0.35f

private const val FILL_ALPHA = 0.7f
