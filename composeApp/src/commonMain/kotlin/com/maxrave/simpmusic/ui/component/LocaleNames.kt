package com.maxrave.simpmusic.ui.component

/** A country code's name in the app's language ("VN" → "Vietnam" / "Việt Nam"). */
expect fun countryName(code: String): String

/** A two-letter language code's name in the app's language ("ja" → "Japanese" / "Tiếng Nhật"). */
expect fun languageName(code: String): String

/** The language's own name for itself ("ja" → "日本語"), or null when it reads the same as [languageName]. */
expect fun languageNativeName(code: String): String?

/** Every two-letter language code the system can name, sorted by that name. */
expect fun namedLanguageCodes(): List<String>
