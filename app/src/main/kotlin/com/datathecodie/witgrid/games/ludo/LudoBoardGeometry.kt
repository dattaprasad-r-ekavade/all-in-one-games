package com.datathecodie.witgrid.games.ludo

/** Integer board coordinates keep token layout stable at every screen size. */
internal object LudoBoardGeometry {
    const val GRID_SIZE = 15
    const val DIE_CENTER = 7.5f
    const val DIE_PIP_RADIUS = 0.22f

    val track: List<GridCell> = buildList {
        for (x in 0..13) add(GridCell(x, 0))
        for (y in 1..13) add(GridCell(13, y))
        for (x in 12 downTo 0) add(GridCell(x, 13))
        for (y in 12 downTo 1) add(GridCell(0, y))
    }

    val safeTrackIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)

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
        0 -> BoardBounds(1, 1, 4, 4)
        1 -> BoardBounds(9, 1, 4, 4)
        2 -> BoardBounds(9, 9, 4, 4)
        else -> BoardBounds(1, 9, 4, 4)
    }

    fun tokenPosition(player: Int, token: Int, progress: Int): GridPoint {
        if (progress == -1) {
            val yard = yardBounds(player)
            val local = listOf(
                GridPoint(1.2f, 1.2f),
                GridPoint(2.8f, 1.2f),
                GridPoint(1.2f, 2.8f),
                GridPoint(2.8f, 2.8f),
            )[token]
            return GridPoint(yard.left + local.x, yard.top + local.y)
        }
        if (progress == FINISHED) return finishedPosition(player, token)
        if (progress >= HOME_LANE_START) {
            val laneCell = homeLane(player)[progress - HOME_LANE_START]
            return GridPoint(laneCell.x + 0.5f, laneCell.y + 0.5f)
        }
        if (progress == LAST_TRACK_PROGRESS) return HOME_ENTRANCE_APPROACH[player]
        val cell = track[(startTrackIndex(player) + progress) % track.size]
        return GridPoint(cell.x + 0.5f, cell.y + 0.5f)
    }

    fun tokenLocation(player: Int, progress: Int): LudoTokenLocation = when (progress) {
        -1 -> LudoTokenLocation.Yard
        in 0 until HOME_LANE_START -> LudoTokenLocation.Track(
            square = (startTrackIndex(player) + progress) % track.size + 1,
        )
        in HOME_LANE_START until FINISHED -> LudoTokenLocation.HomeLane(
            step = progress - HOME_LANE_START + 1,
        )
        FINISHED -> LudoTokenLocation.Finished
        else -> throw IllegalArgumentException("Invalid Ludo token progress")
    }

    fun layoutTokens(tokenProgress: List<List<Int>>): List<LudoTokenLayout> {
        require(tokenProgress.size == PLAYER_COUNT && tokenProgress.all { it.size == TOKENS_PER_PLAYER })
        val baseLayouts = buildList {
            for (player in 0 until PLAYER_COUNT) {
                for (token in 0 until TOKENS_PER_PLAYER) {
                    val progress = tokenProgress[player][token]
                    add(
                        LudoTokenLayout(
                            player = player,
                            token = token,
                            point = tokenPosition(player, token, progress),
                            sizeFraction = if (progress == FINISHED) FINISHED_TOKEN_SIZE else SINGLE_TOKEN_SIZE,
                        ),
                    )
                }
            }
        }
        val groups = baseLayouts.groupBy(LudoTokenLayout::point)
        return baseLayouts.map { layout ->
            val group = checkNotNull(groups[layout.point])
            if (group.size == 1) {
                layout
            } else {
                val index = group.indexOf(layout)
                val columns = smallestSquareSide(group.size)
                val rows = (group.size + columns - 1) / columns
                val column = index % columns
                val row = index / columns
                val spacing = TOKEN_GROUP_WIDTH / columns
                layout.copy(
                    point = GridPoint(
                        x = layout.point.x + (column - (columns - 1) / 2f) * spacing,
                        y = layout.point.y + (row - (rows - 1) / 2f) * spacing,
                    ),
                    sizeFraction = TOKEN_GROUP_WIDTH / columns + TOKEN_GROUP_SIZE_PADDING,
                )
            }
        }
    }

    private fun finishedPosition(player: Int, token: Int): GridPoint {
        if (player == 2) {
            return FINISHED_PLAYER_TWO_SLOTS[token]
        }
        val base = when (player) {
            0 -> GridPoint(FINISHED_NEAR, FINISHED_NEAR)
            1 -> GridPoint(FINISHED_FAR, FINISHED_NEAR)
            else -> GridPoint(FINISHED_NEAR, FINISHED_FAR)
        }
        return GridPoint(
            x = base.x + (token % 2) * FINISHED_SLOT_GAP,
            y = base.y + (token / 2) * FINISHED_SLOT_GAP,
        )
    }

    private fun smallestSquareSide(count: Int): Int {
        var side = 1
        while (side * side < count) side++
        return side
    }

    private fun startTrackIndex(player: Int): Int = player * 13 + 1

    private const val PLAYER_COUNT = 4
    private const val TOKENS_PER_PLAYER = 4
    private const val HOME_LANE_START = 52
    private const val LAST_TRACK_PROGRESS = HOME_LANE_START - 1
    private const val FINISHED = 57
    private const val SINGLE_TOKEN_SIZE = 0.82f
    private const val FINISHED_TOKEN_SIZE = 0.50f
    private const val TOKEN_GROUP_WIDTH = 0.72f
    private const val TOKEN_GROUP_SIZE_PADDING = 0.08f
    private const val FINISHED_NEAR = 5.45f
    private const val FINISHED_FAR = 8.95f
    private const val FINISHED_SLOT_GAP = 0.60f
    private val FINISHED_PLAYER_TWO_SLOTS = listOf(
        GridPoint(8.50f, 9.25f),
        GridPoint(8.50f, 9.85f),
        GridPoint(9.25f, 8.50f),
        GridPoint(9.85f, 8.50f),
    )
    private val HOME_ENTRANCE_APPROACH = listOf(
        GridPoint(7.5f, 0.5f),
        GridPoint(13.5f, 7.5f),
        GridPoint(7.5f, 13.5f),
        GridPoint(0.5f, 7.5f),
    )
}

internal data class GridCell(val x: Int, val y: Int)

internal data class GridPoint(val x: Float, val y: Float)

internal data class BoardBounds(val left: Int, val top: Int, val width: Int, val height: Int)

internal data class LudoTokenLayout(
    val player: Int,
    val token: Int,
    val point: GridPoint,
    val sizeFraction: Float,
)

internal sealed interface LudoTokenLocation {
    data object Yard : LudoTokenLocation
    data class Track(val square: Int) : LudoTokenLocation
    data class HomeLane(val step: Int) : LudoTokenLocation
    data object Finished : LudoTokenLocation
}
