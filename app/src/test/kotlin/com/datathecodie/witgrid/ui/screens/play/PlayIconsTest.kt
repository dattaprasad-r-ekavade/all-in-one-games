package com.datathecodie.witgrid.ui.screens.play

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayIconsTest {
    @Test
    fun everyPlayIconMapsToADistinctDrawable() {
        val drawables = PlayIcon.entries.map(::playIconDrawable)

        assertEquals(PlayIcon.entries.size, drawables.toSet().size)
    }
}
