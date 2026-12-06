package com.maxrave.simpmusic.extension

import okio.Path

/** The user's home folder; only read where the app has no files directory of its own (Desktop). */
expect fun userHomeDir(): String

/** Moves [source] over [target], replacing it; okio's own atomicMove fails over an existing file on Windows. */
expect fun moveReplacing(
    source: Path,
    target: Path,
)
