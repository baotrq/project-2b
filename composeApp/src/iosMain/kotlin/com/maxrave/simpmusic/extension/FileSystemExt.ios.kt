package com.maxrave.simpmusic.extension

import okio.FileSystem
import okio.Path

// getFileDir() is never empty on iOS, so the home-folder fallback is not reached.
actual fun userHomeDir(): String = ""

actual fun moveReplacing(
    source: Path,
    target: Path,
) {
    // rename(2) replaces an existing file.
    FileSystem.SYSTEM.atomicMove(source, target)
}
