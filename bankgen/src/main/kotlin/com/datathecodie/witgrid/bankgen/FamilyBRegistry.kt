package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.arrows.ArrowsEngine
import com.datathecodie.witgrid.engine.arrows.ArrowsGenerator
import com.datathecodie.witgrid.engine.arrows.ArrowsRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeGenerator
import com.datathecodie.witgrid.engine.coloursort.ColourSortEngine
import com.datathecodie.witgrid.engine.coloursort.ColourSortGenerator
import com.datathecodie.witgrid.engine.coloursort.ColourSortSolver
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.FreeCellDeal
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellSolver
import com.datathecodie.witgrid.engine.hangman.HangmanGenerator
import com.datathecodie.witgrid.engine.klondike.KlondikeDeal
import com.datathecodie.witgrid.engine.klondike.KlondikeEngine
import com.datathecodie.witgrid.engine.klondike.KlondikeGenerator
import com.datathecodie.witgrid.engine.klondike.KlondikeSolver
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintGenerator
import com.datathecodie.witgrid.engine.mazepaint.MazePaintSolver
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryGenerator
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperEngine
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperGenerator
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperSolver
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsEngine
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsGenerator
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsSolver
import com.datathecodie.witgrid.engine.sliding.SlidingEngine
import com.datathecodie.witgrid.engine.sliding.SlidingGenerator
import com.datathecodie.witgrid.engine.sliding.SlidingRules
import com.datathecodie.witgrid.engine.spider.SpiderDeal
import com.datathecodie.witgrid.engine.spider.SpiderEngine
import com.datathecodie.witgrid.engine.spider.SpiderGenerator
import com.datathecodie.witgrid.engine.spider.SpiderSolver
import com.datathecodie.witgrid.engine.wordsearch.WordSearchGenerator
import com.datathecodie.witgrid.engine.yatzy.YatzyCodec
import com.datathecodie.witgrid.engine.yatzy.YatzyEngine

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
        NutsBoltsEngine,
        { NutsBoltsGenerator.configFor(it.pack).difficulty },
    ) { NutsBoltsSolver.isWinnable(it.initialBolts, NutsBoltsRules.capacityFor(it.pack)) },
    PlayEngineValidator(
        MinesweeperEngine,
        { MinesweeperGenerator.configFor(it.pack).difficulty },
    ) { MinesweeperSolver.isSolvable(it) },
    PlayEngineValidator(
        WordSearchBankEngine,
        { WordSearchGenerator.configFor(it.pack).difficulty },
        WordSearchBankEngine::canWin,
    ),
    PlayEngineValidator(
        FreeCellEngine,
        { puzzle ->
            when (puzzle.pack) {
                Pack.EASY -> "d1"
                Pack.MEDIUM -> "d2"
                Pack.HARD -> "d3"
                Pack.EXPERT -> "d4"
            }
        },
    ) { puzzle -> FreeCellSolver.solve(FreeCellDeal.deal(puzzle)) != null },
    PlayEngineValidator(
        SpiderEngine,
        { SpiderGenerator.configFor(it.pack).difficulty },
    ) { puzzle ->
        SpiderSolver.solveVerdict(SpiderDeal.deal(puzzle)) is SpiderSolver.SolveVerdict.Win
    },
    PlayEngineValidator(
        MemoryEngine,
        { MemoryGenerator.configFor(it.pack).difficulty },
    ) { memoryDealIsProvenWin(it) },
    PlayEngineValidator(
        BlockEscapeEngine,
        { BlockEscapeGenerator.configFor(it.pack).difficulty },
    ) { blockEscapeCanWin(it) },
    PlayEngineValidator(
        YatzyEngine,
        { YatzyCodec.difficultyFor(it.pack) },
    ) { YatzyEngine.isWinnable(it) },
    PlayEngineValidator(
        HangmanBankEngine,
        { HangmanGenerator.configFor(it.pack).difficulty },
        HangmanBankEngine::canWin,
    ),
    PlayEngineValidator(
        MazePaintEngine,
        { MazePaintGenerator.configFor(it.pack).difficulty },
    ) { MazePaintSolver.solve(it, MazePaintEngine.initialState(it)) != null },
    PlayEngineValidator(
        NumberMergeEngine,
        { "d${it.pack.ordinal + 1}" },
    ) { NumberMergeEngine.isWinnable(it) },
    // Parity is an exact proof for a sliding board.
    PlayEngineValidator(
        SlidingEngine,
        { SlidingGenerator.configFor(it.pack).difficulty },
    ) { SlidingRules.isSolvable(it.size, it.initialTiles) },
)

/**
 * Production registry of Family B bank validators.
 * Mutable hook so unit tests can substitute fake validators and restore [defaultFamilyBValidators].
 */
internal var familyBRegistry: () -> List<PlayBankValidator<*>> = { defaultFamilyBValidators }

internal fun discoverFamilyBBankGames(): List<BankGame> =
    familyBRegistry().map { PlayEngineBankGame(it) }
