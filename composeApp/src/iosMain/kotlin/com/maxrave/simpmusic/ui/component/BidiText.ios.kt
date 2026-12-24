package com.maxrave.simpmusic.ui.component

// A strong-character scan instead of the full Unicode bidi algorithm: enough to pick a line's direction.
actual class BidiText actual constructor(
    text: String,
    defaultRtl: Boolean,
) {
    private val firstStrongIsRtl: Boolean?
    private val hasRtl: Boolean

    init {
        var first: Boolean? = null
        var rtl = false
        for (ch in text) {
            val isRtl = ch.isRtlLetter()
            if (isRtl) rtl = true
            if (first == null && (isRtl || ch.isLetter())) first = isRtl
        }
        firstStrongIsRtl = first
        hasRtl = rtl
    }

    actual val baseIsLeftToRight: Boolean get() = !(firstStrongIsRtl ?: defaultRtlFallback)
    actual val isLeftToRight: Boolean get() = !hasRtl && baseIsLeftToRight

    private val defaultRtlFallback = defaultRtl
}

// Hebrew, Arabic, Syriac, Thaana, NKo and their presentation forms.
private fun Char.isRtlLetter(): Boolean =
    isLetter() && (this in '\u0590'..'\u08FF' || this in '\uFB1D'..'\uFDFF' || this in '\uFE70'..'\uFEFF')
