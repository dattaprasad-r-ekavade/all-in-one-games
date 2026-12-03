package com.datathecodie.witgrid.games.coloursort

/** Platform independent geometry and fill levels for one Colour Sort pour. */
internal object ColourSortPourGeometry {
    data class Point(val x: Float, val y: Float)

    data class Frame(
        val sourceOffset: Point,
        val tiltPivot: Point,
        val tiltDegrees: Float,
        val streamStart: Point,
        val streamEnd: Point,
        val sourceLevel: Float,
        val targetLevel: Float,
        val surfaceWobble: Float,
    )

    /** Progress runs from the source in its slot through pour, wobble, and its return. */
    fun at(
        sourceCenter: Point,
        targetCenter: Point,
        sourceMouth: Point,
        targetMouth: Point,
        tubeHeight: Float,
        tubeWidth: Float,
        sourceUnits: Int,
        targetUnits: Int,
        unitsMoved: Int,
        capacity: Int,
        progress: Float,
    ): Frame {
        require(capacity > 0)
        require(tubeHeight > 0f)
        require(tubeWidth > 0f)
        require(sourceUnits in 0..capacity && targetUnits in 0..capacity)
        require(unitsMoved in 1..sourceUnits)
        require(targetUnits + unitsMoved <= capacity)
        val t = progress.coerceIn(0f, 1f)
        val move = smooth(t / MOVE_END)
        val pour = smooth(((t - POUR_START) / (POUR_END - POUR_START)).coerceIn(0f, 1f))
        val returnProgress = smooth(((t - RETURN_START) / (1f - RETURN_START)).coerceIn(0f, 1f))
        val direction = if (targetCenter.x >= sourceCenter.x) 1f else -1f
        val besideTarget = Point(
            targetCenter.x - direction * tubeWidth * 1.05f,
            targetCenter.y - tubeHeight * 0.42f,
        )
        val movedCenter = Point(
            sourceCenter.x + (besideTarget.x - sourceCenter.x) * move,
            sourceCenter.y + (besideTarget.y - sourceCenter.y) * move,
        )
        val centerX = movedCenter.x + (sourceCenter.x - movedCenter.x) * returnProgress
        val centerY = movedCenter.y + (sourceCenter.y - movedCenter.y) * returnProgress
        val activeTilt = 58f * move * (1f - returnProgress)
        val wobbleProgress = ((t - POUR_END) / (RETURN_START - POUR_END)).coerceIn(0f, 1f)
        val wobble = if (wobbleProgress == 0f) 0f else {
            kotlin.math.sin(wobbleProgress * 5.5f * kotlin.math.PI.toFloat()) *
                (1f - wobbleProgress) * 0.10f
        }
        val streamVisible = t in POUR_START..POUR_END
        val start = Point(
            sourceMouth.x + (centerX - sourceCenter.x),
            sourceMouth.y + (centerY - sourceCenter.y),
        )
        return Frame(
            sourceOffset = Point(centerX - sourceCenter.x, centerY - sourceCenter.y),
            tiltPivot = start,
            tiltDegrees = activeTilt * direction,
            streamStart = start,
            streamEnd = if (streamVisible) targetMouth else start,
            sourceLevel = (sourceUnits - unitsMoved * pour).coerceIn(0f, capacity.toFloat()),
            targetLevel = (targetUnits + unitsMoved * pour).coerceIn(0f, capacity.toFloat()),
            surfaceWobble = wobble,
        )
    }

    private fun smooth(value: Float): Float {
        val bounded = value.coerceIn(0f, 1f)
        return bounded * bounded * (3f - 2f * bounded)
    }

    private const val MOVE_END = 0.22f
    private const val POUR_START = 0.22f
    private const val POUR_END = 0.68f
    private const val RETURN_START = 0.82f
}
