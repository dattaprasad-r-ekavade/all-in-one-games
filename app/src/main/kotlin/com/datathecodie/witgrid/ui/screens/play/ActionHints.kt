package com.datathecodie.witgrid.ui.screens.play

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeState
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.blockescape.SlideBlock
import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Rank
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import com.datathecodie.witgrid.engine.hangman.HangmanAction
import com.datathecodie.witgrid.engine.mazepaint.MazePaintEngine
import com.datathecodie.witgrid.engine.mazepaint.MazePaintState
import com.datathecodie.witgrid.engine.mazepaint.Roll
import com.datathecodie.witgrid.engine.memory.Flip
import com.datathecodie.witgrid.engine.memory.MemoryState
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperAction
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperRules
import com.datathecodie.witgrid.engine.minesweeper.MinesweeperState
import com.datathecodie.witgrid.engine.numbermerge.NumberMergeAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.sliding.SlideTile
import com.datathecodie.witgrid.engine.sliding.SlidingState
import com.datathecodie.witgrid.engine.spider.SpiderAction
import com.datathecodie.witgrid.engine.spider.SpiderState
import com.datathecodie.witgrid.engine.wordsearch.Select
import com.datathecodie.witgrid.engine.wordsearch.WordSearchState
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import com.datathecodie.witgrid.games.mazepaint.mazePaintRollLabel
import com.datathecodie.witgrid.games.numbermerge.numberMergeSwipeLabel
import com.datathecodie.witgrid.games.yatzy.labelResource

/** Board cells to mark for a hint in an expansion game, in the numbering of that game's board. */
internal fun expansionHintCells(action: Any, state: Any): Set<Cell> = when (action) {
    is NutsBoltsAction -> setOf(Cell(action.from), Cell(action.to))
    is MinesweeperAction.Reveal -> setOf(action.cell)
    is MinesweeperAction.Flag -> setOf(action.cell)
    is Flip -> setOf(Cell(action.cell))
    is SlideTile -> setOf(Cell(action.cell))
    is SpiderAction.CardMove -> setOf(Cell(action.fromColumn), Cell(action.toColumn))
    is SpiderAction.DealRow -> emptySet()
    is CardMove -> freeCellHintCells(action, state as? FreeCellState)
    is SlideBlock -> (state as? BlockEscapeState)?.let { blockCells(it, action.block) }.orEmpty()
    is Roll -> (state as? MazePaintState)?.let {
        setOf(Cell(it.ballCell), Cell(MazePaintEngine.applyAction(it, action).ballCell))
    }.orEmpty()
    is Select -> setOf(Cell(action.start), Cell(action.end))
    is HangmanAction -> hangmanHintCells(action)
    else -> emptySet()
}

private fun hangmanHintCells(action: HangmanAction): Set<Cell> {
    val upper = action.letter.uppercaseChar()
    return if (upper in 'A'..'Z') setOf(Cell(upper - 'A')) else emptySet()
}

private fun freeCellHintCells(action: CardMove, state: FreeCellState?): Set<Cell> = when (action) {
    is CardMove.TableauToTableau -> setOf(Cell(8 + action.fromColumn), Cell(8 + action.toColumn))
    is CardMove.TableauToFreeCell -> setOf(Cell(8 + action.fromColumn), Cell(action.freeCellIndex))
    is CardMove.TableauToFoundation -> setOfNotNull(
        Cell(8 + action.fromColumn),
        state?.tableau?.getOrNull(action.fromColumn)?.lastOrNull()?.let { Cell(4 + it.suit.ordinal) },
    )
    is CardMove.FreeCellToTableau -> setOf(Cell(action.freeCellIndex), Cell(8 + action.toColumn))
    is CardMove.FreeCellToFoundation -> setOfNotNull(
        Cell(action.freeCellIndex),
        state?.freeCells?.getOrNull(action.freeCellIndex)?.let { Cell(4 + it.suit.ordinal) },
    )
    is CardMove.FreeCellToFreeCell -> setOf(Cell(action.fromIndex), Cell(action.toIndex))
}

private fun blockCells(state: BlockEscapeState, blockId: Int): Set<Cell> {
    val block = state.blocks.firstOrNull { it.id == blockId } ?: return emptySet()
    val size = state.puzzle.boardSize
    return (0 until block.length).map { part ->
        if (block.orientation == BlockOrientation.HORIZONTAL) Cell(block.row * size + block.column + part)
        else Cell((block.row + part) * size + block.column)
    }.toSet()
}

