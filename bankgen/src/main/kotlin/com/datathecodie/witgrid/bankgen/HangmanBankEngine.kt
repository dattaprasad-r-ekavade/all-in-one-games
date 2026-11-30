package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanGenerator
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.engine.words.WordLists
import java.nio.file.Files

/** Secret Word with the playable words of the word asset. */
internal object HangmanBankEngine : PlayEngine<HangmanPuzzle, HangmanState, HangmanAction> by HangmanEngine {
    private val playableByLength by lazy {
        val asset = defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")
        check(Files.isRegularFile(asset)) { "Missing Secret Word playable word asset: $asset" }
        WordLists.read(Files.newInputStream(asset)).playableByLength
    }
    private val playableWords by lazy { playableByLength.values.flatten() }

    override fun generate(rng: SplitMix64, pack: Pack): HangmanPuzzle =
        HangmanEngine.generate(rng, pack, playableWords)

    fun canWin(puzzle: HangmanPuzzle): Boolean {
        val config = HangmanGenerator.configFor(puzzle.pack)
        val word = puzzle.word.lowercase()
        if (word.length !in config.minimumLength..config.maximumLength) return false
        if (playableByLength.getValue(word.length).binarySearch(word) < 0) return false

        var state = initialState(puzzle)
        // One correct guess reveals every occurrence of that letter.
        repeat(puzzle.word.toSet().size) {
            val guess = hintAction(puzzle, state) ?: return false
            state = applyAction(state, guess)
        }
        return isWon(puzzle, state) && !isLost(puzzle, state)
    }
}
