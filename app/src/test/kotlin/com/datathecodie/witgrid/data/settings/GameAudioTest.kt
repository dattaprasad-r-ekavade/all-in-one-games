package com.datathecodie.witgrid.data.settings

import com.datathecodie.witgrid.audio.CueResourceCache
import com.datathecodie.witgrid.audio.RawResourceResolver
import com.datathecodie.witgrid.audio.SoundCue
import com.datathecodie.witgrid.audio.volumeToGain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GameAudioTest {
    @Test
    fun cueResourceCacheKeepsMissingResourcesAsNull() {
        val cache = CueResourceCache(RawResourceResolver { null })

        assertNull(cache.cue(SoundCue.TAP))
        assertNull(cache.music())
    }

    @Test
    fun volumeMappingClampsAndMapsPercentToGain() {
        assertEquals(0f, volumeToGain(0), 0f)
        assertEquals(0.37f, volumeToGain(37), 0f)
        assertEquals(1f, volumeToGain(100), 0f)
        assertEquals(0f, volumeToGain(-10), 0f)
        assertEquals(1f, volumeToGain(120), 0f)
    }
}
