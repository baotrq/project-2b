package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.PlaylistsDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.HomeViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.new_playlist
import simpmusic.composeapp.generated.resources.playlists_yours

private val COVER = 160.dp

/**
 * Home's "Your playlists" shelf: the local playlists as big covers, the same cards New releases
 * uses, ending in a "+" tile that makes a new one or imports one. More opens the Playlists page.
 * Hidden while there are no playlists.
 */
@Composable
fun YourPlaylistsShelf(
    homeViewModel: HomeViewModel,
    navController: NavController,
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val playlists by homeViewModel.localPlaylists.collectAsStateWithLifecycle()
    var showCreate by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // No playlists, no shelf: Home is not the place to start one (the Library and the Playlists
    // page are). It comes back with the first playlist, since the list is watched live.
    if (playlists.isNullOrEmpty()) return

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.playlists_yours),
                style = typo().headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.weight(1f).padding(vertical = 5.dp),
            )
            SectionHeaderButton(text = stringResource(Res.string.more)) {
                navController.navigate(PlaylistsDestination)
            }
        }
        LazyRow(state = listState) {
            items(playlists.orEmpty(), key = { it.id }) { playlist ->
                HomeItemContentPlaylist(
                    onClick = { navController.navigate(LocalPlaylistDestination(playlist.id)) },
                    data = playlist,
                    thumbSize = COVER,
                )
            }
            item(key = "new") { NewPlaylistTile { showCreate = true } }
        }
    }

    if (showCreate) {
        CreateLocalPlaylistSheet(
            onDismiss = { showCreate = false },
            onCreate = sharedViewModel::createLocalPlaylist,
            onImport = { navController.navigate(ImportPlaylistDestination()) },
        )
    }
}

/** The "+" at the end of the shelf, laid out like a card so it lines up with the covers. */
@Composable
private fun NewPlaylistTile(onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(start = 10.dp, top = 10.dp, end = 10.dp, bottom = 6.dp),
    ) {
        Box(
            Modifier
                .size(COVER)
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SimpIcons.Add,
                contentDescription = stringResource(Res.string.new_playlist),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.new_playlist),
            style = typo().titleSmall,
            maxLines = 1,
            modifier = Modifier.width(COVER),
        )
    }
}
