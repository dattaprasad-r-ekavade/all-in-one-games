package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object MinesweeperEngine : PlayEngine<MinesweeperPuzzle, MinesweeperState, MinesweeperAction> {
    override val id: String = "minesweeper"

    override fun decodePuzzle(line: String): MinesweeperPuzzle = MinesweeperCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: MinesweeperPuzzle): String = MinesweeperCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: MinesweeperPuzzle): MinesweeperState = MinesweeperRules.deal(puzzle)

    override fun applyAction(state: MinesweeperState, action: MinesweeperAction): MinesweeperState {
        require(!isWon(state.puzzle, state)) { "Cannot apply action: level is already won" }
        require(!isLost(state.puzzle, state)) { "Cannot apply action: level is already lost" }
        return MinesweeperRules.applyAction(state, action)
    }

    override fun isWon(puzzle: MinesweeperPuzzle, state: MinesweeperState): Boolean =
        MinesweeperRules.isWon(state)

    override fun isLost(puzzle: MinesweeperPuzzle, state: MinesweeperState): Boolean =
        MinesweeperRules.isLost(state)

    override fun hintAction(puzzle: MinesweeperPuzzle, state: MinesweeperState): MinesweeperAction? =
        throw UnsupportedOperationException("Minesweeper hints are MI2")

    override fun generate(rng: SplitMix64, pack: Pack): MinesweeperPuzzle =
        throw UnsupportedOperationException("Minesweeper generate is MI2")

    override fun encodeState(state: MinesweeperState): ByteArray = MinesweeperStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): MinesweeperState = MinesweeperStateCodec.decode(bytes)

    override fun applyContinue(state: MinesweeperState): MinesweeperState =
        MinesweeperRules.applyContinue(state)
}
