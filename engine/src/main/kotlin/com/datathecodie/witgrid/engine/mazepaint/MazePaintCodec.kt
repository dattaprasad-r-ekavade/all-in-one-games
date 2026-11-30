package com.datathecodie.witgrid.engine.mazepaint

import com.datathecodie.witgrid.engine.core.PlayBankLine

object MazePaintCodec {
    fun decodeLine(line: String): MazePaintPuzzle {
        val bank = PlayBankLine.decode(line)
        val fields = bank.payload.split(';')
        require(fields.size == 3) { "Maze payload must contain dimensions, start and walls" }
        val dimensions = fields[0].split('x')
        require(dimensions.size == 2) { "Maze dimensions must be width x height" }
        val width = dimensions[0].toIntOrNull() ?: throw IllegalArgumentException("Invalid maze width")
        val height = dimensions[1].toIntOrNull() ?: throw IllegalArgumentException("Invalid maze height")
        val startCell = fields[1].toIntOrNull() ?: throw IllegalArgumentException("Invalid start cell")
        val wallCells = if (fields[2].isEmpty()) {
            emptySet()
        } else {
            val parsed = fields[2].split(',').map {
                it.toIntOrNull() ?: throw IllegalArgumentException("Invalid wall cell")
            }
            require(parsed == parsed.sorted()) { "Wall cells must be listed in ascending order" }
            require(parsed.distinct().size == parsed.size) { "Wall cells must not contain duplicates" }
            parsed.toSet()
        }
        val puzzle = MazePaintPuzzle(
            bankId = bank.id,
            pack = bank.pack,
            difficulty = bank.difficulty,
            width = width,
            height = height,
            startCell = startCell,
            wallCells = wallCells,
        )
        require(bank.size == puzzle.openCells.size) { "Bank size must equal the number of open cells" }
        return puzzle
    }

    fun encodePuzzle(puzzle: MazePaintPuzzle): String {
        val payload = buildString {
            append(puzzle.width)
            append('x')
            append(puzzle.height)
            append(';')
            append(puzzle.startCell)
            append(';')
            append(puzzle.wallCells.sorted().joinToString(","))
        }
        return PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.openCells.size,
            payload = payload,
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }
}
