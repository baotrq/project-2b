package com.maxrave.simpmusic.ui.component

// Not supported on iOS yet: no QR encoder without zxing.
internal actual fun encodeQr(text: String): QrMatrix? = null
