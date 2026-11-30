package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.arrows.ArrowsEngine
import com.datathecodie.witgrid.engine.arrows.ArrowsGenerator
import com.datathecodie.witgrid.engine.arrows.ArrowsRules
import com.datathecodie.witgrid.engine.coloursort.ColourSortEngine
import com.datathecodie.witgrid.engine.coloursort.ColourSortGenerator
import com.datathecodie.witgrid.engine.coloursort.ColourSortSolver
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayEngine
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.hangman.HangmanEngine
import com.datathecodie.witgrid.engine.hangman.HangmanGenerator
import com.datathecodie.witgrid.engine.hangman.HangmanPuzzle
import com.datathecodie.witgrid.engine.hangman.HangmanState
import com.datathecodie.witgrid.engine.klondike.KlondikeDeal
import com.datathecodie.witgrid.engine.klondike.KlondikeEngine
import com.datathecodie.witgrid.engine.klondike.KlondikeGenerator
import com.datathecodie.witgrid.engine.klondike.KlondikeSolver
import com.datathecodie.witgrid.engine.words.WordLists
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchGenerator
import com.datathecodie.witgrid.engine.wordsearch.WordSearchPuzzle
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import java.nio.file.Files

internal val defaultFamilyBValidators: List<PlayBankValidator<*>> = listOf(
    PlayEngineValidator(
        ArrowsEngine,
        { ArrowsGenerator.configFor(it.pack).difficulty },
    ) { ArrowsRules.isClearable(it.size, it.initialArrows) },
    PlayEngineValidator(
        ColourSortEngine,
        { ColourSortGenerator.configFor(it.pack).difficulty },
    ) { ColourSortSolver.isWinnable(it.initialTubes) },
    PlayEngineValidator(
        KlondikeEngine,
        { KlondikeGenerator.configFor(it.pack).difficulty },
    ) { KlondikeSolver.isWinnable(KlondikeDeal.deal(it)) },
    PlayEngineValidator(
        WordSearchBankEngine,
        { WordSearchGenerator.configFor(it.pack).difficulty },
        WordSearchBankEngine::canWin,
    ),
    PlayEngineValidator(
        HangmanBankEngine,
        { HangmanGenerator.configFor(it.pack).difficulty },
        HangmanBankEngine::canWin,
    ),
)

/**
 * Production registry of Family B bank validators.
 * Mutable hook so unit tests can substitute fake validators and restore [defaultFamilyBValidators].
 */
internal var familyBRegistry: () -> List<PlayBankValidator<*>> = { defaultFamilyBValidators }

internal fun discoverFamilyBBankGames(): List<BankGame> =
    familyBRegistry().map { PlayEngineBankGame(it) }

private object WordSearchBankEngine : PlayEngine<WordSearchPuzzle, WordSearchState, Select> by WordSearchEngine {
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

        var state = initialState(puzzle)
        // A successful selection finds exactly one word.
        repeat(puzzle.words.size) {
            val selection = hintAction(puzzle, state) ?: return false
            state = applyAction(state, selection)
        }
        return isWon(puzzle, state)
    }
}

private object HangmanBankEngine : PlayEngine<HangmanPuzzle, HangmanState, HangmanAction> by HangmanEngine {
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
