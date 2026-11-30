package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.PlayBankLine

object HangmanCodec {
    fun decodeLine(line: String): HangmanPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == bank.payload.length) { "Bank size must match the word length" }
        return HangmanPuzzle(bank.id, bank.pack, bank.difficulty, bank.payload)
    }

    fun encodePuzzle(puzzle: HangmanPuzzle): String =
        PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.word.length,
            payload = puzzle.word,
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
}
