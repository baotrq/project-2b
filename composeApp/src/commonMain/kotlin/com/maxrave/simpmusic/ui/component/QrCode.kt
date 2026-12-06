package com.maxrave.simpmusic.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Dark modules on white whatever the theme: scanners expect that polarity. */
@Composable
internal fun QrCode(
    text: String,
    modifier: Modifier = Modifier,
) {
    // Null where no QR encoder exists (iOS for now): nothing is drawn.
    val matrix = remember(text) { encodeQr(text) } ?: return
    Canvas(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(8.dp),
    ) {
        val cell = size.minDimension / matrix.width
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                // Half a pixel of overlap hides the seams between fractional-width modules.
                if (matrix[x, y]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
            }
        }
    }
}

/** The dark modules of a QR code, row by row. */
internal class QrMatrix(
    val width: Int,
    val height: Int,
    private val modules: BooleanArray,
) {
    operator fun get(
        x: Int,
        y: Int,
    ): Boolean = modules[y * width + x]
}

/** Encodes [text] (error correction M, 2-module margin), or null when this platform cannot. */
internal expect fun encodeQr(text: String): QrMatrix?
