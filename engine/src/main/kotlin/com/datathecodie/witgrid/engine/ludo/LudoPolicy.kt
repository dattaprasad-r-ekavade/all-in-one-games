package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.Pack

/**
 * Immediate move scores for Ludo.
 *
 * R9 measured Expert at 54 wins in 100 against Hard. Both used the same random playouts, cut off
 * after 80 steps, and the shared estimate flattens once one seat is ahead, so a larger sample
 * ranked the tokens the same way. A 20% chance to take a near-best move rarely applies: many
 * rolls leave only one legal token.
 *
 * Scores read the visible tokens and the roll already on the board. They do not read the match
 * seed, so a future die cannot change the choice. Easy brings a token out and otherwise pushes
 * the rearmost one, but still finishes, enters home, and captures a token that is close to home.
 * Medium races and captures. Hard also keeps a safe square when the race step is short, and pays
 * a flat price for a landing an opponent can reach. Expert's price grows with the progress that
 * landing would throw away, and it stays above a full track step, so Expert will not march a
 * leader onto a square one opponent can hit when another token has a calm square.
 */
internal object LudoPolicy {
    /** Higher is better for the seat about to move. [LudoAction.Roll] has nothing to compare. */
    fun score(state: LudoState, action: LudoAction, strength: Pack): Int {
        if (action !is LudoAction.MoveToken) return 0
        val player = state.currentPlayer
        val roll = checkNotNull(state.pendingRoll)
        val old = state.tokenProgress[player][action.token]
        val after = afterMove(state.tokenProgress, player, action.token, roll)
        var total = 0
        for (seat in 0 until PLAYER_COUNT) {
            for (token in 0 until TOKENS_PER_PLAYER) {
                val progress = after[seat][token]
                total += if (seat == player) {
                    ownTokenValue(seat, progress, arrivalThreats(after, seat, progress), strength)
                } else {
                    -opponentCost(progress, strength)
                }
            }
        }
        if (strength == Pack.EASY && old == YARD) total += EASY_YARD_EXIT
        return total
    }

    /**
     * How many opponent tokens can land on this square with one roll of 1..6 without leaving
     * the shared track. Safe squares and the home column are 0: a capture cannot happen there.
     */
    fun arrivalThreats(progress: List<List<Int>>, player: Int, tokenProgress: Int): Int {
        if (tokenProgress !in 0 until TRACK_LENGTH) return 0
        val cell = trackCell(player, tokenProgress)
        if (cell in SAFE_CELLS) return 0
        var count = 0
        for (opponent in 0 until PLAYER_COUNT) {
            if (opponent == player) continue
            for (opponentProgress in progress[opponent]) {
                if (opponentProgress !in 0 until TRACK_LENGTH) continue
                val distance = forwardDistance(cell, trackCell(opponent, opponentProgress))
                if (distance in 1..DIE_SIDES && opponentProgress + distance < TRACK_LENGTH) count++
            }
        }
        return count
    }

    /** Progress of each opponent token a landing on [destination] sends back to the yard. */
    fun capturedProgresses(progress: List<List<Int>>, player: Int, destination: Int): List<Int> =
        capturedIndexes(progress, player, destination).map { (opponent, index) ->
            progress[opponent][index]
        }

    private fun afterMove(
        progress: List<List<Int>>,
        player: Int,
        token: Int,
        roll: Int,
    ): List<List<Int>> {
        val updated = Array(PLAYER_COUNT) { seat -> progress[seat].toIntArray() }
        val old = updated[player][token]
        val destination = if (old == YARD) 0 else old + roll
        updated[player][token] = destination
        for ((opponent, index) in capturedIndexes(progress, player, destination)) {
            updated[opponent][index] = YARD
        }
        return updated.map { it.toList() }
    }

