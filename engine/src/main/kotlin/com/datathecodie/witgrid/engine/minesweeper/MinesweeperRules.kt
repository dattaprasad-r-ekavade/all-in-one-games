package com.datathecodie.witgrid.engine.minesweeper

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Pack sizes, seeded mine placement, reveal flood, flags, win and loss. */
object MinesweeperRules {
    fun boardFor(pack: Pack): MinesweeperBoard = when (pack) {
        Pack.EASY -> MinesweeperBoard(8, 8)
        Pack.MEDIUM -> MinesweeperBoard(12, 12)
        Pack.HARD -> MinesweeperBoard(16, 16)
        Pack.EXPERT -> MinesweeperBoard(16, 24)
    }

    fun mineCountFor(pack: Pack): Int = when (pack) {
        Pack.EASY -> 10
        Pack.MEDIUM -> 25
        Pack.HARD -> 45
        Pack.EXPERT -> 80
    }

    fun cellCountFor(pack: Pack): Int = boardFor(pack).cellCount

    fun minesFor(puzzle: MinesweeperPuzzle): List<Boolean> =
        placeMines(SplitMix64(puzzle.seed), puzzle.board, puzzle.mineCount, puzzle.opening)

    /**
     * Places [mineCount] mines with [rng], never on [opening] or its 8-way neighbours.
     * That keeps the given opening a zero so the deal can flood a safe area.
     * Shuffle order matches [com.datathecodie.witgrid.engine.cards.Deck.shuffled].
     */
    fun placeMines(
        rng: SplitMix64,
        board: MinesweeperBoard,
        mineCount: Int,
        opening: Cell,
    ): List<Boolean> {
        require(opening.index in 0 until board.cellCount) { "Opening cell outside board" }
        require(mineCount >= 0) { "Mine count must not be negative" }
        val forbidden = BooleanArray(board.cellCount)
        forbidden[opening.index] = true
        for (neighbour in board.neighbours(opening)) {
            forbidden[neighbour.index] = true
        }
        val candidates = ArrayList<Int>(board.cellCount)
        for (index in 0 until board.cellCount) {
            if (!forbidden[index]) candidates.add(index)
        }
        require(mineCount <= candidates.size) {
            "Need $mineCount mines but only ${candidates.size} cells are free of the opening"
        }
        for (index in candidates.lastIndex downTo 1) {
            val other = rng.nextInt(index + 1)
            val temporary = candidates[index]
            candidates[index] = candidates[other]
            candidates[other] = temporary
        }
        val mines = MutableList(board.cellCount) { false }
        for (index in 0 until mineCount) {
            mines[candidates[index]] = true
        }
        return mines.toList()
    }

    fun adjacentMineCount(board: MinesweeperBoard, mines: List<Boolean>, cell: Cell): Int {
        require(mines.size == board.cellCount) { "Mine list length does not match the board" }
        return board.neighbours(cell).count { mines[it.index] }
    }

    fun remainingMines(state: MinesweeperState): Int =
        state.puzzle.mineCount - state.flagged.count { it }

    fun isRevealLegal(state: MinesweeperState, cell: Cell): Boolean {
        if (isWon(state) || isLost(state)) return false
        if (cell.index !in 0 until state.puzzle.cellCount) return false
        if (state.revealed[cell.index]) return false
        if (state.flagged[cell.index]) return false
        return true
    }

    fun isFlagLegal(state: MinesweeperState, cell: Cell): Boolean {
        if (isWon(state) || isLost(state)) return false
        if (cell.index !in 0 until state.puzzle.cellCount) return false
        if (state.revealed[cell.index]) return false
        return true
    }

    fun applyAction(state: MinesweeperState, action: MinesweeperAction): MinesweeperState =
        when (action) {
            is MinesweeperAction.Reveal -> applyReveal(state, action.cell)
            is MinesweeperAction.Flag -> applyFlag(state, action.cell)
        }

    fun floodReveal(
        board: MinesweeperBoard,
        mines: List<Boolean>,
        revealed: List<Boolean>,
        flagged: List<Boolean>,
        start: Cell,
    ): List<Boolean> {
        require(mines.size == board.cellCount) { "Mine list length does not match the board" }
        require(revealed.size == board.cellCount) { "Revealed list length does not match the board" }
        require(flagged.size == board.cellCount) { "Flagged list length does not match the board" }
        require(start.index in 0 until board.cellCount) { "Start cell outside board" }
        require(!mines[start.index]) { "Cannot flood from a mine" }
        require(!flagged[start.index]) { "Cannot flood from a flagged cell" }
        if (revealed[start.index]) return revealed
        val next = revealed.toMutableList()
        val queue = ArrayDeque<Int>()
        next[start.index] = true
        queue.add(start.index)
        while (queue.isNotEmpty()) {
            val current = Cell(queue.removeFirst())
            if (adjacentMineCount(board, mines, current) != 0) continue
            for (neighbour in board.neighbours(current)) {
                val index = neighbour.index
                if (next[index] || flagged[index] || mines[index]) continue
                next[index] = true
                queue.add(index)
            }
        }
        return next.toList()
    }

    /** Cells the opening flood reveals on a fresh deal. A save must keep every one of them open. */
    fun openingFlood(puzzle: MinesweeperPuzzle, mines: List<Boolean>): List<Boolean> =
        floodReveal(
            puzzle.board,
            mines,
            List(puzzle.cellCount) { false },
            List(puzzle.cellCount) { false },
            puzzle.opening,
        )

    fun deal(puzzle: MinesweeperPuzzle): MinesweeperState {
        val mines = minesFor(puzzle)
        val revealed = openingFlood(puzzle, mines)
        return MinesweeperState(
            puzzle = puzzle,
            mines = mines,
            revealed = revealed,
            flagged = List(puzzle.cellCount) { false },
            hitMine = null,
        )
    }

    fun isWon(state: MinesweeperState): Boolean {
        if (isLost(state)) return false
        for (index in state.mines.indices) {
            if (!state.mines[index] && !state.revealed[index]) return false
        }
        return true
    }

    fun isLost(state: MinesweeperState): Boolean = state.hitMine != null

    fun applyContinue(state: MinesweeperState): MinesweeperState {
        require(isLost(state)) { "Continue only applies after failure" }
        val hit = requireNotNull(state.hitMine) { "Continue only applies after failure" }
        val revealed = state.revealed.toMutableList()
        val flagged = state.flagged.toMutableList()
        revealed[hit.index] = false
        flagged[hit.index] = true
        return state.copy(revealed = revealed.toList(), flagged = flagged.toList(), hitMine = null)
    }

    private fun applyReveal(state: MinesweeperState, cell: Cell): MinesweeperState {
        require(isRevealLegal(state, cell)) { "Illegal reveal at cell ${cell.index}" }
        if (state.mines[cell.index]) {
            val revealed = state.revealed.toMutableList()
            revealed[cell.index] = true
            return state.copy(revealed = revealed.toList(), hitMine = cell)
        }
        return state.copy(
            revealed = floodReveal(state.puzzle.board, state.mines, state.revealed, state.flagged, cell),
        )
    }

    private fun applyFlag(state: MinesweeperState, cell: Cell): MinesweeperState {
        require(isFlagLegal(state, cell)) { "Illegal flag at cell ${cell.index}" }
        val flagged = state.flagged.toMutableList()
        flagged[cell.index] = !flagged[cell.index]
        return state.copy(flagged = flagged.toList())
    }
}
