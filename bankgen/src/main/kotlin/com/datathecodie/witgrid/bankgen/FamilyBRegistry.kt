package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.arrows.ArrowsEngine
import com.datathecodie.witgrid.engine.arrows.ArrowsGenerator
import com.datathecodie.witgrid.engine.arrows.ArrowsRules
import com.datathecodie.witgrid.engine.coloursort.ColourSortEngine
import com.datathecodie.witgrid.engine.coloursort.ColourSortGenerator
import com.datathecodie.witgrid.engine.coloursort.ColourSortSolver
import com.datathecodie.witgrid.engine.klondike.KlondikeDeal
import com.datathecodie.witgrid.engine.klondike.KlondikeEngine
import com.datathecodie.witgrid.engine.klondike.KlondikeGenerator
import com.datathecodie.witgrid.engine.klondike.KlondikeSolver
import com.datathecodie.witgrid.engine.memory.MemoryEngine
import com.datathecodie.witgrid.engine.memory.MemoryGenerator
import com.datathecodie.witgrid.engine.memory.MemoryPuzzle
import com.datathecodie.witgrid.engine.memory.MemorySolver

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
        MemoryEngine,
        { MemoryGenerator.configFor(it.pack).difficulty },
    ) { memoryDealIsProvenWin(it) },
)

/**
 * Plays [MemorySolver.hintAction] from the fresh deal.
 * A hint line that ends, loses, or hits the step cap without a win is not a proof.
 * Perfect play flips each card once, so the cap is one step per cell.
 */
private fun memoryDealIsProvenWin(puzzle: MemoryPuzzle): Boolean {
    var state = MemoryEngine.initialState(puzzle)
    val stepLimit = puzzle.cellCount
    var steps = 0
    while (!MemoryEngine.isWon(puzzle, state)) {
        if (steps >= stepLimit || MemoryEngine.isLost(puzzle, state)) {
            return false
        }
        val hint = MemorySolver.hintAction(puzzle, state) ?: return false
        state = MemoryEngine.applyAction(state, hint)
        steps++
    }
    return true
}

/**
 * Production registry of Family B bank validators.
 * Mutable hook so unit tests can substitute fake validators and restore [defaultFamilyBValidators].
 */
internal var familyBRegistry: () -> List<PlayBankValidator<*>> = { defaultFamilyBValidators }

internal fun discoverFamilyBBankGames(): List<BankGame> =
    familyBRegistry().map { PlayEngineBankGame(it) }