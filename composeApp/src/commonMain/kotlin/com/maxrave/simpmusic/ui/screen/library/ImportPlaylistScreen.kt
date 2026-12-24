package com.maxrave.simpmusic.ui.screen.library

import simpmusic.composeapp.generated.resources.liked_also_added_favorites
import simpmusic.composeapp.generated.resources.liked_also_favorites
import simpmusic.composeapp.generated.resources.liked_synced_note
import simpmusic.composeapp.generated.resources.liked_in_favorites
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.eygraber.uri.toKmpUri
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.domain.data.model.importdata.ImportSource
import com.maxrave.domain.data.model.importdata.PlaylistImportProgress
import com.maxrave.simpmusic.expect.ui.filePickerResult
import com.maxrave.simpmusic.extension.ultraThinBarStyle
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.FileOpen
import com.maxrave.simpmusic.ui.icon.MusicNote
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.AppleMusicLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.SpotifyLoginDestination
import com.maxrave.simpmusic.ui.screen.home.ImportProgressDialog
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportPlaylistUiState
import com.maxrave.simpmusic.viewModel.ImportPlaylistViewModel
import com.maxrave.simpmusic.viewModel.ImportRun
import com.maxrave.simpmusic.viewModel.ImportViewModel
import com.maxrave.simpmusic.viewModel.key
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.import_added
import simpmusic.composeapp.generated.resources.import_apple_sign_in
import simpmusic.composeapp.generated.resources.import_button
import simpmusic.composeapp.generated.resources.import_done
import simpmusic.composeapp.generated.resources.import_done_button
import simpmusic.composeapp.generated.resources.import_failed
import simpmusic.composeapp.generated.resources.import_from_file
import simpmusic.composeapp.generated.resources.import_link_hint
import simpmusic.composeapp.generated.resources.import_link_invalid
import simpmusic.composeapp.generated.resources.import_matching
import simpmusic.composeapp.generated.resources.import_not_found
import simpmusic.composeapp.generated.resources.import_open_playlist
import simpmusic.composeapp.generated.resources.import_partial
import simpmusic.composeapp.generated.resources.import_playlist
import simpmusic.composeapp.generated.resources.import_playlist_n_of
import simpmusic.composeapp.generated.resources.import_playlists_from_other_apps
import simpmusic.composeapp.generated.resources.import_reading
import simpmusic.composeapp.generated.resources.import_selected
import simpmusic.composeapp.generated.resources.import_match_note
import simpmusic.composeapp.generated.resources.import_sign_out
import simpmusic.composeapp.generated.resources.import_spotify_sign_in
import simpmusic.composeapp.generated.resources.import_track_count
import simpmusic.composeapp.generated.resources.import_your_apple_music
import simpmusic.composeapp.generated.resources.import_your_spotify
import simpmusic.composeapp.generated.resources.log_in_to_apple_music
import simpmusic.composeapp.generated.resources.log_in_to_spotify
import simpmusic.composeapp.generated.resources.retry

