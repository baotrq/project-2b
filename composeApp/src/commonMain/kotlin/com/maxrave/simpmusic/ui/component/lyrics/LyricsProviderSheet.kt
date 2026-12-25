package com.maxrave.simpmusic.ui.component.lyrics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.maxrave.domain.data.model.lyrics.LyricsSource
import com.maxrave.domain.data.model.metadata.YouTubeCaptionTrack
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.ui.screen.player.content.stripRichSyncTimestamps
import com.maxrave.simpmusic.lyricsfix.LyricsFixes
import com.maxrave.simpmusic.playbacksync.SongLyricsSync
import com.maxrave.simpmusic.ui.component.EndOfModalBottomSheet
import com.maxrave.simpmusic.ui.component.LyricsSheetHeader
import com.maxrave.simpmusic.ui.component.SheetSurface
import com.maxrave.simpmusic.ui.component.SurfaceDarkColors
import com.maxrave.simpmusic.ui.component.VoteLyricsDialog
import com.maxrave.simpmusic.ui.component.rememberSurfaceDarkColors
import com.maxrave.simpmusic.ui.icon.Add
import com.maxrave.simpmusic.ui.icon.AutoAwesome
import com.maxrave.simpmusic.ui.icon.Block
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.Delete
import com.maxrave.simpmusic.ui.icon.Groups
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.ThumbsUpDown
import com.maxrave.simpmusic.ui.icon.TouchApp
import com.maxrave.simpmusic.ui.screen.player.content.canVote
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.EXTRA_LYRICS_SOURCES
import com.maxrave.simpmusic.viewModel.LyricsProvider
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.SourceLyrics
import com.maxrave.simpmusic.viewModel.provider
import com.maxrave.simpmusic.viewModel.sourceId
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.add_lyrics
import simpmusic.composeapp.generated.resources.add_lyrics_box_description
import simpmusic.composeapp.generated.resources.better_lyrics
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.kugou
import simpmusic.composeapp.generated.resources.line_synced
import simpmusic.composeapp.generated.resources.lrc_red
import simpmusic.composeapp.generated.resources.lrclib
import simpmusic.composeapp.generated.resources.lyrics_fix_failed
import simpmusic.composeapp.generated.resources.lyrics_fix_published
import simpmusic.composeapp.generated.resources.lyrics_fix_sent
import simpmusic.composeapp.generated.resources.lyrics_fix_share
import simpmusic.composeapp.generated.resources.lyrics_fix_share_description
import simpmusic.composeapp.generated.resources.lyrics_fix_share_description_admin
import simpmusic.composeapp.generated.resources.lyrics_fix_share_message
import simpmusic.composeapp.generated.resources.lyrics_fix_share_title
import simpmusic.composeapp.generated.resources.lyrics_fix_too_many
import simpmusic.composeapp.generated.resources.lyrics_provider_community
import simpmusic.composeapp.generated.resources.lyrics_provider_custom
import simpmusic.composeapp.generated.resources.lyrics_provider_none
import simpmusic.composeapp.generated.resources.lyrics_provider_sheet
import simpmusic.composeapp.generated.resources.lyrics_source_automatic
import simpmusic.composeapp.generated.resources.lyrics_source_automatic_description
import simpmusic.composeapp.generated.resources.lyrics_source_checking
import simpmusic.composeapp.generated.resources.lyrics_source_in_use
import simpmusic.composeapp.generated.resources.lyrics_source_not_found
import simpmusic.composeapp.generated.resources.lyrics_source_plain
import simpmusic.composeapp.generated.resources.lyrics_source_saved
import simpmusic.composeapp.generated.resources.megalobiz
import simpmusic.composeapp.generated.resources.netease
import simpmusic.composeapp.generated.resources.rate_lyrics
import simpmusic.composeapp.generated.resources.rich_synced
import simpmusic.composeapp.generated.resources.search_lyrics_by_another_title
import simpmusic.composeapp.generated.resources.send
import simpmusic.composeapp.generated.resources.simpmusic_lyrics
import simpmusic.composeapp.generated.resources.spotify
import simpmusic.composeapp.generated.resources.tap_along
import simpmusic.composeapp.generated.resources.tap_along_description
import simpmusic.composeapp.generated.resources.tap_along_remove
import simpmusic.composeapp.generated.resources.unison
import simpmusic.composeapp.generated.resources.youlyplus
import simpmusic.composeapp.generated.resources.youtube_music_lyrics
import simpmusic.composeapp.generated.resources.youtube_transcript
import simpmusic.composeapp.generated.resources.youtube_transcript_loading
import simpmusic.composeapp.generated.resources.youtube_transcript_none
import simpmusic.composeapp.generated.resources.youtube_transcript_sung_language

