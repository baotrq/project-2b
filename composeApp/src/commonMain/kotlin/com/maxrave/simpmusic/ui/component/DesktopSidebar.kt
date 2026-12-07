package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import com.kyant.backdrop.highlight.Highlight
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.extension.barBlurStyle
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.KeyboardArrowDown
import com.maxrave.simpmusic.ui.icon.LeftPanelClose
import com.maxrave.simpmusic.ui.icon.LeftPanelOpen
import com.maxrave.simpmusic.ui.icon.LibraryMusic
import com.maxrave.simpmusic.ui.icon.PushPin
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.Sort
import com.maxrave.simpmusic.ui.icon.TrendingUp
import com.maxrave.simpmusic.ui.icon.VolumeUp
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibrarySidebarItem
import com.maxrave.simpmusic.viewModel.LibrarySidebarKind
import com.maxrave.simpmusic.viewModel.LibrarySidebarViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.albums
import simpmusic.composeapp.generated.resources.alphabetical
import simpmusic.composeapp.generated.resources.artist
import simpmusic.composeapp.generated.resources.artists
import simpmusic.composeapp.generated.resources.baseline_downloaded
import simpmusic.composeapp.generated.resources.baseline_favorite_24
import simpmusic.composeapp.generated.resources.collapse_your_library
import simpmusic.composeapp.generated.resources.downloaded
import simpmusic.composeapp.generated.resources.expand_your_library
import simpmusic.composeapp.generated.resources.favorite
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.most_played
import simpmusic.composeapp.generated.resources.move_down
import simpmusic.composeapp.generated.resources.move_up
import simpmusic.composeapp.generated.resources.playlist
import simpmusic.composeapp.generated.resources.playlists
import simpmusic.composeapp.generated.resources.podcast
import simpmusic.composeapp.generated.resources.podcasts
import simpmusic.composeapp.generated.resources.recents
import simpmusic.composeapp.generated.resources.search_in_your_library
import simpmusic.composeapp.generated.resources.sidebar_pin
import simpmusic.composeapp.generated.resources.sidebar_pinned
import simpmusic.composeapp.generated.resources.sidebar_sort
import simpmusic.composeapp.generated.resources.sidebar_unpin
import simpmusic.composeapp.generated.resources.your_library
import kotlin.reflect.KClass

private val SidebarExpandedWidth = 280.dp
private val SidebarCollapsedWidth = 72.dp

/**
 * The Desktop sidebar, Spotify style: a second rounded panel beside the content panel. Navigation
 * sits on top, then "Your library", whose header opens the Library tab (so Library leaves the
 * navigation). Below it: what the user pinned (Favorite, Downloaded and Most played to start with,
 * dragged into any order), then Playlists (local, saved and the YouTube account's own), Albums,
 * Artists and Podcasts, each a foldable section of covers. Any row pins from a hover button or a
 * right click. It folds to a 72dp strip of covers and remembers which way it was left.
 */
