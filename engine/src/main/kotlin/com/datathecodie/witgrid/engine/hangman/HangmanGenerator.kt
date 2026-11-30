package com.datathecodie.witgrid.engine.hangman

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Pack bands and reproducible selection from the offline playable word asset. */
object HangmanGenerator {
    data class PackConfig(val minimumLength: Int, val maximumLength: Int, val difficulty: String)

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(3, 4, "d1")
        Pack.MEDIUM -> PackConfig(5, 6, "d2")
        Pack.HARD -> PackConfig(7, 8, "d3")
        Pack.EXPERT -> PackConfig(9, 12, "d4")
    }

    /** Selects a word from [playableWords], using only the supplied deterministic random stream. */
    fun generate(rng: SplitMix64, pack: Pack, playableWords: List<String>): HangmanPuzzle {
        val config = configFor(pack)
        val candidates = playableWords.asSequence()
            .filter { it.length in config.minimumLength..config.maximumLength }
            .onEach { word ->
                require(word.isNotEmpty() && word.all { it in 'a'..'z' }) {
                    "Playable words must use lowercase English letters"
                }
            }
            .distinct()
            .sorted()
            .toList()
        require(candidates.isNotEmpty()) { "No playable words for ${pack.name} pack" }

        val seed = rng.nextLong()
        val word = candidates[rng.nextInt(candidates.size)].uppercase()
        val id = "HM-${pack.name}-${seed.toULong().toString(16).padStart(16, '0')}"
        return HangmanPuzzle(id, pack, config.difficulty, word)
    }
}
