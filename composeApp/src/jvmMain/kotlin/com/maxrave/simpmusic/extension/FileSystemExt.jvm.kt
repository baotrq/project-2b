package com.maxrave.simpmusic.extension

import okio.Path
import java.nio.file.Files
import java.nio.file.StandardCopyOption

actual fun userHomeDir(): String = System.getProperty("user.home")

actual fun moveReplacing(
    source: Path,
    target: Path,
) {
    Files.move(source.toNioPath(), target.toNioPath(), StandardCopyOption.REPLACE_EXISTING)
}