/** What asking one source for the song has come to. */
private sealed interface SourceCheck {
    data object Checking : SourceCheck

    data object NotFound : SourceCheck

    class Found(
        val lyrics: SourceLyrics,
    ) : SourceCheck
}

/**
 * Everything about the lyrics of the song playing, in one sheet: adding one's own, which sources have the song and
 * how well timed, and what to do about lyrics that are wrong. Laid out after Mochy Music's (GPL-3.0,
 * github.com/realidkroo/Mochy-Music).
 *
 * Every source is asked when the sheet opens. A tap shows what was found at once and makes it this song's source;
 * the sheet stays, so sources can be tried one after another.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsProviderSheet(
    videoId: String,
    onDismiss: () -> Unit,
    onAddLyrics: (() -> Unit)?,
    onFindLyrics: (() -> Unit)?,
    onTapAlong: (lines: List<String>) -> Unit,
    sharedViewModel: SharedViewModel = koinInject(),
    dataStoreManager: DataStoreManager = koinInject(),
) {
    val screenData by sharedViewModel.nowPlayingScreenData.collectAsStateWithLifecycle()
    val lyricsData = screenData.lyricsData?.takeIf { it.videoId == videoId }
    // The source chosen for this song; empty while it is on Automatic.
    val chosen by remember(videoId) { sharedViewModel.songLyricsProvider(videoId) }.collectAsState(null)
    val hasOwnLyrics by produceState(false, videoId, lyricsData?.lyricsProvider) { value = sharedViewModel.hasOwnLyrics(videoId) }
    val isFixAdmin by produceState(false, dataStoreManager) { value = LyricsFixes.isAdmin(dataStoreManager) }
    val settings by dataStoreManager.lyricsSources.collectAsState(emptyList())
    val spotifyCookie by dataStoreManager.spdc.collectAsState("")
    val sources =
        remember(settings, spotifyCookie) {
            if (settings.isEmpty()) {
                emptyList()
            } else {
                settings.map { it.source }.filter { it != LyricsSource.SPOTIFY || spotifyCookie.isNotEmpty() }.map { it.id } + EXTRA_LYRICS_SOURCES
            }
        }

    val checks = remember(videoId) { mutableStateMapOf<String, SourceCheck>() }
    LaunchedEffect(videoId, sources) {
        val gate = Semaphore(SOURCES_AT_ONCE)
        for (id in sources) {
            if (checks[id] != null) continue
            checks[id] = SourceCheck.Checking
            launch {
                checks[id] =
                    gate.withPermit {
                        // What is on screen came from this source a moment ago: no need to ask again.
                        val onScreen = sharedViewModel.shownLyrics(videoId)?.takeIf { it.provider.sourceId == id }
                        (onScreen ?: sharedViewModel.lyricsFromSource(videoId, id))?.let { SourceCheck.Found(it) } ?: SourceCheck.NotFound
                    }
            }
        }
    }

    // On the owner's devices (admin key), what this sheet was closed on is published by itself. Only a choice
    // made here counts, so opening it to look publishes nothing.
    var pickedHere by remember(videoId) { mutableStateOf(false) }
    DisposableEffect(videoId) {
        onDispose { if (pickedHere) sharedViewModel.autoPublishLyricsFix(videoId) }
    }

    var showVoteDialog by remember { mutableStateOf(false) }
    var confirmShareFix by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val inUse = lyricsData?.lyricsProvider?.sourceId

    val choose = { id: String ->
        pickedHere = true
        sharedViewModel.setSongLyricsProvider(videoId, id)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        contentColor = Color.Transparent,
        dragHandle = null,
        scrimColor = Color.Black.copy(alpha = .5f),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Box(modifier = Modifier.statusBarsPadding()) {
            SheetSurface {
                val colors = rememberSurfaceDarkColors()
                LyricsSheetHeader(
                    title = stringResource(Res.string.lyrics_provider_sheet),
                    colors = colors,
                    onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
                )
                Box {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (onAddLyrics != null) {
                            item(key = "add") { AddLyricsBox(colors = colors, onClick = onAddLyrics) }
                        }
                        // Lyrics no source in the list gave: the user's own, a fix shared by someone, or the saved copy.
                        val ownInUse = lyricsData?.lyricsProvider == LyricsProvider.CUSTOM
                        if (hasOwnLyrics || ownInUse) {
                            item(key = "own") {
                                SourceRow(
                                    name = LyricsProvider.CUSTOM.label(),
                                    status = if (ownInUse) stringResource(Res.string.lyrics_source_in_use) else "",
                                    dot = FOUND_DOT,
                                    inUse = ownInUse,
                                    colors = colors,
                                    onClick = {
                                        pickedHere = true
                                        sharedViewModel.useOwnLyrics(videoId)
                                    },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                        lyricsData?.lyricsProvider?.takeIf { it == LyricsProvider.COMMUNITY || it == LyricsProvider.OFFLINE }?.let { provider ->
                            item(key = "other") {
                                SourceRow(
                                    name = provider.label(),
                                    status = stringResource(Res.string.lyrics_source_in_use),
                                    dot = FOUND_DOT,
                                    inUse = true,
                                    colors = colors,
                                    onClick = null,
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                        // Sources with lyrics first, each group in the user's own order.
                        val rows = sources.sortedBy { if (it == inUse) 0 else checks[it].rank() }
                        items(rows, key = { it }) { id ->
                            val check = checks[id] ?: SourceCheck.Checking
                            val used = id == inUse
                            Column(modifier = Modifier.animateItem()) {
                                SourceRow(
                                    name = sourceName(id),
                                    status = if (used) stringResource(Res.string.lyrics_source_in_use) else check.status(),
                                    dot = if (used) FOUND_DOT else check.dot(),
                                    inUse = used,
                                    colors = colors,
                                    onClick =
                                        when {
                                            used -> {
                                                {
                                                    // Already showing: this only keeps the song on it from now on.
                                                    sharedViewModel.shownLyrics(videoId)?.let {
                                                        pickedHere = true
                                                        sharedViewModel.useLyricsFrom(videoId, id, it)
                                                    }
                                                }
                                            }
                                            check is SourceCheck.Found -> {
                                                {
                                                    pickedHere = true
                                                    sharedViewModel.useLyricsFrom(videoId, id, check.lyrics)
                                                }
                                            }
                                            else -> null
                                        },
                                )
                                if (id == DataStoreManager.YOUTUBE && (used || chosen == id)) {
                                    TranscriptTracks(videoId, sharedViewModel, colors, onPick = { pickedHere = true })
                                }
                            }
                        }
                        item(key = "automatic") {
                            OptionRow(
                                icon = SimpIcons.AutoAwesome,
                                title = stringResource(Res.string.lyrics_source_automatic),
                                subtitle = stringResource(Res.string.lyrics_source_automatic_description),
                                selected = chosen.isNullOrEmpty() && lyricsData?.isPicked != true && lyricsData?.lyricsProvider != LyricsProvider.CUSTOM,
                                colors = colors,
                                onClick = { choose("") },
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                        item(key = "none") {
                            OptionRow(
                                icon = SimpIcons.Block,
                                title = stringResource(Res.string.lyrics_provider_none),
                                selected = chosen == SongLyricsSync.NO_LYRICS && lyricsData == null,
                                colors = colors,
                                onClick = { choose(SongLyricsSync.NO_LYRICS) },
                            )
                        }
                        if (onFindLyrics != null) {
                            item(key = "find") {
                                OptionRow(SimpIcons.Search, stringResource(Res.string.search_lyrics_by_another_title), colors, onFindLyrics)
                            }
                        }
                        // Offered with no lyrics at all too: the lines can be typed in there.
                        item(key = "tap_along") {
                            OptionRow(
                                icon = SimpIcons.TouchApp,
                                title = stringResource(Res.string.tap_along),
                                subtitle = stringResource(Res.string.tap_along_description),
                                colors = colors,
                                onClick = {
                                    val richSynced = lyricsData?.lyrics?.syncType == "RICH_SYNCED"
                                    onTapAlong(
                                        lyricsData
                                            ?.lyrics
                                            ?.lines
                                            .orEmpty()
                                            .map { (if (richSynced) it.words.stripRichSyncTimestamps() else it.words).trim() }
                                            .filter { it.isNotEmpty() },
                                    )
                                },
                            )
                        }
                        // Only SimpMusic's own lyrics and translations take votes.
                        if (lyricsData.canVote()) {
                            item(key = "rate") {
                                OptionRow(SimpIcons.ThumbsUpDown, stringResource(Res.string.rate_lyrics), colors, { showVoteDialog = true })
                            }
                        }
                        if (ownInUse) {
                            item(key = "remove_own") {
                                OptionRow(
                                    icon = SimpIcons.Delete,
                                    title = stringResource(Res.string.tap_along_remove),
                                    colors = colors,
                                    onClick = { sharedViewModel.deleteCustomLyrics(videoId) },
                                )
                            }
                        }
                        // A fix made here (own lyrics, a source, or no lyrics) can go to every install.
                        if (ownInUse || !chosen.isNullOrEmpty()) {
                            item(key = "share_fix") {
                                OptionRow(
                                    icon = SimpIcons.Groups,
                                    title = stringResource(Res.string.lyrics_fix_share),
                                    subtitle =
                                        stringResource(
                                            if (isFixAdmin) Res.string.lyrics_fix_share_description_admin else Res.string.lyrics_fix_share_description,
                                        ),
                                    colors = colors,
                                    onClick = { confirmShareFix = true },
                                )
                            }
                        }
                        item(key = "end") { EndOfModalBottomSheet() }
                    }
                    VerticalScrollBar(scrollState = listState, modifier = Modifier.matchParentSize())
                }
                if (confirmShareFix) {
                    ShareFixDialog(videoId, sharedViewModel, colors, onDismiss = { confirmShareFix = false })
                }
            }
        }
    }

    if (showVoteDialog) {
        val lyricsVoteState by sharedViewModel.lyricsVoteState.collectAsStateWithLifecycle()
        val translatedVoteState by sharedViewModel.translatedVoteState.collectAsStateWithLifecycle()
        VoteLyricsDialog(
            canVoteLyrics = lyricsData?.lyricsProvider == LyricsProvider.SIMPMUSIC && lyricsData.lyrics.simpMusicLyrics != null,
            canVoteTranslatedLyrics =
                lyricsData?.translatedLyrics?.second == LyricsProvider.SIMPMUSIC &&
                    lyricsData.translatedLyrics.first.simpMusicLyrics != null,
            lyricsVoteState = lyricsVoteState,
            translatedLyricsVoteState = translatedVoteState,
            onVoteLyrics = { sharedViewModel.voteLyrics(it) },
            onVoteTranslatedLyrics = { sharedViewModel.voteTranslatedLyrics(it) },
            onDismiss = { showVoteDialog = false },
        )
    }
}

/** The lyrics on screen for [videoId], as what a source would have answered. */
private fun SharedViewModel.shownLyrics(videoId: String): SourceLyrics? =
    nowPlayingScreenData.value.lyricsData?.takeIf { it.videoId == videoId }?.let { shown ->
        SourceLyrics(
            lyrics = shown.lyrics,
            translated = shown.translatedLyrics?.takeIf { it.second == shown.lyricsProvider && it.second == LyricsProvider.YOUTUBE }?.first,
            provider = shown.lyricsProvider,
        )
    }

