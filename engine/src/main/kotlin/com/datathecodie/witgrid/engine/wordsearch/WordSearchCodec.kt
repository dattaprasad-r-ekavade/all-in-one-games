package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.PlayBankLine

object WordSearchCodec {
    fun decodeLine(line: String): WordSearchPuzzle {
        val bank = PlayBankLine.decode(line)
        val fields = bank.payload.split(';')
        require(fields.size == 3) { "Word Search payload must contain rows, words and directions" }
        val rows = fields[0].split('/')
        val words = fields[1].split(',')
        val directions = fields[2].split(',').map { name ->
            WordSearchDirection.entries.firstOrNull { it.name == name }
                ?: throw IllegalArgumentException("Unknown word direction: $name")
        }.toSet()
        val puzzle = WordSearchPuzzle(bank.id, bank.pack, bank.difficulty, rows, words, directions)
        require(bank.size == puzzle.cellCount) { "Bank size must equal the number of grid cells" }
        return puzzle
    }

    fun encodePuzzle(puzzle: WordSearchPuzzle): String {
        val payload = buildString {
            append(puzzle.rows.joinToString("/"))
            append(';')
            append(puzzle.words.joinToString(","))
            append(';')
            append(puzzle.allowedDirections.sortedBy { it.ordinal }.joinToString(",") { it.name })
        }
        return PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.cellCount,
            payload = payload,
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }
}
