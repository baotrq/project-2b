package com.maxrave.simpmusic.ui.navigation.destination.library

import kotlinx.serialization.Serializable

/**
 * The Import playlist screen. [link] pre-fills its link box, as when a Spotify link is pasted into
 * Search; empty opens it blank.
 */
@Serializable
data class ImportPlaylistDestination(
    val link: String = "",
)
