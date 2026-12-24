package com.maxrave.simpmusic.ui.component

import java.util.Locale

actual fun countryName(code: String): String = Locale("", code).getDisplayCountry(Locale.getDefault()).ifBlank { code }

actual fun languageName(code: String): String =
    Locale(code).getDisplayLanguage(Locale.getDefault()).replaceFirstChar { it.titlecase(Locale.getDefault()) }.ifBlank { code }

actual fun languageNativeName(code: String): String? =
    Locale(code).let { it.getDisplayLanguage(it) }.replaceFirstChar { it.titlecase(Locale(code)) }.takeIf {
        it.isNotBlank() && it != code && it != languageName(code)
    }

actual fun namedLanguageCodes(): List<String> =
    Locale
        .getISOLanguages()
        .filter { Locale(it).getDisplayLanguage(Locale.getDefault()).let { name -> name.isNotBlank() && name != it } }
        .sortedBy { languageName(it).searchKey() }
