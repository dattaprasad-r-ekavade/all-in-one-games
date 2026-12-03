package com.datathecodie.witgrid.ui.screens.settings

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SettingsLayoutTest {
    @Test
    fun showsValuesBelowLabelsAtLargerFontScales() {
        assertFalse(shouldStackSettingsValues(1f))
        assertFalse(shouldStackSettingsValues(1.15f))
        assertTrue(shouldStackSettingsValues(1.3f))
        assertTrue(shouldStackSettingsValues(2f))
    }
}
