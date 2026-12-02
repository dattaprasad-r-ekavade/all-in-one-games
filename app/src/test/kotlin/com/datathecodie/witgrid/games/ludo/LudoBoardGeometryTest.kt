package com.datathecodie.witgrid.games.ludo

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.LudoState
import kotlin.math.hypot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import androidx.compose.ui.unit.dp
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
    fun finishedTokenFootprintsClearEveryDiePipAndBoardSpace() {
        val finishedLayouts = LudoBoardGeometry.layoutTokens(List(4) { List(4) { 57 } })
        assertEquals(16, finishedLayouts.size)

        for (face in 1..6) {
            val pips = LudoBoardGeometry.diePips(face)
            assertEquals(face, pips.size)
            for (pip in pips) {
                val pipX = LudoBoardGeometry.DIE_CENTER + pip.x
                val pipY = LudoBoardGeometry.DIE_CENTER + pip.y
                for (layout in finishedLayouts) {
                    val tokenRadius = layout.sizeFraction / 2f
                    val distance = hypot(layout.point.x - pipX, layout.point.y - pipY)
                    assertTrue(
                        distance > tokenRadius + LudoBoardGeometry.DIE_PIP_RADIUS,
                        "player ${layout.player} token ${layout.token} overlaps die face $face pip ($pipX, $pipY)",
                    )
                }
            }
        }

        for (i in finishedLayouts.indices) {
            val first = finishedLayouts[i]
            val firstRadius = first.sizeFraction / 2f
            for (j in i + 1 until finishedLayouts.size) {
                val second = finishedLayouts[j]
                val secondRadius = second.sizeFraction / 2f
                val distance = hypot(first.point.x - second.point.x, first.point.y - second.point.y)
                assertTrue(
                    distance > firstRadius + secondRadius,
                    "finished tokens (${first.player}, ${first.token}) and (${second.player}, ${second.token}) overlap",
                )
            }
        }

        val occupiedCells = LudoBoardGeometry.track.toSet() +
            (0..3).flatMap { LudoBoardGeometry.homeLane(it) } +
            (0..3).flatMap { player ->
                val yard = LudoBoardGeometry.yardBounds(player)
                (yard.left until yard.left + yard.width).flatMap { x ->
                    (yard.top until yard.top + yard.height).map { y -> GridCell(x, y) }
                }
            }
        for (layout in finishedLayouts) {
            val radius = layout.sizeFraction / 2f
            for (cell in occupiedCells) {
                val closestX = layout.point.x.coerceIn(cell.x.toFloat(), cell.x + 1f)
                val closestY = layout.point.y.coerceIn(cell.y.toFloat(), cell.y + 1f)
                val distance = hypot(layout.point.x - closestX, layout.point.y - closestY)
                assertTrue(
                    distance > radius,
                    "finished token (${layout.player}, ${layout.token}) overlaps cell $cell",
                )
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

    @Test
    fun passRollRemainsVisibleAndTokenHitAreaIsAtLeastFortyEightDp() {
        val passed = LudoState(
            match = LudoMatch(5L, Pack.EASY),
            tokenProgress = List(4) { List(4) { -1 } },
            currentPlayer = 1,
            diceRollCount = 1,
            pendingRoll = null,
            winner = null,
        )

        assertTrue(ludoDisplayedDieValue(passed) in 1..6)
        assertEquals(null, ludoDisplayedDieValue(passed.copy(diceRollCount = 0)))
        assertEquals(48.dp, ludoTokenTouchSize(24.dp))
        assertEquals(56.dp, ludoTokenTouchSize(56.dp))
    }

    @Test
    fun safeSquaresAreMarkedAndFinalTrackSquareTouchesItsHomeLane() {
        assertEquals(8, LudoBoardGeometry.safeTrackIndices.size)
        for (player in 0..3) {
            val lastTrackPoint = LudoBoardGeometry.tokenPosition(player, token = 0, progress = 51)
            val firstLaneCell = LudoBoardGeometry.homeLane(player).first()
            val distance = kotlin.math.abs(lastTrackPoint.x - (firstLaneCell.x + 0.5f)) +
                kotlin.math.abs(lastTrackPoint.y - (firstLaneCell.y + 0.5f))
            assertEquals(1f, distance)
        }
    }
}
