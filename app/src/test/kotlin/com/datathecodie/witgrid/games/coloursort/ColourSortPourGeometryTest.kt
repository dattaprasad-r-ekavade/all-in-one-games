package com.datathecodie.witgrid.games.coloursort

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ColourSortPourGeometryTest {
    private val source = ColourSortPourGeometry.Point(40f, 100f)
    private val target = ColourSortPourGeometry.Point(140f, 100f)
    private val sourceMouth = ColourSortPourGeometry.Point(40f, 20f)
    private val targetMouth = ColourSortPourGeometry.Point(140f, 20f)

    @Test
    fun startFrameLeavesTubesInTheirSlotsAndKeepsTheirLevels() {
        val frame = geometry(progress = 0f)

        assertEquals(0f, frame.sourceOffset.x)
        assertEquals(0f, frame.sourceOffset.y)
        assertEquals(0f, frame.tiltDegrees)
        assertEquals(sourceMouth, frame.tiltPivot)
        assertEquals(4f, frame.sourceLevel)
        assertEquals(1f, frame.targetLevel)
    }

    @Test
    fun endFrameHasFinalLevelsAndReturnsSourceToItsSlot() {
        val frame = geometry(progress = 1f)

        assertEquals(0f, frame.sourceOffset.x)
        assertEquals(0f, frame.sourceOffset.y)
        assertEquals(0f, frame.tiltDegrees)
        assertEquals(sourceMouth, frame.tiltPivot)
        assertEquals(2f, frame.sourceLevel)
        assertEquals(3f, frame.targetLevel)
    }

    @Test
    fun pourFrameLiftsBesideTargetAndConnectsTheStream() {
        val frame = geometry(progress = 0.45f)

        assertTrue(frame.sourceOffset.x > 0f)
        assertTrue(frame.sourceOffset.y < 0f)
        assertTrue(frame.tiltDegrees in 50f..65f)
        assertEquals(targetMouth, frame.streamEnd)
        assertTrue(frame.streamStart != frame.streamEnd)
    }

    @Test
    fun animatedLevelsStayWithinTubeCapacity() {
        for (step in 0..100) {
            val frame = geometry(progress = step / 100f)
            assertTrue(frame.sourceLevel in 0f..4f)
            assertTrue(frame.targetLevel in 0f..4f)
        }
    }

    private fun geometry(progress: Float) = ColourSortPourGeometry.at(
        sourceCenter = source,
        targetCenter = target,
        sourceMouth = sourceMouth,
        targetMouth = targetMouth,
        tubeHeight = 200f,
        tubeWidth = 60f,
        sourceUnits = 4,
        targetUnits = 1,
        unitsMoved = 2,
        capacity = 4,
        progress = progress,
    )
}
