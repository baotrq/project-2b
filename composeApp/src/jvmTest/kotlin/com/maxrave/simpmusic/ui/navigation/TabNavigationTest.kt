package com.maxrave.simpmusic.ui.navigation

import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import com.maxrave.simpmusic.ui.navigation.destination.home.HomeDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.MixForYouDestination
import com.maxrave.simpmusic.ui.navigation.destination.search.SearchDestination
import kotlinx.serialization.Serializable
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

/** The phone bar's tabs against the real Navigation library: a tap always lands on the tab tapped. */
class TabNavigationTest {
    @Serializable
    internal data object Inner

    private val tabs = listOf(HomeDestination, MixForYouDestination, LibraryDestination, SearchDestination)

    private class Phone(
        val nav: NavHostController,
        val tabs: List<Any>,
    ) {
        fun tap(tab: Any) = nav.openTab(tab, tabs)

        @Suppress("RestrictedApi")
        fun stack(): List<Any> =
            nav.currentBackStack.value.mapNotNull { entry -> (tabs + Inner).firstOrNull { entry.destination.hasRoute(it::class) } }
    }

    // Lifecycles are main-thread only, which on Desktop is the AWT thread.
    private fun onPhone(block: Phone.() -> Unit) {
        var failure: Throwable? = null
        SwingUtilities.invokeAndWait {
            failure =
                runCatching {
                    val nav = NavHostController()
                    nav.navigatorProvider.addNavigator(ComposeNavigator())
                    nav.graph =
                        nav.createGraph(startDestination = HomeDestination) {
                            composable<HomeDestination> {}
                            composable<MixForYouDestination> {}
                            composable<LibraryDestination> {}
                            composable<SearchDestination> {}
                            composable<Inner> {}
                        }
                    Phone(nav, tabs).block()
                }.exceptionOrNull()
        }
        failure?.let { throw it }
    }

    @Test
    fun libraryOpensLibraryAfterGoingHomeFromSearch() =
        onPhone {
            tap(LibraryDestination)
            tap(SearchDestination)
            tap(HomeDestination)
            assertEquals(listOf<Any>(HomeDestination), stack())

            tap(LibraryDestination)
            assertEquals(listOf<Any>(HomeDestination, LibraryDestination), stack())

            tap(HomeDestination)
            tap(MixForYouDestination)
            tap(LibraryDestination)
            assertEquals(listOf<Any>(HomeDestination, MixForYouDestination, LibraryDestination), stack())
        }

    @Test
    fun backRetracesTheTabs() =
        onPhone {
            tap(LibraryDestination)
            tap(SearchDestination)
            nav.popBackStack()
            assertEquals(LibraryDestination, stack().last())
            nav.popBackStack()
            assertEquals(HomeDestination, stack().last())
        }

    @Test
    fun aTabComesBackWithItsOwnScreensOnly() =
        onPhone {
            tap(LibraryDestination)
            nav.navigate(Inner)
            tap(SearchDestination)
            tap(HomeDestination)
            tap(LibraryDestination)
            assertEquals(listOf(HomeDestination, LibraryDestination, Inner), stack())
        }

    @Test
    fun tappingTheTabUnderItsOwnScreenGoesToItsFirstPageForGood() =
        onPhone {
            tap(LibraryDestination)
            nav.navigate(Inner)
            tap(LibraryDestination)
            assertEquals(listOf<Any>(HomeDestination, LibraryDestination), stack())
            tap(HomeDestination)
            tap(LibraryDestination)
            assertEquals(listOf<Any>(HomeDestination, LibraryDestination), stack())
        }

    @Test
    fun everyOrderOfTapsLandsOnTheTabTapped() {
        // All sequences of six taps on four tabs.
        repeat(4096) { n ->
            val taps = generateSequence(n) { it / 4 }.take(6).map { tabs[it % 4] }.toList()
            onPhone {
                taps.forEach { tab ->
                    tap(tab)
                    assertEquals(tab, stack().last(), "taps: $taps")
                    assertEquals(stack().distinct(), stack(), "taps: $taps")
                }
            }
        }
    }
}
