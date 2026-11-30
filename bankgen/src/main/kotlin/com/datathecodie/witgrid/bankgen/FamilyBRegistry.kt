package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.arrows.ArrowsEngine
import com.datathecodie.witgrid.engine.arrows.ArrowsGenerator
import com.datathecodie.witgrid.engine.arrows.ArrowsRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeGenerator
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeRules
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeSolver
import com.datathecodie.witgrid.engine.coloursort.ColourSortEngine
import com.datathecodie.witgrid.engine.coloursort.ColourSortGenerator
import com.datathecodie.witgrid.engine.coloursort.ColourSortSolver
import com.datathecodie.witgrid.engine.klondike.KlondikeDeal
import com.datathecodie.witgrid.engine.klondike.KlondikeEngine
import com.datathecodie.witgrid.engine.klondike.KlondikeGenerator
import com.datathecodie.witgrid.engine.klondike.KlondikeSolver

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
        BlockEscapeEngine,
        { BlockEscapeGenerator.configFor(it.pack).difficulty },
    ) { blockEscapeCanWin(it) },
)

/**
 * Proves a win by replaying the solver's shortest path from the fresh deal.
 * Null is not proof: the search either returns a path or reports that it found none.
 * An empty path is the already-escaped state, which is not a fresh-deal win.
 */
private fun blockEscapeCanWin(puzzle: BlockEscapePuzzle): Boolean {
    val start = BlockEscapeEngine.initialState(puzzle)
    val path = BlockEscapeSolver.shortestSolution(start) ?: return false
    if (path.isEmpty()) return false
    var state = start
    for (action in path) {
        if (!BlockEscapeRules.isLegalMove(state, action)) return false
        state = BlockEscapeEngine.applyAction(state, action)
    }
    return BlockEscapeEngine.isWon(puzzle, state)
}

/**
 * Production registry of Family B bank validators.
 * Mutable hook so unit tests can substitute fake validators and restore [defaultFamilyBValidators].
 */
internal var familyBRegistry: () -> List<PlayBankValidator<*>> = { defaultFamilyBValidators }

internal fun discoverFamilyBBankGames(): List<BankGame> =
    familyBRegistry().map { PlayEngineBankGame(it) }