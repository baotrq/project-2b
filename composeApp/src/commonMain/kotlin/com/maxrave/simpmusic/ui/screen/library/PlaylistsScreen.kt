package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.importdata.ImportSource
import com.maxrave.simpmusic.extension.ultraThinBarStyle
import com.maxrave.simpmusic.ui.component.CreateLocalPlaylistSheet
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.painterPlaylistThumbnail
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.PlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.SpotifyLoginDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportPlaylistViewModel
import com.maxrave.simpmusic.viewModel.LibraryPlaylistRow
import com.maxrave.simpmusic.viewModel.PlaylistOrigin
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.key
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.liked_in_favorites
import simpmusic.composeapp.generated.resources.liked_also_favorites
import simpmusic.composeapp.generated.resources.youtube_liked_music
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.import_button
import simpmusic.composeapp.generated.resources.import_spotify_sign_in
import simpmusic.composeapp.generated.resources.import_youtube_sign_in
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.log_in
import simpmusic.composeapp.generated.resources.log_in_to_spotify
import simpmusic.composeapp.generated.resources.playlists
import simpmusic.composeapp.generated.resources.playlists_empty
import simpmusic.composeapp.generated.resources.playlists_not_imported
import simpmusic.composeapp.generated.resources.playlists_on_spotify
import simpmusic.composeapp.generated.resources.playlists_on_apple_music
import simpmusic.composeapp.generated.resources.playlists_on_youtube
import simpmusic.composeapp.generated.resources.apple_music
import simpmusic.composeapp.generated.resources.playlists_origin_local
import simpmusic.composeapp.generated.resources.playlists_origin_spotify
import simpmusic.composeapp.generated.resources.playlists_origin_youtube
import simpmusic.composeapp.generated.resources.playlists_yours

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
    val hazeState = rememberHazeState()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val local by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    var showCreate by rememberSaveable { mutableStateOf(false) }

    // Account playlists already in the app are listed once, up top, not again as "not imported".
    val importedKeys = local.orEmpty().mapNotNull { it.sourceKey }.toSet()
    val spotifyNotImported = state.spotifyLibrary.orEmpty().filter { it.key !in importedKeys }
    val appleNotImported = state.appleLibrary.orEmpty().filter { it.key !in importedKeys }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding =
                PaddingValues(
                    top = innerPadding.calculateTopPadding() + 64.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
        ) {
            item(key = "yours_header") { SectionHeader(stringResource(Res.string.playlists_yours)) }
            when {
                local == null ->
                    item(key = "yours_loading") { Loading() }

                local.orEmpty().isEmpty() ->
                    item(key = "yours_empty") {
                        Text(
                            stringResource(Res.string.playlists_empty),
                            style = typo().bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                else ->
                    items(local.orEmpty(), key = { "local_${it.id}" }) { row ->
                        LocalRow(row) { navController.navigate(LocalPlaylistDestination(row.id)) }
                    }
            }

            item(key = "youtube_header") { SectionHeader(stringResource(Res.string.playlists_on_youtube)) }
            when {
                !state.youTubeLoggedIn ->
                    item(key = "youtube_signin") {
                        SignInRow(Res.string.import_youtube_sign_in, Res.string.log_in) { navController.navigate(LoginDestination) }
                    }

                state.youTubeLibrary == null -> item(key = "youtube_loading") { Loading() }

                else -> {
                    item(key = "yt_liked") {
                        // YouTube's own Liked Music: only what was liked there. It also feeds
                        // Favorites by itself, which the row says.
                        FavoritesSyncRow(stringResource(Res.string.youtube_liked_music), state.youTubeLikedCover) {
                            navController.navigate(PlaylistDestination(YOUTUBE_LIKED_MUSIC_ID))
                        }
                    }
                    // Read from the account each time the page opens, so they are always current;
                    // nothing is copied.
                    items(state.youTubeLibrary.orEmpty(), key = { "yt_${it.key}" }) { source ->
                        AccountPlaylistRow(source) {
                            navController.navigate(PlaylistDestination(source.id, isYourYouTubePlaylist = true))
                        }
                    }
                }
            }

            item(key = "spotify_header") { SectionHeader(stringResource(Res.string.playlists_on_spotify)) }
            when {
                !state.spotifyLoggedIn ->
                    item(key = "spotify_signin") {
                        SignInRow(Res.string.import_spotify_sign_in, Res.string.log_in_to_spotify) {
                            navController.navigate(SpotifyLoginDestination)
                        }
                    }

                state.spotifyLibrary == null && state.spotifyError != null ->
                    item(key = "spotify_error") {
                        Text(
                            state.spotifyError.orEmpty(),
                            style = typo().bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                state.spotifyLibrary == null -> item(key = "spotify_loading") { Loading() }

                else ->
                    items(spotifyNotImported, key = { "sp_${it.key}" }) { source ->
                        // Spotify songs cannot be played here, so the row itself imports.
                        NotImportedRow(source = source, onOpen = { viewModel.importOne(source) }, onImport = { viewModel.importOne(source) })
                    }
            }

            // Only once signed in: the Import screen is where that is offered.
            if (state.appleLoggedIn) {
                item(key = "apple_header") { SectionHeader(stringResource(Res.string.playlists_on_apple_music)) }
                when {
                    state.appleLibrary == null && state.appleError != null ->
                        item(key = "apple_error") {
                            Text(
                                state.appleError.orEmpty(),
                                style = typo().bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }

                    state.appleLibrary == null -> item(key = "apple_loading") { Loading() }

                    else ->
                        items(appleNotImported, key = { "am_${it.key}" }) { source ->
                            NotImportedRow(source = source, onOpen = { viewModel.importOne(source) }, onImport = { viewModel.importOne(source) })
                        }
                }
            }
        }

        TopAppBar(
            modifier = Modifier.align(Alignment.TopCenter).hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
            title = { Text(stringResource(Res.string.playlists), style = typo().titleMedium) },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(SimpIcons.ArrowBackIosNew, Modifier.size(32.dp), true, tint = MaterialTheme.colorScheme.onSurface) {
                        navController.navigateUp()
                    }
                }
            },
            actions = {
                RippleIconButton(SimpIcons.Add, Modifier.size(36.dp).padding(end = 8.dp), true, tint = MaterialTheme.colorScheme.onSurface) {
                    showCreate = true
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }

    if (showCreate) {
        CreateLocalPlaylistSheet(
            onDismiss = { showCreate = false },
            onCreate = sharedViewModel::createLocalPlaylist,
            onImport = { navController.navigate(ImportPlaylistDestination()) },
        )
    }

    run?.let { current ->
        ImportRunDialog(
            run = current,
            onDismiss = viewModel::dismissRun,
            onOpen = { id ->
                viewModel.dismissRun()
                navController.navigate(LocalPlaylistDestination(id))
            },
            onLogin = { service ->
                viewModel.dismissRun()
                navController.navigateToImportLogin(service)
            },
        )
    }
}

@Composable
private fun LocalRow(
    row: LibraryPlaylistRow,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(8.dp)
        if (row.thumbnail != null) {
            AsyncImage(
                model = row.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(shape),
            )
        } else {
            Image(
                painter = painterPlaylistThumbnail(row.title, typo().bodySmall, 56.dp to 56.dp),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(shape),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OriginTag(row.origin)
                if (row.inFavorites) {
                    Spacer(Modifier.width(4.dp))
                    Tag(stringResource(Res.string.liked_in_favorites), MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    pluralStringResource(Res.plurals.liked_songs_count, row.songCount, row.songCount),
                    style = typo().bodySmall,
                    maxLines = 1,
                )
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
        style = typo().labelSmall,
        color = color,
        maxLines = 1,
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** A playlist on the YouTube account, shown live: tapping opens it, there is nothing to import. */
@Composable
private fun AccountPlaylistRow(
    source: ImportSource,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceArtwork(source, size = 56)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(source.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OriginTag(PlaylistOrigin.YOUTUBE)
                source.trackCount?.let { count ->
                    Spacer(Modifier.width(6.dp))
                    Text(pluralStringResource(Res.plurals.liked_songs_count, count, count), style = typo().bodySmall, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun NotImportedRow(
    source: ImportSource,
    onOpen: () -> Unit,
    onImport: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SourceArtwork(source, size = 56)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(source.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            if (source.isLikedSongs) {
                Text(stringResource(Res.string.liked_also_favorites), style = typo().labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Spacer(Modifier.height(2.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tag(stringResource(Res.string.playlists_not_imported), MaterialTheme.colorScheme.onSurfaceVariant)
                source.trackCount?.let { count ->
                    Spacer(Modifier.width(6.dp))
                    Text(pluralStringResource(Res.plurals.liked_songs_count, count, count), style = typo().bodySmall, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalButton(
            onClick = onImport,
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier.height(34.dp),
        ) {
            Text(
                stringResource(Res.string.import_button),
                style = typo().labelLarge,
                color = LocalContentColor.current,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SignInRow(
    text: org.jetbrains.compose.resources.StringResource,
    button: org.jetbrains.compose.resources.StringResource,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(stringResource(text), style = typo().bodyMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onClick) { Text(stringResource(button), color = LocalContentColor.current) }
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp))
    }
}



/** YouTube Music's Liked Music playlist. */
private const val YOUTUBE_LIKED_MUSIC_ID = "LM"
