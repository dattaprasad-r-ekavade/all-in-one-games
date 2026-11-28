package com.datathecodie.witgrid.engine.core

/** A seat in the match. Exactly one seat belongs to the human; games may define teams. */
data class MatchPlayer(val id: Int, val isHuman: Boolean)

/** The outcome from the human player's (or their team's) perspective. */
enum class MatchOutcome {
    ONGOING,
    WIN,
    LOSS,
    DRAW,
}

/**
 * Pure Family C rules for a seeded match definition [P], immutable state [S] and legal action [A].
 * Given the same inputs, the same setup, actions, and opponent choices must result on every device.
 * Use integer arithmetic and [SplitMix64] for any randomness. All rule operations preserve inputs.
 */
interface MatchEngine<P : Any, S : Any, A : Any> {
    val id: String

    /** [strength] is the opponent strength selected by the Easy through Expert pack. */
    fun newMatch(seed: Long, strength: Pack): P

    /** Returns a fresh, ongoing position. A computer seat may open the match. */
    fun initialState(match: P): S

    /** Reads the definition embedded in a saved or live state. Definitions compare by value. */
    fun matchOf(state: S): P

    /** Seats have unique IDs, which remain stable for the entire match. */
    fun players(match: P): List<MatchPlayer>

    /** The acting seat, or null when the match has ended. */
    fun sideToMove(state: S): MatchPlayer?

    /** All actions available to the acting seat, in deterministic order. Empty after the match. */
    fun legalActions(state: S): List<A>

    /** Applies one whole decision for the acting seat. Illegal actions throw [IllegalArgumentException]. */
    fun applyAction(state: S, action: A): S

    /** A loss can occur only after at least one human decision, so Continue can rewind it. */
    fun outcome(state: S): MatchOutcome

    /**
     * Chooses a legal action for the acting seat at [strength], even when advising the human.
     * Returns null only when the match has ended. Search supplied by F3 is bounded by node count.
     */
    fun computerAction(state: S, strength: Pack): A?

    /** One legal Expert recommendation on the human turn, or null when no hint is available. */
    fun hintAction(state: S): A? =
        if (sideToMove(state)?.isHuman == true) computerAction(state, Pack.EXPERT) else null

    /** Saves the complete position, including game-specific randomness needed to resume. */
    fun encodeState(state: S): ByteArray

    /** Restores a versioned position. Rejects malformed data or unsupported versions. */
    fun decodeState(bytes: ByteArray): S
}
