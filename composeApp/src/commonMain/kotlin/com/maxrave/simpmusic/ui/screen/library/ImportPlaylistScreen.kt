package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.eygraber.uri.toKmpUri
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.domain.data.model.importdata.ImportSource
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.expect.ui.filePickerResult
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.ServiceIcon
import com.maxrave.simpmusic.ui.component.detail.DetailInset
import com.maxrave.simpmusic.ui.component.detail.DetailTopBar
import com.maxrave.simpmusic.ui.component.detail.SearchCapsule
import com.maxrave.simpmusic.ui.component.detail.gridColumns
import com.maxrave.simpmusic.ui.component.detail.tileRows
import com.maxrave.simpmusic.ui.component.taste.libraryCardColor
import com.maxrave.simpmusic.ui.icon.ArrowForwardIos
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FileOpen
import com.maxrave.simpmusic.ui.icon.Link
import com.maxrave.simpmusic.ui.icon.MusicNote
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportFromDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportLinkDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.PlaylistsDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.LocalPlaylistDestination
import com.maxrave.simpmusic.ui.screen.home.ImportProgressDialog
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportPlaylistViewModel
import com.maxrave.simpmusic.viewModel.ImportViewModel
import com.maxrave.simpmusic.viewModel.key
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.import_already_here
import simpmusic.composeapp.generated.resources.import_button
import simpmusic.composeapp.generated.resources.import_choose_playlists
import simpmusic.composeapp.generated.resources.import_choose_service
import simpmusic.composeapp.generated.resources.import_choose_service_note
import simpmusic.composeapp.generated.resources.import_file_card
import simpmusic.composeapp.generated.resources.import_file_note
import simpmusic.composeapp.generated.resources.import_from
import simpmusic.composeapp.generated.resources.import_link_card
import simpmusic.composeapp.generated.resources.import_link_hint
import simpmusic.composeapp.generated.resources.import_link_invalid
import simpmusic.composeapp.generated.resources.import_link_note
import simpmusic.composeapp.generated.resources.import_match_note
import simpmusic.composeapp.generated.resources.import_nothing_there
import simpmusic.composeapp.generated.resources.import_or
import simpmusic.composeapp.generated.resources.import_pick_first
import simpmusic.composeapp.generated.resources.import_playlists_button
import simpmusic.composeapp.generated.resources.import_select_all
import simpmusic.composeapp.generated.resources.import_select_none
import simpmusic.composeapp.generated.resources.import_service_apple_note
import simpmusic.composeapp.generated.resources.import_service_spotify_note
import simpmusic.composeapp.generated.resources.import_service_youtube_note
import simpmusic.composeapp.generated.resources.import_sign_in_note
import simpmusic.composeapp.generated.resources.import_sign_out
import simpmusic.composeapp.generated.resources.liked_also_favorites
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.log_in_to_apple_music
import simpmusic.composeapp.generated.resources.log_in_to_spotify
import simpmusic.composeapp.generated.resources.retry

/*
 * Bringing playlists in, one question a page: where the music is, then which playlists. The steps
 * and their look follow Mochy Music's import (GPL-3.0, github.com/realidkroo/Mochy-Music). Each
 * step is a page of its own, so going back slides like everywhere else.
 */

