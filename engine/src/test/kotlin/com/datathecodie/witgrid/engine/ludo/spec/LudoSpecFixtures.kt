package com.datathecodie.witgrid.engine.ludo.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.ludo.LudoAction
import com.datathecodie.witgrid.engine.ludo.LudoMatch
import com.datathecodie.witgrid.engine.ludo.LudoState

/**
 * Hand-made Ludo positions for plan 17.4 (four seats, dice, offline) and the Ludo rule brief.
 *
 * Token progress: -1 in the yard, 0..56 on the route, 57 at home (see [LudoState]).
 * Every fixture is built so that the [LudoState] init checks pass: a pending roll must
 * leave at least one legal token for the seat that is to move.
 */
internal object LudoSpecFixtures {
    const val YARD = -1
    const val HOME = 57
    const val SEAT_COUNT = 4

    /** One seat with all four tokens in the yard. */
    val yardSeat: List<Int> = listOf(YARD, YARD, YARD, YARD)

    /** Every seat with all four tokens in the yard. */
    fun allYard(): List<List<Int>> = List(SEAT_COUNT) { yardSeat }

    /** [seat] gets [tokens]; every other seat keeps all tokens in the yard. */
    fun withSeat(seat: Int, tokens: List<Int>): List<List<Int>> =
        List(SEAT_COUNT) { if (it == seat) tokens else yardSeat }

    /** A position with no winner unless [winner] is given. [current] is the seat to move. */
    fun state(
        progress: List<List<Int>>,
        roll: Int? = null,
        current: Int = 0,
        winner: Int? = null,
        strength: Pack = Pack.EASY,
        seed: Long = 1L,
    ): LudoState = LudoState(
        match = LudoMatch(seed, strength),
        tokenProgress = progress,
        currentPlayer = current,
        diceRollCount = 0,
        pendingRoll = roll,
        winner = winner,
    )

    /** The set of MoveToken actions for the given token indexes. */
    fun moveTokens(vararg tokens: Int): Set<LudoAction> =
        tokens.map { LudoAction.MoveToken(it) }.toSet()
}
