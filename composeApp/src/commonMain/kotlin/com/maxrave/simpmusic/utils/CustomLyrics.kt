package com.maxrave.simpmusic.utils

import com.maxrave.domain.data.model.metadata.Line
import com.maxrave.domain.data.model.metadata.Lyrics
import com.maxrave.simpmusic.extension.moveReplacing
import com.maxrave.simpmusic.extension.userHomeDir
import com.maxrave.simpmusic.viewModel.getFileDir
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/**
 * Lyrics the user timed themselves with tap-along, one JSON file per song. They win over every
 * provider for that song and never leave the device. A file per song rather than DataStore: the
 * settings file is rewritten every few seconds (the playback position), and lyrics would bloat it.
 */
object CustomLyrics {
    private val json = Json { ignoreUnknownKeys = true }

    private val fs get() = FileSystem.SYSTEM

    private val dir: Path
        get() = getFileDir().ifEmpty { "${userHomeDir()}/.simpmusic" }.toPath() / "custom_lyrics"

    private fun file(videoId: String): Path = dir / "$videoId.json"

    private fun Path.isFile(): Boolean = fs.metadataOrNull(this)?.isRegularFile == true

    fun exists(videoId: String): Boolean = file(videoId).isFile()

    fun load(videoId: String): Lyrics? =
        runCatching { json.decodeFromString<Lyrics>(fs.read(file(videoId)) { readUtf8() }) }.getOrNull()

    /** [lines] are (start time in ms, text) in the order they are sung; untimed lyrics pass 0 and [timed] false. */
    fun save(
        videoId: String,
        lines: List<Pair<Long, String>>,
        timed: Boolean = true,
    ) {
        val lyrics =
            Lyrics(
                lines = lines.map { (start, text) -> Line(endTimeMs = "0", startTimeMs = start.toString(), syllables = listOf(), words = text) },
                syncType = if (timed) "LINE_SYNCED" else "UNSYNCED",
            )
        write(videoId, lyrics)
    }

    fun write(
        videoId: String,
        lyrics: Lyrics,
    ) {
        fs.createDirectories(dir)
        backup(videoId)
        // Write then rename, so a crash mid-write never leaves a half file that loads as nothing.
        val tmp = dir / "$videoId.json.tmp"
        fs.write(tmp) { writeUtf8(json.encodeToString(lyrics)) }
        moveReplacing(tmp, file(videoId))
    }

    fun delete(videoId: String) {
        backup(videoId)
        // File.delete() reported failure by returning false; keep it silent.
        runCatching { fs.delete(file(videoId)) }
    }

    /** Keeps the previous copy as <id>.json.bak before it is replaced or removed, so a bad sync can be undone by hand. */
    private fun backup(videoId: String) {
        val current = file(videoId)
        if (!current.isFile()) return
        runCatching { fs.copy(current, dir / "$videoId.json.bak") }
    }
}
