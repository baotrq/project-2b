package com.maxrave.simpmusic.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.Dp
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
import com.maxrave.simpmusic.expect.ui.DesktopMiniPlayerClearance
import com.maxrave.simpmusic.expect.ui.PlatformBackdrop
import com.maxrave.simpmusic.expect.ui.VerticalScrollBar
import com.maxrave.simpmusic.expect.ui.layerBackdrop
import com.maxrave.simpmusic.expect.ui.rememberBackdrop
import com.maxrave.simpmusic.extension.barBlurStyle
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.KeyboardArrowDown
import com.maxrave.simpmusic.ui.icon.LeftPanelClose
import com.maxrave.simpmusic.ui.icon.LeftPanelOpen
import com.maxrave.simpmusic.ui.icon.PushPin
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.TrendingUp
import com.maxrave.simpmusic.ui.icon.VolumeUp
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.ui.theme.ArtworkShape
import com.maxrave.simpmusic.ui.theme.LocalLiquidGlassEnabled
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.LibrarySidebarItem
import com.maxrave.simpmusic.viewModel.LibrarySidebarKind
import com.maxrave.simpmusic.viewModel.LibrarySidebarViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.album
import simpmusic.composeapp.generated.resources.albums
import simpmusic.composeapp.generated.resources.artist
import simpmusic.composeapp.generated.resources.artists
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
import simpmusic.composeapp.generated.resources.sidebar_pin
import simpmusic.composeapp.generated.resources.sidebar_pinned
import simpmusic.composeapp.generated.resources.sidebar_unpin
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
    // What floats over the panel's bottom edge (the capsule player), which the fold button sits above.
    bottomInset: Dp = 8.dp,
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
    // Folded, the strip opens over the content while the pointer is on it and folds again when it leaves.
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    var peek by remember { mutableStateOf(false) }
    LaunchedEffect(hovered, storedCollapsed, playerOpen) {
        if (hovered && storedCollapsed && !playerOpen) {
            // Short waits both ways, so crossing the strip on the way elsewhere does not flap it.
            delay(120)
            peek = true
        } else {
            if (peek) delay(250)
            peek = false
        }
    }
    val collapsed = (storedCollapsed && !peek) || playerOpen
    val libraryItems by viewModel.items.collectAsStateWithLifecycle()
    val pins by viewModel.pins.collectAsStateWithLifecycle()
    val closedSections by viewModel.closedSections.collectAsStateWithLifecycle()
    val playingQueueId by viewModel.playingQueueId.collectAsStateWithLifecycle()

    val collectionTitles =
        mapOf(
            LibrarySidebarViewModel.COLLECTION_FAVORITE to stringResource(Res.string.favorite),
            LibrarySidebarViewModel.COLLECTION_DOWNLOADED to stringResource(Res.string.downloaded),
            LibrarySidebarViewModel.COLLECTION_MOST_PLAYED to stringResource(Res.string.most_played),
        )
    fun LibrarySidebarItem.displayTitle(): String = if (kind == LibrarySidebarKind.COLLECTION) collectionTitles[key].orEmpty() else title

    val byKey = remember(libraryItems) { libraryItems.associateBy { it.key } }
    // Pinned, in the user's order; a pin whose item is gone (unfollowed, account list not read yet) waits unseen.
    val pinnedItems = pins.mapNotNull { byKey[it] }
    val sections =
        remember(libraryItems, pins) {
            val pinSet = pins.toSet()
            val rest = libraryItems.filter { it.key !in pinSet }
            // Newest first; what has no date here (live YouTube playlists) goes after what does.
            val sorted = rest.sortedWith(compareByDescending<LibrarySidebarItem, LocalDateTime?>(nullsFirst()) { it.addedAt })
            listOf(LibrarySidebarKind.PLAYLIST, LibrarySidebarKind.ALBUM, LibrarySidebarKind.ARTIST, LibrarySidebarKind.PODCAST)
                .map { kind ->
                    // Unpinned collections lead the Playlists section, in their fixed order.
                    val collections = if (kind == LibrarySidebarKind.PLAYLIST) rest.filter { it.kind == LibrarySidebarKind.COLLECTION } else emptyList()
                    kind to collections + sorted.filter { it.kind == kind }
                }.filter { it.second.isNotEmpty() }
        }

    val width by animateDpAsState(
        if (collapsed) SidebarCollapsedWidth else SidebarExpandedWidth,
        tween(240, easing = FastOutSlowInEasing),
        label = "sidebarWidth",
    )
    // What the rows lay out as. Folding keeps the open layout, at its full width, until the panel has
    // finished closing over it, so closing is the reverse of opening instead of a jump to the strip.
    val collapsing by rememberUpdatedState(collapsed)
    val folded by remember { derivedStateOf { collapsing && width <= SidebarCollapsedWidth + 1.dp } }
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
    val roomWidth by animateDpAsState(
        if (storedCollapsed) SidebarCollapsedWidth else SidebarExpandedWidth,
        tween(240, easing = FastOutSlowInEasing),
        label = "sidebarRoom",
    )
    // Wider than its room, it lies over the content panel, which is the same colour: a shadow and a
    // hairline are what make its rounded right edge show.
    val floating by remember { derivedStateOf { width > roomWidth + 1.dp } }
    val floatElevation by animateDpAsState(if (floating) 16.dp else 0.dp, label = "sidebarFloat")
    val panelShape = RoundedCornerShape(12.dp)
    val open: (LibrarySidebarItem) -> Unit = { item ->
        onClosePlayer()
        navController.navigate(item.destination)
    }
    val rowFor: @Composable (LibrarySidebarItem, SidebarRowMenu) -> Unit = { item, menu ->
        SidebarLibraryRow(
            title = item.displayTitle(),
            // The three collections are one line, like the navigation rows; their size sits at the row's end.
            subtitle = if (item.kind == LibrarySidebarKind.COLLECTION) null else item.subtitleText(),
            count = item.trackCount.takeIf { item.kind == LibrarySidebarKind.COLLECTION },
            pinned = item.key in pins,
            playing = item.queueId != null && item.queueId.removePrefix("VL") == playingQueueId,
            collapsed = folded,
            menu = menu,
            onClick = { open(item) },
            onTogglePin = { viewModel.togglePin(item.key) },
        ) {
            SidebarCover(item)
        }
    }
    Box(
        modifier
            // Wider than its room in the row (opened by hover, or closing again), it draws over the content.
            .zIndex(if (floating) 1f else 0f)
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(roomWidth.roundToPx(), placeable.height) { placeable.placeRelative(0, 0) }
            }.width(width)
            .fillMaxHeight()
            .shadow(floatElevation, panelShape)
            .clip(panelShape)
            .background(containerColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (floating) 0.5f else 0f), panelShape)
            .hoverable(hoverSource),
    ) {
        // Off, the controls draw flat and nothing reads the recording.
        if (LocalLiquidGlassEnabled.current) Box(Modifier.matchParentSize().layerBackdrop(backdrop))
        // Laid out at the width of the state it shows, not the panel's moving width, so nothing
        // inside reflows while the panel opens or closes over it.
        Box(
            Modifier
                .fillMaxHeight()
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .width(if (folded) SidebarCollapsedWidth else SidebarExpandedWidth),
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hazeSource(hazeState),
            // The fold button and whatever floats under it sit over the panel's bottom, so the last
            // row can scroll up clear of both.
            contentPadding = PaddingValues(top = with(LocalDensity.current) { headerHeightPx.toDp() }, bottom = maxOf(bottomInset, 52.dp)),
        ) {
            if (pinnedItems.isNotEmpty()) {
                if (!folded) {
                    item(key = "header_pinned") {
                        SidebarSectionHeader(stringResource(Res.string.sidebar_pinned), pinnedItems.size, closed = null, onToggle = {})
                    }
                }
                // One item, so a pinned row can be dragged among the others without the list recycling it.
                item(key = "pinned_group") {
                    PinnedGroup(
                        items = pinnedItems,
                        reorderable = true,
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
                val closed = kind in closedSections
                if (folded) {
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
                if (!closed || folded) {
                    items(sectionItems, key = { it.key }) { item ->
                        rowFor(item, SidebarRowMenu.None)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        VerticalScrollBar(
            scrollState = listState,
            modifier = Modifier.padding(top = with(LocalDensity.current) { headerHeightPx.toDp() }, bottom = DesktopMiniPlayerClearance),
        )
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
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                (navScreens + BottomNavScreen.Library).forEach { screen ->
                    SidebarNavRow(
                        backdrop = backdrop,
                        label = stringResource(screen.title),
                        selected = selectedIndex == screen.ordinal,
                        collapsed = folded,
                        onClick = { selectTab(screen) },
                        icon = screen.icon,
                    )
                }
            }
        }
        }
        // The fold button, in the panel's bottom right corner, riding its edge as it opens and closes;
        // folded, that puts it on the strip's centre line. It sets how the strip rests, so while
        // hover holds a folded strip open it still offers to keep it open.
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp, bottom = 8.dp)) {
            SidebarGlassButton(
                backdrop,
                if (storedCollapsed || playerOpen) SimpIcons.LeftPanelOpen else SimpIcons.LeftPanelClose,
                stringResource(if (storedCollapsed || playerOpen) Res.string.expand_your_library else Res.string.collapse_your_library),
            ) {
                // Closing the player is what widens the strip again.
                if (playerOpen) onClosePlayer() else viewModel.setCollapsed(!storedCollapsed)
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
            // 24dp from the panel's edge, where the navigation icons start.
            .padding(start = 16.dp, end = 8.dp),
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

// Every row in the panel, navigation or library, is this tall.
private val SidebarRowHeight = 48.dp
private val SidebarCoverSize = 40.dp

@Composable
private fun SidebarNavRow(
    backdrop: PlatformBackdrop,
    label: String,
    selected: Boolean,
    collapsed: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .padding(horizontal = if (collapsed) 12.dp else 8.dp)
            .then(if (collapsed) Modifier.size(48.dp) else Modifier.fillMaxWidth().height(48.dp))
            .then(if (selected) Modifier.liquidGlass(backdrop, RoundedCornerShape(24.dp), highlight = SidebarGlassRim) else Modifier)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            // The icon's centre and the label's start line up with the covers and titles in the list below.
            .padding(start = if (collapsed) 0.dp else 16.dp, end = if (collapsed) 0.dp else if (trailing != null) 6.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(20.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides color) { icon() }
        if (!collapsed) {
            Text(label, style = typo().bodyMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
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

/**
 * One library row: cover, title, kind and detail. With no [subtitle] it is a single line laid out like
 * a navigation row, with [count] at its end. Hovering shows a pin button at its end; a right
 * click (or a long press on touch) opens Pin/Unpin, plus Move up/down on a pinned row.
 */
@Composable
private fun SidebarLibraryRow(
    title: String,
    subtitle: String?,
    count: Int?,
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
    val compact = subtitle == null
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
                ).padding(start = if (collapsed) 0.dp else if (compact) 16.dp else 8.dp, end = if (collapsed) 0.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.spacedBy(if (compact) 20.dp else 12.dp),
        ) {
            cover()
            if (!collapsed) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = typo().bodyMedium,
                        color =
                            when {
                                playing -> MaterialTheme.colorScheme.primary
                                compact -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = typo().bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                    count != null ->
                        Text(
                            count.toString(),
                            style = typo().bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            maxLines = 1,
                            modifier = Modifier.padding(end = 8.dp),
                        )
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
        // A plain glyph in the navigation icons' colour and size: no tile, no colour of its own.
        Icon(
            when (item.collection) {
                LibraryDynamicPlaylistType.Favorite -> SimpIcons.Favorite
                LibraryDynamicPlaylistType.Downloaded -> SimpIcons.Download
                else -> SimpIcons.TrendingUp
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    val shape = if (item.kind == LibrarySidebarKind.ARTIST) CircleShape else ArtworkShape
    if (item.thumbnail.isNullOrEmpty()) {
        // A local playlist with no artwork: the gradient its title tile has in the Library grid,
        // without the title and badge, which that tile sizes for 150dp and which cannot be read at 40.
        Box(
            Modifier
                .size(SidebarCoverSize)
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
        modifier = Modifier.size(SidebarCoverSize).clip(shape),
    )
}

/** How wide the strip is while the full-size player sits beside it. */
internal val DESKTOP_STRIP_NARROW_WIDTH = SidebarCollapsedWidth
