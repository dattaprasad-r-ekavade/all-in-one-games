package com.datathecodie.witgrid.games.ludo

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.LudoState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LudoBoardGeometryTest {
    @Test
    fun yardsAndHomeLanesDoNotOverlapTheTrackOrEachOther() {
        val track = LudoBoardGeometry.track.toSet()
        val allHomeLanes = (0..3).flatMap { LudoBoardGeometry.homeLane(it) }.toSet()
        val seenYardCells = mutableSetOf<GridCell>()

        for (player in 0..3) {
            val yard = LudoBoardGeometry.yardBounds(player)
            val yardCells = buildSet {
                for (x in yard.left until yard.left + yard.width) {
                    for (y in yard.top until yard.top + yard.height) add(GridCell(x, y))
                }
            }

            assertTrue(yardCells.intersect(track).isEmpty(), "player $player yard overlaps the track")
            assertTrue(yardCells.intersect(allHomeLanes).isEmpty(), "player $player yard overlaps a home lane")
            assertTrue(yardCells.intersect(seenYardCells).isEmpty(), "player $player yard overlaps another yard")
            seenYardCells += yardCells
            assertTrue(LudoBoardGeometry.homeLane(player).toSet().intersect(track).isEmpty())
        }
    }

    @Test
    fun everyFinishedTokenHasItsOwnCenterPlaceAwayFromTheLastHomeLaneSpace() {
        val finished = buildSet {
            for (player in 0..3) {
                for (token in 0..3) add(LudoBoardGeometry.tokenPosition(player, token, 57))
            }
        }

        assertEquals(16, finished.size)
        for (player in 0..3) {
            val lastHomeLaneSpace = LudoBoardGeometry.tokenPosition(player, token = 0, progress = 56)
            for (token in 0..3) {
                assertNotEquals(lastHomeLaneSpace, LudoBoardGeometry.tokenPosition(player, token, 57))
            }
        }
    }

    @Test
    fun coLocatedTokensAreOffsetAndLegalAndSuggestedTokensDrawLast() {
        val progress = listOf(
            List(4) { 0 },
            List(4) { -1 },
            List(4) { -1 },
            List(4) { -1 },
        )
        val layouts = LudoBoardGeometry.layoutTokens(progress)
        val humanTokens = layouts.filter { it.player == 0 }

        assertEquals(4, humanTokens.map { it.point }.toSet().size)
        assertTrue(humanTokens.all { it.sizeFraction < 0.82f })

        val ordered = orderLudoTokenLayoutsForDrawing(
            layouts = layouts,
            currentPlayer = 0,
            legalTokens = setOf(1, 2),
            suggestedAction = LudoAction.MoveToken(2),
        )
        assertEquals(1, ordered[ordered.lastIndex - 1].token)
        assertEquals(2, ordered.last().token)
    }

    @Test
    fun opponentAndHumanTokensOnSameSafeSquareAreOffsetWithLegalTokenOnTop() {
        val progress = listOf(
            listOf(0, -1, -1, -1),
            listOf(39, -1, -1, -1),
            List(4) { -1 },
            List(4) { -1 },
        )
        val layouts = LudoBoardGeometry.layoutTokens(progress)
        val humanToken = layouts.single { it.player == 0 && it.token == 0 }
        val opponentToken = layouts.single { it.player == 1 && it.token == 0 }

        assertNotEquals(humanToken.point, opponentToken.point)
        assertTrue(humanToken.sizeFraction < 0.82f)
        assertTrue(opponentToken.sizeFraction < 0.82f)

        val ordered = orderLudoTokenLayoutsForDrawing(
            layouts = layouts,
            currentPlayer = 0,
            legalTokens = setOf(0),
            suggestedAction = null,
        )
        assertEquals(humanToken, ordered.last())
    }

    @Test
    fun dieValueAndEveryTokenRouteSectionAreAvailableToAccessibility() {
        val rolled = LudoState(
            match = LudoMatch(5L, Pack.EASY),
            tokenProgress = List(4) { List(4) { -1 } },
            currentPlayer = 0,
            diceRollCount = 1,
            pendingRoll = 6,
            winner = null,
        )

        assertEquals(6, ludoDisplayedDieValue(rolled))
        assertEquals(LudoTokenLocation.Yard, LudoBoardGeometry.tokenLocation(0, -1))
        assertEquals(LudoTokenLocation.Track(2), LudoBoardGeometry.tokenLocation(0, 0))
        assertEquals(LudoTokenLocation.HomeLane(1), LudoBoardGeometry.tokenLocation(0, 52))
        assertEquals(LudoTokenLocation.Finished, LudoBoardGeometry.tokenLocation(0, 57))
    }

    @Test
    fun rollControlIsNotShownAfterTheMatchEnds() {
        val finished = LudoState(
            match = LudoMatch(3L, Pack.EASY),
            tokenProgress = listOf(
                List(4) { 57 },
                List(4) { -1 },
                List(4) { -1 },
                List(4) { -1 },
            ),
            currentPlayer = 0,
            diceRollCount = 20,
            pendingRoll = null,
            winner = 0,
        )

        assertFalse(shouldShowLudoRoll(finished, enabled = true))
        val ongoing = finished.copy(
            tokenProgress = listOf(
                listOf(56, 57, 57, 57),
                List(4) { -1 },
                List(4) { -1 },
                List(4) { -1 },
            ),
            winner = null,
        )
        assertFalse(shouldShowLudoRoll(ongoing, enabled = false))
    }
}
