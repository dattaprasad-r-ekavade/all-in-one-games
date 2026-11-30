package com.datathecodie.witgrid.engine.wordsearch

/** Entry points for the rules and persistence implemented by the x1 engine card. */
object WordSearchEngine {
    const val id: String = "wordsearch"

    fun decodePuzzle(line: String): WordSearchPuzzle = WordSearchCodec.decodeLine(line)

    fun encodePuzzle(puzzle: WordSearchPuzzle): String = WordSearchCodec.encodePuzzle(puzzle)

    fun initialState(puzzle: WordSearchPuzzle): WordSearchState = WordSearchState(puzzle, emptySet())

    fun applyAction(state: WordSearchState, action: Select): WordSearchState =
        WordSearchRules.applySelection(state, action)

    fun isWon(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean = WordSearchRules.isWon(puzzle, state)

    fun isLost(puzzle: WordSearchPuzzle, state: WordSearchState): Boolean = WordSearchRules.isLost(puzzle, state)

    fun encodeState(state: WordSearchState): ByteArray = WordSearchStateCodec.encode(state)

    fun decodeState(bytes: ByteArray): WordSearchState = WordSearchStateCodec.decode(bytes)
}
