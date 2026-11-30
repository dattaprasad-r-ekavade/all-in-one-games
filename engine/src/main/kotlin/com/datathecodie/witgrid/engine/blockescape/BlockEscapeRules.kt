package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.Pack

object BlockEscapeRules {
    /** The packed search holds at most this many block positions, so no layout may have more. */
    const val MAX_BLOCKS: Int = 21

    fun boardSizeFor(pack: Pack): Int = if (pack == Pack.EXPERT) 7 else 6

    fun exitRow(boardSize: Int): Int {
        require(boardSize >= 2) { "Board must be at least two cells wide" }
        return boardSize / 2 - 1
    }

    fun validateLayout(boardSize: Int, blocks: List<BlockEscapeBlock>) = validateBlocks(boardSize, blocks, requireKey = true)

    internal fun validateBlocks(boardSize: Int, blocks: List<BlockEscapeBlock>, requireKey: Boolean) {
        require(boardSize >= 2) { "Board must be at least two cells wide" }
        require(blocks.size <= MAX_BLOCKS) { "Layout has too many blocks" }
        if (requireKey) require(blocks.isNotEmpty()) { "Layout must contain blocks" }
        require(blocks.map { it.id }.toSet().size == blocks.size) { "Block ids must be unique" }
        if (requireKey) require(blocks.count { it.isKey } == 1) { "Layout must contain exactly one key block" }
        val occupied = HashSet<Pair<Int, Int>>()
        for (block in blocks) {
            require(block.id >= 0) { "Block id must not be negative" }
            require(block.length >= 2) { "Blocks must be at least two cells long" }
            require(block.row >= 0 && block.column >= 0) { "Block position must not be negative" }
            val keyCell = block.isKey && block.orientation == BlockOrientation.HORIZONTAL &&
                block.row == exitRow(boardSize)
            require(!block.isKey || keyCell) { "Key block must be horizontal on the exit row" }
            val endRow = block.row + if (block.orientation == BlockOrientation.VERTICAL) block.length else 1
            val endColumn = block.column + if (block.orientation == BlockOrientation.HORIZONTAL) block.length else 1
            require(endRow <= boardSize && endColumn <= boardSize) { "Block is outside the board" }
            for (row in block.row until endRow) {
                for (column in block.column until endColumn) {
                    require(occupied.add(row to column)) { "Blocks overlap" }
                }
            }
        }
    }

    fun isLegalMove(state: BlockEscapeState, action: SlideBlock): Boolean {
        if (state.escaped || action.steps == 0 || action.steps !in -state.puzzle.boardSize..state.puzzle.boardSize) {
            return false
        }
        val block = state.blocks.firstOrNull { it.id == action.block } ?: return false
        return canTranslate(state, block, action.steps)
    }

    fun applyMove(state: BlockEscapeState, action: SlideBlock): BlockEscapeState {
        require(isLegalMove(state, action)) { "Illegal block move" }
        val moved = state.blocks.map { block ->
            if (block.id != action.block) block else if (block.orientation == BlockOrientation.HORIZONTAL) {
                block.copy(column = block.column + action.steps)
            } else {
                block.copy(row = block.row + action.steps)
            }
        }
        val key = moved.single { it.isKey }
        val escaped = key.column >= state.puzzle.boardSize
        return state.copy(blocks = moved, escaped = escaped, moveCount = state.moveCount + 1)
    }

    fun isWon(state: BlockEscapeState): Boolean = state.escaped

    fun isLost(state: BlockEscapeState): Boolean = false

    private fun canTranslate(state: BlockEscapeState, block: BlockEscapeBlock, steps: Int): Boolean {
        if (block.isKey && block.orientation == BlockOrientation.HORIZONTAL && steps > 0) {
            val destination = block.column + steps
            if (destination + block.length > state.puzzle.boardSize && destination != state.puzzle.boardSize) {
                return false
            }
        }
        val direction = if (steps > 0) 1 else -1
        repeat(kotlin.math.abs(steps)) { offset ->
            val distance = offset + 1
            val row = block.row + if (block.orientation == BlockOrientation.VERTICAL) direction * distance else 0
            val column = block.column + if (block.orientation == BlockOrientation.HORIZONTAL) direction * distance else 0
            val cells = (0 until block.length).map { part ->
                if (block.orientation == BlockOrientation.HORIZONTAL) row to (column + part)
                else (row + part) to column
            }
            val exitPath = block.isKey && direction > 0 && block.orientation == BlockOrientation.HORIZONTAL &&
                row == exitRow(state.puzzle.boardSize) && column <= state.puzzle.boardSize
            if (cells.any { (cellRow, cellColumn) ->
                    cellRow !in 0 until state.puzzle.boardSize || cellColumn !in 0 until state.puzzle.boardSize
                } && !exitPath
            ) return false
            for ((cellRow, cellColumn) in cells) {
                if (cellRow !in 0 until state.puzzle.boardSize || cellColumn !in 0 until state.puzzle.boardSize) continue
                val occupied = state.blocks.any { other ->
                    if (other.id == block.id || (other.isKey && state.escaped)) return@any false
                    occupies(other, cellRow, cellColumn)
                }
                if (occupied) return false
            }
        }
        return true
    }

    private fun occupies(block: BlockEscapeBlock, row: Int, column: Int): Boolean =
        if (block.orientation == BlockOrientation.HORIZONTAL) {
            row == block.row && column in block.column until block.column + block.length
        } else {
            column == block.column && row in block.row until block.row + block.length
        }
}
