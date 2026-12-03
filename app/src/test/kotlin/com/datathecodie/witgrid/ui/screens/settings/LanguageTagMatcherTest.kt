package com.datathecodie.witgrid.ui.screens.settings

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LanguageTagMatcherTest {
    private val supportedTags = listOf("en", "de", "ja", "fr", "ko", "es", "pt-BR")

    @Test
    fun exactRegionalMatchTakesPrecedence() {
        assertEquals("pt-BR", matchSupportedLanguageTag("pt-BR", supportedTags))
    }

    @Test
    fun regionalDeviceLocaleMatchesSupportedBaseLanguage() {
        assertEquals("en", matchSupportedLanguageTag("en-US", supportedTags))
    }

    @Test
    fun firstLocaleIsUsedWhenSeveralAreStored() {
        assertEquals("de", matchSupportedLanguageTag("de-AT,en-US", supportedTags))
    }

    @Test
    fun pseudolocaleIsPreserved() {
        assertEquals("en-XA", matchSupportedLanguageTag("en-XA", supportedTags))
    }

    @Test
    fun emptyLocaleListMeansSystemDefault() {
        assertEquals("", matchSupportedLanguageTag("", supportedTags))
    }
}
