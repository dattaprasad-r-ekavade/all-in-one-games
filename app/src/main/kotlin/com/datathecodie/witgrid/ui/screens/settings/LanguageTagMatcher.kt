package com.datathecodie.witgrid.ui.screens.settings

import java.util.Locale

internal fun matchSupportedLanguageTag(applicationLanguageTags: String, supportedTags: List<String>): String {
    val firstTag = applicationLanguageTags.substringBefore(',').trim()
    if (firstTag.isEmpty()) return ""

    supportedTags.firstOrNull { it.equals(firstTag, ignoreCase = true) }?.let { return it }
    if (firstTag.equals("en-XA", ignoreCase = true) || firstTag.equals("ar-XB", ignoreCase = true)) {
        return firstTag
    }
    val language = Locale.forLanguageTag(firstTag).language
    if (language.isNotEmpty()) {
        supportedTags.firstOrNull { it.equals(language, ignoreCase = true) }
            ?.let { return it }
    }
    return firstTag
}