@Composable
fun DesktopSidebar(
    navController: NavController,
    containerColor: Color,
    showAnalyticsTab: Boolean,
    showMixForYouTab: Boolean,
    modifier: Modifier = Modifier,
    viewModel: LibrarySidebarViewModel = koinViewModel(),
    // Fork: the full-size player is open beside the strip, so it stays narrow and anything clicked here
    // collapses the player to show what was clicked.
    playerOpen: Boolean = false,
    onClosePlayer: () -> Unit = {},
    reloadDestinationIfNeeded: (KClass<*>) -> Unit = { _ -> },
) {
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    // See the note in AppBottomNavigationBar: `ordinal` is the tab's identity, not its position.
    val navScreens =
        listOfNotNull(
            BottomNavScreen.Home,
            BottomNavScreen.MixForYou.takeIf { showMixForYouTab },
            BottomNavScreen.Analytics.takeIf { showAnalyticsTab },
            BottomNavScreen.Search,
        )
    var selectedIndex by rememberSaveable { mutableIntStateOf(BottomNavScreen.Home.ordinal) }
    // A tab can disappear under the user (tracking turned off, YouTube session ended); fall back to
    // Home so nothing is left highlighted.
    LaunchedEffect(showAnalyticsTab, showMixForYouTab) {
        if ((!showAnalyticsTab && selectedIndex == BottomNavScreen.Analytics.ordinal) ||
            (!showMixForYouTab && selectedIndex == BottomNavScreen.MixForYou.ordinal)
        ) {
            selectedIndex = BottomNavScreen.Home.ordinal
        }
    }
    val selectTab: (BottomNavScreen) -> Unit = { screen ->
        onClosePlayer()
        if (selectedIndex == screen.ordinal) {
            if (currentBackStackEntry?.destination?.hierarchy?.any { it.hasRoute(screen.destination::class) } == true) {
                // With the player open, a click on the tab under it only uncovers the tab.
                if (!playerOpen) reloadDestinationIfNeeded(screen.destination::class)
            } else {
                navController.navigate(screen.destination)
            }
        } else {
            selectedIndex = screen.ordinal
            navController.navigate(screen.destination) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Local playlists are observed, but the other library reads are one-shot, so the list is read again
    // whenever the user moves between screens, which is where a like, follow or new playlist happens.
    LaunchedEffect(currentBackStackEntry?.id) { viewModel.refresh() }
    val storedCollapsed by viewModel.collapsed.collectAsStateWithLifecycle()
    val collapsed = storedCollapsed || playerOpen
    val libraryItems by viewModel.items.collectAsStateWithLifecycle()
    val pins by viewModel.pins.collectAsStateWithLifecycle()
    val closedSections by viewModel.closedSections.collectAsStateWithLifecycle()
    val playingQueueId by viewModel.playingQueueId.collectAsStateWithLifecycle()

    var alphabetical by rememberSaveable { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // The search field is hidden while folded, so its text must not keep filtering the strip.
    val activeQuery = if (collapsed) "" else query.trim()

    val collectionTitles =
        mapOf(
            LibrarySidebarViewModel.COLLECTION_FAVORITE to stringResource(Res.string.favorite),
            LibrarySidebarViewModel.COLLECTION_DOWNLOADED to stringResource(Res.string.downloaded),
            LibrarySidebarViewModel.COLLECTION_MOST_PLAYED to stringResource(Res.string.most_played),
        )
    fun LibrarySidebarItem.displayTitle(): String = if (kind == LibrarySidebarKind.COLLECTION) collectionTitles[key].orEmpty() else title

    val byKey = remember(libraryItems) { libraryItems.associateBy { it.key } }
    val matches: (LibrarySidebarItem) -> Boolean = { it.displayTitle().contains(activeQuery, ignoreCase = true) }
    // Pinned, in the user's order; a pin whose item is gone (unfollowed, account list not read yet) waits unseen.
    val pinnedItems = pins.mapNotNull { byKey[it] }.filter(matches)
    val sections =
        remember(libraryItems, pins, alphabetical, activeQuery, collectionTitles) {
            val pinSet = pins.toSet()
            val rest = libraryItems.filter { it.key !in pinSet && matches(it) }
            val sorted =
                if (alphabetical) {
                    rest.sortedBy { it.displayTitle().lowercase() }
                } else {
                    // Newest first; what has no date here (live YouTube playlists) goes after what does.
                    rest.sortedWith(compareByDescending<LibrarySidebarItem, LocalDateTime?>(nullsFirst()) { it.addedAt })
                }
            listOf(LibrarySidebarKind.PLAYLIST, LibrarySidebarKind.ALBUM, LibrarySidebarKind.ARTIST, LibrarySidebarKind.PODCAST)
                .map { kind ->
                    // Unpinned collections lead the Playlists section, in their fixed order.
                    val collections = if (kind == LibrarySidebarKind.PLAYLIST) rest.filter { it.kind == LibrarySidebarKind.COLLECTION } else emptyList()
                    kind to collections + sorted.filter { it.kind == kind }
                }.filter { it.second.isNotEmpty() }
        }

    val width by animateDpAsState(if (collapsed) SidebarCollapsedWidth else SidebarExpandedWidth, label = "sidebarWidth")
    // What the glass controls refract: the panel's own colour, recorded by a box that is their sibling,
    // never their parent (nesting them inside the source is the RuntimeShader feedback loop).
    val backdrop = rememberBackdrop(containerColor)
    val listState = rememberLazyListState()
    val hazeState = rememberHazeState()
    // The list runs the panel's full height, under the navigation and the library header that float
    // over it, so its top padding is their measured height.
    var headerHeightPx by remember { mutableIntStateOf(0) }
    // Derived, so scrolling recomposes only when the list reaches or leaves its very top.
    val atTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    // Home's header: nothing behind it at the top of the list, the list blurred once it scrolls under.
    val blurAlpha by animateFloatAsState(if (atTop) 0f else 1f, tween(300), label = "sidebarHeaderBlur")
    // The strip narrows for the full-size player but keeps its usual room in the row, so the content
    // beside it stays put under the page and is exactly where it was when the page moves away.
    val roomWidth by animateDpAsState(if (storedCollapsed) SidebarCollapsedWidth else SidebarExpandedWidth, label = "sidebarRoom")
    val open: (LibrarySidebarItem) -> Unit = { item ->
        onClosePlayer()
        navController.navigate(item.destination)
    }
    val rowFor: @Composable (LibrarySidebarItem, SidebarRowMenu) -> Unit = { item, menu ->
        SidebarLibraryRow(
            title = item.displayTitle(),
            subtitle = item.subtitleText(),
            pinned = item.key in pins,
            playing = item.queueId != null && item.queueId.removePrefix("VL") == playingQueueId,
            collapsed = collapsed,
            menu = menu,
            onClick = { open(item) },
            onTogglePin = { viewModel.togglePin(item.key) },
        ) {
            SidebarCover(item)
        }
    }
    Box(
        modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(roomWidth.roundToPx(), placeable.height) { placeable.placeRelative(0, 0) }
            }.width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
    ) {
        // Off, the controls draw flat and nothing reads the recording.
        if (LocalLiquidGlassEnabled.current) Box(Modifier.matchParentSize().layerBackdrop(backdrop))
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            // The capsule player floats over the panel's bottom (60dp tall, 20dp above the window's
            // edge, i.e. 72dp above this panel's), so the last row can scroll up clear of it.
            contentPadding = PaddingValues(top = with(LocalDensity.current) { headerHeightPx.toDp() }, bottom = 80.dp),
        ) {
            if (pinnedItems.isNotEmpty()) {
                if (!collapsed) {
                    item(key = "header_pinned") {
                        SidebarSectionHeader(stringResource(Res.string.sidebar_pinned), pinnedItems.size, closed = null, onToggle = {})
                    }
                }
                // One item, so a pinned row can be dragged among the others without the list recycling it.
                item(key = "pinned_group") {
                    PinnedGroup(
                        items = pinnedItems,
                        // While searching, the visible pins are a subset; reordering a subset would lose the rest.
                        reorderable = activeQuery.isEmpty(),
                        onReorder = { visibleOrder ->
                            val visible = visibleOrder.toSet()
                            viewModel.setPinOrder(visibleOrder + pins.filter { it !in visible })
                        },
                        // By the rows on screen, so a pin waiting unseen never swallows a step.
                        onMove = { key, delta ->
                            val visibleOrder = pinnedItems.map { it.key }.toMutableList()
                            val at = visibleOrder.indexOf(key)
                            val to = at + delta
                            if (at >= 0 && to in visibleOrder.indices) {
                                visibleOrder.add(to, visibleOrder.removeAt(at))
                                val visible = visibleOrder.toSet()
                                viewModel.setPinOrder(visibleOrder + pins.filter { it !in visible })
                            }
                        },
                        row = rowFor,
                    )
                }
            }
            sections.forEach { (kind, sectionItems) ->
                val closed = kind in closedSections && activeQuery.isEmpty()
                if (collapsed) {
                    item(key = "divider_${kind.name}") {
                        HorizontalDivider(
                            Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        )
                    }
                } else {
                    item(key = "header_${kind.name}") {
                        SidebarSectionHeader(
                            title = stringResource(kind.sectionLabel()),
                            count = sectionItems.size,
                            closed = closed,
                            onToggle = { viewModel.toggleSection(kind) },
                        )
                    }
                }
                if (!closed || collapsed) {
                    items(sectionItems, key = { it.key }) { item ->
                        rowFor(item, SidebarRowMenu.None)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                // A wheel turned over the header scrolls the list under it, as anywhere else in the panel.
                // Reversed once, like the list's own: the wheel moves the content, not the viewport.
                .scrollable(listState, Orientation.Vertical, reverseDirection = true),
        ) {
            if (blurAlpha > 0f) {
                Box(
                    Modifier
                        .matchParentSize()
                        .graphicsLayer { alpha = blurAlpha }
                        .hazeBlur(HazeInput.Sources(hazeState), barBlurStyle(containerColor, 0.3f)),
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                navScreens.forEach { screen ->
                    SidebarNavRow(
                        backdrop = backdrop,
                        label = stringResource(screen.title),
                        selected = selectedIndex == screen.ordinal,
                        collapsed = collapsed,
                        onClick = { selectTab(screen) },
                        icon = screen.icon,
                    )
                }
                HorizontalDivider(
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
                LibraryHeader(
                    backdrop = backdrop,
                    selected = selectedIndex == BottomNavScreen.Library.ordinal,
                    collapsed = collapsed,
                    searching = searching,
                    query = query,
                    alphabetical = alphabetical,
                    onOpenLibrary = { selectTab(BottomNavScreen.Library) },
                    onToggle = {
                        searching = false
                        query = ""
                        // Closing the player is what widens the strip again.
                        if (playerOpen) onClosePlayer() else viewModel.setCollapsed(!collapsed)
                    },
                    onStartSearch = { searching = true },
                    onQueryChange = { query = it },
                    onCloseSearch = {
                        searching = false
                        query = ""
                    },
                    onSortChange = { alphabetical = it },
                )
            }
        }
    }
}

private fun LibrarySidebarKind.sectionLabel(): StringResource =
    when (this) {
        LibrarySidebarKind.COLLECTION, LibrarySidebarKind.PLAYLIST -> Res.string.playlists
        LibrarySidebarKind.ARTIST -> Res.string.artists
        LibrarySidebarKind.ALBUM -> Res.string.albums
        LibrarySidebarKind.PODCAST -> Res.string.podcasts
    }

@Composable
private fun LibrarySidebarItem.subtitleText(): String {
    val kindLabel =
        stringResource(
            when (kind) {
                LibrarySidebarKind.COLLECTION, LibrarySidebarKind.PLAYLIST -> Res.string.playlist
                LibrarySidebarKind.ARTIST -> Res.string.artist
                LibrarySidebarKind.ALBUM -> Res.string.album
                LibrarySidebarKind.PODCAST -> Res.string.podcast
            },
        )
    val detail =
        when {
            trackCount != null -> pluralStringResource(Res.plurals.liked_songs_count, trackCount, trackCount)
            else -> subtitle?.takeIf { it.isNotBlank() }
        }
    return listOfNotNull(kindLabel, detail).joinToString(" · ")
}

/** Whether a row's menu offers Move up / Move down, and which of them make sense where it sits. */
private enum class SidebarRowMenu { None, Pinned, PinnedFirst, PinnedLast, PinnedOnly }

/** A small uppercase heading, Home's section kicker; tapping it folds the section when [closed] is not null. */
@Composable
private fun SidebarSectionHeader(
    title: String,
    count: Int,
    closed: Boolean?,
    onToggle: () -> Unit,
) {
    val rotation by animateFloatAsState(if (closed == true) -90f else 0f, label = "sidebarSectionChevron")
    Row(
        Modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(if (closed != null) Modifier.clickable(onClick = onToggle) else Modifier)
            .padding(start = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            title.uppercase(),
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            count.toString(),
            style = typo().bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        if (closed != null) {
            Icon(
                SimpIcons.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp).rotate(rotation),
            )
        }
    }
}

/**
 * The pinned rows. With a mouse a row is dragged straight to its new place (touch keeps the list's
 * scroll and moves pins from the long-press menu instead); the order is saved when it is let go.
 */
@Composable
private fun PinnedGroup(
    items: List<LibrarySidebarItem>,
    reorderable: Boolean,
    onReorder: (List<String>) -> Unit,
    onMove: (key: String, delta: Int) -> Unit,
    row: @Composable (LibrarySidebarItem, SidebarRowMenu) -> Unit,
) {
    val keys = items.map { it.key }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    // One state for the group's lifetime, since a running gesture holds on to it; it follows the saved
    // pins whenever they change, except mid-drag.
    var order by remember { mutableStateOf(keys) }
    var lastKeys by remember { mutableStateOf(keys) }
    if (keys != lastKeys) {
        lastKeys = keys
        if (draggingKey == null) order = keys
    }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowPx = with(LocalDensity.current) { SidebarRowHeight.toPx() }
    val byKey = items.associateBy { it.key }
    // A gesture outlives the recomposition that started it, so what it compares and calls is read fresh.
    val currentKeys by rememberUpdatedState(keys)
    val currentOnReorder by rememberUpdatedState(onReorder)
    Column(Modifier.fillMaxWidth()) {
        order.forEachIndexed { index, rowKey ->
            val item = byKey[rowKey] ?: return@forEachIndexed
            // Keyed, so a row keeps its gesture while it changes places with its neighbours.
            key(rowKey) {
                val dragging = rowKey == draggingKey
                val menu =
                    when {
                        order.size == 1 -> SidebarRowMenu.PinnedOnly
                        index == 0 -> SidebarRowMenu.PinnedFirst
                        index == order.lastIndex -> SidebarRowMenu.PinnedLast
                        else -> SidebarRowMenu.Pinned
                    }
                // The gesture sits on a box that does not move with the drag; the translated box inside
                // would otherwise shift its own pointer coordinates and swallow the movement.
                Box(
                    Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .then(
                            if (reorderable) {
                                Modifier.pointerInput(rowKey) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        if (down.type != PointerType.Mouse || !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
                                        val start =
                                            awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                                                ?: return@awaitEachGesture
                                        draggingKey = rowKey
                                        dragOffset = start.position.y - down.position.y
                                        try {
                                            drag(start.id) { change ->
                                                dragOffset += change.positionChange().y
                                                change.consume()
                                                // Swap with a neighbour once the row is more than half way over it.
                                                val list = order
                                                val at = list.indexOf(rowKey)
                                                if (dragOffset > rowPx / 2 && at in 0 until list.lastIndex) {
                                                    order = list.toMutableList().apply { add(at + 1, removeAt(at)) }
                                                    dragOffset -= rowPx
                                                } else if (dragOffset < -rowPx / 2 && at > 0) {
                                                    order = list.toMutableList().apply { add(at - 1, removeAt(at)) }
                                                    dragOffset += rowPx
                                                }
                                            }
                                        } finally {
                                            draggingKey = null
                                            dragOffset = 0f
                                            if (order != currentKeys) currentOnReorder(order)
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Box(
                        Modifier
                            .graphicsLayer {
                                if (dragging) {
                                    translationY = dragOffset
                                    shadowElevation = 8.dp.toPx()
                                    shape = RoundedCornerShape(8.dp)
                                    clip = true
                                }
                            }.then(
                                // Lifted off the list, so the rows it passes over do not show through it.
                                if (dragging) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest) else Modifier,
                            ),
                    ) {
                        CompositionLocalProvider(LocalSidebarMove provides { delta: Int -> onMove(rowKey, delta) }) {
                            row(item, if (reorderable) menu else SidebarRowMenu.None)
                        }
                    }
                }
            }
        }
    }
}

// How a pinned row's menu moves it; the group provides it so the row needs no reordering parameters.
private val LocalSidebarMove = staticCompositionLocalOf<(Int) -> Unit> { {} }

private val SidebarRowHeight = 56.dp

@Composable
private fun SidebarNavRow(
    backdrop: PlatformBackdrop,
    label: String,
    selected: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .padding(horizontal = if (collapsed) 12.dp else 8.dp)
            .then(if (collapsed) Modifier.size(48.dp) else Modifier.fillMaxWidth().height(48.dp))
            .then(if (selected) Modifier.liquidGlass(backdrop, RoundedCornerShape(24.dp), highlight = SidebarGlassRim) else Modifier)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (collapsed) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(16.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides color) { icon() }
        if (!collapsed) {
            Text(label, style = typo().bodyMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}


@Composable
private fun LibraryHeader(
    backdrop: PlatformBackdrop,
    selected: Boolean,
    collapsed: Boolean,
    searching: Boolean,
    query: String,
    alphabetical: Boolean,
    onOpenLibrary: () -> Unit,
    onToggle: () -> Unit,
    onStartSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onSortChange: (Boolean) -> Unit,
) {
    if (collapsed) {
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            SidebarGlassButton(backdrop, SimpIcons.LeftPanelOpen, stringResource(Res.string.expand_your_library), onToggle)
        }
        return
    }
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    // The field grows out of the search button (its width) over the title, and folds back into it.
    val searchButtonPx = with(LocalDensity.current) { 36.dp.roundToPx() }
    var sortMenu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .height(48.dp)
            .then(
                if (selected && !searching) {
                    Modifier.liquidGlass(backdrop, RoundedCornerShape(24.dp), highlight = SidebarGlassRim)
                } else {
                    Modifier
                },
            ).clip(RoundedCornerShape(24.dp))
            .clickable(enabled = !searching, onClick = onOpenLibrary)
            .padding(start = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !searching,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        SimpIcons.LibraryMusic,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(Res.string.your_library),
                        style = typo().labelSmall,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        SidebarGlassButton(
                            backdrop,
                            SimpIcons.Sort,
                            "${stringResource(Res.string.sidebar_sort)}: " +
                                stringResource(if (alphabetical) Res.string.alphabetical else Res.string.recents),
                        ) { sortMenu = true }
                        DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                            listOf(false to Res.string.recents, true to Res.string.alphabetical).forEach { (value, label) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(label),
                                            style = typo().bodyMedium,
                                            color = if (alphabetical == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    onClick = {
                                        onSortChange(value)
                                        sortMenu = false
                                    },
                                )
                            }
                        }
                    }
                    SidebarGlassButton(backdrop, SimpIcons.Search, stringResource(Res.string.search_in_your_library), onStartSearch)
                }
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = searching,
                enter = expandHorizontally(expandFrom = Alignment.End, initialWidth = { searchButtonPx }) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.End, targetWidth = { searchButtonPx }) + fadeOut(),
            ) {
                LibrarySearchField(backdrop, query, onQueryChange, onCloseSearch, Modifier.fillMaxWidth())
            }
        }
        SidebarGlassButton(backdrop, SimpIcons.LeftPanelClose, stringResource(Res.string.collapse_your_library), onToggle)
    }
}

@Composable
private fun SidebarIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

// The 1dp uniform rim every small glass control in the app carries; the default rim lights one side
// only and does not show on anything this small.
private val SidebarGlassRim = Highlight(width = 1.dp)

@Composable
private fun SidebarGlassButton(
    backdrop: PlatformBackdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    LiquidGlassIconButton(
        backdrop = backdrop,
        imageVector = icon,
        modifier = Modifier.size(36.dp).semantics { this.contentDescription = contentDescription },
        tint = MaterialTheme.colorScheme.onSurface,
        highlight = SidebarGlassRim,
        onClick = onClick,
    )
}

@Composable
private fun LibrarySearchField(
    backdrop: PlatformBackdrop,
    query: String,
    onQueryChange: (String) -> Unit,
    onCloseSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Row(
        modifier
            .height(36.dp)
            .liquidGlass(backdrop, RoundedCornerShape(18.dp), interactive = false, highlight = SidebarGlassRim)
            .padding(start = 12.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(SimpIcons.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            if (query.isEmpty()) {
                Text(
                    stringResource(Res.string.search_in_your_library),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = typo().bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        SidebarIconButton(SimpIcons.Close, stringResource(Res.string.search_in_your_library), onCloseSearch)
    }
}


/**
 * One library row: cover, title, kind and detail. Hovering shows a pin button at its end; a right
 * click (or a long press on touch) opens Pin/Unpin, plus Move up/down on a pinned row.
 */
@Composable
private fun SidebarLibraryRow(
    title: String,
    subtitle: String,
    pinned: Boolean,
    playing: Boolean,
    collapsed: Boolean,
    menu: SidebarRowMenu,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    cover: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    var menuOpen by remember { mutableStateOf(false) }
    val move = LocalSidebarMove.current
    Box {
        Row(
            Modifier
                .padding(horizontal = if (collapsed) 12.dp else 8.dp)
                .then(if (collapsed) Modifier.size(width = 48.dp, height = SidebarRowHeight) else Modifier.fillMaxWidth().height(SidebarRowHeight))
                .clip(RoundedCornerShape(8.dp))
                .background(if (hovered) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f) else Color.Transparent)
                .hoverable(interaction)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                event.changes.forEach { it.consume() }
                                menuOpen = true
                            }
                        }
                    }
                }.combinedClickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    onClick = onClick,
                    onLongClick = { menuOpen = true },
                ).padding(horizontal = if (collapsed) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            cover()
            if (!collapsed) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = typo().bodyMedium,
                        color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        subtitle,
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    hovered || menuOpen -> {
                        val pinLabel = stringResource(if (pinned) Res.string.sidebar_unpin else Res.string.sidebar_pin)
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePin)
                                .semantics { contentDescription = pinLabel },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                SimpIcons.PushPin,
                                contentDescription = null,
                                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(if (pinned) 30f else 0f).size(18.dp),
                            )
                        }
                    }
                    playing -> Icon(SimpIcons.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (pinned) Res.string.sidebar_unpin else Res.string.sidebar_pin), style = typo().bodyMedium) },
                leadingIcon = { Icon(SimpIcons.PushPin, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = {
                    menuOpen = false
                    onTogglePin()
                },
            )
            if (menu == SidebarRowMenu.Pinned || menu == SidebarRowMenu.PinnedLast) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.move_up), style = typo().bodyMedium) },
                    onClick = {
                        menuOpen = false
                        move(-1)
                    },
                )
            }
            if (menu == SidebarRowMenu.Pinned || menu == SidebarRowMenu.PinnedFirst) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.move_down), style = typo().bodyMedium) },
                    onClick = {
                        menuOpen = false
                        move(1)
                    },
                )
            }
        }
    }
}

