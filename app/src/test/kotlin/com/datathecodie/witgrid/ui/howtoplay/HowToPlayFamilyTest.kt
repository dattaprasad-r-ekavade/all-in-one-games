package com.datathecodie.witgrid.ui.howtoplay

import com.datathecodie.witgrid.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HowToPlayFamilyTest {
    @Test
    fun mapsEachRegisteredFamily() {
        assertEquals(HowToPlayFamily.LOGIC, howToPlayFamily("crowns"))
        assertEquals(HowToPlayFamily.PLAY, howToPlayFamily("coloursort"))
        assertEquals(HowToPlayFamily.MATCH, howToPlayFamily("tictactoe"))
        assertNull(howToPlayFamily("missing"))
        assertEquals(R.string.htp_family_logic, howToPlayFamilyLine("crowns"))
        assertEquals(R.string.htp_family_match, howToPlayFamilyLine("tictactoe"))
        assertNull(howToPlayFamilyLine("coloursort"))
    }
}
