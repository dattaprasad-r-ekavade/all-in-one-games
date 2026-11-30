package com.datathecodie.witgrid.engine.hangman.spec

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Plan 17.5 and 7.3: Secret Word levels come from a word band chosen by pack, and the same
 * seed and pack must give the same level on every machine.
 */
class SecretWordPackSpecTest {
    private val engine = secretWordEngine

    @Test
    fun sameSeedAndPackGiveTheSameAnswer() {
        // Two generator runs from SplitMix64(seed) with the same pack must produce the same
        // answer string. Checked for five seeds in every pack.
        for (pack in Pack.values()) {
            for (seed in 1L..5L) {
                val first = secretWordAnswer(engine.generate(SplitMix64(seed), pack))
                val second = secretWordAnswer(engine.generate(SplitMix64(seed), pack))
                assertEquals(first, second, "seed $seed pack $pack")
            }
        }
    }

    @Test
    fun answersUseOnlyLowercaseLettersAndStayInThePackBand() {
        // For seeds 1 through 50 in each pack: every letter is a to z (playable words are
        // lowercase ASCII, see WordLists), and the length sits inside the pack's band from
        // secretWordPackLengths. Placeholder band; see the fixtures file.
        for (pack in Pack.values()) {
            val band = secretWordPackLengths(pack)
            for (seed in 1L..50L) {
                val answer = secretWordAnswer(engine.generate(SplitMix64(seed), pack))
                assertTrue(answer.all { it in 'a'..'z' }, "seed $seed pack $pack answer '$answer'")
                assertTrue(answer.length in band, "seed $seed pack $pack answer '$answer' length ${answer.length}")
            }
        }
    }
}
