package com.maxrave.simpmusic.widget

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class WidgetNowPlayingTest {
    @Test
    fun aSkipNeverShowsThePauseWhileTheNextSongLoads() =
        runBlocking {
            val reports =
                flow {
                    emit(true)
                    delay(50)
                    emit(false)
                    delay(700)
                    emit(true)
                }
            assertEquals(listOf(true), reports.holdingThroughLoads { true }.toList())
        }

    @Test
    fun aRealPauseShows() =
        runBlocking {
            var wantsToPlay = true
            val reports =
                flow {
                    emit(true)
                    delay(50)
                    // Reported first, noted by the player a moment later.
                    emit(false)
                    delay(20)
                    wantsToPlay = false
                }
            assertEquals(listOf(true, false), reports.holdingThroughLoads { wantsToPlay }.toList())
        }

    @Test
    fun aWidgetsPlayShowsBeforeTheSongHasLoaded() =
        runBlocking {
            val requests = MutableStateFlow(0)
            val shown = mutableListOf<Pair<Boolean, Long>>()
            val start = TimeSource.Monotonic.markNow()
            val job =
                launch {
                    flow {
                        emit(false)
                        delay(1_000)
                        emit(true)
                    }.holdingThroughLoads(requests) { requests.value > 0 }
                        .collect { shown += it to start.elapsedNow().inWholeMilliseconds }
                }
            delay(100)
            requests.value = 1
            delay(1_300)
            job.cancel()
            assertEquals(listOf(false, true), shown.map { it.first })
            assertTrue(shown.last().second < 700, "shown after ${shown.last().second} ms")
        }

    @Test
    fun aWidgetsPlayThatNeverStartsGoesBack() =
        runBlocking {
            var wantsToPlay = true
            val requests = MutableStateFlow(0)
            val shown = mutableListOf<Boolean>()
            val job = launch { flowOf(false).holdingThroughLoads(requests) { wantsToPlay }.collect { shown += it } }
            delay(50)
            requests.value = 1
            delay(300)
            wantsToPlay = false
            delay(500)
            job.cancel()
            assertEquals(listOf(false, true, false), shown)
        }

    @Test
    fun aQueueRestoredPausedIsNotHeldBack() =
        runBlocking {
            assertEquals(listOf(false), flowOf(false).holdingThroughLoads { true }.toList())
        }

    @Test
    fun aSongKeepsItsFirstCover() =
        runBlocking {
            val queued = WidgetSong("a", "A", "x", "queue-url")
            val row = queued.copy(artist = "x, y", coverUrl = "row-url")
            val next = WidgetSong("b", "B", "x", "b-url")
            assertEquals(
                listOf(queued, row.copy(coverUrl = "queue-url"), next),
                flowOf(queued, row, row, next).keepingCover().toList(),
            )
        }
}
