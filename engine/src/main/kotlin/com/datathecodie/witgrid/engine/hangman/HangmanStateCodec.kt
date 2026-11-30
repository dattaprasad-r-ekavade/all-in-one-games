package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object HangmanStateCodec {
    private const val MAGIC = 0x57484D53 // "WHMS"

    fun encode(state: HangmanState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(HangmanCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.guessedLetters.size)
            state.guessedLetters.sorted().forEach { letter -> output.writeChar(letter.code) }
        }

    fun decode(bytes: ByteArray): HangmanState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val puzzle = HangmanCodec.decodeLine(input.readUTF())
            val count = input.readInt()
            require(count in 0..26) { "Invalid number of guessed letters" }
            val guesses = LinkedHashSet<Char>(count)
            repeat(count) {
                val letter = input.readChar()
                require(letter in 'A'..'Z') { "Invalid guessed letter in save" }
                require(guesses.add(letter)) { "Save contains a repeated guessed letter" }
            }
            HangmanState(puzzle, guesses)
        }
}
