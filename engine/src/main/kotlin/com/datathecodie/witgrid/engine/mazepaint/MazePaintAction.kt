package com.datathecodie.witgrid.engine.mazepaint

/** Direction of one roll; the ball keeps moving until a wall or board edge stops it. */
enum class MazePaintDirection {
    UP,
    RIGHT,
    DOWN,
    LEFT,
}

data class Roll(val direction: MazePaintDirection)