private fun SourceCheck?.rank(): Int =
    when (this) {
        is SourceCheck.Found -> 0
        SourceCheck.NotFound -> 2
        SourceCheck.Checking, null -> 1
    }

private fun SourceCheck.dot(): Color =
    when (this) {
        is SourceCheck.Found -> FOUND_DOT
        SourceCheck.NotFound -> NOT_FOUND_DOT
        SourceCheck.Checking -> CHECKING_DOT
    }

@Composable
private fun SourceCheck.status(): String =
    stringResource(
        when (this) {
            SourceCheck.Checking -> Res.string.lyrics_source_checking
            SourceCheck.NotFound -> Res.string.lyrics_source_not_found
            is SourceCheck.Found ->
                when (lyrics.lyrics.syncType) {
                    "RICH_SYNCED" -> Res.string.rich_synced
                    "LINE_SYNCED" -> Res.string.line_synced
                    else -> Res.string.lyrics_source_plain
                }
        },
    )

@Composable
private fun AddLyricsBox(
    colors: SurfaceDarkColors,
    onClick: () -> Unit,
) {
    val outline = colors.subtitle.copy(alpha = 0.5f)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(ROW_SHAPE)
                .clickable(role = Role.Button, onClick = onClick)
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(ROW_CORNER.toPx() - stroke / 2),
                        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                    )
                }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = SimpIcons.Add, contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = stringResource(Res.string.add_lyrics), style = typo().titleSmall, color = colors.content)
            Text(text = stringResource(Res.string.add_lyrics_box_description), style = typo().bodySmall, color = colors.subtitle)
        }
    }
}

