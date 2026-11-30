package com.datathecodie.witgrid.engine.memory

/** Public x1 rules facade; generation and hint support are added by the later engine card. */
object MemoryEngine {
    const val id: String = "memory"

    fun decodePuzzle(line: String): MemoryPuzzle = MemoryCodec.decodeLine(line)

    fun encodePuzzle(puzzle: MemoryPuzzle): String = MemoryCodec.encodePuzzle(puzzle)

    fun initialState(puzzle: MemoryPuzzle): MemoryState = MemoryRules.initialState(puzzle)

    fun applyAction(state: MemoryState, action: Flip): MemoryState = MemoryRules.applyFlip(state, action)

    fun isWon(puzzle: MemoryPuzzle, state: MemoryState): Boolean =
        puzzle == state.puzzle && MemoryRules.isWon(state)

    fun isLost(puzzle: MemoryPuzzle, state: MemoryState): Boolean =
        puzzle == state.puzzle && MemoryRules.isLost(state)

    fun encodeState(state: MemoryState): ByteArray = MemoryCodec.encodeState(state)

    fun decodeState(bytes: ByteArray): MemoryState = MemoryCodec.decodeState(bytes)
}
