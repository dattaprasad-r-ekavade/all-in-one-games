package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64

object NumberMergeEngine : PlayEngine<NumberMergePuzzle, NumberMergeState, NumberMergeAction> {
    override val id: String = "numbermerge"

    override fun decodePuzzle(line: String): NumberMergePuzzle = NumberMergeCodec.decodeLine(line)

    override fun encodePuzzle(puzzle: NumberMergePuzzle): String = NumberMergeCodec.encodePuzzle(puzzle)

    override fun initialState(puzzle: NumberMergePuzzle): NumberMergeState {
        puzzle.startingTiles?.let { tiles ->
            NumberMergeRules.validateBoard(tiles, NumberMergeCodec.boardSize(puzzle.pack))
            return NumberMergeState(puzzle, tiles.map { it.toList() }, moveCount = 0, randomDrawCount = 0)
        }
        var tiles = List(NumberMergeCodec.boardSize(puzzle.pack)) { List(NumberMergeCodec.boardSize(puzzle.pack)) { 0 } }
        var drawCount = 0
        repeat(2) {
            val spawned = NumberMergeRules.spawn(tiles, puzzle.seed, drawCount)
            tiles = spawned.first
            drawCount = spawned.second
        }
        return NumberMergeState(puzzle, tiles, moveCount = 0, randomDrawCount = drawCount)
    }

    override fun applyAction(state: NumberMergeState, action: NumberMergeAction): NumberMergeState {
        require(!NumberMergeRules.isLost(state)) { "Cannot swipe after failure" }
        require(!NumberMergeRules.hasWon(state)) { "Cannot swipe after winning" }
        val shifted = NumberMergeRules.swipe(state.tiles, action)
        require(shifted != state.tiles) { "Swipe does not move or merge a tile" }
        val spawned = NumberMergeRules.spawn(shifted, state.puzzle.seed, state.randomDrawCount)
        return state.copy(tiles = spawned.first, moveCount = state.moveCount + 1, randomDrawCount = spawned.second)
    }

    override fun isWon(puzzle: NumberMergePuzzle, state: NumberMergeState): Boolean =
        NumberMergeRules.hasWon(state)

    override fun isLost(puzzle: NumberMergePuzzle, state: NumberMergeState): Boolean =
        NumberMergeRules.isLost(state)

    override fun hintAction(puzzle: NumberMergePuzzle, state: NumberMergeState): NumberMergeAction? {
        if (isWon(puzzle, state) || isLost(puzzle, state)) return null
        return NumberMergeRules.shortestWinningFirstAction(state)
    }

    override fun generate(rng: SplitMix64, pack: Pack): NumberMergePuzzle {
        val size = NumberMergeCodec.boardSize(pack)
        val target = NumberMergeCodec.targetTile(pack)
        val mergeLane = rng.nextInt(size)
        val vertical = rng.nextInt(2) == 1
        val startingTiles = List(size) { MutableList(size) { 0 } }
        val highTiles = listOf(target / 2, target / 4, target / 8, target / 8)
        if (vertical) {
            highTiles.forEachIndexed { offset, value -> startingTiles[offset][mergeLane] = value }
        } else {
            highTiles.forEachIndexed { offset, value -> startingTiles[mergeLane][offset] = value }
        }
        repeat(2) {
            val emptyCells = startingTiles.indices.flatMap { row ->
                startingTiles[row].indices
                    .filter { column ->
                        val outsideMergeLane = if (vertical) column != mergeLane else row != mergeLane
                        startingTiles[row][column] == 0 && outsideMergeLane
                    }
                    .map { column -> row to column }
            }
            val cell = emptyCells[rng.nextInt(emptyCells.size)]
            startingTiles[cell.first][cell.second] = if (rng.nextInt(10) == 0) 4 else 2
        }
        return NumberMergePuzzle(
            bankId = "nm-seed-${rng.nextLong()}",
            pack = pack,
            difficulty = "d${pack.ordinal + 1}",
            seed = rng.nextLong(),
            startingTiles = startingTiles.map { it.toList() },
        )
    }

    override fun encodeState(state: NumberMergeState): ByteArray = NumberMergeStateCodec.encode(state)

    override fun decodeState(bytes: ByteArray): NumberMergeState = NumberMergeStateCodec.decode(bytes)

    override fun applyContinue(state: NumberMergeState): NumberMergeState {
        require(isLost(state.puzzle, state)) { "Continue only applies after failure" }
        val removedCells = state.tiles.indices.flatMap { row ->
            state.tiles[row].indices
                .filter { column -> state.tiles[row][column] != 0 }
                .map { column -> row to column }
        }.sortedBy { (row, column) -> state.tiles[row][column] }
            .take(2)
            .toSet()
        require(removedCells.size == 2) { "Continue requires at least two tiles" }
        val updated = state.tiles.mapIndexed { row, values ->
            values.mapIndexed { column, tile -> if ((row to column) in removedCells) 0 else tile }
        }
        return state.copy(tiles = updated, moveCount = 0)
    }
}
