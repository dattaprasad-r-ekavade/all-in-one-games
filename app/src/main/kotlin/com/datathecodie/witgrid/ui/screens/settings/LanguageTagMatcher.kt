package com.datathecodie.witgrid.ui.screens.settings

import java.util.Locale

internal const val ACCENTED_ENGLISH_TAG = "en-XA"
internal const val RIGHT_TO_LEFT_ENGLISH_TAG = "ar-XB"

internal fun matchSupportedLanguageTag(applicationLanguageTags: String, supportedTags: List<String>): String {
    val firstTag = applicationLanguageTags.substringBefore(',').trim()
    if (firstTag.isEmpty()) return ""

    supportedTags.firstOrNull { it.equals(firstTag, ignoreCase = true) }?.let { return it }
    if (firstTag.equals(ACCENTED_ENGLISH_TAG, ignoreCase = true)) return ACCENTED_ENGLISH_TAG
    if (firstTag.equals(RIGHT_TO_LEFT_ENGLISH_TAG, ignoreCase = true)) return RIGHT_TO_LEFT_ENGLISH_TAG
    val language = Locale.forLanguageTag(firstTag).language
    if (language.isNotEmpty()) {
        supportedTags.firstOrNull { it.equals(language, ignoreCase = true) }
            ?.let { return it }
    }
    return firstTag
}
