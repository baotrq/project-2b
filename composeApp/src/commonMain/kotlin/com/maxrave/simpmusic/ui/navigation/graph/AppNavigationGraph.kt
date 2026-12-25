package com.maxrave.simpmusic.ui.navigation.graph

import androidx.navigation.toRoute
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.navigation.destination.home.AnalyticsDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.WrappedDestination
import com.maxrave.simpmusic.ui.theme.ForceDarkContent
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.player.FullscreenDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import com.maxrave.simpmusic.ui.screen.home.HomeScreen
import com.maxrave.simpmusic.ui.screen.home.analytics.AnalyticsScreen
import com.maxrave.simpmusic.ui.screen.home.wrapped.WrappedScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryScreen
import com.maxrave.simpmusic.ui.screen.library.MixForYouScreen
import com.maxrave.simpmusic.ui.screen.other.SearchScreen
import com.maxrave.simpmusic.ui.screen.player.FullscreenPlayer

private const val FULLSCREEN_FADE_MS = 160

internal inline fun <reified T : Any> NavGraphBuilder.screen(
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    // Upstream paints each page's own background here, for a gesture that shrinks pages. Ours slide.
    composable<T> { entry -> content(entry) }
}

@Composable
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun AppNavigationGraph(
    innerPadding: PaddingValues,
    navController: NavHostController,
    startDestination: Any = HomeDestination,
    // True where the side rail or sidebar lists Analytics; the phone bottom bar does not.
    analyticsIsTab: Boolean = false,
    hideNavBar: () -> Unit = { },
    showNavBar: (shouldShowNowPlayingSheet: Boolean) -> Unit = { },
    showNowPlayingSheet: () -> Unit = {},
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    NavHost(
        navController,
        startDestination = startDestination,
        // Fork: a carousel. Between tabs the page comes in from the side of the tab being moved to
        // (by tab order); elsewhere opening a page brings it in from the right and going back
        // takes it out to the right. Everything used to slide in from the left, both ways.
        enterTransition = {
            fadeIn(initialAlpha = SLIDE_FADE) + slideInHorizontally { it * slideDirection(pop = false, analyticsIsTab) }
        },
        exitTransition = {
            fadeOut(targetAlpha = SLIDE_FADE) + slideOutHorizontally { -it * slideDirection(pop = false, analyticsIsTab) }
        },
        popEnterTransition = {
            fadeIn(initialAlpha = SLIDE_FADE) + slideInHorizontally { it * slideDirection(pop = true, analyticsIsTab) }
        },
        popExitTransition = {
            fadeOut(targetAlpha = SLIDE_FADE) + slideOutHorizontally { -it * slideDirection(pop = true, analyticsIsTab) }
        },
        // The back gesture has its own pair since navigation 2.10, which shrinks the page into the
        // middle unless it is told otherwise. Until 2.9 it simply played the pop pair above, springs
        // and all, so these are the same two, word for word. Change them together.
        predictivePopEnterTransition = { _ ->
            fadeIn(initialAlpha = SLIDE_FADE) + slideInHorizontally { it * slideDirection(pop = true, analyticsIsTab) }
        },
        predictivePopExitTransition = { _ ->
            fadeOut(targetAlpha = SLIDE_FADE) + slideOutHorizontally { -it * slideDirection(pop = true, analyticsIsTab) }
        },
    ) {
        // Bottom bar destinations
        screen<HomeDestination> {
            HomeScreen(
                onScrolling = onScrolling,
                navController = navController,
            )
        }
        screen<SearchDestination> {
            SearchScreen(
                navController = navController,
            )
        }
        screen<LibraryDestination> {
            LibraryScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while signed in to YouTube
        screen<MixForYouDestination> {
            MixForYouScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while local tracking is enabled.
        // ForceDarkContent for the same reason as album/playlist/artist: the page background comes
        // from the artwork via toImmersiveBackground(), which always lands dark, so the light
        // theme's dark-on-light text and icons would be unreadable on it.
        screen<AnalyticsDestination> {
            ForceDarkContent {
                AnalyticsScreen(
                    navController = navController,
                    innerPadding = innerPadding,
                )
            }
        }
        // Reached from the entry banners and the name card in Settings, which all check local
        // tracking first. ForceDarkContent for a different reason than Analytics: the reel
        // is drawn on its own near-black ground whatever the user's theme is, because it is an
        // event and because every card is also a share image that has to survive leaving the app.
        screen<WrappedDestination> { entry ->
            ForceDarkContent {
                WrappedScreen(
                    navController = navController,
                    period = entry.toRoute<WrappedDestination>().period,
                    hideNavBar = hideNavBar,
                    // Deliberately not the fullscreen player's `showNavBar(true)` + open sheet:
                    // leaving the reel goes back to where it was opened, and raising the Now Playing sheet
                    // over it would be a screen the user never asked for.
                    showNavBar = { showNavBar(false) },
                )
            }
        }
        // Fork: on a phone the screen turns as this opens and closes, so a page sliding by would only add to it.
        val turns = getPlatform() != Platform.Desktop
        composable<FullscreenDestination>(
            enterTransition = { if (turns) fadeIn(tween(FULLSCREEN_FADE_MS)) else null },
            exitTransition = { if (turns) fadeOut(tween(FULLSCREEN_FADE_MS)) else null },
            popEnterTransition = { if (turns) fadeIn(tween(FULLSCREEN_FADE_MS)) else null },
            popExitTransition = { if (turns) fadeOut(tween(FULLSCREEN_FADE_MS)) else null },
        ) {
            ForceDarkContent {
                FullscreenPlayer(
                    navController,
                    hideNavBar = hideNavBar,
                    showNavBar = {
                        showNavBar.invoke(true)
                        showNowPlayingSheet.invoke()
                    },
                )
            }
        }
        // Home screen graph
        homeScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Library screen graph
        libraryScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // List screen graph
        listScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Login screen graph
        loginScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            hideBottomBar = hideNavBar,
            showBottomBar = {
                showNavBar(false)
            },
        )
    }
}

// How faded a page is at the far end of its slide: a light fade, so the edge reads softly.
private const val SLIDE_FADE = 0.5f

// Position of a destination in the tab bar, or null for a page that is not a tab.
private fun NavDestination.tabIndex(analyticsIsTab: Boolean): Int? =
    when {
        hasRoute(HomeDestination::class) -> 0
        hasRoute(MixForYouDestination::class) -> 1
        analyticsIsTab && hasRoute(AnalyticsDestination::class) -> 2
        hasRoute(LibraryDestination::class) -> 3
        hasRoute(SearchDestination::class) -> 4
        else -> null
    }

// 1 when the incoming page arrives from the right, -1 from the left.
private fun AnimatedContentTransitionScope<NavBackStackEntry>.slideDirection(
    pop: Boolean,
    analyticsIsTab: Boolean,
): Int {
    val from = initialState.destination.tabIndex(analyticsIsTab)
    val to = targetState.destination.tabIndex(analyticsIsTab)
    if (from != null && to != null && from != to) return if (to > from) 1 else -1
    return if (pop) -1 else 1
}
