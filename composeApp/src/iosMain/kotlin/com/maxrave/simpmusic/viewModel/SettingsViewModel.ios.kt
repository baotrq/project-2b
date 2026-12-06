package com.maxrave.simpmusic.viewModel

import com.eygraber.uri.Uri
import com.maxrave.domain.repository.CacheRepository
import com.maxrave.domain.repository.CommonRepository
import com.maxrave.simpmusic.extension.documentsDirectory
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSBundle

actual suspend fun calculateDataFraction(cacheRepository: CacheRepository): SettingsStorageSectionFraction? = null

actual suspend fun readPickedFile(uri: Uri): ByteArray = FileSystem.SYSTEM.read(uri.toString().toPath()) { readByteArray() }

// Not supported on iOS yet: backup and restore.
actual suspend fun restoreNative(
    commonRepository: CommonRepository,
    uri: Uri,
    getData: () -> Unit,
) {
}

actual suspend fun backupNative(
    commonRepository: CommonRepository,
    uri: Uri,
    backupDownloaded: Boolean,
) {
}

actual fun getPackageName(): String = NSBundle.mainBundle.bundleIdentifier.orEmpty()

actual fun getFileDir(): String = documentsDirectory()

// Not supported on iOS yet: the app follows the system language.
actual fun changeLanguageNative(code: String) {
}
