package com.datathecodie.witgrid.engine.nutsbolts.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsPuzzle
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.3 move rules, checked from the spec with hand-made fixtures.
 * Easy packs have 4 bolts and capacity 4; Hard packs have 8 bolts and capacity 5.
 */
class NutsBoltsMoveSpecTest {
    private val engine = NutsBoltsEngine

    private fun puzzleOf(pack: Pack, vararg bolts: List<Int>): NutsBoltsPuzzle =
        NutsBoltsPuzzle(
            bankId = "nb-spec-move",
            pack = pack,
            difficulty = "d1",
            initialBolts = bolts.toList(),
        )

    // Fixture M: bolt 0 has a top run of three 2s, bolt 1 ends in a 2 with room for two,
    // bolt 2 is a single 4, bolt 3 is empty.
    private val moveFixture = puzzleOf(
        Pack.EASY,
        listOf(1, 2, 2, 2),
        listOf(3, 2),
        listOf(4),
        emptyList(),
    )

    @Test
    fun topRunMovesOntoSameColourTopWhenItFitsExactly() {
        // Bolt 0 top run is two 2s. Bolt 1 has room for exactly two more, so the whole run moves.
        val puzzle = puzzleOf(
            Pack.EASY,
            listOf(1, 2, 2),
            listOf(3, 2),
            listOf(4),
            emptyList(),
        )
        val next = engine.applyAction(engine.initialState(puzzle), NutsBoltsAction(0, 1))
        assertEquals(
            listOf(listOf(1), listOf(3, 2, 2, 2), listOf(4), emptyList<Int>()),
            next.bolts,
        )
        assertEquals(1, next.moveCount)
    }

    @Test
    fun topRunMovesOntoEmptyBolt() {
        // Fixture M: bolt 0 top run is three 2s. Empty bolt 3 has room for all three,
        // so the whole run moves and bolt 0 keeps only its bottom 1.
        val next = engine.applyAction(engine.initialState(moveFixture), NutsBoltsAction(0, 3))
        assertEquals(
            listOf(listOf(1), listOf(3, 2), listOf(4), listOf(2, 2, 2)),
            next.bolts,
        )
    }

    @Test
    fun moveTakesOnlyAsManyNutsAsFit() {
        // Run of three 2s onto bolt 1 with room for two: only two move, one 2 stays on bolt 0.
        val next = engine.applyAction(engine.initialState(moveFixture), NutsBoltsAction(0, 1))
        assertEquals(
            listOf(listOf(1, 2), listOf(3, 2, 2, 2), listOf(4), emptyList<Int>()),
            next.bolts,
        )
        assertEquals(2, NutsBoltsRules.moveUnits(moveFixture.initialBolts, 0, 1, 4))
        assertEquals(3, NutsBoltsRules.topRunLength(listOf(1, 2, 2, 2)))
    }

    @Test
    fun emptyBoltTakesFullRunUpToCapacity() {
        // Four 2s on bolt 0 onto empty bolt 1 (capacity 4): all four move.
        val puzzle = puzzleOf(
            Pack.EASY,
            listOf(2, 2, 2, 2),
            emptyList(),
            listOf(3),
            listOf(4),
        )
        val next = engine.applyAction(engine.initialState(puzzle), NutsBoltsAction(0, 1))
        assertEquals(
            listOf(emptyList<Int>(), listOf(2, 2, 2, 2), listOf(3), listOf(4)),
            next.bolts,
        )
    }

    @Test
    fun hardPackMovesUpToCapacityFive() {
        // Hard capacity is 5. Bolt 0 has five 2s and bolt 1 ([3, 2]) has room for three.
        // Three move, leaving two 2s on bolt 0.
        val puzzle = puzzleOf(
            Pack.HARD,
            listOf(2, 2, 2, 2, 2),
            listOf(3, 2),
            listOf(4),
            listOf(5),
            listOf(6),
            listOf(7),
            listOf(8),
            emptyList(),
        )
        val next = engine.applyAction(engine.initialState(puzzle), NutsBoltsAction(0, 1))
        assertEquals(
            listOf(
                listOf(2, 2),
                listOf(3, 2, 2, 2, 2),
                listOf(4),
                listOf(5),
                listOf(6),
                listOf(7),
                listOf(8),
                emptyList<Int>(),
            ),
            next.bolts,
        )
    }

