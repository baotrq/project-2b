package com.maxrave.simpmusic.ui.screen.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.navigation.NavController
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.domain.data.model.importdata.ImportSource
import com.maxrave.domain.data.model.importdata.PlaylistImportProgress
import com.maxrave.simpmusic.ui.navigation.destination.login.AppleMusicLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.SpotifyLoginDestination
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.ImportRun
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.import_added
import simpmusic.composeapp.generated.resources.import_done
import simpmusic.composeapp.generated.resources.import_done_button
import simpmusic.composeapp.generated.resources.import_failed
import simpmusic.composeapp.generated.resources.import_matching
import simpmusic.composeapp.generated.resources.import_not_found
import simpmusic.composeapp.generated.resources.import_open_playlist
import simpmusic.composeapp.generated.resources.import_partial
import simpmusic.composeapp.generated.resources.import_playlist
import simpmusic.composeapp.generated.resources.import_playlist_n_of
import simpmusic.composeapp.generated.resources.import_reading
import simpmusic.composeapp.generated.resources.import_track_count
import simpmusic.composeapp.generated.resources.liked_also_added_favorites
import simpmusic.composeapp.generated.resources.log_in_to_apple_music
import simpmusic.composeapp.generated.resources.log_in_to_spotify

internal fun serviceName(service: ImportService) =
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

/** YouTube Music's Liked Music cover, used until the account list has been read. */
internal const val YOUTUBE_LIKED_COVER = "https://www.gstatic.com/youtube/media/ytm/images/pbg/liked-songs-delhi-576.png"
