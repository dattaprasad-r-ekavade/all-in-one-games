package com.datathecodie.witgrid.engine.blockescape

object BlockEscapeEngine {
    const val id: String = "blockescape"

    fun decodePuzzle(line: String): BlockEscapePuzzle = BlockEscapeCodec.decodeLine(line)

    fun encodePuzzle(puzzle: BlockEscapePuzzle): String = BlockEscapeCodec.encodePuzzle(puzzle)

    fun initialState(puzzle: BlockEscapePuzzle): BlockEscapeState =
        BlockEscapeState(puzzle, puzzle.blocks.map { it.copy() })

    fun applyAction(state: BlockEscapeState, action: SlideBlock): BlockEscapeState =
        BlockEscapeRules.applyMove(state, action)

    fun isWon(puzzle: BlockEscapePuzzle, state: BlockEscapeState): Boolean =
        state.puzzle == puzzle && BlockEscapeRules.isWon(state)

    fun isLost(puzzle: BlockEscapePuzzle, state: BlockEscapeState): Boolean =
        state.puzzle == puzzle && BlockEscapeRules.isLost(state)

    fun encodeState(state: BlockEscapeState): ByteArray = BlockEscapeStateCodec.encode(state)

    fun decodeState(bytes: ByteArray): BlockEscapeState = BlockEscapeStateCodec.decode(bytes)
}
