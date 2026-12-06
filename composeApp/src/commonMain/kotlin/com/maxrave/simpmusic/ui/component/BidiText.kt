package com.maxrave.simpmusic.ui.component

/** What `java.text.Bidi` answers for one lyric line or word; [defaultRtl] is the direction used when it has no strong letter. */
expect class BidiText(
    text: String,
    defaultRtl: Boolean,
) {
    /** The paragraph reads left to right. */
    val baseIsLeftToRight: Boolean

    /** The whole text is left to right: no right-to-left run at all. */
    val isLeftToRight: Boolean
}
