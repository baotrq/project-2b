package com.maxrave.simpmusic.ui.navigation.destination.library

import kotlinx.serialization.Serializable

/**
 * Bringing playlists in. Opens on the choice of service; with a [link] (one pasted in Search) it
 * goes straight to that link.
 */
@Serializable
data class ImportPlaylistDestination(
    val link: String = "",
)

/** One service's playlists, to tick and import. [service] is an ImportService's name. */
@Serializable
data class ImportFromDestination(
    val service: String,
)

/** A playlist link pasted by hand. */
@Serializable
data object ImportLinkDestination
