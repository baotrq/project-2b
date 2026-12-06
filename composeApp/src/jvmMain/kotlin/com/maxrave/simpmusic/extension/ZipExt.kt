package com.maxrave.simpmusic.extension

import java.io.OutputStream
import java.util.zip.ZipOutputStream

fun OutputStream.zipOutputStream(): ZipOutputStream = ZipOutputStream(this)
