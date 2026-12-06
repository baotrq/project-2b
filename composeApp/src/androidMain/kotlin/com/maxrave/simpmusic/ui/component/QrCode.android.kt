package com.maxrave.simpmusic.ui.component

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

internal actual fun encodeQr(text: String): QrMatrix? {
    val matrix =
        QRCodeWriter().encode(
            text,
            BarcodeFormat.QR_CODE,
            0,
            0,
            mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
        )
    return QrMatrix(matrix.width, matrix.height, BooleanArray(matrix.width * matrix.height) { matrix[it % matrix.width, it / matrix.width] })
}
