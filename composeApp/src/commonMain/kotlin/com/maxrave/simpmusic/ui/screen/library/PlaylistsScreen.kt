package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.ui.component.CreateLocalPlaylistSheet
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.detail.CollectionTile
import com.maxrave.simpmusic.ui.component.detail.DetailCircleButton
import com.maxrave.simpmusic.ui.component.detail.DetailCompactHeader
import com.maxrave.simpmusic.ui.component.detail.DetailInset
import com.maxrave.simpmusic.ui.component.detail.DetailTopBar
import com.maxrave.simpmusic.ui.component.detail.RowCoverShape
import com.maxrave.simpmusic.ui.component.detail.SearchCapsule
import com.maxrave.simpmusic.ui.component.detail.ViewSwitch
import com.maxrave.simpmusic.ui.component.detail.gridColumns
import com.maxrave.simpmusic.ui.component.detail.rememberGridChoice
import com.maxrave.simpmusic.ui.component.detail.tileRows
import com.maxrave.simpmusic.ui.component.painterPlaylistThumbnail
import com.maxrave.simpmusic.ui.component.searchKey
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportPlaylistViewModel
import com.maxrave.simpmusic.viewModel.PlaylistOrigin
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.key
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.apple_music
import simpmusic.composeapp.generated.resources.create_playlist
import simpmusic.composeapp.generated.resources.import_playlist
import simpmusic.composeapp.generated.resources.library_playlist_count
import simpmusic.composeapp.generated.resources.library_search_this_list
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.no_results_found
import simpmusic.composeapp.generated.resources.playlists
import simpmusic.composeapp.generated.resources.playlists_empty
import simpmusic.composeapp.generated.resources.playlists_origin_local
import simpmusic.composeapp.generated.resources.playlists_origin_spotify
import simpmusic.composeapp.generated.resources.playlists_origin_youtube
import simpmusic.composeapp.generated.resources.search
import simpmusic.composeapp.generated.resources.youtube_liked_music

