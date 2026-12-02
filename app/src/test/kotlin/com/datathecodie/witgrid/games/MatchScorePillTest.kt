package com.datathecodie.witgrid.games

import com.datathecodie.witgrid.ui.screens.play.matchScorePillContentDescription
import com.datathecodie.witgrid.ui.screens.play.matchScorePillSideLabel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MatchScorePillTest {
    @Test
    fun contentDescriptionNamesTheSideWhoseTurnItIs() {
        assertEquals("Your turn", matchScorePillContentDescription(true, "Your turn", "Computer's turn"))
        assertEquals("Computer's turn", matchScorePillContentDescription(false, "Your turn", "Computer's turn"))
    }

    @Test
    fun sideLabelIncludesScoresOnlyWhenAvailable() {
        assertEquals("You", matchScorePillSideLabel("You", null))
        assertEquals("Computer 3", matchScorePillSideLabel("Computer", 3))
    }
}
