package com.datathecodie.witgrid.engine.blockescape

import java.util.ArrayDeque

/**
 * Packed positions of one layout. A block moves on one line only, so three bits hold its position
 * and one [Long] holds the board. The key block has index [keyIndex].
 */
internal class BlockEscapeSearch(private val boardSize: Int, private val blocks: List<BlockEscapeBlock>) {
    private val keyIndex = blocks.indexOfFirst { it.isKey }
    private val exitStart = blocks[keyIndex].row * boardSize

    init {
        require(boardSize in 2..MAX_BOARD_SIZE) { "The search supports boards up to 8x8" }
        require(blocks.size <= MAX_BLOCKS) { "The search supports up to 21 blocks" }
    }

    /** All positions that moves can reach from the start, with their distance to the exit. */
    class Component(val states: List<Long>, val distances: IntArray)

    fun startState(): Long = blocks.foldIndexed(0L) { index, state, block ->
        state or (positionOf(block).toLong() shl (BITS * index))
    }

    /** The blocks at the positions of [state], in the order of the layout. */
    fun blocksAt(state: Long): List<BlockEscapeBlock> = blocks.mapIndexed { index, block ->
        val position = position(state, index)
        if (block.orientation == BlockOrientation.HORIZONTAL) block.copy(column = position) else block.copy(row = position)
    }

    /** Null when more than [stateLimit] positions are reachable. Distance -1 means no way out. */
    fun explore(stateLimit: Int): Component? {
        val indexOf = HashMap<Long, Int>()
        val states = ArrayList<Long>()
        states.add(startState())
        indexOf[states[0]] = 0
        var next = 0
        while (next < states.size) {
            forEachMove(states[next++]) { _, _, moved ->
                if (indexOf.putIfAbsent(moved, states.size) == null) states.add(moved)
            }
            if (states.size > stateLimit) return null
        }
        val distances = IntArray(states.size) { -1 }
        val queue = ArrayDeque<Int>()
        for (index in states.indices) {
            if (!canExit(states[index])) continue
            distances[index] = 1
            queue.add(index)
        }
        // Slides are reversible, so a search back from the exit gives the shortest win of each state.
        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            forEachMove(states[index]) { _, _, moved ->
                val neighbor = indexOf.getValue(moved)
                if (distances[neighbor] < 0) {
                    distances[neighbor] = distances[index] + 1
                    queue.add(neighbor)
                }
            }
        }
        return Component(states, distances)
    }

    /** Shortest path to the exit, or null when there is none. */
    fun shortestPath(): List<SlideBlock>? {
        val start = startState()
        val parents = HashMap<Long, Long>()
        val actions = HashMap<Long, SlideBlock>()
        val queue = ArrayDeque<Long>()
        parents[start] = start
        queue.add(start)
        while (queue.isNotEmpty()) {
            val state = queue.removeFirst()
            if (canExit(state)) {
                val path = ArrayList<SlideBlock>()
                path.add(SlideBlock(blocks[keyIndex].id, boardSize - position(state, keyIndex)))
                var current = state
                while (current != start) {
                    path.add(actions.getValue(current))
                    current = parents.getValue(current)
                }
                path.reverse()
                return path
            }
            forEachMove(state) { index, steps, moved ->
                if (parents.putIfAbsent(moved, state) == null) {
                    actions[moved] = SlideBlock(blocks[index].id, steps)
                    queue.add(moved)
                }
            }
        }
        return null
    }

    private fun canExit(state: Long): Boolean {
        val occupied = occupied(state)
        for (column in position(state, keyIndex) + blocks[keyIndex].length until boardSize) {
            if (occupied ushr (exitStart + column) and 1L != 0L) return false
        }
        return true
    }

    private inline fun forEachMove(state: Long, action: (index: Int, steps: Int, moved: Long) -> Unit) {
        val occupied = occupied(state)
        for (index in blocks.indices) {
            val start = position(state, index)
            val others = occupied and mask(index, start).inv()
            for (direction in DIRECTIONS) {
                var target = start + direction
                while (target >= 0 && target + blocks[index].length <= boardSize && mask(index, target) and others == 0L) {
                    val cleared = state and (POSITION_MASK shl (BITS * index)).inv()
                    action(index, target - start, cleared or (target.toLong() shl (BITS * index)))
                    target += direction
                }
            }
        }
    }

    private fun occupied(state: Long): Long {
        var cells = 0L
        for (index in blocks.indices) cells = cells or mask(index, position(state, index))
        return cells
    }

    private fun mask(index: Int, position: Int): Long {
        val block = blocks[index]
        var cells = 0L
        for (part in 0 until block.length) {
            val cell = if (block.orientation == BlockOrientation.HORIZONTAL) {
                block.row * boardSize + position + part
            } else {
                (position + part) * boardSize + block.column
            }
            cells = cells or (1L shl cell)
        }
        return cells
    }

    private fun position(state: Long, index: Int): Int = (state ushr (BITS * index) and POSITION_MASK).toInt()

    private fun positionOf(block: BlockEscapeBlock): Int =
        if (block.orientation == BlockOrientation.HORIZONTAL) block.column else block.row

    companion object {
        /** Positions of more blocks do not fit in one Long. The bank codec rejects such layouts. */
        const val MAX_BLOCKS = 21
        private const val BITS = 3
        private const val POSITION_MASK = 7L
        private const val MAX_BOARD_SIZE = 8
        private val DIRECTIONS = intArrayOf(-1, 1)
    }
}