/** A null [onClick]: there is nothing to choose, so the row is dimmed unless it is the one [inUse]. */
@Composable
private fun SourceRow(
    name: String,
    status: String,
    dot: Color,
    inUse: Boolean,
    colors: SurfaceDarkColors,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ROW_SHAPE)
                .background(colors.content.copy(alpha = 0.07f))
                .selectable(selected = inUse, enabled = onClick != null, role = Role.RadioButton, onClick = { onClick?.invoke() })
                .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(8.dp).background(dot, CircleShape))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = name,
            style = typo().titleSmall,
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alpha(if (inUse || onClick != null) 1f else 0.5f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = status, style = typo().bodySmall, color = if (inUse) colors.content else colors.subtitle, maxLines = 1)
    }
}

@Composable
internal fun OptionRow(
    icon: ImageVector,
    title: String,
    colors: SurfaceDarkColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(ROW_SHAPE)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = colors.content, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = typo().titleSmall, color = colors.content)
            if (subtitle != null) Text(text = subtitle, style = typo().bodySmall, color = colors.subtitle)
        }
        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = SimpIcons.Check,
                contentDescription = stringResource(Res.string.lyrics_source_in_use),
                tint = colors.content,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** The transcripts this video has. YouTube lists them in no useful order, so the sung language is the default. */
