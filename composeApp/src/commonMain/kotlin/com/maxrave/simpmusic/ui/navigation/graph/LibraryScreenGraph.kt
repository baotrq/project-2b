package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.PlaylistsDestination
import com.maxrave.simpmusic.ui.screen.library.ImportPlaylistScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistScreen
import com.maxrave.simpmusic.ui.screen.library.PlaylistsScreen

@ExperimentalMaterial3Api
fun NavGraphBuilder.libraryScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    composable<LibraryDynamicPlaylistDestination> { entry ->
        val data = entry.toRoute<LibraryDynamicPlaylistDestination>()
        LibraryDynamicPlaylistScreen(
            innerPadding = innerPadding,
            navController = navController,
            type = data.type,
        )
    }

    composable<ImportPlaylistDestination> { entry ->
        ImportPlaylistScreen(
            innerPadding = innerPadding,
            navController = navController,
            initialLink = entry.toRoute<ImportPlaylistDestination>().link,
        )
    }

    composable<PlaylistsDestination> {
        PlaylistsScreen(
            innerPadding = innerPadding,
            navController = navController,
        )
    }
}
