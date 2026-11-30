package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Rules and seeded generation for the Word Search lane. */
object WordSearchEngine : PlayEngine<WordSearchPuzzle, WordSearchState, Select> {
    override val id: String = "wordsearch"

    override fun decodePuzzle(line: String): WordSearchPuzzle = WordSearchCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: WordSearchPuzzle): String = WordSearchCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: WordSearchPuzzle): WordSearchState = WordSearchState(puzzle, emptySet())

    override fun applyAction(state: WordSearchState, action: Select): WordSearchState =
        WordSearchRules.applySelection(state, action)

    override fun isWon(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean =
        puzzle == state.puzzle && WordSearchRules.isWon(puzzle, state)

    override fun isLost(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean = false

    /** Returns the start and end cells of the first remaining word in puzzle order. */
    override fun hintAction(puzzle: WordSearchPuzzle, state: WordSearchState): Select? {
        require(state.puzzle == puzzle) { "State must belong to the supplied puzzle" }
        val word = puzzle.words.firstOrNull { it !in state.foundWords } ?: return null
        return WordSearchSolver.findSelection(puzzle, word)
    }

    /**
     * Generates a deterministic puzzle from a small built-in set for callers without word assets.
     * Bank generation must use the overload that accepts F5 theme words and the block list.
     */
    override fun generate(rng: SplitMix64, pack: Pack): WordSearchPuzzle =
        WordSearchGenerator.generate(rng, pack, WordSearchGenerator.DEFAULT_WORDS)

    /** Generates from an F5 theme and excludes accidental matches from the supplied block list. */
    fun generate(
        rng: SplitMix64,
        pack: Pack,
        themeWords: List<String>,
        forbiddenWords: Set<String> = emptySet(),
    ): WordSearchPuzzle = WordSearchGenerator.generate(rng, pack, themeWords, forbiddenWords)

    override fun encodeState(state: WordSearchState): ByteArray = WordSearchStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): WordSearchState = WordSearchStateCodec.decode(bytes)

    override fun applyContinue(state: WordSearchState): WordSearchState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        return state
    }
}
