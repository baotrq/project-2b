package com.maxrave.simpmusic.ui.component

import platform.Foundation.ISOLanguageCodes
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSLocaleLanguageCode
import platform.Foundation.currentLocale

actual fun countryName(code: String): String =
    NSLocale.currentLocale.displayNameForKey(NSLocaleCountryCode, value = code)?.takeIf { it.isNotBlank() } ?: code

actual fun languageName(code: String): String =
    NSLocale.currentLocale
        .displayNameForKey(NSLocaleLanguageCode, value = code)
        ?.replaceFirstChar { it.titlecase() }
        ?.takeIf { it.isNotBlank() } ?: code

actual fun languageNativeName(code: String): String? =
    NSLocale(localeIdentifier = code)
        .displayNameForKey(NSLocaleLanguageCode, value = code)
        ?.replaceFirstChar { it.titlecase() }
        ?.takeIf { it.isNotBlank() && it != code && it != languageName(code) }

actual fun namedLanguageCodes(): List<String> =
    NSLocale.ISOLanguageCodes
        .filterIsInstance<String>()
        .filter { languageName(it).let { name -> name.isNotBlank() && name != it } }
        .sortedBy { languageName(it).searchKey() }
