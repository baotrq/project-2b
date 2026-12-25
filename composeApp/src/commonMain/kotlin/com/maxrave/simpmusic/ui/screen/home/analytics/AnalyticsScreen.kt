package com.maxrave.simpmusic.ui.screen.home.analytics

// The Stats page, after Mochy Music's StatsScreen (GPL-3.0, github.com/realidkroo/Mochy-Music):
// a ruler of months or years picks the period, and each thing the history says about it is a card
// that opens into the chart or ranked list behind it. The calendar, milestones, albums, recent
// plays, ratio, fingerprint and decades below Mochy's cards are this app's own.

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.kyant.backdrop.highlight.Highlight
import com.maxrave.common.Config
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.analytics.AnalyticsPeriodStats
import com.maxrave.domain.extension.now
import com.maxrave.domain.mediaservice.handler.PlaylistType
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.utils.connectArtists
import com.maxrave.domain.utils.toArrayListTrack
import com.maxrave.domain.utils.toTrack
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.getStringBlocking
import com.maxrave.simpmusic.ui.component.AddToPlaylistModalBottomSheet
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.LiquidGlassIconButton
import com.maxrave.simpmusic.ui.component.NowPlayingBottomSheet
import com.maxrave.simpmusic.ui.component.SongFullWidthItems
import com.maxrave.simpmusic.ui.component.WrappedEntryCard
import com.maxrave.simpmusic.ui.component.selection.SelectedSongsBottomSheet
import com.maxrave.simpmusic.ui.component.selection.SongSelectionState
import com.maxrave.simpmusic.ui.component.selection.SongSelectionTopAppBar
import com.maxrave.simpmusic.ui.component.selection.rememberSongSelectionState
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.KeyboardArrowDown
import com.maxrave.simpmusic.ui.icon.ReceiptLong
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.AlbumDestination
import com.maxrave.simpmusic.ui.navigation.destination.list.ArtistDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.scaledSp
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.AnalyticsUiState
import com.maxrave.simpmusic.viewModel.AnalyticsViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.maxrave.simpmusic.viewModel.SongSelectionViewModel
import com.maxrave.simpmusic.viewModel.StatsPeriod
import com.maxrave.simpmusic.viewModel.WrappedUiState
import com.maxrave.simpmusic.viewModel.WrappedViewModel
import com.maxrave.simpmusic.viewModel.statsPeriods
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.analytics
import simpmusic.composeapp.generated.resources.analytics_by_decade
import simpmusic.composeapp.generated.resources.analytics_calendar_hint
import simpmusic.composeapp.generated.resources.analytics_calendar_summary
import simpmusic.composeapp.generated.resources.analytics_fingerprint
import simpmusic.composeapp.generated.resources.analytics_genre_coverage
import simpmusic.composeapp.generated.resources.analytics_genre_looking_up
import simpmusic.composeapp.generated.resources.analytics_listening_calendar
import simpmusic.composeapp.generated.resources.analytics_longest_session
import simpmusic.composeapp.generated.resources.analytics_milestones
import simpmusic.composeapp.generated.resources.analytics_music_ratio
import simpmusic.composeapp.generated.resources.lower_plays
import simpmusic.composeapp.generated.resources.more
import simpmusic.composeapp.generated.resources.no_data_analytics
import simpmusic.composeapp.generated.resources.receipt_open
import simpmusic.composeapp.generated.resources.stats_a_day
import simpmusic.composeapp.generated.resources.stats_active_days
import simpmusic.composeapp.generated.resources.stats_biggest_day
import simpmusic.composeapp.generated.resources.stats_collapse_all
import simpmusic.composeapp.generated.resources.stats_days
import simpmusic.composeapp.generated.resources.stats_days_in_a_row
import simpmusic.composeapp.generated.resources.stats_empty
import simpmusic.composeapp.generated.resources.stats_every_day
import simpmusic.composeapp.generated.resources.stats_every_month
import simpmusic.composeapp.generated.resources.stats_expand_all
import simpmusic.composeapp.generated.resources.stats_fact_albums
import simpmusic.composeapp.generated.resources.stats_fact_artists
import simpmusic.composeapp.generated.resources.stats_fact_plays
import simpmusic.composeapp.generated.resources.stats_fact_songs
import simpmusic.composeapp.generated.resources.stats_habits
import simpmusic.composeapp.generated.resources.stats_hour
import simpmusic.composeapp.generated.resources.stats_hour_short
import simpmusic.composeapp.generated.resources.stats_in_total
import simpmusic.composeapp.generated.resources.stats_minute_short
import simpmusic.composeapp.generated.resources.stats_month
import simpmusic.composeapp.generated.resources.stats_new
import simpmusic.composeapp.generated.resources.stats_new_best
import simpmusic.composeapp.generated.resources.stats_new_count
import simpmusic.composeapp.generated.resources.stats_new_share
import simpmusic.composeapp.generated.resources.stats_no_genre
import simpmusic.composeapp.generated.resources.stats_of
import simpmusic.composeapp.generated.resources.stats_often
import simpmusic.composeapp.generated.resources.stats_other
import simpmusic.composeapp.generated.resources.stats_repeat
import simpmusic.composeapp.generated.resources.stats_repeat_times
import simpmusic.composeapp.generated.resources.stats_streak
import simpmusic.composeapp.generated.resources.stats_time_plays
import simpmusic.composeapp.generated.resources.stats_top_artist
import simpmusic.composeapp.generated.resources.stats_top_genre
import simpmusic.composeapp.generated.resources.stats_top_song
import simpmusic.composeapp.generated.resources.stats_total
import simpmusic.composeapp.generated.resources.stats_vs_less
import simpmusic.composeapp.generated.resources.stats_vs_less_so_far
import simpmusic.composeapp.generated.resources.stats_vs_more
import simpmusic.composeapp.generated.resources.stats_vs_more_so_far
import simpmusic.composeapp.generated.resources.stats_vs_same
import simpmusic.composeapp.generated.resources.stats_vs_same_so_far
import simpmusic.composeapp.generated.resources.stats_weekday
import simpmusic.composeapp.generated.resources.stats_weekday_initials
import simpmusic.composeapp.generated.resources.stats_year
import simpmusic.composeapp.generated.resources.your_recently_played
import simpmusic.composeapp.generated.resources.your_top_albums

