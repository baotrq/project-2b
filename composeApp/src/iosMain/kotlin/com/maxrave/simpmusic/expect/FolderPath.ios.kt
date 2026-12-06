package com.maxrave.simpmusic.expect

import com.maxrave.simpmusic.extension.documentsDirectory

actual fun getDownloadFolderPath(): String = documentsDirectory()
