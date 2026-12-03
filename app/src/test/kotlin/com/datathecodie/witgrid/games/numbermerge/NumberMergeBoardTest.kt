package com.datathecodie.witgrid.games.numbermerge

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.numbermerge.NumberMergePuzzle
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeState
import androidx.compose.ui.graphics.luminance

class NumberMergeBoardTest {
    @Test
    fun paletteRepeatedValuesGetDifferentVisualCycles() {
        assertEquals(0, numberMergePaletteCycle(2, 12))
        assertEquals(0, numberMergePaletteCycle(512, 12))
        assertEquals(1, numberMergePaletteCycle(8192, 12))
        assertEquals(2, numberMergePaletteCycle(33554432, 12))
    }

    @Test
    fun everyPaletteFillHasReadableThreeToOneTextContrast() {
        (0..12).forEach { rank ->
            val fill = numberMergeTileColor(1 shl (rank + 1))
            val text = numberMergeTextColor(fill)
            val lighter = maxOf(fill.luminance(), text.luminance())
            val darker = minOf(fill.luminance(), text.luminance())
            assertTrue((lighter + 0.05f) / (darker + 0.05f) >= 3f)
        }
    }

    @Test
    fun motionPlanTracksASingleSlide() {
        val plan = numberMergeMotionPlan(state(listOf(listOf(2, 0, 0))), state(listOf(listOf(0, 2, 0))))

        assertEquals(listOf(NumberMergeTileMove(2, 0 to 0, 0 to 1)), plan.moves)
        assertTrue(plan.merges.isEmpty())
        assertEquals(null, plan.spawnCell)
    }

    @Test
    fun motionPlanTracksTwoTilesMergingIntoOne() {
        val plan = numberMergeMotionPlan(state(listOf(listOf(2, 2, 0, 0))), state(listOf(listOf(4, 0, 0, 0))))

        assertEquals(2, plan.moves.size)
        assertTrue(plan.moves.all { it.to == (0 to 0) })
        assertEquals(listOf(NumberMergeMerge(4, 0 to 0)), plan.merges)
        assertEquals(null, plan.spawnCell)
    }

    @Test
    fun motionPlanTracksTwoMergesInOneRow() {
        val plan = numberMergeMotionPlan(
            state(listOf(listOf(2, 2, 4, 4))),
            state(listOf(listOf(4, 8, 0, 0))),
        )

        assertEquals(listOf(NumberMergeMerge(4, 0 to 0), NumberMergeMerge(8, 0 to 1)), plan.merges)
        assertEquals(4, plan.moves.size)
    }

    @Test
    fun motionPlanForAnUnchangedBoardHasNoEvents() {
        val unchanged = state(listOf(listOf(2, 0), listOf(0, 4)))
        val plan = numberMergeMotionPlan(unchanged, unchanged)

        assertTrue(plan.moves.all { it.from == it.to })
        assertTrue(plan.merges.isEmpty())
        assertEquals(null, plan.spawnCell)
    }

    @Test
    fun aSpawnedDoubleIsNotMistakenForAMerge() {
        // Swipe left: both 2s slide to column 0, then a 4 spawns at (1, 1). No two 2s merged.
        val plan = numberMergeMotionPlan(
            state(listOf(listOf(2, 0), listOf(0, 2))),
            state(listOf(listOf(2, 0), listOf(2, 4))),
        )

        assertTrue(plan.merges.isEmpty())
        assertEquals(1 to 1, plan.spawnCell)
        assertEquals(2, plan.moves.size)
    }

    private fun state(tiles: List<List<Int>>): NumberMergeState {
        val puzzle = NumberMergePuzzle("test", Pack.EASY, "test", seed = 0L, startingTiles = tiles)
        return NumberMergeState(puzzle, tiles, moveCount = 0, randomDrawCount = 0)
    }
}