/**
 * One place to bring a playlist in, whatever it comes from: a pasted YouTube Music, Spotify or Apple
 * Music link, the playlists of a signed-in account, or a file from the web converter. Every route
 * ends the same way, as a local playlist in the Library.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportPlaylistScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    initialLink: String,
    viewModel: ImportPlaylistViewModel = koinViewModel(),
    fileImportViewModel: ImportViewModel = koinViewModel(),
) {
    val hazeState = rememberHazeState()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val run by viewModel.run.collectAsStateWithLifecycle()
    val fileImportState by fileImportViewModel.importState.collectAsStateWithLifecycle()
    var appliedInitialLink by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialLink) {
        if (!appliedInitialLink && initialLink.isNotBlank()) {
            appliedInitialLink = true
            viewModel.setLink(initialLink)
        }
    }
    val fileLauncher = filePickerResult { uri -> uri?.let { fileImportViewModel.import(it.toKmpUri()) } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            contentPadding =
                PaddingValues(
                    top = innerPadding.calculateTopPadding() + 72.dp,
                    bottom = innerPadding.calculateBottomPadding() + 96.dp,
                ),
        ) {
            item(key = "link") { LinkSection(state, viewModel) }

            item(key = "spotify_header") {
                SectionHeader(stringResource(Res.string.import_your_spotify))
            }
            sourceSection(
                keyPrefix = "spotify",
                loggedIn = state.spotifyLoggedIn,
                loading = state.spotifyLoading,
                error = state.spotifyError,
                sources = state.spotifyLibrary,
                selected = state.selected,
                signInText = Res.string.import_spotify_sign_in,
                signInButton = Res.string.log_in_to_spotify,
                onSignIn = { navController.navigate(SpotifyLoginDestination) },
                onRetry = viewModel::loadSpotifyLibrary,
                onToggle = viewModel::toggle,
            )

            item(key = "apple_header") {
                Row(verticalAlignment = Alignment.Bottom) {
                    SectionHeader(stringResource(Res.string.import_your_apple_music))
                    Spacer(Modifier.weight(1f))
                    if (state.appleLoggedIn) {
                        TextButton(onClick = viewModel::signOutAppleMusic, modifier = Modifier.padding(end = 4.dp)) {
                            Text(stringResource(Res.string.import_sign_out), style = typo().labelMedium, color = LocalContentColor.current)
                        }
                    }
                }
            }
            sourceSection(
                keyPrefix = "apple",
                loggedIn = state.appleLoggedIn,
                loading = state.appleLoading,
                error = state.appleError,
                sources = state.appleLibrary,
                selected = state.selected,
                signInText = Res.string.import_apple_sign_in,
                signInButton = Res.string.log_in_to_apple_music,
                onSignIn = { navController.navigate(AppleMusicLoginDestination) },
                onRetry = viewModel::loadAppleLibrary,
                onToggle = viewModel::toggle,
            )

            item(key = "file_header") { SectionHeader(stringResource(Res.string.import_from_file)) }
            item(key = "file") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { fileLauncher.launch() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(SimpIcons.FileOpen, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(stringResource(Res.string.import_playlists_from_other_apps), style = typo().bodyMedium)
                }
            }
        }

        TopAppBar(
            modifier = Modifier.align(Alignment.TopCenter).hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
            title = { Text(stringResource(Res.string.import_playlist), style = typo().titleMedium) },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(SimpIcons.ArrowBackIosNew, Modifier.size(32.dp), true, tint = MaterialTheme.colorScheme.onSurface) {
                        navController.navigateUp()
                    }
                }
            },
            actions = {
                // In the bar rather than floating at the bottom, where the mini player and the
                // navigation bar can cover it.
                if (state.selected.isNotEmpty()) {
                    Button(
                        onClick = viewModel::importSelected,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.padding(end = 12.dp).height(36.dp),
                    ) {
                        Text(
                            stringResource(Res.string.import_selected, state.selected.size.toString()),
                            style = typo().labelLarge,
                            color = LocalContentColor.current,
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )

        fileImportState?.let { ImportProgressDialog(progress = it, onDismiss = fileImportViewModel::dismiss) }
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
private fun LinkSection(
    state: ImportPlaylistUiState,
    viewModel: ImportPlaylistViewModel,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = state.link,
            onValueChange = viewModel::setLink,
            label = { Text(stringResource(Res.string.import_link_hint)) },
            singleLine = true,
            isError = state.linkInvalid,
            supportingText =
                if (state.linkInvalid) {
                    { Text(stringResource(Res.string.import_link_invalid)) }
                } else {
                    null
                },
            trailingIcon =
                if (state.link.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.setLink("") }) {
                            Icon(SimpIcons.Close, contentDescription = null)
                        }
                    }
                } else {
                    null
                },
            modifier = Modifier.fillMaxWidth(),
        )
        val source = state.preview ?: state.linkSource
        if (source != null) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceArtwork(source, size = 64)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    when {
                        state.preview != null -> {
                            Text(state.preview.title, style = typo().titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(sourceSubtitle(state.preview), style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        state.previewLoading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)

                        state.previewError != null ->
                            Text(state.previewError, style = typo().bodySmall, color = MaterialTheme.colorScheme.error)

                        else -> Text(serviceName(source.service), style = typo().bodySmall)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = viewModel::importLink, enabled = !state.previewLoading) {
                    Text(stringResource(Res.string.import_button), color = LocalContentColor.current)
                }
            }
            if (source.service != ImportService.YOUTUBE) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.import_match_note, serviceName(source.service)), style = typo().bodySmall)
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.sourceSection(
    keyPrefix: String,
    loggedIn: Boolean,
    loading: Boolean,
    error: String?,
    sources: List<ImportSource>?,
    selected: Set<String>,
    signInText: org.jetbrains.compose.resources.StringResource,
    signInButton: org.jetbrains.compose.resources.StringResource,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
    onToggle: (ImportSource) -> Unit,
) {
    when {
        !loggedIn ->
            item(key = "${keyPrefix}_signin") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text(stringResource(signInText), style = typo().bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onSignIn) { Text(stringResource(signInButton), color = LocalContentColor.current) }
                }
            }

        loading && sources == null ->
            item(key = "${keyPrefix}_loading") {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
            }

        error != null && sources == null ->
            item(key = "${keyPrefix}_error") {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text(error, style = typo().bodySmall, color = MaterialTheme.colorScheme.error)
                    Row {
                        TextButton(onClick = onRetry) { Text(stringResource(Res.string.retry), color = LocalContentColor.current) }
                        // The usual reason is a session that has ended, which only signing in again fixes.
                        TextButton(onClick = onSignIn) { Text(stringResource(signInButton), color = LocalContentColor.current) }
                    }
                }
            }

        else ->
            items(sources.orEmpty(), key = { "${keyPrefix}_${it.key}" }) { source ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onToggle(source) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceArtwork(source, size = 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(source.title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(sourceSubtitle(source), style = typo().bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (source.isLikedSongs) {
                            Text(
                                stringResource(Res.string.liked_also_favorites),
                                style = typo().labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    Checkbox(checked = source.key in selected, onCheckedChange = { onToggle(source) })
                }
            }
    }
}

@Composable
internal fun SectionHeader(text: String) {
    Text(
        text = text,
        style = typo().labelMedium,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
internal fun SourceArtwork(
    source: ImportSource,
    size: Int,
) {
    val shape = RoundedCornerShape(6.dp)
    if (source.thumbnail.isNullOrBlank()) {
        Box(
            Modifier.size(size.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(SimpIcons.MusicNote, contentDescription = null, modifier = Modifier.size((size / 2).dp))
        }
    } else {
        AsyncImage(
            model = source.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            placeholder = rememberVectorPainter(SimpIcons.MusicNote),
            modifier = Modifier.size(size.dp).clip(shape),
        )
    }
}

private fun serviceName(service: ImportService) =
    when (service) {
        ImportService.SPOTIFY -> "Spotify"
        ImportService.APPLE_MUSIC -> "Apple Music"
        ImportService.YOUTUBE -> "YouTube Music"
    }

@Composable
internal fun sourceSubtitle(source: ImportSource): String =
    listOfNotNull(
        serviceName(source.service),
        source.owner?.takeIf { it.isNotBlank() },
        source.trackCount?.let { stringResource(Res.string.import_track_count, it.toString()) },
    ).joinToString(" · ")

@Composable
internal fun ImportRunDialog(
    run: ImportRun,
    onDismiss: () -> Unit,
    onOpen: (Long) -> Unit,
    onLogin: (ImportService) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (run.finished) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = run.finished, dismissOnClickOutside = run.finished),
        title = {
            Text(
                stringResource(if (run.finished) Res.string.import_done else Res.string.import_playlist),
                style = typo().titleSmall,
            )
        },
        text = {
            if (!run.finished) {
                Column {
                    if (run.count > 1) {
                        Text(
                            stringResource(Res.string.import_playlist_n_of, (run.index + 1).toString(), run.count.toString()),
                            style = typo().bodySmall,
                        )
                    }
                    Text(run.currentTitle, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    when (val p = run.progress) {
                        is PlaylistImportProgress.Matching -> {
                            Text(stringResource(Res.string.import_matching, p.done.toString(), p.total.toString()), style = typo().bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { if (p.total > 0) p.done.toFloat() / p.total else 0f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        else -> {
                            Text(stringResource(Res.string.import_reading), style = typo().bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    }
                }
            } else {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    run.results.forEachIndexed { i, result ->
                        if (i > 0) Spacer(Modifier.height(16.dp))
                        Text(result.title, style = typo().titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        when (val outcome = result.outcome) {
                            is PlaylistImportProgress.Done -> DoneDetails(outcome)

                            is PlaylistImportProgress.Error -> {
                                Text(
                                    "${stringResource(Res.string.import_failed)}: ${outcome.message}",
                                    style = typo().bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                outcome.needsLogin?.let { service ->
                                    TextButton(onClick = { onLogin(service) }) {
                                        Text(
                                            stringResource(
                                                if (service == ImportService.APPLE_MUSIC) {
                                                    Res.string.log_in_to_apple_music
                                                } else {
                                                    Res.string.log_in_to_spotify
                                                },
                                            ),
                                            color = LocalContentColor.current,
                                        )
                                    }
                                }
                            }

                            else -> {}
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (run.finished) {
                val single = run.results.singleOrNull()?.outcome as? PlaylistImportProgress.Done
                if (single != null) {
                    TextButton(onClick = { onOpen(single.localPlaylistId) }) {
                        Text(stringResource(Res.string.import_open_playlist), color = LocalContentColor.current)
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.import_done_button), color = LocalContentColor.current)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    stringResource(if (run.finished) Res.string.import_done_button else Res.string.cancel),
                    color = LocalContentColor.current,
                )
            }
        },
    )
}

@Composable
private fun DoneDetails(done: PlaylistImportProgress.Done) {
    var showMissing by remember { mutableStateOf(false) }
    Text(stringResource(Res.string.import_added, done.added.toString()), style = typo().bodyMedium)
    if (done.toFavorites) {
        Text(stringResource(Res.string.liked_also_added_favorites), style = typo().bodySmall)
    }
    done.partialOf?.let { total ->
        Text(
            stringResource(Res.string.import_partial, (done.added + done.unmatched.size).toString(), total.toString()),
            style = typo().bodySmall,
        )
    }
    if (done.unmatched.isNotEmpty()) {
        Text(
            stringResource(Res.string.import_not_found, done.unmatched.size.toString()),
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { showMissing = !showMissing }.padding(vertical = 4.dp),
        )
        if (showMissing) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                done.unmatched.forEach { Text("• $it", style = typo().bodySmall) }
            }
        }
    }
}

/** Opens the sign-in an import asked for. */
internal fun NavController.navigateToImportLogin(service: ImportService) {
    when (service) {
        ImportService.SPOTIFY -> navigate(SpotifyLoginDestination)
        ImportService.APPLE_MUSIC -> navigate(AppleMusicLoginDestination)
        ImportService.YOUTUBE -> navigate(LoginDestination)
    }
}

/**
 * Liked songs of a connected account. They are not imported as a playlist: they sync into
 * Favorites automatically, and this row says so instead of offering an Import button.
 */
@Composable
internal fun FavoritesSyncRow(
    title: String,
    cover: String?,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The service's own Liked cover, as the playlist looks there.
        SourceArtwork(ImportSource(ImportService.YOUTUBE, "LM", title, thumbnail = cover ?: YOUTUBE_LIKED_COVER), size = 56)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = typo().titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(Res.string.liked_in_favorites),
                    style = typo().labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(stringResource(Res.string.liked_synced_note), style = typo().bodySmall, maxLines = 2)
        }
    }
}

/** YouTube Music's Liked Music cover, used until the account list has been read. */
private const val YOUTUBE_LIKED_COVER = "https://www.gstatic.com/youtube/media/ytm/images/pbg/liked-songs-delhi-576.png"
