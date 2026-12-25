package com.maxrave.simpmusic.ui.screen.other

// Search's All tab, after Mochy Music's OnlineSearchResult (GPL-3.0,
// github.com/realidkroo/Mochy-Music): the one result YouTube puts first on a card of its own, over a
// soft copy of its picture, then a few of each kind.

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.searchResult.albums.AlbumsResult
import com.maxrave.domain.data.model.searchResult.artists.ArtistsResult
import com.maxrave.domain.data.model.searchResult.playlists.PlaylistsResult
import com.maxrave.domain.data.model.searchResult.songs.SongsResult
import com.maxrave.domain.data.model.searchResult.videos.VideosResult
import com.maxrave.domain.data.type.SearchResultType
import com.maxrave.domain.utils.toSongEntity
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.ui.component.detail.DetailInset
import com.maxrave.simpmusic.ui.component.detail.RowCoverShape
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.PlayArrow
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SearchOverview
import com.maxrave.simpmusic.viewModel.SearchType
import com.maxrave.simpmusic.viewModel.toStringRes
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.artist
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.detail_play
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.song
import simpmusic.composeapp.generated.resources.top_result
import simpmusic.composeapp.generated.resources.video_tag

private val CardShape = RoundedCornerShape(18.dp)

/** The top result, then each kind under its own title, whose More opens that kind's tab. */
internal fun LazyListScope.searchOverviewItems(
    overview: SearchOverview,
    playingVideoId: String?,
    onOpen: (SearchResultType) -> Unit,
    onMore: (SongEntity) -> Unit,
    onSeeAll: (SearchType) -> Unit,
    row: @Composable (SearchResultType) -> Unit,
) {
    overview.top?.let { top ->
        item(key = "top_result") {
            Column {
                SectionTitle(stringResource(Res.string.top_result))
                TopResultCard(
                    result = top,
                    isPlaying = playingVideoId != null && playingVideoId == top.trackId(),
                    onOpen = { onOpen(top) },
                    onMore = onMore,
                )
            }
        }
    }
    overview.sections.forEach { (type, results) ->
        item(key = "title_$type") {
            SectionTitle(stringResource(type.toStringRes()), onMore = { onSeeAll(type) })
        }
        items(results) { row(it) }
    }
}

@Composable
private fun SectionTitle(
    text: String,
    onMore: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = DetailInset - 4.dp, end = 12.dp, top = 18.dp, bottom = 8.dp),
    ) {
        Text(
            text,
            style = typo().titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onMore != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onMore).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    stringResource(Res.string.more),
                    style = typo().labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    SimpIcons.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

private fun SearchResultType.trackId(): String? = (this as? SongsResult)?.videoId ?: (this as? VideosResult)?.videoId

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TopResultCard(
    result: SearchResultType,
    isPlaying: Boolean,
    onOpen: () -> Unit,
    onMore: (SongEntity) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val card = topResultText(result) ?: return
    val song =
        when (result) {
            is SongsResult -> result.toTrack().toSongEntity()
            is VideosResult -> result.toTrack().toSongEntity()
            else -> null
        }
    val isArtist = result is ArtistsResult
    Box(
        modifier =
            Modifier
                .padding(horizontal = DetailInset - 4.dp)
                .fillMaxWidth()
                .clip(CardShape)
                .background(scheme.surfaceContainerHigh)
                .combinedClickable(onClick = onOpen, onLongClick = song?.let { { onMore(it) } }),
    ) {
        // Below Android 12 nothing blurs, and a sharp picture behind the text reads badly.
        if (isLyricsBlurSupported()) {
            AsyncImage(
                model = card.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().alpha(0.6f).blur(48.dp),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to scheme.surfaceContainer.copy(alpha = 0.25f),
                        0.55f to scheme.surfaceContainer.copy(alpha = 0.6f),
                        1f to scheme.surfaceContainer.copy(alpha = 0.88f),
                    ),
                ),
            )
        }
        Column(Modifier.padding(16.dp)) {
            // A video keeps its own wide shape, so it is told apart from a song at a glance.
            AsyncImage(
                model = card.image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .height(112.dp)
                        .width(if (result is VideosResult) 199.dp else 112.dp)
                        .clip(if (isArtist) CircleShape else RowCoverShape)
                        .background(scheme.surfaceContainerHighest),
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        card.title,
                        style = typo().titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        card.detail,
                        style = typo().bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (song != null) {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) scheme.surfaceContainerHighest else scheme.primary)
                                .clickable(onClick = onOpen),
                    ) {
                        Icon(
                            SimpIcons.PlayArrow,
                            contentDescription = stringResource(Res.string.detail_play),
                            tint = if (isPlaying) scheme.onSurface else scheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        }
    }
}

private class TopResultText(
    val title: String,
    val detail: String,
    val image: String?,
)

@Composable
private fun topResultText(result: SearchResultType): TopResultText? {
    fun detail(vararg parts: String?) = parts.filterNot { it.isNullOrBlank() || it == "null" }.joinToString(" • ")
    return when (result) {
        is SongsResult ->
            TopResultText(
                result.title.orEmpty(),
                detail(stringResource(Res.string.song), result.artists?.joinToString { it.name }, result.duration),
                result.thumbnails?.lastOrNull()?.url,
            )
        is VideosResult ->
            TopResultText(
                result.title,
                detail(stringResource(Res.string.video_tag), result.artists?.joinToString { it.name }, result.duration),
                result.thumbnails?.lastOrNull()?.url,
            )
        is ArtistsResult ->
            TopResultText(result.artist, stringResource(Res.string.artist), result.thumbnails.lastOrNull()?.url)
        is AlbumsResult ->
            TopResultText(
                result.title,
                detail(stringResource(Res.string.album), result.artists.joinToString { it.name }, result.year),
                result.thumbnails.lastOrNull()?.url,
            )
        is PlaylistsResult ->
            TopResultText(
                result.title,
                detail(stringResource(Res.string.playlist), result.author, result.itemCount),
                result.thumbnails.lastOrNull()?.url,
            )
        else -> null
    }
}
