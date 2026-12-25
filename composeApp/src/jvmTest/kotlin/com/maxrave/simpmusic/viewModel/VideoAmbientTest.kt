package com.maxrave.simpmusic.viewModel

import com.maxrave.domain.data.model.metadata.Line
import com.maxrave.simpmusic.ui.component.TimedLineIndex
import com.maxrave.simpmusic.ui.screen.player.video.VideoBars
import com.maxrave.simpmusic.ui.screen.player.video.cornerLineIndex
import com.maxrave.simpmusic.ui.screen.player.video.videoAmbientPage
import com.maxrave.simpmusic.ui.screen.player.video.videoColorGrid
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VideoAmbientTest {
    private val width = 96
    private val height = 54

    private fun frame(color: (x: Int, y: Int) -> Int) = IntArray(width * height) { color(it % width, it / width) or (0xFF shl 24) }

    private fun red(pixel: Int) = (pixel shr 16) and 0xFF

    private fun blue(pixel: Int) = pixel and 0xFF

    @Test
    fun theColourUnderTheVideoIsItsBottomEdge() {
        // Red on top, blue below.
        val grid = videoColorGrid(frame { _, y -> if (y < height / 2) 0x800000 else 0x000080 }, width, height, 1f)
        val page = videoAmbientPage(grid, top = 0f, bottom = 0.5f, seconds = 13f, width = 32, height = 72)
        val under = page[37 * 32 + 16]
        assertTrue(blue(under) > 90 && red(under) < 20, "just under the picture: ${under.toUInt().toString(16)}")
        val far = page[71 * 32 + 16]
        assertTrue(red(far) > blue(far), "far below comes from further up the frame: ${far.toUInt().toString(16)}")
    }

    @Test
    fun aNewFrameChangesThePage() {
        val before = videoAmbientPage(videoColorGrid(frame { _, _ -> 0x702010 }, width, height, 1f), 0f, 0.5f, 0f)
        val after = videoAmbientPage(videoColorGrid(frame { _, _ -> 0x102070 }, width, height, 1f), 0f, 0.5f, 0f)
        assertTrue(red(before.last()) > red(after.last()) && blue(after.last()) > blue(before.last()))
    }

    @Test
    fun barsBakedIntoTheVideoAreLeftOut() {
        val grid = videoColorGrid(frame { _, y -> if (y < 7 || y >= height - 7) 0 else 0x206020 }, width, height, 1f)
        val bottomGreen = grid[5 * 6 * 3 + 1]
        assertTrue(bottomGreen > 80f, "bottom row green $bottomGreen")
    }

    @Test
    fun barsAreLearnedFromTheShallowestEdgeSeen() {
        val bars = VideoBars()
        bars.follow("letterboxed")
        fun bar(rows: Int) = frame { _, y -> if (y < rows || y >= height - rows) 0 else 0x808080 }
        repeat(3) { bars.offer(bar(6), width, height) }
        assertEquals(0f, bars.insets.y, "not from a few frames")
        // A darker scene looks like a deeper bar, and a black one like nothing at all.
        bars.offer(bar(11), width, height)
        bars.offer(bar(27), width, height)
        repeat(3) { bars.offer(bar(6), width, height) }
        assertEquals(8f / height, bars.insets.y)
        assertEquals(0f, bars.insets.x)
        // The picture reaching the edge once is enough: there was no bar.
        bars.offer(bar(0), width, height)
        assertEquals(0f, bars.insets.y)
    }

    @Test
    fun aVideoKeepsItsBarsBetweenScreens() {
        val seen = VideoBars()
        seen.follow("kept")
        repeat(6) { seen.offer(frame { _, y -> if (y < 6 || y >= height - 6) 0 else 0x808080 }, width, height) }
        val again = VideoBars()
        again.follow("kept")
        assertEquals(seen.insets, again.insets)
        again.follow("another")
        assertEquals(0f, again.insets.y)
    }

    @Test
    fun aBlackFrameStaysBlack() {
        assertTrue(videoColorGrid(frame { _, _ -> 0 }, width, height, 1f).all { it == 0f })
    }

    @Test
    fun aWhiteFrameStaysDarkEnoughForWhiteText() {
        assertTrue(videoColorGrid(frame { _, _ -> 0xFFFFFF }, width, height, 1f).all { it < 130f })
    }

    @Test
    fun onlyTheShownMiddleOfACroppedVideoCounts() {
        // Green down the middle fifth, red outside it.
        val grid = videoColorGrid(frame { x, _ -> if (abs(x - width / 2) <= 11) 0x006000 else 0x600000 }, width, height, 0.2f)
        assertTrue((0 until 36).all { grid[it * 3] < 5f }, "no red reaches the page")
    }

    @Test
    fun driftKeepsOneStillRowAtTheVideo() {
        val grid = videoColorGrid(frame { x, y -> ((x * 2) shl 16) or (y * 4) }, width, height, 1f)
        val a = videoAmbientPage(grid, 0f, 0.5f, 0f, width = 32, height = 72)
        val b = videoAmbientPage(grid, 0f, 0.5f, 20f, width = 32, height = 72)
        assertEquals(a.slice(35 * 32 until 36 * 32), b.slice(35 * 32 until 36 * 32))
        assertTrue(a.slice(66 * 32 until 67 * 32) != b.slice(66 * 32 until 67 * 32))
    }

    @Test
    fun theCornerShowsNothingBetweenLines() {
        val lines =
            listOf(
                Line(startTimeMs = "1000", endTimeMs = "3000", words = "one"),
                Line(startTimeMs = "20000", endTimeMs = "0", words = "two"),
                Line(startTimeMs = "30000", endTimeMs = "0", words = "♫"),
            )
        val starts = lines.mapIndexed { index, line -> TimedLineIndex(index, line.startTimeMs.toLong()) }
        assertEquals(-1, cornerLineIndex(lines, starts, 500))
        assertEquals(0, cornerLineIndex(lines, starts, 2_000))
        assertEquals(0, cornerLineIndex(lines, starts, 4_000))
        assertEquals(-1, cornerLineIndex(lines, starts, 9_000))
        assertEquals(1, cornerLineIndex(lines, starts, 29_000), "no known end: held until the next line")
        assertEquals(-1, cornerLineIndex(lines, starts, 31_000))
    }
}
