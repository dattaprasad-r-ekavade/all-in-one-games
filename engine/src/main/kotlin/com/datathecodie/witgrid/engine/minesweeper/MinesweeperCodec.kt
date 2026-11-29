package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.PlayBankLine

object MinesweeperCodec {
    fun encodePayload(seed: Long, opening: Cell): String = "$seed,${opening.index}"

    fun decodePayload(payload: String): Pair<Long, Cell> {
        val parts = payload.split(',')
        require(parts.size == 2) { "Payload must be seed,opening" }
        val seed = parts[0].toLongOrNull()
            ?: throw IllegalArgumentException("Invalid deal seed in bank line: ${parts[0]}")
        val openingIndex = parts[1].toIntOrNull()
            ?: throw IllegalArgumentException("Invalid opening cell in bank line: ${parts[1]}")
        require(openingIndex >= 0) { "Opening cell must not be negative" }
        return seed to Cell(openingIndex)
    }

    fun decodeLine(line: String): MinesweeperPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == MinesweeperRules.cellCountFor(bank.pack)) {
            "Pack ${bank.pack} requires size ${MinesweeperRules.cellCountFor(bank.pack)}, not ${bank.size}"
        }
        val (seed, opening) = decodePayload(bank.payload)
        require(opening.index < bank.size) {
            "Opening cell ${opening.index} is outside size ${bank.size}"
        }
        return MinesweeperPuzzle(
            bankId = bank.id,
            pack = bank.pack,
            difficulty = bank.difficulty,
            seed = seed,
            opening = opening,
        )
    }

    fun encodePuzzle(puzzle: MinesweeperPuzzle): String =
        PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.cellCount,
            payload = encodePayload(puzzle.seed, puzzle.opening),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
}
