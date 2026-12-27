package com.maxrave.simpmusic.ui.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute

/**
 * Opens [tab] from the phone's bottom bar, keeping the tabs visited before it on the back stack, so
 * the back swipe retraces them (Library -> Search -> back -> Library). A tab already on the stack is
 * popped back to rather than pushed again, so each tab appears once.
 *
 * The tabs above it are popped ONE AT A TIME, each saved under its own name. Navigation files
 * everything a single pop removes under the lowest screen of it, and gives all of it back when that
 * screen is opened again: popping Library and Search together made the next tap on Library open Search.
 *
 * @param tabs every tab the bar can show, [tab] included
 */
@Suppress("RestrictedApi") // currentBackStack: nothing public tells the order of the tabs on the stack.
internal fun NavController.openTab(
    tab: Any,
    tabs: List<Any>,
) {
    val openTabs =
        currentBackStack.value.mapNotNull { entry ->
            tabs.firstOrNull { entry.destination.hasRoute(it::class) }
        }
    if (tab !in openTabs) {
        navigate(tab) {
            launchSingleTop = true
            restoreState = true
        }
        return
    }
    openTabs.takeLastWhile { it != tab }.asReversed().forEach { above ->
        popBackStack(above, inclusive = true, saveState = true)
    }
    // Screens opened inside the tab itself. Not saved: they would be filed under the tab's own name
    // and come back in its place.
    popBackStack(tab, inclusive = false)
}
