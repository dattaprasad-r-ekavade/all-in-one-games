package com.datathecodie.witgrid.engine.dotsboxes.spec

import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdge
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeOrientation
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEdgeSet
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesEngine
import com.datathecodie.witgrid.engine.dotsboxes.DotsBoxesState
import com.datathecodie.witgrid.engine.dotsboxes.DrawLine

// Board geometry used by every hand-made fixture in this package (plan 17.4 rules, not engine code):
// a board of n x n boxes has horizontal edges H(row, column) for row 0..n and column 0 until n,
// and vertical edges V(row, column) for row 0 until n and column 0..n.
// Box (r, c) is bounded by H(r, c) on top, H(r + 1, c) at the bottom, V(r, c) on the left and V(r, c + 1) on the right.
// Box numbers run row by row: box = r * n + c.

internal fun horizontal(row: Int, column: Int): DrawLine =
    DrawLine(DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column))

internal fun vertical(row: Int, column: Int): DrawLine =
    DrawLine(DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column))

/** Applies the lines in order through the public rules; each line must be legal when it is played. */
internal fun playLines(start: DotsBoxesState, vararg lines: DrawLine): DotsBoxesState =
    lines.fold(start) { state, line -> DotsBoxesEngine.applyAction(state, line) }

/** Every edge index is set in horizontal row-major then vertical row-major order. */
internal fun everyEdgeDrawn(boxRows: Int): DotsBoxesEdgeSet {
    var edges = DotsBoxesEdgeSet.emptyForBoard(boxRows)
    repeat(2 * boxRows * (boxRows + 1)) { edge -> edges = edges.withEdge(edge) }
    return edges
}

/** Plays the first legal line until the match ends, so the result is a real finished game. */
internal fun playFirstLegalUntilEnd(start: DotsBoxesState, limit: Int): Pair<DotsBoxesState, Int> {
    var state = start
    var decisions = 0
    while (DotsBoxesEngine.sideToMove(state) != null) {
        check(decisions < limit) { "Match did not end within $limit decisions" }
        state = DotsBoxesEngine.applyAction(state, DotsBoxesEngine.legalActions(state).first())
        decisions++
    }
    return Pair(state, decisions)
}