@Composable
private fun TranscriptTracks(
    videoId: String,
    sharedViewModel: SharedViewModel,
    colors: SurfaceDarkColors,
    onPick: () -> Unit,
) {
    val captionTrack by remember(videoId) { sharedViewModel.songCaptionTrack(videoId) }.collectAsState(null)
    val found by produceState<List<YouTubeCaptionTrack>?>(null, videoId) { value = sharedViewModel.youTubeCaptionTracks(videoId) }
    val tracks = found
    Column(modifier = Modifier.padding(start = 22.dp, top = 4.dp)) {
        if (tracks.isNullOrEmpty()) {
            Text(
                text = stringResource(if (tracks == null) Res.string.youtube_transcript_loading else Res.string.youtube_transcript_none),
                style = typo().bodySmall,
                color = colors.subtitle,
                modifier = Modifier.padding(4.dp),
            )
        } else {
            val picked = captionTrack.orEmpty().takeIf { id -> tracks.any { it.id == id } }.orEmpty()
            val options = listOf("" to stringResource(Res.string.youtube_transcript_sung_language)) + tracks.map { it.id to it.name }
            options.forEach { (id, name) ->
                val pick = {
                    onPick()
                    sharedViewModel.setSongCaptionTrack(videoId, id)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().clip(ROW_SHAPE).clickable(onClick = pick),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = picked == id, onClick = pick)
                    Text(text = name, style = typo().bodySmall, color = colors.content, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ShareFixDialog(
    videoId: String,
    sharedViewModel: SharedViewModel,
    colors: SurfaceDarkColors,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.container,
        title = { Text(text = stringResource(Res.string.lyrics_fix_share_title), style = typo().titleMedium) },
        text = { Text(text = stringResource(Res.string.lyrics_fix_share_message), style = typo().bodyMedium) },
        confirmButton = {
            TextButton(
                enabled = !sending,
                onClick = {
                    sending = true
                    scope.launch {
                        val message =
                            when (sharedViewModel.shareLyricsFix(videoId)) {
                                LyricsFixes.SendResult.SUGGESTED -> Res.string.lyrics_fix_sent
                                LyricsFixes.SendResult.PUBLISHED, LyricsFixes.SendResult.REMOVED -> Res.string.lyrics_fix_published
                                LyricsFixes.SendResult.TOO_MANY -> Res.string.lyrics_fix_too_many
                                LyricsFixes.SendResult.FAILED, null -> Res.string.lyrics_fix_failed
                            }
                        sharedViewModel.makeToast(getString(message))
                        onDismiss()
                    }
                },
            ) {
                Text(text = stringResource(Res.string.send), style = typo().labelSmall)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel), style = typo().labelSmall)
            }
        },
    )
}

/** The name of a source, as a song's own source is stored. */
@Composable
private fun sourceName(id: String): String =
    when (id) {
        DataStoreManager.MEGALOBIZ -> LyricsProvider.MEGALOBIZ
        DataStoreManager.YOUTUBE_MUSIC -> LyricsProvider.YOUTUBE_MUSIC
        else -> LyricsSource.entries.firstOrNull { it.id == id }?.provider
    }?.label() ?: id

@Composable
fun LyricsProvider.label(): String =
    when (this) {
        LyricsProvider.SIMPMUSIC -> stringResource(Res.string.simpmusic_lyrics)
        LyricsProvider.LRCLIB -> stringResource(Res.string.lrclib)
        LyricsProvider.YOUTUBE -> stringResource(Res.string.youtube_transcript)
        LyricsProvider.BETTER_LYRICS -> stringResource(Res.string.better_lyrics)
        LyricsProvider.LRC_RED -> stringResource(Res.string.lrc_red)
        LyricsProvider.KUGOU -> stringResource(Res.string.kugou)
        LyricsProvider.MEGALOBIZ -> stringResource(Res.string.megalobiz)
        LyricsProvider.YOUTUBE_MUSIC -> stringResource(Res.string.youtube_music_lyrics)
        LyricsProvider.SPOTIFY -> stringResource(Res.string.spotify)
        LyricsProvider.NETEASE -> stringResource(Res.string.netease)
        LyricsProvider.YOULYPLUS -> stringResource(Res.string.youlyplus)
        LyricsProvider.UNISON -> stringResource(Res.string.unison)
        LyricsProvider.OFFLINE -> stringResource(Res.string.lyrics_source_saved)
        LyricsProvider.CUSTOM -> stringResource(Res.string.lyrics_provider_custom)
        LyricsProvider.COMMUNITY -> stringResource(Res.string.lyrics_provider_community)
        LyricsProvider.AI -> "AI"
    }

/** Opening the sheet asks every source; a few at a time is enough, and easier on a phone's connection. */
private const val SOURCES_AT_ONCE = 3

private val ROW_CORNER = 16.dp
private val ROW_SHAPE = RoundedCornerShape(ROW_CORNER)

// The dots mean something by themselves, so they are the same in both themes.
private val FOUND_DOT = Color(0xFF4CD964)
private val NOT_FOUND_DOT = Color(0xFFFF5A5F)
private val CHECKING_DOT = Color(0xFF8A8A8A)
