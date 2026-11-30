package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Generates deterministic, no-guess Minesweeper deals partitioned by pack geometry and deduction tier.
 *
 * Easy uses 8x8 with 10 mines and caps required deductions at [DeductionTier.SUBSET]; Medium, Hard,
 * and Expert scale board dimensions and mine counts, enforce larger initial hidden safe regions,
 * and require at least [DeductionTier.SUBSET] deductions while allowing [DeductionTier.CSP].
 */
object MinesweeperGenerator {
    private const val MAX_ATTEMPTS = 5_000
    private const val ID_HEX_WIDTH = 16

    data class PackConfig(
        val rows: Int,
        val columns: Int,
        val mineCount: Int,
        val difficulty: String,
        val maxTier: DeductionTier,
        val minHardestTier: DeductionTier,
        val minInitialHiddenSafe: Int,
    ) {
        init {
            require(rows >= 3 && columns >= 3) { "Board must leave room for an interior 3x3 opening" }
            require(mineCount in 1..(rows * columns - 9)) { "Invalid mine count: $mineCount" }
            require(difficulty.isNotBlank() && difficulty.none { it == '|' || it == '\n' || it == '\r' }) {
                "Invalid difficulty: $difficulty"
            }
            require(minHardestTier.ordinal <= maxTier.ordinal) {
                "Minimum tier $minHardestTier exceeds maximum tier $maxTier"
            }
            require(minInitialHiddenSafe >= 1) { "Must require at least one hidden safe cell" }
        }
    }

    /** Returns the pack dimensions, mine count, difficulty label, and deduction bounds for [pack]. */
    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(
            rows = 8,
            columns = 8,
            mineCount = 10,
            difficulty = "d1",
            maxTier = DeductionTier.SUBSET,
            minHardestTier = DeductionTier.SINGLE_CLUE,
            minInitialHiddenSafe = 10,
        )
        Pack.MEDIUM -> PackConfig(
            rows = 12,
            columns = 12,
            mineCount = 25,
            difficulty = "d2",
            maxTier = DeductionTier.CSP,
            minHardestTier = DeductionTier.SUBSET,
            minInitialHiddenSafe = 30,
        )
        Pack.HARD -> PackConfig(
            rows = 16,
            columns = 16,
            mineCount = 45,
            difficulty = "d3",
            maxTier = DeductionTier.CSP,
            minHardestTier = DeductionTier.SUBSET,
            minInitialHiddenSafe = 60,
        )
        Pack.EXPERT -> PackConfig(
            rows = 16,
            columns = 24,
            mineCount = 80,
            difficulty = "d4",
            maxTier = DeductionTier.CSP,
            minHardestTier = DeductionTier.SUBSET,
            minInitialHiddenSafe = 100,
        )
    }

    /**
     * Generates one deterministic no-guess Minesweeper puzzle in [pack] from [rng].
     * Retries internally until a layout meets pack bounds and solves without guessing.
     */
    fun generate(rng: SplitMix64, pack: Pack): MinesweeperPuzzle =
        generate(rng, pack, MAX_ATTEMPTS)

    internal fun generate(rng: SplitMix64, pack: Pack, maxAttempts: Int): MinesweeperPuzzle {
        require(maxAttempts >= 0) { "Max attempts must not be negative: $maxAttempts" }
        val config = configFor(pack)
        val expectedBoard = MinesweeperRules.boardFor(pack)
        require(config.rows == expectedBoard.rows && config.columns == expectedBoard.columns) {
            "Pack $pack config board ${config.rows}x${config.columns} does not match rules"
        }
        require(config.mineCount == MinesweeperRules.mineCountFor(pack)) {
            "Pack $pack config mine count ${config.mineCount} does not match rules"
        }

        repeat(maxAttempts) {
            val candidateSeed = rng.nextLong()
            val openRow = 1 + rng.nextInt(config.rows - 2)
            val openCol = 1 + rng.nextInt(config.columns - 2)
            val opening = expectedBoard.cell(openRow, openCol)
            val candidate = MinesweeperPuzzle(
                bankId = "MI-${pack.name}-pending",
                pack = pack,
                difficulty = config.difficulty,
                seed = candidateSeed,
                opening = opening,
            )
            if (isInPack(candidate)) {
                val hex = rng.nextLong().toULong().toString(16).padStart(ID_HEX_WIDTH, '0')
                return candidate.copy(bankId = "MI-${pack.name}-$hex")
            }
        }

        throw IllegalStateException(
            "Failed to generate a valid Minesweeper puzzle for pack $pack after $maxAttempts attempts",
        )
    }

    /** True when the opening leaves enough safe cells and the hardest deduction is in the pack's band. */
    fun isInPack(puzzle: MinesweeperPuzzle): Boolean {
        val config = configFor(puzzle.pack)
        val initialState = MinesweeperRules.deal(puzzle)
        if (MinesweeperRules.isWon(initialState) || MinesweeperRules.isLost(initialState)) return false
        if (countHiddenSafe(initialState) < config.minInitialHiddenSafe) return false
        val hardest = MinesweeperSolver.solveFromState(initialState, config.maxTier)?.hardestTier ?: return false
        return hardest.ordinal >= config.minHardestTier.ordinal
    }

    private fun countHiddenSafe(state: MinesweeperState): Int {
        var count = 0
        for (index in 0 until state.puzzle.cellCount) {
            if (!state.mines[index] && !state.revealed[index]) {
                count++
            }
        }
        return count
    }
}
