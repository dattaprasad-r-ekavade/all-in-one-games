package com.datathecodie.witgrid.engine.numbermerge

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import java.util.ArrayDeque

internal object NumberMergeRules {
    fun boardSize(pack: Pack): Int = if (pack == Pack.EASY) 5 else 4

    fun targetTile(pack: Pack): Int = when (pack) {
        Pack.EASY -> 256
        Pack.MEDIUM -> 512
        Pack.HARD -> 1024
        Pack.EXPERT -> 4096
    }

    fun validateBoard(tiles: List<List<Int>>, size: Int) {
        require(tiles.size == size && tiles.all { it.size == size }) { "Board dimensions do not match the pack" }
        require(tiles.flatten().all { it == 0 || it in 2..4096 && it.countOneBits() == 1 }) {
            "Tiles must be zero or a supported power of two"
        }
    }

    fun swipe(tiles: List<List<Int>>, action: NumberMergeAction): List<List<Int>> {
        val size = tiles.size
        val result = List(size) { MutableList(size) { 0 } }
        for (line in 0 until size) {
            val coordinates = when (action) {
                NumberMergeAction.LEFT -> (0 until size).map { column -> line to column }
                NumberMergeAction.RIGHT -> (size - 1 downTo 0).map { column -> line to column }
                NumberMergeAction.UP -> (0 until size).map { row -> row to line }
                NumberMergeAction.DOWN -> (size - 1 downTo 0).map { row -> row to line }
            }
            val values = coordinates.map { (row, column) -> tiles[row][column] }.filter { it != 0 }
            val merged = ArrayList<Int>(size)
            var index = 0
            while (index < values.size) {
                if (index + 1 < values.size && values[index] == values[index + 1]) {
                    merged += values[index] * 2
                    index += 2
                } else {
                    merged += values[index]
                    index++
                }
            }
            coordinates.forEachIndexed { offset, (row, column) ->
                result[row][column] = merged.getOrElse(offset) { 0 }
            }
        }
        return result.map { it.toList() }
    }

    fun hasMove(tiles: List<List<Int>>): Boolean {
        if (tiles.any { row -> row.any { it == 0 } }) return true
        for (row in tiles.indices) {
            for (column in tiles.indices) {
                val value = tiles[row][column]
                if (row + 1 < tiles.size && tiles[row + 1][column] == value) return true
                if (column + 1 < tiles.size && tiles[row][column + 1] == value) return true
            }
        }
        return false
    }

    fun spawn(
        tiles: List<List<Int>>,
        seed: Long,
        randomDrawCount: Int,
    ): Pair<List<List<Int>>, Int> {
        val emptyCells = tiles.indices.flatMap { row ->
            tiles[row].indices.filter { column -> tiles[row][column] == 0 }.map { column -> row to column }
        }
        if (emptyCells.isEmpty()) return tiles to randomDrawCount

        val random = SplitMix64(seed)
        repeat(randomDrawCount) { random.nextLong() }
        val locationSample = random.nextLong().toULong()
        val valueSample = random.nextLong().toULong()
        val location = emptyCells[(locationSample % emptyCells.size.toULong()).toInt()]
        val spawnedValue = if (valueSample % 10uL == 0uL) 4 else 2
        val updated = tiles.map { it.toMutableList() }
        updated[location.first][location.second] = spawnedValue
        return updated.map { it.toList() } to (randomDrawCount + 2)
    }

    fun hasWon(state: NumberMergeState): Boolean = state.tiles.flatten().any { it >= targetTile(state.puzzle.pack) }

    fun isLost(state: NumberMergeState): Boolean = state.moveCount > 0 && !hasWon(state) && !hasMove(state.tiles)

    fun shortestWinningFirstAction(state: NumberMergeState): NumberMergeAction? {
        data class SearchNode(val state: NumberMergeState, val firstAction: NumberMergeAction?, val depth: Int)

        val pending = ArrayDeque<SearchNode>()
        val visited = HashSet<Pair<List<List<Int>>, Int>>()
        pending.addLast(SearchNode(state, null, 0))
        visited += state.tiles to state.randomDrawCount
        val maximumDepth = 12
        while (pending.isNotEmpty()) {
            val node = pending.removeFirst()
            if (node.depth == maximumDepth) continue
            for (action in NumberMergeAction.values()) {
                val shifted = swipe(node.state.tiles, action)
                if (shifted == node.state.tiles) continue
                val spawned = spawn(shifted, node.state.puzzle.seed, node.state.randomDrawCount)
                val next = node.state.copy(
                    tiles = spawned.first,
                    moveCount = node.state.moveCount + 1,
                    randomDrawCount = spawned.second,
                )
                val firstAction = node.firstAction ?: action
                if (hasWon(next)) return firstAction
                if (isLost(next)) continue
                val key = next.tiles to next.randomDrawCount
                if (visited.add(key)) pending.addLast(SearchNode(next, firstAction, node.depth + 1))
            }
        }
        return null
    }
}
