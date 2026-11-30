package com.datathecodie.witgrid.engine.sliding

import java.util.ArrayDeque

/**
 * Places tiles in reading order. The last two tiles of a row, and the two tiles of each column in
 * the last two rows, move together, because a single tile cannot enter a closed cell.
 * Each call returns only the next slide of a shortest path for the current group, so the next call
 * continues that path instead of undoing it.
 */
internal object SlidingConstructive {
    fun firstMove(tiles: List<Int>, size: Int): SlideTile {
        val move = nextSlide(tiles.toIntArray(), size)
        require(move >= 0) { "No constructive move on an unsolved board" }
        return SlideTile(move)
    }

    private fun nextSlide(board: IntArray, size: Int): Int {
        for (row in 0 until size - 2) {
            val start = row * size
            for (column in 0 until size - 2) {
                groupSlide(board, size, intArrayOf(start + column), frozenBefore(start + column))?.let { return it }
            }
            val left = start + size - 2
            groupSlide(board, size, intArrayOf(left, left + 1), frozenBefore(left))?.let { return it }
        }
        val bottom = (size - 2) * size
        for (column in 0 until size - 2) {
            val cells = intArrayOf(bottom + column, bottom + size + column)
            groupSlide(board, size, cells, frozenBottom(size, column))?.let { return it }
        }
        return cornerSlide(board, size)
    }

    /** First slide that brings the tiles of [goals] home together, or null when they are home. */
    private fun groupSlide(board: IntArray, size: Int, goals: IntArray, frozen: Set<Int>): Int? {
        if (goals.all { board[it] == it + 1 }) return null
        val start = listOf(board.indexOf(0)) + goals.map { board.indexOf(it + 1) }
        val firstSlide = HashMap<List<Int>, Int>()
        val queue = ArrayDeque<List<Int>>()
        firstSlide[start] = -1
        queue.add(start)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val blank = current[0]
            for (cell in neighbors(blank, size)) {
                if (cell in frozen) continue
                val next = current.map { position ->
                    when (position) {
                        blank -> cell
                        cell -> blank
                        else -> position
                    }
                }
                if (next in firstSlide) continue
                val slide = if (current == start) cell else firstSlide.getValue(current)
                if (goals.indices.all { next[it + 1] == goals[it] }) return slide
                firstSlide[next] = slide
                queue.add(next)
            }
        }
        error("The tiles of a group cannot reach their cells")
    }

    private fun cornerSlide(board: IntArray, size: Int): Int {
        val cells = cornerCells(size)
        val cellSet = cells.toHashSet()
        if (cornerSolved(board, size, cells)) return -1
        require(board.indexOf(0) in cellSet) { "Blank is outside the unsolved corner" }
        val states = ArrayList<IntArray>()
        val parent = ArrayList<Int>()
        val slide = ArrayList<Int>()
        val seen = HashSet<String>()
        states.add(board.copyOf())
        parent.add(-1)
        slide.add(-1)
        seen.add(cornerKey(board, cells))
        val queue = ArrayDeque<Int>()
        queue.add(0)
        var found = -1
        while (queue.isNotEmpty()) {
            val index = queue.removeFirst()
            val current = states[index]
            if (cornerSolved(current, size, cells)) {
                found = index
                break
            }
            val hole = current.indexOf(0)
            for (next in neighbors(hole, size)) {
                if (next !in cellSet) continue
                val copy = current.copyOf()
                copy[hole] = copy[next]
                copy[next] = 0
                val stamp = cornerKey(copy, cells)
                if (!seen.add(stamp)) continue
                states.add(copy)
                parent.add(index)
                slide.add(next)
                queue.add(states.lastIndex)
            }
        }
        require(found >= 0) { "Corner has no solution" }
        var cursor = found
        var first = -1
        while (parent[cursor] != -1) {
            first = slide[cursor]
            cursor = parent[cursor]
        }
        require(first >= 0) { "Corner solution has no move" }
        return first
    }

    private fun cornerSolved(board: IntArray, size: Int, cells: IntArray): Boolean {
        val last = size * size - 1
        for (cell in cells) {
            val expected = if (cell == last) 0 else cell + 1
            if (board[cell] != expected) return false
        }
        return true
    }

    private fun cornerKey(board: IntArray, cells: IntArray): String {
        val builder = StringBuilder()
        for (cell in cells) {
            builder.append(board[cell])
            builder.append(',')
        }
        return builder.toString()
    }

    private fun cornerCells(size: Int): IntArray {
        val row = size - 2
        val column = size - 2
        return intArrayOf(
            row * size + column,
            row * size + column + 1,
            (row + 1) * size + column,
            (row + 1) * size + column + 1,
        )
    }

    private fun frozenBefore(goal: Int): Set<Int> = (0 until goal).toSet()

    private fun frozenBottom(size: Int, column: Int): Set<Int> {
        val frozen = HashSet<Int>()
        val bottomStart = (size - 2) * size
        for (cell in 0 until bottomStart) frozen.add(cell)
        for (done in 0 until column) {
            frozen.add(bottomStart + done)
            frozen.add(bottomStart + size + done)
        }
        return frozen
    }

    private fun neighbors(cell: Int, size: Int): List<Int> {
        val row = cell / size
        val column = cell % size
        val cells = ArrayList<Int>(4)
        if (row > 0) cells.add(cell - size)
        if (column > 0) cells.add(cell - 1)
        if (column + 1 < size) cells.add(cell + 1)
        if (row + 1 < size) cells.add(cell + size)
        return cells
    }
}
