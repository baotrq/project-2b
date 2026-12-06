package com.maxrave.simpmusic.extension

import java.text.Normalizer

actual fun String.normalizeNfd(): String = Normalizer.normalize(this, Normalizer.Form.NFD)
