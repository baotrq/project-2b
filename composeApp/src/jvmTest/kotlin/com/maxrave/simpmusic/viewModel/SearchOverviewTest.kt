package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.model.searchResult.artists.ArtistsResult
import com.maxrave.domain.data.model.searchResult.songs.SongsResult
import kotlin.test.Test
import kotlin.test.assertEquals

class SearchOverviewTest {
    private fun song(id: String) =
        SongsResult(null, emptyList(), null, null, null, null, null, null, emptyList(), id, id, null, "")

    private fun artist(id: String) = ArtistsResult(id, id, "", "", "", "", emptyList())

    private fun overview(
        top: com.maxrave.domain.data.type.SearchResultType?,
        songs: List<SongsResult>,
    ) = searchOverview(top, songs, emptyList(), emptyList(), emptyList(), emptyList())

    @Test
    fun topResultIsNotListedAgain() {
        val result = overview(song("a"), listOf(song("a"), song("b")))
        assertEquals(listOf("b"), result.songs.map { it.videoId })
    }

    @Test
    fun firstSongStandsInWithoutACard() {
        val result = overview(null, listOf(song("a"), song("b")))
        assertEquals("a", (result.top as SongsResult).videoId)
        assertEquals(listOf("b"), result.songs.map { it.videoId })
    }

    @Test
    fun onlyKindsWithResultsGetASection() {
        val result = overview(artist("x"), listOf(song("a")))
        assertEquals(listOf(SearchType.SONGS), result.sections.map { it.first })
    }
}
