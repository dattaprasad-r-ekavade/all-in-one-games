package com.datathecodie.witgrid.games.ludo

/** Integer board coordinates keep token layout stable at every screen size. */
internal object LudoBoardGeometry {
    const val GRID_SIZE = 15

    val track: List<GridCell> = buildList {
        for (x in 0..13) add(GridCell(x, 0))
        for (y in 1..13) add(GridCell(13, y))
        for (x in 12 downTo 0) add(GridCell(x, 13))
        for (y in 12 downTo 1) add(GridCell(0, y))
    }

    fun startOwner(trackIndex: Int): Int? = when (trackIndex) {
        1 -> 0
        14 -> 1
        27 -> 2
        40 -> 3
        else -> null
    }

    fun homeLane(player: Int): List<GridCell> = when (player) {
        0 -> (1..5).map { GridCell(7, it) }
        1 -> (1..5).map { GridCell(13 - it, 7) }
        2 -> (1..5).map { GridCell(7, 13 - it) }
        else -> (1..5).map { GridCell(it, 7) }
    }

    fun diePips(value: Int): List<GridPoint> = when (value) {
        1 -> listOf(GridPoint(0f, 0f))
        2 -> listOf(GridPoint(-0.8f, -0.8f), GridPoint(0.8f, 0.8f))
        3 -> listOf(GridPoint(-0.8f, -0.8f), GridPoint(0f, 0f), GridPoint(0.8f, 0.8f))
        4 -> listOf(
            GridPoint(-0.8f, -0.8f), GridPoint(0.8f, -0.8f),
            GridPoint(-0.8f, 0.8f), GridPoint(0.8f, 0.8f),
        )
        5 -> listOf(
            GridPoint(-0.8f, -0.8f), GridPoint(0.8f, -0.8f), GridPoint(0f, 0f),
            GridPoint(-0.8f, 0.8f), GridPoint(0.8f, 0.8f),
        )
        6 -> listOf(
            GridPoint(-0.8f, -0.8f), GridPoint(0.8f, -0.8f),
            GridPoint(-0.8f, 0f), GridPoint(0.8f, 0f),
            GridPoint(-0.8f, 0.8f), GridPoint(0.8f, 0.8f),
        )
        else -> emptyList()
    }

    fun yardBounds(player: Int): BoardBounds = when (player) {
        0 -> BoardBounds(1, 1, 5, 5)
        1 -> BoardBounds(9, 1, 5, 5)
        2 -> BoardBounds(9, 9, 5, 5)
        else -> BoardBounds(1, 9, 5, 5)
    }

    fun tokenPosition(player: Int, token: Int, progress: Int): GridPoint {
        if (progress == -1) {
            val yard = yardBounds(player)
            val local = listOf(
                GridPoint(1.6f, 1.6f),
                GridPoint(3.4f, 1.6f),
                GridPoint(1.6f, 3.4f),
                GridPoint(3.4f, 3.4f),
            )[token]
            return GridPoint(yard.left + local.x, yard.top + local.y)
        }
        if (progress >= 52) {
            val laneCell = homeLane(player)[(progress - 52).coerceIn(0, 4)]
            return GridPoint(laneCell.x + 0.5f, laneCell.y + 0.5f)
        }
        val cell = track[(startTrackIndex(player) + progress) % track.size]
        return GridPoint(cell.x + 0.5f, cell.y + 0.5f)
    }

    private fun startTrackIndex(player: Int): Int = player * 13 + 1
}

internal data class GridCell(val x: Int, val y: Int)

internal data class GridPoint(val x: Float, val y: Float)

internal data class BoardBounds(val left: Int, val top: Int, val width: Int, val height: Int)