/** The first page: which service, or a link, or a file. */
@Composable
fun ImportPlaylistScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    fileImportViewModel: ImportViewModel = koinViewModel(),
) {
    val fileImportState by fileImportViewModel.importState.collectAsStateWithLifecycle()
    val fileLauncher = filePickerResult { uri -> uri?.let { fileImportViewModel.import(it.toKmpUri()) } }

    ImportPage(
        innerPadding = innerPadding,
        navController = navController,
        badge = { Badge(SimpIcons.Download) },
        title = stringResource(Res.string.import_choose_service),
        subtitle = stringResource(Res.string.import_choose_service_note),
    ) {
        item(key = "services") {
            Cards {
                ServiceCard(ImportService.SPOTIFY, stringResource(Res.string.import_service_spotify_note)) {
                    navController.navigate(ImportFromDestination(ImportService.SPOTIFY.name))
                }
                ServiceCard(ImportService.APPLE_MUSIC, stringResource(Res.string.import_service_apple_note)) {
                    navController.navigate(ImportFromDestination(ImportService.APPLE_MUSIC.name))
                }
                // A YouTube account's playlists are shown live, so there is nothing to copy.
                ServiceCard(ImportService.YOUTUBE, stringResource(Res.string.import_service_youtube_note)) {
                    navController.navigate(PlaylistsDestination)
                }
                OrLine()
                ChoiceCard(
                    icon = { Badge(SimpIcons.Link) },
                    title = stringResource(Res.string.import_link_card),
                    note = stringResource(Res.string.import_link_note),
                ) { navController.navigate(ImportLinkDestination) }
                ChoiceCard(
                    icon = { Badge(SimpIcons.FileOpen) },
                    title = stringResource(Res.string.import_file_card),
                    note = stringResource(Res.string.import_file_note),
                ) { fileLauncher.launch() }
            }
        }
    }
    fileImportState?.let { ImportProgressDialog(progress = it, onDismiss = fileImportViewModel::dismiss) }
}

/** The second page: signing in when that is still to do, then the account's playlists as covers to tick. */
@Composable
fun ImportFromScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    service: ImportService,
    viewModel: ImportPlaylistViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val local by viewModel.localPlaylists.collectAsStateWithLifecycle()
    val apple = service == ImportService.APPLE_MUSIC
    val signedIn = if (apple) state.appleLoggedIn else state.spotifyLoggedIn
    val sources = if (apple) state.appleLibrary else state.spotifyLibrary
    val error = if (apple) state.appleError else state.spotifyError
    val retry = if (apple) viewModel::loadAppleLibrary else viewModel::loadSpotifyLibrary
    val here = local.orEmpty().mapNotNull { it.sourceKey }.toSet()
    val signInLabel = stringResource(if (apple) Res.string.log_in_to_apple_music else Res.string.log_in_to_spotify)
    val name = serviceName(service)
    val columns = (gridColumns() - 1).coerceAtLeast(2)
    val new = sources.orEmpty().filter { it.key !in here }
    val allTicked = new.isNotEmpty() && new.all { it.key in state.selected }

    ImportPage(
        innerPadding = innerPadding,
        navController = navController,
        badge = { ServiceIcon(service, 48.dp) },
        title = stringResource(if (signedIn) Res.string.import_choose_playlists else Res.string.import_from, name),
        subtitle = if (signedIn) stringResource(Res.string.import_match_note, name) else stringResource(Res.string.import_sign_in_note, name),
        footer =
            when {
                !signedIn -> {
                    { WideButton(signInLabel) { navController.navigateToImportLogin(service) } }
                }

                !sources.isNullOrEmpty() -> {
                    {
                        WideButton(
                            text =
                                if (state.selected.isEmpty()) {
                                    stringResource(Res.string.import_pick_first)
                                } else {
                                    pluralStringResource(Res.plurals.import_playlists_button, state.selected.size, state.selected.size)
                                },
                            enabled = state.selected.isNotEmpty(),
                            onClick = viewModel::importSelected,
                        )
                    }
                }

                else -> null
            },
    ) {
        when {
            !signedIn -> Unit

            sources == null && error != null ->
                item(key = "error") {
                    Column(Modifier.padding(horizontal = DetailInset)) {
                        Text(error, style = typo().bodyMedium, color = MaterialTheme.colorScheme.error)
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallButton(stringResource(Res.string.retry), retry)
                            // The usual reason is a session that has ended, which only signing in again fixes.
                            SmallButton(signInLabel) { navController.navigateToImportLogin(service) }
                        }
                    }
                }

            sources == null ->
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(30.dp), color = MaterialTheme.colorScheme.onBackground, strokeWidth = 3.dp)
                    }
                }

            sources.isEmpty() ->
                item(key = "empty") {
                    Text(stringResource(Res.string.import_nothing_there), style = typo().bodyMedium, modifier = Modifier.padding(horizontal = DetailInset))
                }

            else -> {
                item(key = "select") {
                    Row(Modifier.padding(horizontal = DetailInset).padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallButton(stringResource(if (allTicked) Res.string.import_select_none else Res.string.import_select_all)) {
                            viewModel.select(if (allTicked) emptyList() else new)
                        }
                        if (apple) SmallButton(stringResource(Res.string.import_sign_out), viewModel::signOutAppleMusic)
                    }
                }
                tileRows(sources, columns, key = { it.key }) { source, modifier ->
                    PickTile(source, ticked = source.key in state.selected, alreadyHere = source.key in here, modifier) { viewModel.toggle(source) }
                }
            }
        }
    }
    RunDialog(viewModel, navController)
}

