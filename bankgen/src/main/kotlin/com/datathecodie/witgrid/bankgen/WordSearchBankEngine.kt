package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.words.WordLists
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchGenerator
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import java.nio.file.Files

/** Word Search with the themed word lists of the word asset. */
internal object WordSearchBankEngine : PlayEngine<WordSearchPuzzle, WordSearchState, Select> by WordSearchEngine {
    private val wordLists by lazy {
        val asset = defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")
        check(Files.isRegularFile(asset)) { "Missing Word Search word asset: $asset" }
        WordLists.read(Files.newInputStream(asset))
    }
    private val themes by lazy {
        wordLists.themes.values.toList().also {
            check(it.isNotEmpty()) { "Word Search word asset contains no themes" }
        }
    }
    private val playableWords by lazy { wordLists.playableByLength.values.flatten().toSet() }
    private val forbiddenWords by lazy {
        (WordCuration.readCuration("block-list.txt") + WordCuration.readCuration("block-stems.txt")).toSet()
    }

    override fun generate(rng: SplitMix64, pack: Pack): WordSearchPuzzle {
        val theme = themes[rng.nextInt(themes.size)]
        return WordSearchEngine.generate(rng, pack, theme, forbiddenWords)
    }

    fun canWin(puzzle: WordSearchPuzzle): Boolean {
        if (puzzle.words.any { it.lowercase() !in playableWords }) return false
        if (!WordSearchGenerator.isInPack(puzzle, forbiddenWords)) return false

        var state = initialState(puzzle)
        // A successful selection finds exactly one word.
        repeat(puzzle.words.size) {
            val selection = hintAction(puzzle, state) ?: return false
            state = applyAction(state, selection)
        }
        return isWon(puzzle, state)
    }
}