    @Test
    fun legalMovesAreExactlyTheRuleMatches() {
        // Fixture M: legal are 0->1 (2 onto 2), 0->3 (empty), 1->3 (empty), 2->3 (empty).
        // 1->0 is excluded because bolt 0 is full. Different-colour pairs are excluded.
        val legal = NutsBoltsRules.legalMoves(moveFixture.initialBolts, 4).toSet()
        assertEquals(
            setOf(
                NutsBoltsAction(0, 1),
                NutsBoltsAction(0, 3),
                NutsBoltsAction(1, 3),
                NutsBoltsAction(2, 3),
            ),
            legal,
        )
    }

    // Illegal moves, one rule at a time, all on fixture M.

    @Test
    fun illegalMoveOntoDifferentColourTop() {
        // Bolt 2 top is 4, bolt 0 top is 2: different colours, so the move is refused.
        val start = engine.initialState(moveFixture)
        assertFalse(NutsBoltsRules.isMoveLegal(start.bolts, 2, 0, 4))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(2, 0))
        }
    }

    @Test
    fun illegalMoveOntoFullBoltEvenWithSameColour() {
        // Bolt 1 is [3, 2, 2, 2]: full at capacity 4, top is 2. Bolt 0 top is also 2,
        // but a full destination takes nothing, so 0 -> 1 is refused.
        val puzzle = puzzleOf(
            Pack.EASY,
            listOf(1, 2),
            listOf(3, 2, 2, 2),
            listOf(4),
            emptyList(),
        )
        val start = engine.initialState(puzzle)
        assertFalse(NutsBoltsRules.isMoveLegal(start.bolts, 0, 1, 4))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(0, 1))
        }
    }

    @Test
    fun illegalMoveFromEmptySource() {
        // Bolt 3 is empty, so there is no nut to move.
        val start = engine.initialState(moveFixture)
        assertFalse(NutsBoltsRules.isMoveLegal(start.bolts, 3, 0, 4))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(3, 0))
        }
    }

    @Test
    fun illegalMoveOntoSameBolt() {
        // A move from a bolt onto itself is never legal, even though its top matches itself.
        val start = engine.initialState(moveFixture)
        assertFalse(NutsBoltsRules.isMoveLegal(start.bolts, 0, 0, 4))
        assertThrows(IllegalArgumentException::class.java) {
            engine.applyAction(start, NutsBoltsAction(0, 0))
        }
    }

    @Test
    fun easyCapacityIsFourSoFullBoltRefusesAnyNut() {
        // Easy capacity is 4. A 4-nut bolt is full, so even a single nut cannot go onto it.
        val puzzle = puzzleOf(
            Pack.EASY,
            listOf(1),
            listOf(3, 2, 2, 2),
            listOf(4),
            emptyList(),
        )
        assertFalse(NutsBoltsRules.isMoveLegal(puzzle.initialBolts, 0, 1, 4))
    }

    @Test
    fun hardCapacityIsFiveSoFiveNutBoltRefusesAnyNut() {
        // Hard capacity is 5. A 5-nut bolt is full; a 4-nut bolt on Hard still has room.
        val full = listOf(listOf(1), listOf(2, 2, 2, 2, 2))
        assertFalse(NutsBoltsRules.isMoveLegal(full, 0, 1, 5))
        val roomy = listOf(listOf(1), listOf(2, 2, 2, 2))
        assertTrue(NutsBoltsRules.isMoveLegal(roomy, 0, 1, 5))
    }
}
