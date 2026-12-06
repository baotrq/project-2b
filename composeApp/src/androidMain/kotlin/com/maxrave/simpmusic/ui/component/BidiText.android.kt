package com.maxrave.simpmusic.ui.component

import java.text.Bidi

actual class BidiText actual constructor(
    text: String,
    defaultRtl: Boolean,
) {
    private val bidi =
        Bidi(text, if (defaultRtl) Bidi.DIRECTION_DEFAULT_RIGHT_TO_LEFT else Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT)

    actual val baseIsLeftToRight: Boolean get() = bidi.baseIsLeftToRight()
    actual val isLeftToRight: Boolean get() = bidi.isLeftToRight
}