/**
 * Every playlist in one place: the ones in the app, each labelled by where it came from, then the
 * signed-in YouTube account's playlists (live, nothing copied), then the Spotify and Apple Music ones
 * not imported yet, each with an Import button. Replaces the separate "Your playlists" and "Your YouTube playlists" chips.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: ImportPlaylistViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val listState = rememberLazyListState()
    val (grid, setGrid) = rememberGridChoice("library_playlists_grid")
    val columns = gridColumns()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val queryKey = searchKey(query.trim())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val local by viewModel.localPlaylists.collectAsStateWithLifecycle()
    var showCreate by rememberSaveable { mutableStateOf(false) }

    val likedMusic = stringResource(Res.string.youtube_liked_music)
    // One list: the playlists kept here, then the YouTube account's own, read from it each time the
    // page opens. What Spotify and Apple Music still hold is the Import page's business.
    val all =
        local.orEmpty().map { row ->
            PlaylistRow("local_${row.id}", row.title, row.songCount, row.origin, row.thumbnail) {
                navController.navigate(LocalPlaylistDestination(row.id))
            }
        } +
            if (state.youTubeLoggedIn && state.youTubeLibrary != null) {
                listOf(
                    PlaylistRow("yt_liked", likedMusic, null, PlaylistOrigin.YOUTUBE, state.youTubeLikedCover ?: YOUTUBE_LIKED_COVER) {
                        navController.navigate(PlaylistDestination(YOUTUBE_LIKED_MUSIC_ID))
                    },
                ) +
                    state.youTubeLibrary.orEmpty().map { source ->
                        PlaylistRow("yt_${source.key}", source.title, source.trackCount, PlaylistOrigin.YOUTUBE, source.thumbnail) {
                            navController.navigate(PlaylistDestination(source.id, isYourYouTubePlaylist = true))
                        }
                    }
            } else {
                emptyList()
            }
    val shown = all.filter { queryKey.isEmpty() || searchKey(it.title).contains(queryKey) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding,
        ) {
            item(key = "header") {
                DetailCompactHeader(
                    title = stringResource(Res.string.playlists),
                    stats = if (local == null) "" else pluralStringResource(Res.plurals.library_playlist_count, all.size, all.size),
                    below =
                        if (searching) {
                            {
                                SearchCapsule(
                                    query = query,
                                    onQueryChange = { query = it },
                                    placeholder = stringResource(Res.string.library_search_this_list),
                                    modifier = Modifier.padding(horizontal = DetailInset),
                                    fieldModifier = Modifier.focusRequester(focus),
                                )
                                LaunchedEffect(Unit) { focus.requestFocus() }
                            }
                        } else {
                            null
                        },
                ) {
                    DetailCircleButton(SimpIcons.Add, stringResource(Res.string.create_playlist), { showCreate = true })
                    DetailCircleButton(if (searching) SimpIcons.Close else SimpIcons.Search, stringResource(Res.string.search), {
                        searching = !searching
                        query = ""
                    })
                    DetailCircleButton(SimpIcons.Download, stringResource(Res.string.import_playlist), {
                        navController.navigate(ImportPlaylistDestination())
                    })
                    Spacer(Modifier.weight(1f))
                    ViewSwitch(grid, setGrid)
                }
            }
            when {
                local == null -> Unit

                shown.isEmpty() ->
                    item(key = "empty") {
                        Text(
                            stringResource(if (queryKey.isEmpty()) Res.string.playlists_empty else Res.string.no_results_found),
                            style = typo().bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = DetailInset, vertical = 56.dp),
                        )
                    }

                grid ->
                    tileRows(shown, columns, key = { it.key }) { row, modifier ->
                        CollectionTile(
                            title = row.title,
                            subtitle = row.songCount?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) },
                            onClick = row.onClick,
                            modifier = modifier,
                        ) { PlaylistCover(row, it) }
                    }

                else -> items(shown, key = { it.key }) { PlaylistListRow(it) }
            }
            item(key = "end") { EndOfPage(withoutCredit = true) }
        }

        VerticalScrollBar(
            scrollState = listState,
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding(), bottom = DesktopMiniPlayerClearance),
        )
        DetailTopBar(
            listState = listState,
            pageColor = MaterialTheme.colorScheme.background,
            onBack = { navController.navigateUp() },
            cover = all.firstOrNull()?.let { row -> { modifier -> PlaylistCover(row, modifier) } },
        )
    }

    if (showCreate) {
        CreateLocalPlaylistSheet(
            onDismiss = { showCreate = false },
            onCreate = sharedViewModel::createLocalPlaylist,
            onImport = { navController.navigate(ImportPlaylistDestination()) },
        )
    }

}

/** One line of the page, wherever the playlist lives. */
private class PlaylistRow(
    val key: String,
    val title: String,
    /** Null when YouTube does not say. */
    val songCount: Int?,
    val origin: PlaylistOrigin,
    val thumbnail: String?,
    val onClick: () -> Unit,
)

@Composable
private fun PlaylistCover(
    row: PlaylistRow,
    modifier: Modifier,
) {
    if (!row.thumbnail.isNullOrBlank()) {
        AsyncImage(
            model = row.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterPlaylistThumbnail(row.title, typo().bodySmall, 56.dp to 56.dp),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
private fun PlaylistListRow(row: PlaylistRow) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = row.onClick)
            .padding(start = DetailInset, end = DetailInset, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistCover(row, Modifier.size(56.dp).clip(RowCoverShape))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(row.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OriginTag(row.origin)
                row.songCount?.let { Text(pluralStringResource(Res.plurals.liked_songs_count, it, it), style = typo().bodySmall, maxLines = 1) }
            }
        }
    }
}

/** A small label saying where a playlist came from; colour only separates them. */
@Composable
private fun OriginTag(origin: PlaylistOrigin) {
    val (text, color) =
        when (origin) {
            PlaylistOrigin.SPOTIFY -> stringResource(Res.string.playlists_origin_spotify) to Color(0xFF1DB954)
            PlaylistOrigin.APPLE_MUSIC -> stringResource(Res.string.apple_music) to Color(0xFFFA2D48)
            PlaylistOrigin.YOUTUBE -> stringResource(Res.string.playlists_origin_youtube) to Color(0xFFFF4E45)
            PlaylistOrigin.LOCAL -> stringResource(Res.string.playlists_origin_local) to MaterialTheme.colorScheme.onSurfaceVariant
        }
    Tag(text, color)
}

@Composable
private fun Tag(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        style = typo().bodySmall.copy(fontSize = scaledSp(10), lineHeight = scaledSp(13)),
        color = color,
        maxLines = 1,
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** YouTube Music's Liked Music playlist. */
private const val YOUTUBE_LIKED_MUSIC_ID = "LM"