    private fun capturedIndexes(
        progress: List<List<Int>>,
        player: Int,
        destination: Int,
    ): List<Pair<Int, Int>> {
        if (destination !in 0 until TRACK_LENGTH) return emptyList()
        val cell = trackCell(player, destination)
        if (cell in SAFE_CELLS) return emptyList()
        val captured = mutableListOf<Pair<Int, Int>>()
        for (opponent in 0 until PLAYER_COUNT) {
            if (opponent == player) continue
            for (index in progress[opponent].indices) {
                val opponentProgress = progress[opponent][index]
                if (opponentProgress in 0 until TRACK_LENGTH &&
                    trackCell(opponent, opponentProgress) == cell
                ) {
                    captured += opponent to index
                }
            }
        }
        return captured
    }

    private fun ownTokenValue(player: Int, progress: Int, threats: Int, strength: Pack): Int = when {
        progress == YARD -> 0
        progress == FINISHED -> FINISHED_VALUE
        progress >= HOME_START -> HOME_BASE + (progress - HOME_START) * HOME_STEP
        else -> trackValue(player, progress, threats, strength)
    }

    private fun trackValue(player: Int, progress: Int, threats: Int, strength: Pack): Int {
        val race = if (strength == Pack.EASY) {
            // Peaks on a token that has only just left the yard, so Easy pushes the rear.
            EASY_LINEAR * progress - EASY_SQUARE * progress * progress
        } else {
            val late = if (progress >= LATE_FROM) (progress - (LATE_FROM - 1)) * LATE_STEP else 0
            progress * progress + late
        }
        val safe = if (strength >= Pack.HARD && isSafe(player, progress)) SAFE_BONUS else 0
        val threat = when (strength) {
            Pack.EXPERT -> threats * (EXPERT_THREAT_BASE + EXPERT_THREAT_PER_PROGRESS * progress)
            Pack.HARD -> threats * HARD_THREAT
            else -> 0
        }
        return race + safe - threat
    }

    private fun opponentCost(progress: Int, strength: Pack): Int = when {
        progress == YARD -> 0
        progress == FINISHED -> OPPONENT_FINISHED
        progress >= HOME_START -> OPPONENT_HOME_BASE + (progress - HOME_START) * OPPONENT_HOME_STEP
        // A small capture loses to leaving the yard. A token near home does not.
        strength == Pack.EASY && progress < EASY_CAPTURE_FROM -> progress * EASY_SMALL_CAPTURE
        else -> CAPTURE_BASE + progress * progress
    }

    private fun isSafe(player: Int, progress: Int): Boolean =
        progress in 0 until TRACK_LENGTH && trackCell(player, progress) in SAFE_CELLS

    private fun trackCell(player: Int, progress: Int): Int =
        (START_CELLS[player] + progress) % TRACK_LENGTH

    private fun forwardDistance(toCell: Int, fromCell: Int): Int =
        (toCell - fromCell + TRACK_LENGTH) % TRACK_LENGTH

    private const val PLAYER_COUNT = 4
    private const val TOKENS_PER_PLAYER = 4
    private const val TRACK_LENGTH = 52
    private const val HOME_START = 52
    private const val FINISHED = 57
    private const val YARD = -1
    private const val DIE_SIDES = 6
    private const val FINISHED_VALUE = 100_000
    private const val HOME_BASE = 30_000
    private const val HOME_STEP = 1_500
    private const val SAFE_BONUS = 250
    private const val LATE_FROM = 40
    private const val LATE_STEP = 180
    private const val HARD_THREAT = 500
    private const val EXPERT_THREAT_BASE = 900
    private const val EXPERT_THREAT_PER_PROGRESS = 30
    private const val CAPTURE_BASE = 4_000
    private const val EASY_CAPTURE_FROM = 36
    private const val EASY_SMALL_CAPTURE = 40
    private const val EASY_YARD_EXIT = 2_000
    private const val EASY_LINEAR = 80
    private const val EASY_SQUARE = 3
    private const val OPPONENT_FINISHED = 90_000
    private const val OPPONENT_HOME_BASE = 40_000
    private const val OPPONENT_HOME_STEP = 3_000

    /** Shared-track geometry from [LudoEngine]: starts at 0, 13, 26 and 39, plus the starred squares. */
    private val START_CELLS = intArrayOf(0, 13, 26, 39)
    private val SAFE_CELLS = setOf(0, 8, 13, 21, 26, 34, 39, 47)
}