private val PAGE_PADDING = 20.dp
private val CARD_CORNER = RoundedCornerShape(22.dp)
private val TWO_COLUMN_MIN_WIDTH = 840.dp
private val TOP_BAR = 72.dp
private const val RANK_ROWS = 10

@Composable
fun AnalyticsScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    analyticsViewModel: AnalyticsViewModel = koinViewModel(),
    wrappedViewModel: WrappedViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
) {
    val screenSizeInfo = getScreenSizeInfo()
    val uiState by analyticsViewModel.analyticsUIState.collectAsStateWithLifecycle()
    val accountName by analyticsViewModel.accountName.collectAsStateWithLifecycle()
    // Genres of the period on screen, and the lookup of its songs never asked. Run here and not by
    // the view model: Library's lists create the same view model, and leaving this screen (or
    // changing the period) must cancel the lookup.
    LaunchedEffect(uiState.periodStart, uiState.periodEnd) {
        val start = uiState.periodStart
        val end = uiState.periodEnd
        if (start != null && end != null) analyticsViewModel.loadGenres(start, end)
    }
    var showReceipt by rememberSaveable { mutableStateOf(false) }
    val receiptReady = uiState.topTracks.data?.isNotEmpty() == true && uiState.stats.data != null
    // Held only to decide whether the Wrapped banner has anything to point at.
    val wrappedState by wrappedViewModel.uiState.collectAsStateWithLifecycle()
    val playingTrack by sharedViewModel.nowPlayingState.map { it?.track?.videoId }.collectAsStateWithLifecycle(null)

    var currentItem by remember { mutableStateOf<SongEntity?>(null) }
    var itemBottomSheetShow by remember { mutableStateOf(false) }
    val selectionState = rememberSongSelectionState()
    val selectionViewModel: SongSelectionViewModel = koinViewModel()
    var showSelectionSheet by rememberSaveable { mutableStateOf(false) }
    var showSelectionAddToPlaylist by rememberSaveable { mutableStateOf(false) }

    val actions =
        StatsActions(
            play = { songs, song, name -> sharedViewModel.playFrom(songs, song, name) },
            more = {
                currentItem = it
                itemBottomSheetShow = true
            },
            artist = { navController.navigate(ArtistDestination(channelId = it)) },
            album = { navController.navigate(AlbumDestination(browseId = it)) },
            list = { navController.navigate(LibraryDynamicPlaylistDestination(type = it.toStringParams())) },
        )

    // Which cards are open, kept across a trip to a song or artist and back.
    var openCards by rememberSaveable { mutableStateOf("") }
    val cards =
        CardState(
            isOpen = { it in openCards.split(',') },
            toggle = { key ->
                val open = openCards.split(',').filter { it.isNotEmpty() }
                openCards = (if (key in open) open - key else open + key).joinToString(",")
            },
        )

    if (showSelectionSheet) {
        val selectedIds = selectionState.selected.toList()
        SelectedSongsBottomSheet(
            count = selectedIds.size,
            onDismiss = { showSelectionSheet = false },
            onPlayNext = {
                selectionViewModel.playNext(selectedIds)
                selectionState.exit()
            },
            onAddToQueue = {
                selectionViewModel.addToQueue(selectedIds)
                selectionState.exit()
            },
            onAddToPlaylist = { showSelectionAddToPlaylist = true },
            onDownload = {
                selectionViewModel.download(selectedIds)
                selectionState.exit()
            },
            onAddToFavorite = {
                selectionViewModel.addToFavorite(selectedIds)
                selectionState.exit()
            },
        )
    }
    if (showSelectionAddToPlaylist) {
        val selectedIds = selectionState.selected.toList()
        val localPlaylists by selectionViewModel.listLocalPlaylist.collectAsStateWithLifecycle()
        AddToPlaylistModalBottomSheet(
            isBottomSheetVisible = true,
            listLocalPlaylist = localPlaylists,
            listYouTubePlaylist = emptyList(),
            onDismiss = { showSelectionAddToPlaylist = false },
            onClick = { playlist ->
                selectionViewModel.addToPlaylist(playlist.id, selectedIds)
                selectionState.exit()
            },
            onYTPlaylistClick = {},
        )
    }
    val sheetSong = currentItem
    if (itemBottomSheetShow && sheetSong != null) {
        NowPlayingBottomSheet(
            onDismiss = {
                itemBottomSheetShow = false
                currentItem = null
            },
            navController = navController,
            song = sheetSong,
        )
    }

    val page = MaterialTheme.colorScheme.background
    // The glass buttons refract whatever the list has drawn, so the LIST is the backdrop source and
    // the buttons are its siblings; nesting them inside it is a render loop.
    val backdrop = rememberBackdrop(page)
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(Modifier.fillMaxSize().background(page)) {
        val twoColumns = screenSizeInfo.wDP > screenSizeInfo.hDP && maxWidth >= TWO_COLUMN_MIN_WIDTH
        val listState = rememberLazyListState()
        val density = LocalDensity.current
        // 0 while the title is on screen, 1 once it has scrolled under the top bar.
        val collapse by remember(density) {
            derivedStateOf {
                if (listState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (listState.firstVisibleItemScrollOffset / with(density) { 56.dp.toPx() }).coerceIn(0f, 1f)
                }
            }
        }

        val period = uiState.period
        val stats = uiState.stats.data
        val today = remember { now().date }

        val mainCards =
            buildList<@Composable () -> Unit> {
                if (period != null && stats != null) {
                    if (stats.isEmpty) {
                        add { EmptyCard(period, today) }
                    } else {
                        add { TotalCard(uiState, period, stats, cards) }
                        add { GenreCard(uiState, cards) }
                        add { ArtistCard(uiState, stats, cards, actions) }
                        add { SongCard(uiState, cards, actions) }
                        add { RepeatCard(uiState, stats, actions) }
                        add { NewFindsCard(uiState, stats, cards, actions) }
                    }
                }
            }
        val habitCards =
            buildList<@Composable () -> Unit> {
                if (period != null && stats != null && !stats.isEmpty) {
                    add { GroupTitle(stringResource(Res.string.stats_often)) }
                    add { WeekdayCard(stats, cards) }
                    add { HourCard(stats, cards) }
                    add { HabitsCard(uiState, stats) }
                }
            }
        val extraCards =
            buildList<@Composable () -> Unit> {
                add {
                    Column(
                        modifier = Modifier.padding(horizontal = PAGE_PADDING, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (receiptReady) {
                            ReceiptEntryCard(uiState = uiState, accountName = accountName, onClick = { showReceipt = true })
                        }
                        (wrappedState as? WrappedUiState.Ready)?.let { ready ->
                            WrappedEntryCard(
                                wrapped = ready.wrapped,
                                onClick = { navController.navigate(WrappedDestination(ready.wrapped.period)) },
                            )
                        }
                    }
                }
                add { CalendarCard(uiState) }
                add { MilestonesCard(uiState) }
                add { AlbumsCard(uiState, cards, actions) }
                add { RecentCard(uiState, sharedViewModel, selectionState, playingTrack, actions) }
                if (stats != null && !stats.isEmpty) {
                    add {
                        TitledCard(stringResource(Res.string.analytics_music_ratio)) {
                            MusicRatioChart(stats = stats, previous = uiState.previousStats, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    add {
                        TitledCard(stringResource(Res.string.analytics_fingerprint)) {
                            FingerprintChart(
                                current = stats.fingerprint,
                                previous = uiState.previousStats?.fingerprint,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (stats.decades.isNotEmpty()) {
                        add {
                            TitledCard(stringResource(Res.string.analytics_by_decade)) {
                                DecadeChart(stats = stats, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = statusTop + TOP_BAR),
            modifier = Modifier.fillMaxSize().layerBackdrop(backdrop),
        ) {
            item(key = "title") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = PAGE_PADDING)
                            .graphicsLayer { alpha = 1f - collapse },
                ) {
                    Text(
                        stringResource(Res.string.analytics),
                        style = typo().titleLarge.copy(fontSize = scaledSp(40), fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (period != null) KindSwitch(period.kind, analyticsViewModel::setPeriodKind)
                }
            }
            item(key = "ruler") {
                val first = uiState.firstPlay
                if (period != null && first != null) {
                    PeriodRuler(period, first, today, analyticsViewModel::selectPeriod)
                }
            }
            if (stats != null && !stats.isEmpty) {
                item(key = "expand") {
                    val keys = listOf("total", "genre", "artist", "song", "new", "weekday", "hour", "albums")
                    val allOpen = keys.all { cards.isOpen(it) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .padding(start = PAGE_PADDING, top = 4.dp, bottom = 8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { openCards = if (allOpen) "" else keys.joinToString(",") }
                                .padding(start = 14.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                    ) {
                        Text(
                            stringResource(if (allOpen) Res.string.stats_collapse_all else Res.string.stats_expand_all),
                            style = typo().labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(4.dp))
                        Chevron(open = allOpen)
                    }
                }
            }
            if (twoColumns) {
                item(key = "columns") {
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            mainCards.forEach { it() }
                        }
                        Column(Modifier.weight(1f)) {
                            habitCards.forEach { it() }
                            extraCards.forEach { it() }
                        }
                    }
                }
            } else {
                items(mainCards.size) { mainCards[it]() }
                items(habitCards.size) { habitCards[it]() }
                items(extraCards.size) { extraCards[it]() }
            }
            item(key = "end") { EndOfPage() }
        }
        VerticalScrollBar(
            scrollState = listState,
            modifier = Modifier.padding(top = statusTop + TOP_BAR, bottom = DesktopMiniPlayerClearance),
        )

        // The page fades out under the top bar instead of running into the status bar.
        Box(
            Modifier
                .fillMaxWidth()
                .height(statusTop + TOP_BAR + 8.dp)
                .graphicsLayer { alpha = collapse }
                .background(Brush.verticalGradient(0f to page, 0.7f to page.copy(alpha = 0.85f), 1f to Color.Transparent)),
        )

        if (selectionState.isActive) {
            val records = uiState.recentlyRecord.data.orEmpty()
            SongSelectionTopAppBar(
                state = selectionState,
                onSelectAll = { selectionState.toggleSelectAll(records.map { it.second.videoId }.distinct()) },
                onOpenActions = { showSelectionSheet = true },
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = page,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                LiquidGlassIconButton(
                    backdrop = backdrop,
                    imageVector = SimpIcons.ArrowBackIosNew,
                    // A 48dp circle catches only a short arc of the default sweep and reads as rimless.
                    highlight = Highlight(width = 1.dp),
                    modifier = Modifier.size(48.dp),
                ) {
                    navController.navigateUp()
                }
                Text(
                    stringResource(Res.string.analytics),
                    style = typo().titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp).graphicsLayer { alpha = collapse },
                )
                if (receiptReady) {
                    val receiptLabel = stringResource(Res.string.receipt_open)
                    LiquidGlassIconButton(
                        backdrop = backdrop,
                        imageVector = SimpIcons.ReceiptLong,
                        highlight = Highlight(width = 1.dp),
                        modifier = Modifier.size(48.dp).semantics { contentDescription = receiptLabel },
                    ) {
                        showReceipt = true
                    }
                }
            }
        }

        if (showReceipt) {
            ShareReceiptSheet(
                uiState = uiState,
                accountName = accountName,
                seedColor = page,
                onDismiss = { showReceipt = false },
            )
        }
    }
}

private class StatsActions(
    val play: (songs: List<SongEntity>, song: SongEntity, name: String) -> Unit,
    val more: (SongEntity) -> Unit,
    val artist: (String) -> Unit,
    val album: (String) -> Unit,
    val list: (LibraryDynamicPlaylistType) -> Unit,
)

private class CardState(
    val isOpen: (String) -> Boolean,
    val toggle: (String) -> Unit,
)

private fun SharedViewModel.playFrom(
    songs: List<SongEntity>,
    song: SongEntity,
    name: String,
) {
    setQueueData(
        QueueData.Data(
            listTracks = songs.toArrayListTrack(),
            firstPlayedTrack = song.toTrack(),
            playlistId = null,
            playlistName = name,
            playlistType = PlaylistType.RADIO,
            continuation = null,
        ),
    )
    loadMediaItem(song.toTrack(), Config.PLAYLIST_CLICK, songs.indexOf(song).coerceAtLeast(0))
}

// Header

@Composable
private fun KindSwitch(
    selected: StatsPeriod.Kind,
    onSelect: (StatsPeriod.Kind) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.clip(CircleShape).background(scheme.surfaceContainerHigh).padding(3.dp)) {
        StatsPeriod.Kind.entries.forEach { kind ->
            val on = kind == selected
            Text(
                stringResource(if (kind == StatsPeriod.Kind.MONTH) Res.string.stats_month else Res.string.stats_year),
                style = typo().labelSmall,
                color = if (on) scheme.surface else scheme.onSurfaceVariant,
                maxLines = 1,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(if (on) scheme.onSurface else Color.Transparent)
                        .clickable { onSelect(kind) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun PeriodRuler(
    period: StatsPeriod,
    firstPlay: LocalDate,
    today: LocalDate,
    onSelect: (StatsPeriod) -> Unit,
) {
    val items =
        remember(period.kind, firstPlay, today) {
            if (period.kind == StatsPeriod.Kind.MONTH) {
                statsPeriods(period.kind, LocalDate(firstPlay.year, 1, 1), LocalDate(today.year, 12, 31))
            } else {
                statsPeriods(period.kind, LocalDate(firstPlay.year - 2, 1, 1), LocalDate(today.year + 1, 1, 1))
            }
        }
    val available = remember(period.kind, firstPlay, today) { statsPeriods(period.kind, firstPlay, today).toSet() }
    val labels = items.map { periodName(it, today) }
    StatsRuler(
        items = items,
        labels = labels,
        selected = period,
        available = available,
        onSelect = onSelect,
        labelStart = PAGE_PADDING,
    )
}

/** "November", "November 2025" for another year, or "2026". */
@Composable
private fun periodName(
    period: StatsPeriod,
    today: LocalDate,
): String =
    when {
        period.kind == StatsPeriod.Kind.YEAR -> "${period.year}"
        period.year == today.year -> monthFullName(period.start.month)
        else -> "${monthFullName(period.start.month)} ${period.year}"
    }

// Card shells

/**
 * A dark card; with [detail] its summary opens it. Only the summary takes the tap, so pressing and
 * dragging on a chart below does not fold the card up.
 */
@Composable
private fun StatsCard(
    key: String? = null,
    cards: CardState? = null,
    detail: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val open = key != null && cards?.isOpen(key) == true
    val expandable = key != null && cards != null && detail != null
    Column(
        modifier =
            Modifier
                .padding(horizontal = PAGE_PADDING, vertical = 6.dp)
                .fillMaxWidth()
                .clip(CARD_CORNER)
                .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .then(if (expandable) Modifier.clickable { cards.toggle(key) } else Modifier)
                .padding(start = 20.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(end = if (expandable) 30.dp else 0.dp)) { content() }
            if (expandable) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) { Chevron(open) }
            }
        }
        if (expandable) {
            AnimatedVisibility(
                visible = open,
                enter = expandVertically(tween(420, easing = StatsEmphasized)) + fadeIn(tween(300, 120)),
                exit = shrinkVertically(tween(320, easing = StatsEmphasized)) + fadeOut(tween(160)),
            ) {
                Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) { detail() }
            }
        }
    }
}

@Composable
private fun TitledCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) = StatsCard {
    CardTitle(title)
    Spacer(Modifier.height(14.dp))
    content()
}

@Composable
private fun Chevron(open: Boolean) {
    val turn by animateFloatAsState(if (open) 180f else 0f, tween(320, easing = StatsEmphasized))
    Icon(
        SimpIcons.KeyboardArrowDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = turn },
    )
}

@Composable
private fun CardTitle(text: String) = Text(text, style = typo().labelMedium, color = MaterialTheme.colorScheme.onSurface)

@Composable
private fun Headline(
    text: String,
    modifier: Modifier = Modifier,
) = Text(
    text,
    style = typo().titleLarge.copy(fontSize = scaledSp(30), fontWeight = FontWeight.Bold),
    maxLines = 2,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
)

@Composable
private fun Muted(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) = Text(text, style = typo().bodySmall, color = color, modifier = modifier)

@Composable
private fun GroupTitle(text: String) =
    Text(
        text,
        style = typo().titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(start = PAGE_PADDING, end = PAGE_PADDING, top = 18.dp, bottom = 6.dp),
    )

@Composable
private fun Cover(
    model: String?,
    size: Dp,
    circle: Boolean = false,
) = AsyncImage(
    model = model,
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier =
        Modifier
            .size(size)
            .clip(if (circle) CircleShape else ArtworkShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
)

/** A cover beside a name and what is said about it. */
@Composable
private fun Feature(
    image: String?,
    title: String,
    detail: String,
    size: Dp = 80.dp,
    circle: Boolean = false,
    accent: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier.padding(top = 12.dp)) {
        Cover(image, size, circle)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                title,
                style = typo().titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Muted(detail)
            if (accent != null) Muted(accent, Modifier.padding(top = 4.dp), StatsAccent)
        }
    }
}

@Composable
private fun SeeAll(onClick: () -> Unit) =
    Text(
        stringResource(Res.string.more),
        style = typo().labelSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .padding(top = 10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp),
    )

@Composable
private fun EmptyCard(
    period: StatsPeriod,
    today: LocalDate,
) = StatsCard {
    CardTitle(stringResource(Res.string.stats_empty, periodName(period, today)))
    Muted(stringResource(Res.string.no_data_analytics), Modifier.padding(top = 4.dp))
}

// Mochy's cards

@Composable
private fun TotalCard(
    uiState: AnalyticsUiState,
    period: StatsPeriod,
    stats: AnalyticsPeriodStats,
    cards: CardState,
) {
    val start = uiState.periodStart ?: return
    val end = uiState.periodEnd ?: return
    // Counts up once for each period shown.
    val roll = remember(period, stats.listenedSeconds) { Animatable(0f) }
    LaunchedEffect(roll) { roll.animateTo(1f, tween(1200, easing = StatsEmphasized)) }
    val minutes = (stats.listenedSeconds / 60 * roll.value).toLong()
    StatsCard(
        key = "total",
        cards = cards,
        detail = {
            if (period.kind == StatsPeriod.Kind.MONTH) {
                val days = (0..start.daysUntil(end)).map { start.plus(DatePeriod(days = it)) }
                val values = days.map { stats.secondsByDay[it] ?: 0L }
                Muted(stringResource(Res.string.stats_every_day), Modifier.padding(bottom = 8.dp))
                ListeningLine(
                    values = values,
                    shown = values.map { formatListeningTime(it) },
                    names = days.map { formatChartDayShort(it) },
                    labels = days.indices.filter { it == 0 || (it + 1) % 7 == 0 }.associateWith { "${it + 1}" },
                )
            } else {
                val months = (1..end.month.number).map { Month(it) }
                val byMonth = stats.secondsByDay.entries.groupBy({ it.key.month }, { it.value })
                val values = months.map { byMonth[it]?.sum() ?: 0L }
                Muted(stringResource(Res.string.stats_every_month), Modifier.padding(bottom = 8.dp))
                ListeningLine(
                    values = values,
                    shown = values.map { formatListeningTime(it) },
                    names = months.map { monthFullName(it) },
                    labels = months.indices.filter { it % 3 == 0 }.associateWith { monthShortName(months[it]) },
                )
            }
        },
    ) {
        CardTitle(stringResource(Res.string.stats_total))
        val big = typo().titleLarge.copy(fontSize = scaledSp(52), fontWeight = FontWeight.Bold)
        val unit = typo().titleMedium
        Row(verticalAlignment = Alignment.Bottom) {
            if (minutes >= 60) {
                Text("${minutes / 60}", style = big, maxLines = 1)
                Text(stringResource(Res.string.stats_hour_short), style = unit, modifier = Modifier.padding(start = 2.dp, end = 10.dp, bottom = 9.dp))
            }
            Text("${minutes % 60}", style = big, maxLines = 1)
            Text(stringResource(Res.string.stats_minute_short), style = unit, modifier = Modifier.padding(start = 2.dp, bottom = 9.dp))
        }
        Comparison(uiState, period, stats)
        Box(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Fact(stringResource(Res.string.stats_fact_songs, "${stats.distinctTracks}"))
            Fact(stringResource(Res.string.stats_fact_artists, "${stats.distinctArtists}"))
            Fact(stringResource(Res.string.stats_fact_albums, "${stats.distinctAlbums}"))
            Fact(stringResource(Res.string.stats_fact_plays, "${stats.plays}"))
        }
    }
}

/** How this period compares with the last one, left out when there is too little to compare with. */
@Composable
private fun Comparison(
    uiState: AnalyticsUiState,
    period: StatsPeriod,
    stats: AnalyticsPeriodStats,
) {
    val before = uiState.previousStats?.listenedSeconds?.takeIf { it >= 600 } ?: return
    val percent = percentDelta(stats.listenedSeconds, before) ?: return
    val previous = period.previous()
    val name = if (previous.kind == StatsPeriod.Kind.MONTH) monthFullName(previous.start.month) else "${previous.year}"
    val soFar = uiState.previousIsPartial
    val text =
        when {
            percent >= 3 -> stringResource(if (soFar) Res.string.stats_vs_more_so_far else Res.string.stats_vs_more, "$percent%", name)
            percent <= -3 -> stringResource(if (soFar) Res.string.stats_vs_less_so_far else Res.string.stats_vs_less, "${-percent}%", name)
            else -> stringResource(if (soFar) Res.string.stats_vs_same_so_far else Res.string.stats_vs_same, name)
        }
    Muted(text, color = if (percent >= 3) StatsAccent else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Fact(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)))
        Spacer(Modifier.width(5.dp))
        Text(text, style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun GenreCard(
    uiState: AnalyticsUiState,
    cards: CardState,
) {
    val genres = uiState.genres.data
    val rows = genres?.rows.orEmpty()
    val looking = uiState.genreLookupRemaining
    // A play counts for every genre of its song, so shares are of all genre plays, not of plays.
    val total = rows.sumOf { it.plays }.coerceAtLeast(1)
    val slices =
        rows.take(GenreColors.size).mapIndexed { i, row -> row.plays.toFloat() / total to GenreColors[i] } +
            rows.drop(GenreColors.size).sumOf { it.plays }.let {
                if (it > 0) listOf(it.toFloat() / total to GenreOther) else emptyList()
            }
    StatsCard(
        key = "genre",
        cards = cards,
        detail =
            if (genres == null || rows.isEmpty()) {
                null
            } else {
                {
                    RankList(
                        rows =
                            rows.mapIndexed { i, row ->
                                RankRow(
                                    title = row.label,
                                    detail = "${row.plays} ${stringResource(Res.string.lower_plays)}",
                                    value = row.plays.toLong(),
                                    swatch = GenreColors.getOrElse(i) { GenreOther },
                                )
                            },
                        circle = true,
                    )
                    Muted(stringResource(Res.string.analytics_genre_coverage, "${genres.coveragePercent}%"), Modifier.padding(top = 8.dp))
                }
            },
    ) {
        CardTitle(stringResource(Res.string.stats_top_genre))
        val top = rows.firstOrNull()
        if (top != null) {
            Headline(top.label)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp)) {
                GenreDonut(slices)
                Box(Modifier.padding(horizontal = 14.dp).width(34.dp).height(1.dp).background(MaterialTheme.colorScheme.onSurfaceVariant))
                Column {
                    Text("${top.plays * 100 / total}%", style = typo().titleLarge)
                    Muted(top.label)
                }
            }
            // Never by colour alone: the slices are named under the ring.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                rows.take(GenreColors.size).forEachIndexed { i, row ->
                    Legend(row.label, GenreColors[i])
                }
                if (rows.size > GenreColors.size) Legend(stringResource(Res.string.stats_other), GenreOther)
            }
        } else if (genres != null && looking == 0) {
            Muted(stringResource(Res.string.stats_no_genre), Modifier.padding(top = 8.dp))
        }
        if (looking > 0) {
            Muted(
                pluralStringResource(Res.plurals.analytics_genre_looking_up, looking, looking),
                Modifier.padding(top = 8.dp),
                StatsAccent,
            )
        }
    }
}

@Composable
private fun Legend(
    name: String,
    color: Color,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(
            name,
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp),
        )
    }
}

@Composable
private fun ArtistCard(
    uiState: AnalyticsUiState,
    stats: AnalyticsPeriodStats,
    cards: CardState,
    actions: StatsActions,
) {
    val artists = uiState.topArtists.data.orEmpty()
    val (played, artist) = artists.firstOrNull() ?: return

    @Composable
    fun timePlays(
        channelId: String,
        plays: Int,
    ) = stringResource(Res.string.stats_time_plays, formatListeningTime(stats.secondsByArtist[channelId] ?: 0L), "$plays")

    StatsCard(
        key = "artist",
        cards = cards,
        detail = {
            RankList(
                rows =
                    artists.take(RANK_ROWS).map { (own, who) ->
                        RankRow(
                            title = who.name,
                            detail = timePlays(own.channelId, own.playCount),
                            value = own.playCount.toLong(),
                            image = who.thumbnails,
                            onClick = { actions.artist(who.channelId) },
                        )
                    },
                circle = true,
            )
            SeeAll {
                actions.list(LibraryDynamicPlaylistType.TopArtists(uiState.periodStart, uiState.periodEnd))
            }
        },
    ) {
        CardTitle(stringResource(Res.string.stats_top_artist))
        Feature(artist.thumbnails, artist.name, timePlays(played.channelId, played.playCount), circle = true)
    }
}

@Composable
private fun SongCard(
    uiState: AnalyticsUiState,
    cards: CardState,
    actions: StatsActions,
) {
    val tracks = uiState.topTracks.data.orEmpty()
    val (played, song) = tracks.firstOrNull() ?: return
    val songs = tracks.map { it.second }
    val name = stringResource(Res.string.stats_top_song)
    StatsCard(
        key = "song",
        cards = cards,
        detail = {
            RankList(
                rows =
                    tracks.take(RANK_ROWS).map { (own, what) ->
                        RankRow(
                            title = what.title,
                            detail =
                                listOfNotNull(
                                    what.artistName?.connectArtists(),
                                    stringResource(
                                        Res.string.stats_time_plays,
                                        formatListeningTime(own.totalListeningTime),
                                        "${own.playCount}",
                                    ),
                                ).joinToString(" · "),
                            value = own.playCount.toLong(),
                            image = what.thumbnails,
                            onClick = { actions.play(songs, what, name) },
                            onLongClick = { actions.more(what) },
                        )
                    },
                circle = false,
            )
            SeeAll {
                actions.list(LibraryDynamicPlaylistType.TopTracks(uiState.periodStart, uiState.periodEnd))
            }
        },
    ) {
        CardTitle(name)
        Feature(
            image = song.thumbnails,
            title = song.title,
            detail = song.artistName?.connectArtists().orEmpty(),
            accent = stringResource(Res.string.stats_time_plays, formatListeningTime(played.totalListeningTime), "${played.playCount}"),
        )
    }
}

@Composable
private fun RepeatCard(
    uiState: AnalyticsUiState,
    stats: AnalyticsPeriodStats,
    actions: StatsActions,
) {
    val repeat = stats.repeatDay ?: return
    val song = uiState.periodSongs[repeat.videoId] ?: return
    val name = stringResource(Res.string.stats_repeat)
    StatsCard {
        CardTitle(name)
        Feature(
            image = song.thumbnails,
            title = song.title,
            detail = song.artistName?.connectArtists().orEmpty(),
            size = 64.dp,
            accent = stringResource(Res.string.stats_repeat_times, "${repeat.plays}", formatChartDayShort(repeat.day)),
            modifier = Modifier.fillMaxWidth().clip(ArtworkShape).clickable { actions.play(listOf(song), song, name) },
        )
    }
}

@Composable
private fun NewFindsCard(
    uiState: AnalyticsUiState,
    stats: AnalyticsPeriodStats,
    cards: CardState,
    actions: StatsActions,
) {
    // When everything is new, as in the very first month, there is nothing to tell apart.
    if (stats.newTrackCount !in 1 until stats.distinctTracks) return
    val found = stats.newTracks.mapNotNull { track -> uiState.periodSongs[track.videoId]?.let { track to it } }
    val songs = found.map { it.second }
    val name = stringResource(Res.string.stats_new)
    val share = if (stats.listenedSeconds > 0) stats.newTrackSeconds * 100 / stats.listenedSeconds else 0
    StatsCard(
        key = "new",
        cards = cards,
        detail =
            if (found.isEmpty()) {
                null
            } else {
                {
                    RankList(
                        rows =
                            found.map { (track, song) ->
                                RankRow(
                                    title = song.title,
                                    detail =
                                        listOfNotNull(
                                            song.artistName?.connectArtists(),
                                            stringResource(Res.string.stats_time_plays, formatListeningTime(track.seconds), "${track.plays}"),
                                        ).joinToString(" · "),
                                    value = track.plays.toLong(),
                                    image = song.thumbnails,
                                    onClick = { actions.play(songs, song, name) },
                                    onLongClick = { actions.more(song) },
                                )
                            },
                        circle = false,
                    )
                }
            },
    ) {
        CardTitle(name)
        Headline(stringResource(Res.string.stats_new_count, "${stats.newTrackCount}"))
        Muted(stringResource(Res.string.stats_new_share, "$share%"))
        found.firstOrNull()?.let { (_, best) ->
            Feature(
                image = best.thumbnails,
                title = best.title,
                detail = stringResource(Res.string.stats_new_best),
                size = 48.dp,
            )
        }
    }
}

@Composable
private fun weekdayName(index: Int): String = weekdayFullName(DayOfWeek(index + 1))

@Composable
private fun WeekdayCard(
    stats: AnalyticsPeriodStats,
    cards: CardState,
) {
    val values = LongArray(7)
    stats.secondsByDay.forEach { (day, seconds) -> values[day.dayOfWeek.isoDayNumber - 1] += seconds }
    val best = values.indices.maxByOrNull { values[it] } ?: 0
    StatsCard(
        key = "weekday",
        cards = cards,
        detail = {
            WeekdayBars(
                values = values.toList(),
                shown = values.map { formatListeningTime(it) },
                labels = stringResource(Res.string.stats_weekday_initials).split(','),
            )
        },
    ) {
        CardTitle(stringResource(Res.string.stats_weekday))
        Headline(weekdayName(best))
        Muted(stringResource(Res.string.stats_in_total, formatListeningTime(values[best])))
    }
}

private fun hourName(hour: Int): String = "${hour.toString().padStart(2, '0')}:00"

@Composable
private fun HourCard(
    stats: AnalyticsPeriodStats,
    cards: CardState,
) {
    val values = stats.secondsByHour
    val best = values.indices.maxByOrNull { values[it] } ?: 0
    StatsCard(
        key = "hour",
        cards = cards,
        detail = {
            ListeningLine(
                values = values,
                shown = values.map { formatListeningTime(it) },
                names = values.indices.map { hourName(it) },
                labels = values.indices.filter { it % 6 == 0 }.associateWith { hourName(it) },
            )
        },
    ) {
        CardTitle(stringResource(Res.string.stats_hour))
        Headline(hourName(best))
        Muted(stringResource(Res.string.stats_in_total, formatListeningTime(values[best])))
    }
}

@Composable
private fun HabitsCard(
    uiState: AnalyticsUiState,
    stats: AnalyticsPeriodStats,
) {
    val start = uiState.periodStart ?: return
    val end = uiState.periodEnd ?: return
    val elapsed = start.daysUntil(end) + 1
    val biggest = stats.secondsByDay.maxByOrNull { it.value }
    StatsCard {
        CardTitle(stringResource(Res.string.stats_habits))
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitTile(
                    label = stringResource(Res.string.stats_active_days),
                    value = stringResource(Res.string.stats_of, "${stats.activeDays}", "$elapsed"),
                    hint = stringResource(Res.string.stats_a_day, formatListeningTime(stats.listenedSeconds / stats.activeDays.coerceAtLeast(1))),
                )
                HabitTile(
                    label = stringResource(Res.string.stats_streak),
                    value = stringResource(Res.string.stats_days, "${stats.longestStreak}"),
                    hint = stringResource(Res.string.stats_days_in_a_row),
                )
            }
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HabitTile(
                    label = stringResource(Res.string.analytics_longest_session),
                    value = formatListeningTime(stats.longestSessionSeconds),
                    hint = stats.longestSessionDay?.let { formatChartDayShort(it) },
                )
                HabitTile(
                    label = stringResource(Res.string.stats_biggest_day),
                    value = formatListeningTime(biggest?.value ?: 0L),
                    hint = biggest?.key?.let { formatChartDayShort(it) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.HabitTile(
    label: String,
    value: String,
    hint: String?,
) {
    Column(
        modifier =
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Muted(label)
        Text(value, style = typo().titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(vertical = 2.dp))
        if (hint != null) Muted(hint)
    }
}

// This app's own cards

@Composable
private fun CalendarCard(uiState: AnalyticsUiState) {
    val year = uiState.listeningYear.data?.takeIf { it.playsByDay.isNotEmpty() } ?: return
    val today = remember { now().date }
    var selected by remember(year.year) { mutableStateOf<LocalDate?>(null) }
    val plays = stringResource(Res.string.lower_plays)
    StatsCard {
        CardTitle(stringResource(Res.string.analytics_listening_calendar))
        Muted(stringResource(Res.string.analytics_calendar_summary, "${year.plays}", "${year.activeDays}"))
        ListeningCalendarGrid(
            year = year,
            today = today,
            selected = selected,
            onSelect = { selected = it },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp),
        )
        Muted(
            selected?.let { day -> "${year.playsByDay[day] ?: 0} $plays · ${formatChartDay(day)}" }
                ?: stringResource(Res.string.analytics_calendar_hint),
        )
        ListeningCalendarLegend(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun MilestonesCard(uiState: AnalyticsUiState) {
    val year = uiState.listeningYear.data?.takeIf { it.playsByDay.isNotEmpty() } ?: return
    TitledCard(stringResource(Res.string.analytics_milestones, "${year.year}")) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            year.milestones.forEach { milestone ->
                MilestoneCard(milestone, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun AlbumsCard(
    uiState: AnalyticsUiState,
    cards: CardState,
    actions: StatsActions,
) {
    val albums = uiState.topAlbums.data.orEmpty()
    val (played, album) = albums.firstOrNull() ?: return
    val plays = stringResource(Res.string.lower_plays)
    StatsCard(
        key = "albums",
        cards = cards,
        detail = {
            RankList(
                rows =
                    albums.take(RANK_ROWS).map { (own, what) ->
                        RankRow(
                            title = what.title,
                            detail = listOfNotNull(what.artistName?.connectArtists(), "${own.playCount} $plays").joinToString(" · "),
                            value = own.playCount.toLong(),
                            image = what.thumbnails,
                            onClick = { actions.album(what.browseId) },
                        )
                    },
                circle = false,
            )
            SeeAll {
                actions.list(LibraryDynamicPlaylistType.TopAlbums(uiState.periodStart, uiState.periodEnd))
            }
        },
    ) {
        CardTitle(stringResource(Res.string.your_top_albums))
        Feature(
            image = album.thumbnails,
            title = album.title,
            detail = album.artistName?.connectArtists().orEmpty(),
            accent = "${played.playCount} $plays",
        )
    }
}

@Composable
private fun RecentCard(
    uiState: AnalyticsUiState,
    sharedViewModel: SharedViewModel,
    selectionState: SongSelectionState,
    playingTrack: String?,
    actions: StatsActions,
) {
    val records = uiState.recentlyRecord.data.orEmpty()
    if (records.isEmpty()) return
    val name = getStringBlocking(Res.string.your_recently_played)
    val songs = records.map { it.second }
    // Rows keep their own side margins, so the card only pads its title.
    Column(
        modifier =
            Modifier
                .padding(horizontal = PAGE_PADDING, vertical = 6.dp)
                .fillMaxWidth()
                .clip(CARD_CORNER)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .padding(top = 18.dp, bottom = 8.dp),
    ) {
        Box(Modifier.padding(start = 20.dp, bottom = 6.dp)) { CardTitle(stringResource(Res.string.your_recently_played)) }
        records.forEach { (event, entity) ->
            val track = entity.toTrack()
            SongFullWidthItems(
                track = track,
                isPlaying = track.videoId == playingTrack,
                modifier = Modifier.fillMaxWidth(),
                onMoreClickListener = { actions.more(entity) },
                onClickListener = { actions.play(songs, entity, name) },
                onAddToQueue = { sharedViewModel.addListToQueue(arrayListOf(track)) },
                selectionMode = selectionState.isActive,
                isSelected = selectionState.isSelected(track.videoId),
                onLongClick = { selectionState.start(it) },
                onSelectToggle = { selectionState.toggle(it) },
                rightView = { Muted(formatPlayedAt(event.timestamp)) },
            )
        }
    }
}
