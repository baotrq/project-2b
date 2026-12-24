package com.maxrave.simpmusic.ui.navigation.graph

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.maxrave.domain.data.model.importdata.ImportService
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportFromDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportLinkDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.ImportPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.PlaylistsDestination
import com.maxrave.simpmusic.ui.screen.library.ImportFromScreen
import com.maxrave.simpmusic.ui.screen.library.ImportLinkScreen
import com.maxrave.simpmusic.ui.screen.library.ImportPlaylistScreen
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistScreen
import com.maxrave.simpmusic.ui.screen.library.PlaylistsScreen

@ExperimentalMaterial3Api
fun NavGraphBuilder.libraryScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    screen<LibraryDynamicPlaylistDestination> { entry ->
        val data = entry.toRoute<LibraryDynamicPlaylistDestination>()
        LibraryDynamicPlaylistScreen(
            innerPadding = innerPadding,
            navController = navController,
            type = data.type,
        )
    }

    screen<ImportPlaylistDestination> { entry ->
        val link = entry.toRoute<ImportPlaylistDestination>().link
        if (link.isBlank()) {
            ImportPlaylistScreen(innerPadding = innerPadding, navController = navController)
        } else {
            ImportLinkScreen(innerPadding = innerPadding, navController = navController, initialLink = link)
        }
    }

    screen<ImportFromDestination> { entry ->
        val service = ImportService.entries.firstOrNull { it.name == entry.toRoute<ImportFromDestination>().service }
        ImportFromScreen(innerPadding = innerPadding, navController = navController, service = service ?: ImportService.SPOTIFY)
    }

    screen<ImportLinkDestination> {
        ImportLinkScreen(innerPadding = innerPadding, navController = navController, initialLink = "")
    }

    screen<PlaylistsDestination> {
        PlaylistsScreen(
            innerPadding = innerPadding,
            navController = navController,
        )
    }
}
