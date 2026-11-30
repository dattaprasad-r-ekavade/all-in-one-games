package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.SplitMix64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MinesweeperSolverSoundnessTest {
    @Test
    fun deduceVisibleAtEachTierMatchesExhaustiveLayoutEnumeration() {
        val board = MinesweeperBoard(4, 4)
        val cellCount = board.cellCount

        // Counts claims, so a solver that deduces nothing cannot pass.
        val deducedCells = linkedMapOf<String, Int>()

        for (seed in 1L..200L) {
            val rng = SplitMix64(seed)
            val mineCount = 2 + rng.nextInt(4)
            val order = IntArray(cellCount) { it }
            for (index in order.lastIndex downTo 1) {
                val other = rng.nextInt(index + 1)
                val temp = order[index]
                order[index] = order[other]
                order[other] = temp
            }

            val mines = BooleanArray(cellCount)
            for (i in 0 until mineCount) {
                mines[order[i]] = true
            }
            val safeIndices = IntArray(cellCount - mineCount) { idx -> order[mineCount + idx] }

            val revealed = if (seed % 2L == 1L) {
                val revealCount = 1 + rng.nextInt(minOf(8, safeIndices.size))
                BooleanArray(cellCount).also { flags ->
                    for (i in 0 until revealCount) {
                        flags[safeIndices[i]] = true
                    }
                }
            } else {
                val hidden = List(cellCount) { false }
                val flood = MinesweeperRules.floodReveal(
                    board = board,
                    mines = mines.toList(),
                    revealed = hidden,
                    flagged = hidden,
                    start = Cell(safeIndices[0]),
                )
                BooleanArray(cellCount) { flood[it] }.also { flags ->
                    var extras = rng.nextInt(3)
                    for (safeIndex in safeIndices) {
                        if (extras == 0) break
                        if (!flags[safeIndex]) {
                            flags[safeIndex] = true
                            extras--
                        }
                    }
                }
            }

            val clues = IntArray(cellCount) { index ->
                if (revealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
            }

            val summary = enumerateConsistentLayouts(board, mineCount, revealed, clues)
            assertTrue(summary.consistentCount >= 1, "Seed $seed must yield at least one consistent layout")

            for (tier in DeductionTier.entries) {
                val deduction = MinesweeperSolver.deduceVisible(
                    board = board,
                    mineCount = mineCount,
                    revealed = revealed,
                    revealedClues = clues,
                    maxTier = tier,
                )
                assertDeductionMatchesSummary(deduction, revealed, summary, tier, "seed=$seed,tier=$tier")
                val claims = requireNotNull(deduction).let { it.safeCells.size + it.mineCells.size }
                deducedCells.merge(tier.name, claims, Int::plus)
            }

            val bounded = MinesweeperSolver.deduceVisible(
                board = board,
                mineCount = mineCount,
                revealed = revealed,
                revealedClues = clues,
                maxTier = DeductionTier.CSP,
                maxExactComponentVars = 2,
                lowSeaExactThreshold = 0,
                maxComponentEnumNodes = 1,
                probeNodeBudget = 12,
                localClusterMaxVars = 6,
                localClusterNodeBudget = 24,
            )
            assertDeductionMatchesSummary(bounded, revealed, summary, DeductionTier.CSP, "seed=$seed,bounded")
            val boundedClaims = requireNotNull(bounded).let { it.safeCells.size + it.mineCells.size }
            deducedCells.merge("bounded", boundedClaims, Int::plus)
        }

        assertEquals(DeductionTier.entries.size + 1, deducedCells.size)
        assertTrue(deducedCells.values.all { it >= 300 }, "Too few deductions: $deducedCells")
    }

    @Test
    fun boundedProbeAndLocalClusterPathsAreSoundOnSmallBoard() {
        val board = MinesweeperBoard(5, 6)
        val cellCount = board.cellCount
        val mineCount = 6
        val mineIndices = setOf(0, 1, 17, 19, 21, 29)
        val revealedIndices = setOf(7, 8, 10, 13, 14, 16)
        val mines = BooleanArray(cellCount) { it in mineIndices }
        val revealed = BooleanArray(cellCount) { it in revealedIndices }
        val clues = IntArray(cellCount) { index ->
            if (revealed[index]) board.neighbours(Cell(index)).count { mines[it.index] } else -1
        }

        val summary = enumerateConsistentLayouts(board, mineCount, revealed, clues)
        assertTrue(summary.consistentCount >= 1)
        assertTrue(summary.seenSafe[3] && !summary.seenMine[3])
        assertTrue(summary.seenSafe[18] && !summary.seenMine[18])
        assertTrue(summary.seenMine[0] && !summary.seenSafe[0])
        assertTrue(summary.seenMine[21] && !summary.seenSafe[21])

        // Tier 2 (SUBSET) alone makes no deductions on this 6-clue frontier.
        val subsetOnly = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.SUBSET,
        )
        assertDeductionMatchesSummary(subsetOnly, revealed, summary, DeductionTier.SUBSET, "5x6-subset")
        assertTrue(subsetOnly!!.safeCells.isEmpty())
        assertTrue(subsetOnly.mineCells.isEmpty())

        // Exact component enumeration finds all four forced diamond cells.
        val exactCsp = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
        )
        assertDeductionMatchesSummary(exactCsp, revealed, summary, DeductionTier.CSP, "5x6-exact")
        assertTrue(Cell(3) in exactCsp!!.safeCells)
        assertTrue(Cell(18) in exactCsp.safeCells)
        assertTrue(Cell(0) in exactCsp.mineCells)
        assertTrue(Cell(21) in exactCsp.mineCells)

        // Bypass exact enumeration and disable local-cluster expansion so only bounded probing solves it.
        val boundedProbe = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
            maxExactComponentVars = 4,
            lowSeaExactThreshold = 0,
            probeNodeBudget = 200,
            localClusterMaxVars = 4,
            localClusterNodeBudget = 2,
        )
        assertDeductionMatchesSummary(boundedProbe, revealed, summary, DeductionTier.CSP, "5x6-bounded-probe")
        assertTrue(Cell(3) in boundedProbe!!.safeCells)
        assertTrue(Cell(18) in boundedProbe.safeCells)
        assertTrue(Cell(0) in boundedProbe.mineCells)
        assertTrue(Cell(21) in boundedProbe.mineCells)

        // Truncated component enumeration (maxComponentEnumNodes = 1) also falls back to probing cleanly.
        val truncatedExact = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
            maxComponentEnumNodes = 1,
            probeNodeBudget = 200,
            localClusterMaxVars = 4,
            localClusterNodeBudget = 2,
        )
        assertDeductionMatchesSummary(truncatedExact, revealed, summary, DeductionTier.CSP, "5x6-truncated-enum")
        assertTrue(Cell(0) in truncatedExact!!.mineCells)
        assertTrue(Cell(21) in truncatedExact.mineCells)

        // When bounded probing is cut off at 1 node and local-cluster cannot fit a 5-var clue, cell 0 stays unknown.
        val blockedLocalCluster = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
            maxExactComponentVars = 4,
            lowSeaExactThreshold = 0,
            probeNodeBudget = 1,
            localClusterMaxVars = 4,
            localClusterNodeBudget = 2,
        )
        assertDeductionMatchesSummary(blockedLocalCluster, revealed, summary, DeductionTier.CSP, "5x6-blocked-local")
        assertFalse(Cell(0) in blockedLocalCluster!!.mineCells)

        // Allowing a 12-var local cluster isolates the 4-clue diamond and refutes cell 0 = safe.
        val withLocalCluster = MinesweeperSolver.deduceVisible(
            board = board,
            mineCount = mineCount,
            revealed = revealed,
            revealedClues = clues,
            maxTier = DeductionTier.CSP,
            maxExactComponentVars = 4,
            lowSeaExactThreshold = 0,
            probeNodeBudget = 1,
            localClusterMaxVars = 12,
            localClusterNodeBudget = 200,
        )
        assertDeductionMatchesSummary(withLocalCluster, revealed, summary, DeductionTier.CSP, "5x6-local-cluster")
        assertTrue(Cell(0) in withLocalCluster!!.mineCells)
    }

    @Test
    fun inconsistentCluesReturnNullOnCspAndBoundedProbe() {
        val board = MinesweeperBoard(5, 6)
        val revealed = BooleanArray(board.cellCount) { it in setOf(7, 8, 10, 13, 14, 16) }
        val clues = IntArray(board.cellCount) { -1 }
        // Diamond sum (7)+(14)-(8)-(13) = 3+3-1-1 = 4 over only two distinct cells {0, 21}: impossible.
        clues[7] = 3
        clues[8] = 1
        clues[10] = 1
        clues[13] = 1
        clues[14] = 3
        clues[16] = 2

        val summary = enumerateConsistentLayouts(board, mineCount = 6, revealed = revealed, clues = clues)
        assertEquals(0, summary.consistentCount)

        assertNull(
            MinesweeperSolver.deduceVisible(
                board = board,
                mineCount = 6,
                revealed = revealed,
                revealedClues = clues,
                maxTier = DeductionTier.CSP,
            ),
        )
        assertNull(
            MinesweeperSolver.deduceVisible(
                board = board,
                mineCount = 6,
                revealed = revealed,
                revealedClues = clues,
                maxTier = DeductionTier.CSP,
                maxExactComponentVars = 4,
                lowSeaExactThreshold = 0,
                probeNodeBudget = 200,
                localClusterMaxVars = 4,
                localClusterNodeBudget = 2,
            ),
        )
    }

    private fun assertDeductionMatchesSummary(
        deduction: DeductionResult?,
        revealed: BooleanArray,
        summary: LayoutSummary,
        maxTier: DeductionTier,
        context: String,
    ) {
        if (summary.consistentCount == 0) {
            assertNull(deduction, "Expected null deduction on inconsistent board ($context)")
            return
        }
        assertNotNull(deduction, "Expected non-null deduction on consistent board ($context)")
        val result = deduction!!
        val safeSet = result.safeCells.map { it.index }.toSet()
        val mineSet = result.mineCells.map { it.index }.toSet()
        assertEquals(result.safeCells.size, safeSet.size, "Duplicate safe cells ($context)")
        assertEquals(result.mineCells.size, mineSet.size, "Duplicate mine cells ($context)")
        assertTrue(safeSet.intersect(mineSet).isEmpty(), "Safe and mine overlap ($context)")

        for (cell in result.safeCells) {
            assertFalse(revealed[cell.index], "Revealed cell ${cell.index} emitted as safe ($context)")
            assertTrue(summary.seenSafe[cell.index], "Safe cell ${cell.index} never safe ($context)")
            assertFalse(
                summary.seenMine[cell.index],
                "Deduced safe cell ${cell.index} can be a mine in a consistent layout ($context)",
            )
        }
        for (cell in result.mineCells) {
            assertFalse(revealed[cell.index], "Revealed cell ${cell.index} emitted as mine ($context)")
            assertTrue(summary.seenMine[cell.index], "Mine cell ${cell.index} never a mine ($context)")
            assertFalse(
                summary.seenSafe[cell.index],
                "Deduced mine cell ${cell.index} can be safe in a consistent layout ($context)",
            )
        }

        assertEquals(
            result.safeCells,
            result.steps.filter { !it.isMine }.map { it.cell },
            "Steps safe cells mismatch ($context)",
        )
        assertEquals(
            result.mineCells,
            result.steps.filter { it.isMine }.map { it.cell },
            "Steps mine cells mismatch ($context)",
        )
        for (step in result.steps) {
            assertTrue(
                step.tier.ordinal <= maxTier.ordinal,
                "Step tier ${step.tier} exceeded maxTier $maxTier ($context)",
            )
        }
        val expectedHardest = result.steps.maxByOrNull { it.tier.ordinal }?.tier
        assertEquals(expectedHardest, result.hardestTier, "Hardest tier mismatch ($context)")
    }

    private data class LayoutSummary(
        val consistentCount: Int,
        val seenSafe: BooleanArray,
        val seenMine: BooleanArray,
    )

    private fun enumerateConsistentLayouts(
        board: MinesweeperBoard,
        mineCount: Int,
        revealed: BooleanArray,
        clues: IntArray,
    ): LayoutSummary {
        val cellCount = board.cellCount
        val neighbours = Array(cellCount) { index ->
            board.neighbours(Cell(index)).map { it.index }.toIntArray()
        }
        val revealedIndices = (0 until cellCount).filter { revealed[it] }.toIntArray()
        val hiddenIndices = (0 until cellCount).filter { !revealed[it] }.toIntArray()
        val hiddenPosition = IntArray(cellCount) { -1 }
        for (pos in hiddenIndices.indices) {
            hiddenPosition[hiddenIndices[pos]] = pos
        }

        val currentMines = BooleanArray(cellCount)
        val seenSafe = BooleanArray(cellCount)
        val seenMine = BooleanArray(cellCount)
        var consistentCount = 0

        fun isPartiallyConsistent(assignedHiddenCount: Int): Boolean {
            for (r in revealedIndices) {
                val target = clues[r]
                var mineNeighbours = 0
                var unassignedNeighbours = 0
                for (n in neighbours[r]) {
                    val pos = hiddenPosition[n]
                    if (pos < 0) continue
                    if (pos < assignedHiddenCount) {
                        if (currentMines[n]) mineNeighbours++
                    } else {
                        unassignedNeighbours++
                    }
                }
                if (mineNeighbours > target || mineNeighbours + unassignedNeighbours < target) {
                    return false
                }
            }
            return true
        }

        fun search(hiddenPos: Int, minesPlaced: Int) {
            val remainingHidden = hiddenIndices.size - hiddenPos
            if (minesPlaced > mineCount || minesPlaced + remainingHidden < mineCount) return
            if (!isPartiallyConsistent(hiddenPos)) return

            if (hiddenPos == hiddenIndices.size) {
                consistentCount++
                for (index in hiddenIndices) {
                    if (currentMines[index]) {
                        seenMine[index] = true
                    } else {
                        seenSafe[index] = true
                    }
                }
                return
            }

            val cellIndex = hiddenIndices[hiddenPos]
            currentMines[cellIndex] = false
            search(hiddenPos + 1, minesPlaced)

            currentMines[cellIndex] = true
            search(hiddenPos + 1, minesPlaced + 1)
            currentMines[cellIndex] = false
        }

        search(0, 0)
        return LayoutSummary(consistentCount, seenSafe, seenMine)
    }
}
