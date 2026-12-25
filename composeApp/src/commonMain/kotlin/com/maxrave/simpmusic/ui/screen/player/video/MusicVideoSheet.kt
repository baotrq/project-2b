package com.maxrave.simpmusic.ui.screen.player.video

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.maxrave.domain.data.model.searchResult.videos.VideosResult
import com.maxrave.domain.utils.MusicVideoType
import com.maxrave.domain.utils.showsOnlyWords
import com.maxrave.simpmusic.ui.component.EndOfModalBottomSheet
import com.maxrave.simpmusic.ui.component.LyricsSheetHeader
import com.maxrave.simpmusic.ui.component.SearchTextField
import com.maxrave.simpmusic.ui.component.SheetSurface
import com.maxrave.simpmusic.ui.component.SurfaceDarkColors
import com.maxrave.simpmusic.ui.component.lyrics.OptionRow
import com.maxrave.simpmusic.ui.component.rememberSurfaceDarkColors
import com.maxrave.simpmusic.ui.icon.AutoAwesome
import com.maxrave.simpmusic.ui.icon.Block
import com.maxrave.simpmusic.ui.icon.Check
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.SharedViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.lyrics_source_automatic
import simpmusic.composeapp.generated.resources.lyrics_source_in_use
import simpmusic.composeapp.generated.resources.music_video
import simpmusic.composeapp.generated.resources.music_video_automatic_description
import simpmusic.composeapp.generated.resources.music_video_none
import simpmusic.composeapp.generated.resources.music_video_search
import simpmusic.composeapp.generated.resources.music_video_search_failed
import simpmusic.composeapp.generated.resources.no_results_found

private const val TYPING_MS = 450L

/** Which music video a song plays with: the one found by itself, none, or one picked from a search. Kept for that song. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MusicVideoSheet(
    songId: String,
    title: String,
    artist: String,
    onDismiss: () -> Unit,
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val videos = sharedViewModel.musicVideos
    val choice by remember(songId) { videos.choice(songId) }.collectAsState("")
    val state by videos.state.collectAsStateWithLifecycle()
    val inUse = state.videoId?.takeIf { state.songId == songId }
    var query by rememberSaveable(songId) { mutableStateOf("$title $artist".trim()) }
    // Null while a search is on its way.
    var results by remember { mutableStateOf<Result<List<VideosResult>>?>(null) }
    LaunchedEffect(query) {
        results = null
        if (query.isBlank()) return@LaunchedEffect
        delay(TYPING_MS)
        results =
            try {
                Result.success(
                    videos
                        .search(query.trim())
                        .distinctBy { it.videoId }
                        // Official ones only: a search is otherwise mostly fans' lyric videos.
                        .filter { MusicVideoType.isOfficialVideo(it.videoType) && !showsOnlyWords(it.title, title) },
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }
    val choose = { videoId: String ->
        videos.choose(songId, videoId)
        // Picking a video is asking to see it.
        if (videoId.isNotEmpty() && videoId != MusicVideos.NO_VIDEO) sharedViewModel.setPlayerShowsVideo(true)
        close()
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
        Box(modifier = Modifier.statusBarsPadding().imePadding()) {
            SheetSurface {
                val colors = rememberSurfaceDarkColors()
                LyricsSheetHeader(title = stringResource(Res.string.music_video), colors = colors, onClose = { close() })
                LazyColumn(
                    state = rememberLazyListState(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "automatic") {
                        OptionRow(
                            icon = SimpIcons.AutoAwesome,
                            title = stringResource(Res.string.lyrics_source_automatic),
                            subtitle = stringResource(Res.string.music_video_automatic_description),
                            selected = choice.isEmpty(),
                            colors = colors,
                            onClick = { choose("") },
                        )
                    }
                    item(key = "none") {
                        OptionRow(
                            icon = SimpIcons.Block,
                            title = stringResource(Res.string.music_video_none),
                            selected = choice == MusicVideos.NO_VIDEO,
                            colors = colors,
                            onClick = { choose(MusicVideos.NO_VIDEO) },
                        )
                    }
                    item(key = "search") {
                        SearchTextField(
                            query = query,
                            onQueryChange = { query = it },
                            placeholder = stringResource(Res.string.music_video_search),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                        )
                    }
                    val found = results
                    when {
                        query.isBlank() -> Unit
                        found == null ->
                            item(key = "loading") {
                                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = colors.content, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                                }
                            }
                        found.getOrNull().isNullOrEmpty() ->
                            item(key = "nothing") {
                                Text(
                                    text = stringResource(if (found.isFailure) Res.string.music_video_search_failed else Res.string.no_results_found),
                                    style = typo().bodyMedium,
                                    color = colors.subtitle,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        else ->
                            items(found.getOrThrow(), key = { it.videoId }) { video ->
                                VideoRow(video = video, inUse = video.videoId == inUse, colors = colors, onClick = { choose(video.videoId) })
                            }
                    }
                    item(key = "end") { EndOfModalBottomSheet() }
                }
            }
        }
    }
}

@Composable
private fun VideoRow(
    video: VideosResult,
    inUse: Boolean,
    colors: SurfaceDarkColors,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = "https://i.ytimg.com/vi/${video.videoId}/mqdefault.jpg",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(width = 96.dp, height = 54.dp).clip(RoundedCornerShape(10.dp)),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = video.title, style = typo().titleSmall, color = colors.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = listOf(video.artists.orEmpty().joinToString(", ") { it.name }, video.duration.orEmpty()).filter { it.isNotBlank() }.joinToString(" · "),
                style = typo().bodySmall,
                color = colors.subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (inUse) {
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
