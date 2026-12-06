package com.maxrave.simpmusic.expect

import com.maxrave.logger.Logger
import com.maxrave.simpmusic.extension.documentsDirectory
import com.maxrave.simpmusic.ui.topViewController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

private const val TAG = "ShareImage"

// Saved into the app's Documents folder; saving to the Photos library needs its own permission flow.
actual suspend fun saveImageToDevice(
    bytes: ByteArray,
    fileName: String,
): Boolean =
    runCatching {
        FileSystem.SYSTEM.write((documentsDirectory().toPath() / fileName)) { write(bytes) }
        true
    }.getOrElse {
        Logger.e(TAG, "Could not save $fileName: ${it.message}")
        false
    }

actual suspend fun shareImage(
    bytes: ByteArray,
    fileName: String,
    chooserTitle: String,
    mimeType: String,
): Boolean =
    runCatching {
        val path = documentsDirectory().toPath() / fileName
        FileSystem.SYSTEM.write(path) { write(bytes) }
        withContext(Dispatchers.Main) {
            val sheet = UIActivityViewController(activityItems = listOf(NSURL.fileURLWithPath(path.toString())), applicationActivities = null)
            val top = topViewController() ?: return@withContext false
            // On iPad a share sheet is a popover and crashes unless it is anchored to a view.
            sheet.popoverPresentationController?.sourceView = top.view
            top.presentViewController(sheet, animated = true, completion = null)
            true
        }
    }.getOrElse {
        Logger.e(TAG, "Could not share $fileName: ${it.message}")
        false
    }
