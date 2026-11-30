package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell

/** Deduction strength required to prove safe cells or mines on a Minesweeper board. */
enum class DeductionTier {
    SINGLE_CLUE,
    SUBSET,
    CSP,
}

/** One logical deduction produced from visible clues. */
data class DeductionStep(
    val cell: Cell,
    val isMine: Boolean,
    val tier: DeductionTier,
)

/** Visible-clue deductions reached without guessing. */
data class DeductionResult(
    val safeCells: List<Cell>,
    val mineCells: List<Cell>,
    val hardestTier: DeductionTier?,
    val steps: List<DeductionStep>,
)

/** Full no-guess solution trace from deal (or an arbitrary safe state) to win. */
data class MinesweeperSolveResult(
    val actions: List<MinesweeperAction>,
    val stepCount: Int,
    val hardestTier: DeductionTier?,
)

internal const val STATUS_UNKNOWN = 0
internal const val STATUS_REVEALED = 1
internal const val STATUS_SAFE_DEDUCED = 2
internal const val STATUS_MINE_DEDUCED = 3

internal data class FrontierSearchLimits(
    val maxExactComponentVars: Int,
    val lowSeaExactThreshold: Int,
    val maxComponentEnumNodes: Int,
    val probeNodeBudget: Int,
    val localClusterMaxVars: Int,
    val localClusterNodeBudget: Int,
)

internal class MutableConstraint(
    var vars: IntArray,
    var rem: Int,
)

internal class LocalConstraint(
    val vars: IntArray,
    val rem: Int,
)

internal class FrontierComponent(
    val boardCells: IntArray,
    val constraints: Array<LocalConstraint>,
    val varConstraints: Array<IntArray>,
)

internal class ExactComponentResult(
    val validCounts: BooleanArray,
    val anySafeForCount: Array<BooleanArray>,
    val anyMineForCount: Array<BooleanArray>,
    val truncated: Boolean,
)

internal class ComponentSolveData(
    val exact: ExactComponentResult?,
    val forcedSafe: List<Int>,
    val forcedMine: List<Int>,
)

internal enum class ProbeOutcome {
    FOUND,
    UNSAT,
    TRUNCATED,
}

/** Tracks per-cell deduction status and records proven safe/mine steps in order. */
internal class DeductionWorkspace(
    val cellCount: Int,
    val mineCount: Int,
    revealed: BooleanArray,
) {
    val status = IntArray(cellCount)
    var unknownCount = 0
    var deducedMineCount = 0
    val safeCells = ArrayList<Cell>()
    val mineCells = ArrayList<Cell>()
    val steps = ArrayList<DeductionStep>()
    var hardestTier: DeductionTier? = null

    init {
        for (i in 0 until cellCount) {
            if (revealed[i]) {
                status[i] = STATUS_REVEALED
            } else {
                status[i] = STATUS_UNKNOWN
                unknownCount++
            }
        }
    }

    val remainingGlobalMines: Int get() = mineCount - deducedMineCount

    fun markSafe(cellIndex: Int, tier: DeductionTier): Boolean = when (status[cellIndex]) {
        STATUS_UNKNOWN -> {
            status[cellIndex] = STATUS_SAFE_DEDUCED
            unknownCount--
            val cell = Cell(cellIndex)
            safeCells.add(cell)
            steps.add(DeductionStep(cell, isMine = false, tier = tier))
            recordHardest(tier)
            true
        }
        STATUS_SAFE_DEDUCED, STATUS_REVEALED -> true
        else -> false
    }

    fun markMine(cellIndex: Int, tier: DeductionTier): Boolean = when (status[cellIndex]) {
        STATUS_UNKNOWN -> {
            status[cellIndex] = STATUS_MINE_DEDUCED
            unknownCount--
            deducedMineCount++
            val cell = Cell(cellIndex)
            mineCells.add(cell)
            steps.add(DeductionStep(cell, isMine = true, tier = tier))
            recordHardest(tier)
            true
        }
        STATUS_MINE_DEDUCED -> true
        else -> false
    }

    fun toResult(): DeductionResult = DeductionResult(
        safeCells = safeCells.toList(),
        mineCells = mineCells.toList(),
        hardestTier = hardestTier,
        steps = steps.toList(),
    )

    private fun recordHardest(tier: DeductionTier) {
        if (hardestTier == null || tier.ordinal > hardestTier!!.ordinal) {
            hardestTier = tier
        }
    }
}