/** A pasted link: what it is, then one button. */
@Composable
fun ImportLinkScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    initialLink: String,
    viewModel: ImportPlaylistViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var appliedInitialLink by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialLink) {
        if (!appliedInitialLink && initialLink.isNotBlank()) {
            appliedInitialLink = true
            viewModel.setLink(initialLink)
        }
    }
    val source = state.preview ?: state.linkSource

    ImportPage(
        innerPadding = innerPadding,
        navController = navController,
        badge = { Badge(SimpIcons.Link) },
        title = stringResource(Res.string.import_link_card),
        subtitle = stringResource(Res.string.import_link_note),
        footer = source?.let { { WideButton(stringResource(Res.string.import_button), enabled = !state.previewLoading, onClick = viewModel::importLink) } },
    ) {
        item(key = "field") {
            Column(Modifier.padding(horizontal = DetailInset)) {
                SearchCapsule(state.link, viewModel::setLink, stringResource(Res.string.import_link_hint))
                if (state.linkInvalid) {
                    Text(
                        stringResource(Res.string.import_link_invalid),
                        style = typo().bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 18.dp, top = 8.dp),
                    )
                }
            }
        }
        if (source != null) {
            item(key = "preview") {
                Card(Modifier.padding(horizontal = DetailInset).padding(top = 16.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        SourceCover(source, Modifier.size(92.dp).clip(RoundedCornerShape(14.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            val preview = state.preview
                            when {
                                preview != null -> {
                                    Text(preview.title, style = typo().labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(sourceSubtitle(preview), style = typo().bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }

                                state.previewError != null ->
                                    Text(state.previewError.orEmpty(), style = typo().bodyMedium, color = MaterialTheme.colorScheme.error)

                                else -> CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onSurface, strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
            if (source.service != ImportService.YOUTUBE) {
                item(key = "note") {
                    Text(
                        stringResource(Res.string.import_match_note, serviceName(source.service)),
                        style = typo().bodyMedium,
                        modifier = Modifier.padding(horizontal = DetailInset).padding(top = 12.dp),
                    )
                }
            }
        }
    }
    RunDialog(viewModel, navController)
}

/** What every step shares: a badge, a big title, a line under it, and the button that goes on at the bottom. */
@Composable
private fun ImportPage(
    innerPadding: PaddingValues,
    navController: NavController,
    badge: @Composable () -> Unit,
    title: String,
    subtitle: String,
    listState: LazyListState = rememberLazyListState(),
    footer: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = innerPadding) {
            item(key = "header") {
                Column(Modifier.padding(start = DetailInset, top = 66.dp, end = DetailInset, bottom = 22.dp)) {
                    badge()
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = title,
                        style = typo().titleLarge.copy(fontSize = scaledSp(30), lineHeight = scaledSp(35), letterSpacing = (-0.03).em),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(subtitle, style = typo().bodyMedium, modifier = Modifier.padding(top = 6.dp))
                }
            }
            content()
            item(key = "end") { EndOfPage(withoutCredit = true) }
        }
        VerticalScrollBar(
            scrollState = listState,
            modifier = Modifier.padding(top = innerPadding.calculateTopPadding(), bottom = DesktopMiniPlayerClearance),
        )
        if (footer != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to background.copy(alpha = 0f), 0.35f to background))
                    .padding(start = DetailInset, top = 34.dp, end = DetailInset, bottom = innerPadding.calculateBottomPadding() + 14.dp),
                contentAlignment = Alignment.Center,
            ) { footer() }
        }
        DetailTopBar(listState = listState, pageColor = background, onBack = { navController.navigateUp() })
    }
}

@Composable
private fun RunDialog(
    viewModel: ImportPlaylistViewModel,
    navController: NavController,
) {
    val run by viewModel.run.collectAsStateWithLifecycle()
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
private fun Cards(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(horizontal = DetailInset), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(libraryCardColor())
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) { content() }
}

@Composable
private fun ServiceCard(
    service: ImportService,
    note: String,
    onClick: () -> Unit,
) {
    ChoiceCard(icon = { ServiceIcon(service, 46.dp) }, title = serviceName(service), note = note, onClick = onClick)
}

@Composable
private fun ChoiceCard(
    icon: @Composable () -> Unit,
    title: String,
    note: String,
    onClick: () -> Unit,
) {
    Card(onClick = onClick) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = typo().labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(note, style = typo().bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Icon(SimpIcons.ArrowForwardIos, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        }
    }
}

/** A plain glyph on the tile a service's own icon would have. */
@Composable
private fun Badge(icon: ImageVector) {
    Box(
        Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun OrLine() {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        val line = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)
        Box(Modifier.weight(1f).height(1.dp).background(line))
        Text(stringResource(Res.string.import_or), style = typo().bodyMedium, modifier = Modifier.padding(horizontal = 14.dp))
        Box(Modifier.weight(1f).height(1.dp).background(line))
    }
}

@Composable
private fun WideButton(
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val fill = MaterialTheme.colorScheme.onBackground
    Box(
        Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(if (enabled) fill else MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = typo().labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun SmallButton(
    text: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = typo().labelSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1) }
}

@Composable
private fun PickTile(
    source: ImportSource,
    ticked: Boolean,
    alreadyHere: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val ink = MaterialTheme.colorScheme.onBackground
    // Rounded at the top only: rounded below, it would cut into the text.
    Column(modifier.clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).clickable(onClick = onClick)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .graphicsLayer {
                    val scale = if (ticked) 0.94f else 1f
                    scaleX = scale
                    scaleY = scale
                }.clip(shape)
                .then(if (ticked) Modifier.border(3.dp, ink, shape) else Modifier),
        ) {
            SourceCover(source, Modifier.fillMaxSize().graphicsLayer { alpha = if (alreadyHere && !ticked) 0.5f else 1f })
            if (ticked) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).size(28.dp).clip(CircleShape).background(ink),
                    contentAlignment = Alignment.Center,
                ) { Icon(SimpIcons.Check, null, tint = MaterialTheme.colorScheme.background, modifier = Modifier.size(18.dp)) }
            }
        }
        Text(
            source.title,
            style = typo().labelSmall,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            text =
                when {
                    alreadyHere -> stringResource(Res.string.import_already_here)
                    source.isLikedSongs -> stringResource(Res.string.liked_also_favorites)
                    else -> source.trackCount?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) } ?: source.owner.orEmpty()
                },
            style = typo().bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A playlist's cover, or a heart for liked songs and a note for one without a picture. */
@Composable
private fun SourceCover(
    source: ImportSource,
    modifier: Modifier,
) {
    if (source.thumbnail.isNullOrBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            Icon(
                if (source.isLikedSongs) SimpIcons.Favorite else SimpIcons.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxSize(0.36f),
            )
        }
    } else {
        AsyncImage(source.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}
