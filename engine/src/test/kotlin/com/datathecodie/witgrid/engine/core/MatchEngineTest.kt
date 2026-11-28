package com.datathecodie.witgrid.engine.core

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class MatchEngineTest {
    @Test
    fun seededMatchAndCodecPreserveTheTurnAndOpponentChoice() {
        val match = Takeaway.newMatch(42L, Pack.HARD)
        assertEquals(match, Takeaway.newMatch(42L, Pack.HARD))
        assertEquals(Pack.HARD, match.strength)
        val initial = Takeaway.initialState(match)
        assertEquals(listOf(human, computer), Takeaway.players(match))
        assertEquals(human, Takeaway.sideToMove(initial))
        val state = Takeaway.applyAction(initial, 1)
        assertEquals(computer, Takeaway.sideToMove(state))
        assertEquals(MatchOutcome.ONGOING, Takeaway.outcome(state))
        assertEquals(match.tokens, initial.remaining)

        val encoded = Takeaway.encodeState(state)
        val restored = Takeaway.decodeState(encoded)
        assertEquals(state, restored)
        assertEquals(match, Takeaway.matchOf(restored))
        assertArrayEquals(encoded, Takeaway.encodeState(restored))
        assertEquals(Takeaway.computerAction(state, Pack.HARD), Takeaway.computerAction(restored, Pack.HARD))
        assertThrows(IllegalArgumentException::class.java) { Takeaway.decodeState(encoded.copyOf(5)) }
    }

    @Test
    fun expertHintIsLegalAndOnlyAvailableOnTheHumanTurn() {
        val initial = Takeaway.initialState(Pile(2, Pack.EASY))
        assertEquals(listOf(1, 2), Takeaway.legalActions(initial))
        assertEquals(1, Takeaway.computerAction(initial, Pack.EASY))
        assertEquals(2, Takeaway.hintAction(initial))
        assertThrows(IllegalArgumentException::class.java) { Takeaway.applyAction(initial, 3) }

        val next = Takeaway.applyAction(initial, 1)
        assertNull(Takeaway.hintAction(next))
        val lost = Takeaway.applyAction(next, 1)
        val won = Takeaway.applyAction(initial, 2)
        assertEquals(MatchOutcome.LOSS, Takeaway.outcome(lost))
        assertEquals(MatchOutcome.WIN, Takeaway.outcome(won))
        assertEquals(emptyList<Int>(), Takeaway.legalActions(won))
        assertNull(Takeaway.sideToMove(won))
        assertNull(Takeaway.computerAction(won, Pack.EXPERT))
        assertNull(Takeaway.hintAction(won))
    }
}

private val human = MatchPlayer(0, isHuman = true)
private val computer = MatchPlayer(1, isHuman = false)

internal data class Pile(val tokens: Int, val strength: Pack)
internal data class Position(val pile: Pile, val remaining: Int, val turn: MatchPlayer)

internal object Takeaway : MatchEngine<Pile, Position, Int> {
    override val id = "test-takeaway"

    override fun newMatch(seed: Long, strength: Pack) = Pile(3 + SplitMix64(seed).nextInt(4), strength)
    override fun initialState(match: Pile) = Position(match, match.tokens, human)
    override fun matchOf(state: Position) = state.pile
    override fun players(match: Pile) = listOf(human, computer)
    override fun sideToMove(state: Position) = state.turn.takeIf { state.remaining > 0 }
    override fun legalActions(state: Position) = (1..minOf(2, state.remaining)).toList()

    override fun applyAction(state: Position, action: Int): Position {
        require(action in legalActions(state))
        val next = if (state.turn == human) computer else human
        return state.copy(remaining = state.remaining - action, turn = next)
    }

    override fun outcome(state: Position): MatchOutcome = when {
        state.remaining > 0 -> MatchOutcome.ONGOING
        state.turn == human -> MatchOutcome.LOSS
        else -> MatchOutcome.WIN
    }

    override fun computerAction(state: Position, strength: Pack): Int? {
        val legal = legalActions(state)
        return if (strength == Pack.EASY) legal.firstOrNull() else {
            (state.remaining % 3).takeIf { it in legal } ?: legal.firstOrNull()
        }
    }

    override fun encodeState(state: Position): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeInt(state.pile.tokens)
        output.writeUTF(state.pile.strength.name)
        output.writeInt(state.remaining)
        output.writeInt(state.turn.id)
    }

    override fun decodeState(bytes: ByteArray): Position = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val pile = Pile(input.readInt(), Pack.valueOf(input.readUTF()))
        val remaining = input.readInt()
        require(pile.tokens > 0 && remaining in 0..pile.tokens)
        val turnId = input.readInt()
        val turn = players(pile).singleOrNull { it.id == turnId }
        Position(pile, remaining, requireNotNull(turn))
    }

    private const val MAGIC = 0x54414B45
}