/** One sentence that names the hinted move, or null for a game that has its own text. */
@Composable
internal fun expansionHintText(action: Any, state: Any): String? = when (action) {
    is NutsBoltsAction -> stringResource(R.string.hint_nutsbolts, action.from + 1, action.to + 1)
    is MinesweeperAction.Reveal -> cellText(R.string.hint_minesweeper_open, action.cell.index, (state as? MinesweeperState)?.let { MinesweeperRules.boardFor(it.puzzle.pack).columns })
    is MinesweeperAction.Flag -> cellText(R.string.hint_minesweeper_flag, action.cell.index, (state as? MinesweeperState)?.let { MinesweeperRules.boardFor(it.puzzle.pack).columns })
    is Flip -> cellText(R.string.hint_memory, action.cell, (state as? MemoryState)?.puzzle?.width)
    is SlideTile -> (state as? SlidingState)?.let { stringResource(R.string.hint_sliding, it.tiles[action.cell]) }
    is SpiderAction.CardMove -> columnMoveText((state as? SpiderState)?.tableau, action.fromColumn, action.cardIndex, action.toColumn)
    is SpiderAction.DealRow -> stringResource(R.string.hint_spider_deal)
    is CardMove.TableauToTableau -> columnMoveText((state as? FreeCellState)?.tableau, action.fromColumn, action.cardIndex, action.toColumn)
    is CardMove.TableauToFreeCell -> stringResource(R.string.hint_freecell_park, action.fromColumn + 1)
    is CardMove.TableauToFoundation -> stringResource(R.string.hint_freecell_column_up, action.fromColumn + 1)
    is CardMove.FreeCellToTableau -> stringResource(R.string.hint_freecell_unpark, action.freeCellIndex + 1, action.toColumn + 1)
    is CardMove.FreeCellToFoundation -> stringResource(R.string.hint_freecell_cell_up, action.freeCellIndex + 1)
    is CardMove.FreeCellToFreeCell -> stringResource(R.string.hint_freecell_cells, action.fromIndex + 1, action.toIndex + 1)
    is SlideBlock -> slideBlockText(action, state as? BlockEscapeState)
    is Roll -> stringResource(R.string.hint_sentence, stringResource(mazePaintRollLabel(action.direction)))
    is NumberMergeAction -> stringResource(R.string.hint_sentence, stringResource(numberMergeSwipeLabel(action)))
    is YatzyAction.Score -> stringResource(R.string.hint_yatzy_score, stringResource(action.category.labelResource()))
    is YatzyAction.Roll -> yatzyRollText(action, state as? YatzyState)
    is Select -> wordSearchHintText(action, state as? WordSearchState)
    is HangmanAction -> stringResource(R.string.hint_hangman, action.letter.uppercaseChar().toString())
    else -> null
}

/** Names the first card of the run, because the cards above it move too. */
@Composable
private fun columnMoveText(tableau: List<List<Card>>?, fromColumn: Int, cardIndex: Int, toColumn: Int): String? {
    val column = tableau?.getOrNull(fromColumn) ?: return null
    val start = if (cardIndex < 0) column.lastIndex else cardIndex
    val card = column.getOrNull(start) ?: return null
    val resource = if (start == column.lastIndex) R.string.hint_move_card else R.string.hint_move_run
    return stringResource(
        resource,
        stringResource(klondikeRankResource(Rank.fromValue(card.rank))),
        stringResource(klondikeSuitResource(card.suit)),
        fromColumn + 1,
        toColumn + 1,
    )
}

@Composable
private fun cellText(resource: Int, cell: Int, columns: Int?): String? =
    columns?.let { stringResource(resource, cell / it + 1, cell % it + 1) }

@Composable
private fun slideBlockText(action: SlideBlock, state: BlockEscapeState?): String? {
    val block = state?.blocks?.firstOrNull { it.id == action.block } ?: return null
    val horizontal = block.orientation == BlockOrientation.HORIZONTAL
    val steps = kotlin.math.abs(action.steps)
    if (block.isKey && block.column + action.steps >= state.puzzle.boardSize) {
        return stringResource(R.string.hint_blockescape_exit)
    }
    val resource = when {
        horizontal && action.steps > 0 -> R.string.hint_blockescape_right
        horizontal -> R.string.hint_blockescape_left
        action.steps > 0 -> R.string.hint_blockescape_down
        else -> R.string.hint_blockescape_up
    }
    return stringResource(resource, steps)
}

@Composable
private fun yatzyRollText(action: YatzyAction.Roll, state: YatzyState?): String? {
    val dice = state?.dice ?: return null
    val kept = dice.filterIndexed { index, _ -> action.keepMask and (1 shl index) != 0 }
    return if (kept.isEmpty()) {
        stringResource(R.string.hint_yatzy_roll_all)
    } else {
        stringResource(R.string.hint_yatzy_keep, kept.sorted().joinToString())
    }
}

@Composable
private fun wordSearchHintText(action: Select, state: WordSearchState?): String? {
    val puzzle = state?.puzzle ?: return null
    if (action.start !in 0 until puzzle.cellCount || action.end !in 0 until puzzle.cellCount) return null
    val width = puzzle.width
    val startRow = action.start / width
    val startColumn = action.start % width
    val endRow = action.end / width
    val endColumn = action.end % width
    val rowDistance = endRow - startRow
    val columnDistance = endColumn - startColumn
    if (rowDistance != 0 && columnDistance != 0 &&
        kotlin.math.abs(rowDistance) != kotlin.math.abs(columnDistance)
    ) {
        return null
    }
    val rowStep = rowDistance.compareTo(0)
    val columnStep = columnDistance.compareTo(0)
    val steps = maxOf(kotlin.math.abs(rowDistance), kotlin.math.abs(columnDistance))
    val letters = buildString(steps + 1) {
        repeat(steps + 1) { offset ->
            append(puzzle.rows[startRow + rowStep * offset][startColumn + columnStep * offset])
        }
    }
    val word = puzzle.words.firstOrNull { it == letters || it == letters.reversed() } ?: return null
    return stringResource(R.string.hint_wordsearch, word, startRow + 1, startColumn + 1, endRow + 1, endColumn + 1)
}
