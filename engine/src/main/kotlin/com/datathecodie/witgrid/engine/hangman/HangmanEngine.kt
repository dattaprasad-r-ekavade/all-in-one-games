package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Family B engine for Secret Word. */
object HangmanEngine : PlayEngine<HangmanPuzzle, HangmanState, HangmanAction> {
    override val id: String = "hangman"

    override fun decodePuzzle(line: String): HangmanPuzzle = HangmanCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: HangmanPuzzle): String = HangmanCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: HangmanPuzzle): HangmanState = HangmanRules.initialState(puzzle)

    override fun applyAction(state: HangmanState, action: HangmanAction): HangmanState =
        HangmanRules.applyGuess(state, action)

    override fun isWon(puzzle: HangmanPuzzle, state: HangmanState): Boolean =
        puzzle == state.puzzle && HangmanRules.isWon(puzzle, state)

    override fun isLost(puzzle: HangmanPuzzle, state: HangmanState): Boolean =
        puzzle == state.puzzle && HangmanRules.isLost(puzzle, state)

    override fun hintAction(puzzle: HangmanPuzzle, state: HangmanState): HangmanAction? =
        HangmanSolver.hintAction(puzzle, state)

    /** Generates offline from a small built-in list when the playable word asset is unavailable. */
    override fun generate(rng: SplitMix64, pack: Pack): HangmanPuzzle =
        generate(rng, pack, DEFAULT_WORDS)

    /** Generates from the F5 playable word list, which bank generation supplies. */
    fun generate(rng: SplitMix64, pack: Pack, playableWords: List<String>): HangmanPuzzle =
        HangmanGenerator.generate(rng, pack, playableWords)

    override fun encodeState(state: HangmanState): ByteArray = HangmanStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): HangmanState = HangmanStateCodec.decode(bytes)

    override fun applyContinue(state: HangmanState): HangmanState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        return state.copy(extraWrongAllowed = state.extraWrongAllowed + 1)
    }

    private val DEFAULT_WORDS = listOf(
        "ant", "fox", "owl", "fern", "pear", "star",
        "apple", "cloud", "shell", "candle", "garden", "rabbit",
        "harvest", "orchard", "penguin", "bluebird", "mountain", "snowdrop",
        "butterfly", "sunflower", "strawberry", "watermelon", "grasshopper", "thunderstorm",
    )
}
