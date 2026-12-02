package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DominoesPolicyTest {
    @Test
    fun easyScoreChoosesTheLightestTileAndStillPlaysTheLastTile() {
        val ends = listOf(DominoPlacement(DominoTile(0, 6), 6, 0))
        val heavy = DominoesAction.Place(DominoTile(6, 6), DominoEnd.LEFT)
        val light = DominoesAction.Place(DominoTile(0, 1), DominoEnd.RIGHT)
        val choice = stateFor(listOf(DominoTile(6, 6), DominoTile(0, 1)), ends)

        assertTrue(DominoesPolicy.easyScore(choice, light, SEAT) > DominoesPolicy.easyScore(choice, heavy, SEAT))
        assertEquals(light, DominoesPolicy.preferredAction(choice, Pack.EASY))

        val lastTile = stateFor(listOf(DominoTile(6, 6)), ends)
        assertTrue(
            DominoesPolicy.easyScore(lastTile, heavy, SEAT) > DominoesPolicy.easyScore(choice, heavy, SEAT),
        )
        for (pack in Pack.entries) {
            assertEquals(heavy, DominoesPolicy.preferredAction(lastTile, pack))
        }
    }

    @Test
    fun mediumScoreDumpsTheHeaviestTile() {
        val state = stateFor(
            listOf(DominoTile(0, 2), DominoTile(1, 6), DominoTile(2, 2), DominoTile(2, 3)),
            listOf(DominoPlacement(DominoTile(0, 1), 0, 1)),
        )
        val light = DominoesAction.Place(DominoTile(0, 2), DominoEnd.LEFT)
        val heavy = DominoesAction.Place(DominoTile(1, 6), DominoEnd.RIGHT)

        assertTrue(DominoesPolicy.mediumScore(state, heavy, SEAT) > DominoesPolicy.mediumScore(state, light, SEAT))
        assertEquals(heavy, DominoesPolicy.preferredAction(state, Pack.MEDIUM))
    }

    @Test
    fun followScoreKeepsAPipTheHandCanContinue() {
        val state = stateFor(
            listOf(
                DominoTile(0, 2),
                DominoTile(1, 6),
                DominoTile(2, 2),
                DominoTile(2, 3),
                DominoTile(3, 3),
                DominoTile(4, 4),
                DominoTile(5, 5),
            ),
            listOf(DominoPlacement(DominoTile(0, 1), 0, 1)),
        )
        val keepsTwo = DominoesAction.Place(DominoTile(0, 2), DominoEnd.LEFT)
        val opensDeadPip = DominoesAction.Place(DominoTile(1, 6), DominoEnd.RIGHT)

        assertTrue(DominoesPolicy.followScore(state, keepsTwo, SEAT) > DominoesPolicy.followScore(state, opensDeadPip, SEAT))
        assertEquals(keepsTwo, DominoesPolicy.preferredAction(state, Pack.HARD))
        assertEquals(opensDeadPip, DominoesPolicy.preferredAction(state, Pack.MEDIUM))
    }

    @Test
    fun denialScoreExposesThePipFewerUnseenTilesMatch() {
        val state = countedState()
        val scarce = DominoesAction.Place(DominoTile(1, 4), DominoEnd.RIGHT)
        val crowded = DominoesAction.Place(DominoTile(0, 6), DominoEnd.LEFT)

        assertTrue(DominoesPolicy.denialScore(state, scarce, SEAT) > DominoesPolicy.denialScore(state, crowded, SEAT))
        val swapped = state.copy(hands = listOf(state.hands[SEAT], state.boneyard), boneyard = state.hands[1])
        assertEquals(DominoesPolicy.denialScore(state, scarce, SEAT), DominoesPolicy.denialScore(swapped, scarce, SEAT))
        assertEquals(DominoesPolicy.denialScore(state, crowded, SEAT), DominoesPolicy.denialScore(swapped, crowded, SEAT))
    }

    @Test
    fun policyScoreAddsOneSkillPerPack() {
        val state = countedState()
        val followed = DominoesAction.Place(DominoTile(0, 3), DominoEnd.LEFT)
        assertEquals(
            DominoesPolicy.mediumScore(state, followed, SEAT) + DominoesPolicy.followScore(state, followed, SEAT),
            DominoesPolicy.policyScore(state, followed, SEAT, Pack.HARD),
        )
        assertEquals(
            DominoesPolicy.policyScore(state, followed, SEAT, Pack.HARD) +
                DominoesPolicy.denialScore(state, followed, SEAT),
            DominoesPolicy.policyScore(state, followed, SEAT, Pack.EXPERT),
        )
        assertEquals(DominoesPolicy.easyScore(state, followed, SEAT), DominoesPolicy.policyScore(state, followed, SEAT, Pack.EASY))

        assertEquals(DominoesAction.Place(DominoTile(0, 0), DominoEnd.LEFT), DominoesPolicy.preferredAction(state, Pack.EASY))
        assertEquals(DominoesAction.Place(DominoTile(0, 6), DominoEnd.LEFT), DominoesPolicy.preferredAction(state, Pack.MEDIUM))
        assertEquals(DominoesAction.Place(DominoTile(0, 3), DominoEnd.LEFT), DominoesPolicy.preferredAction(state, Pack.HARD))
        assertEquals(DominoesAction.Place(DominoTile(1, 4), DominoEnd.RIGHT), DominoesPolicy.preferredAction(state, Pack.EXPERT))
    }

    private fun countedState(): DominoesState {
        val chain = linkedChain(0 to 4, 4 to 4, 2 to 4, 2 to 3, 3 to 4, 4 to 5, 1 to 5)
        assertEquals(0, chain.first().leftPip)
        assertEquals(1, chain.last().rightPip)
        assertTrue(chain.zipWithNext().all { (left, right) -> left.rightPip == right.leftPip })
        return stateFor(
            listOf(
                DominoTile(0, 6),
                DominoTile(1, 4),
                DominoTile(0, 0),
                DominoTile(0, 2),
                DominoTile(0, 3),
                DominoTile(3, 3),
                DominoTile(2, 2),
            ),
            chain,
        )
    }

    private fun stateFor(hand: List<DominoTile>, chain: List<DominoPlacement>): DominoesState {
        val used = (hand + chain.map(DominoPlacement::tile)).toSet()
        val rest = DominoesRules.fullSet.filter { it !in used }
        return DominoesState(
            match = DominoesMatch(1L, Pack.EASY),
            hands = listOf(hand, rest),
            chain = chain,
            boneyard = emptyList(),
            turn = SEAT,
        )
    }

    private fun linkedChain(vararg pips: Pair<Int, Int>): List<DominoPlacement> {
        val tiles = pips.map { (low, high) -> DominoTile(low, high) }
        val placed = mutableListOf(DominoPlacement(tiles.first(), tiles.first().low, tiles.first().high))
        for (tile in tiles.drop(1)) {
            val exposed = placed.last().rightPip
            placed += if (tile.low == exposed) {
                DominoPlacement(tile, tile.low, tile.high)
            } else {
                check(tile.high == exposed) { "Chain does not connect" }
                DominoPlacement(tile, tile.high, tile.low)
            }
        }
        return placed
    }

    private companion object {
        const val SEAT = 0
    }
}
