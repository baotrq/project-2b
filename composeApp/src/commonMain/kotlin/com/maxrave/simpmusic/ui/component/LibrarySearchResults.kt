package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maxrave.domain.data.entities.AlbumEntity
import com.maxrave.domain.data.entities.LocalPlaylistEntity
import com.maxrave.domain.data.entities.PlaylistEntity
import com.maxrave.domain.data.entities.PodcastsEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.type.PlaylistType
import com.maxrave.simpmusic.ui.component.detail.DetailInset
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PodcastDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibrarySearchResults
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.albums
import simpmusic.composeapp.generated.resources.artists
import simpmusic.composeapp.generated.resources.no_results_found
import simpmusic.composeapp.generated.resources.playlists
import simpmusic.composeapp.generated.resources.songs

/** What the library's own search found, by kind. Null [results] are still being looked up. */
fun LazyListScope.librarySearchResults(
    results: LibrarySearchResults?,
    playingVideoId: String,
    navController: NavController,
    onPlay: (SongEntity) -> Unit,
    onMore: (SongEntity) -> Unit,
) {
    if (results == null) return
    if (results.isEmpty) {
        item(key = "search_none") {
            Text(
                stringResource(Res.string.no_results_found),
                style = typo().bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
            )
        }
        return
    }
    if (results.artists.isNotEmpty()) {
        item(key = "search_artists") { ResultsTitle(stringResource(Res.string.artists)) }
        items(results.artists, key = { "ar_${it.channelId}" }) { artist ->
            ArtistFullWidthItems(artist, onClickListener = { navController.navigate(ArtistDestination(artist.channelId)) })
        }
    }
    if (results.playlists.isNotEmpty()) {
        item(key = "search_playlists") { ResultsTitle(stringResource(Res.string.playlists)) }
        items(results.playlists) { PlaylistFullWidthItems(it, onClickListener = { navController.open(it) }) }
    }
    if (results.albums.isNotEmpty()) {
        item(key = "search_albums") { ResultsTitle(stringResource(Res.string.albums)) }
        items(results.albums, key = { "al_${it.browseId}" }) { PlaylistFullWidthItems(it, onClickListener = { navController.open(it) }) }
    }
    if (results.songs.isNotEmpty()) {
        item(key = "search_songs") { ResultsTitle(stringResource(Res.string.songs)) }
        items(results.songs, key = { "so_${it.videoId}" }) { song ->
            SongFullWidthItems(
                songEntity = song,
                isPlaying = song.videoId == playingVideoId,
                modifier = Modifier,
                onClickListener = { onPlay(song) },
                onMoreClickListener = { onMore(song) },
            )
        }
    }
}

@Composable
private fun ResultsTitle(text: String) {
    Text(
        text = text,
        style = typo().headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = DetailInset, end = DetailInset, top = 18.dp, bottom = 6.dp),
    )
}

private fun NavController.open(item: PlaylistType) {
    when (item) {
        is LocalPlaylistEntity -> navigate(LocalPlaylistDestination(item.id))
        is PlaylistEntity -> navigate(PlaylistDestination(item.id))
        is AlbumEntity -> navigate(AlbumDestination(item.browseId))
        is PodcastsEntity -> navigate(PodcastDestination(item.podcastId))
        else -> Unit
    }
}
