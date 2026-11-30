package com.datathecodie.witgrid.engine.sliding

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine

object SlidingCodec {
    fun encodePayload(tiles: List<Int>, size: Int): String {
        SlidingRules.validateTiles(size, tiles)
        require(SlidingRules.isSolvable(size, tiles)) { "Tile permutation is not solvable" }
        return tiles.joinToString(",")
    }

    fun decodePayload(payload: String, size: Int): List<Int> {
        require(payload.isNotEmpty()) { "Tile payload must not be empty" }
        val tiles = payload.split(',').map { token ->
            require(token.isNotEmpty() && token.all { it.isDigit() }) { "Invalid tile value: $token" }
            requireNotNull(token.toIntOrNull()) { "Invalid tile value: $token" }
        }
        SlidingRules.validateTiles(size, tiles)
        require(SlidingRules.isSolvable(size, tiles)) { "Tile permutation is not solvable" }
        require(encodePayload(tiles, size) == payload) { "Tile payload is not canonical" }
        return tiles
    }

    fun decodeLine(line: String): SlidingPuzzle {
        val bank = PlayBankLine.decode(line)
        val expectedSize = SlidingRules.expectedSize(bank.pack)
        require(bank.size == expectedSize) { "Pack ${bank.pack} requires a $expectedSize by $expectedSize board" }
        return SlidingPuzzle(
            bankId = bank.id,
            pack = bank.pack,
            difficulty = bank.difficulty,
            size = bank.size,
            initialTiles = decodePayload(bank.payload, bank.size),
        )
    }

    fun encodePuzzle(puzzle: SlidingPuzzle): String {
        val expectedSize = SlidingRules.expectedSize(puzzle.pack)
        require(puzzle.size == expectedSize) { "Pack ${puzzle.pack} requires a $expectedSize by $expectedSize board" }
        return PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.size,
            payload = encodePayload(puzzle.initialTiles, puzzle.size),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }
}