@Composable
private fun SidebarCover(item: LibrarySidebarItem) {
    if (item.kind == LibrarySidebarKind.COLLECTION) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            when (item.collection) {
                LibraryDynamicPlaylistType.Favorite ->
                    Image(painterResource(Res.drawable.baseline_favorite_24), contentDescription = null, modifier = Modifier.size(24.dp))
                LibraryDynamicPlaylistType.Downloaded ->
                    Image(painterResource(Res.drawable.baseline_downloaded), contentDescription = null, modifier = Modifier.size(24.dp))
                else -> Icon(SimpIcons.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
        return
    }
    val shape = if (item.kind == LibrarySidebarKind.ARTIST) CircleShape else RoundedCornerShape(8.dp)
    if (item.thumbnail.isNullOrEmpty()) {
        // A local playlist with no artwork: the gradient its title tile has in the Library grid,
        // without the title and badge, which that tile sizes for 150dp and which cannot be read at 48.
        Box(
            Modifier
                .size(48.dp)
                .clip(shape)
                .background(Brush.linearGradient(generateGradientFromTitle(item.title))),
        )
        return
    }
    val fallback = rememberHolderPainter()
    AsyncImage(
        // A row the list rebuilds (sort, search, scroll back) must not flash the holder and fade the
        // cover in again: one size-free memory key, used as its own placeholder, puts the cover that
        // is already decoded on the very first frame, and there is no fade to replay.
        model =
            ImageRequest
                .Builder(LocalPlatformContext.current)
                .data(item.thumbnail)
                .diskCachePolicy(CachePolicy.ENABLED)
                .diskCacheKey(item.thumbnail)
                .memoryCacheKey(item.thumbnail)
                .placeholderMemoryCacheKey(item.thumbnail)
                .build(),
        placeholder = fallback,
        error = fallback,
        fallback = fallback,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(48.dp).clip(shape),
    )
}

/** How wide the strip is while the full-size player sits beside it. */
internal val DESKTOP_STRIP_NARROW_WIDTH = SidebarCollapsedWidth
