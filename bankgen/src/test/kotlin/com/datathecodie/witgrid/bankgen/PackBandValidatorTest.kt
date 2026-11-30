package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.blockescape.BlockEscapeBlock
import com.datathecodie.witgrid.engine.blockescape.BlockEscapeEngine
import com.datathecodie.witgrid.engine.blockescape.BlockEscapePuzzle
import com.datathecodie.witgrid.engine.blockescape.BlockOrientation
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.engine.wordsearch.WordSearchEngine
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Levels that can be won but do not belong in their pack. */
class PackBandValidatorTest {
    @Test
    fun blockEscapeRejectsAnEasyWinInExpertAndABoardWithTooManyPositions() {
        val key = BlockEscapeBlock(0, 2, 0, 2, BlockOrientation.HORIZONTAL, isKey = true)
        rejects("blockescape", expertBoard(listOf(key)), Pack.EXPERT)

        val wide = (0 until 7).flatMap { row ->
            listOf(0, 2).map { column ->
                BlockEscapeBlock(row * 2 + column / 2, row, column, 2, BlockOrientation.HORIZONTAL, isKey = row == 2 && column == 0)
            }
        }
        rejects("blockescape", expertBoard(wide), Pack.EXPERT)
    }

    @Test
    fun blockEscapeCodecRejectsMoreBlocksThanTheSearchSupports() {
        val blocks = (0 until 7).flatMap { row ->
            listOf(0, 2, 4).map { column ->
                BlockEscapeBlock(row * 3 + column / 2, row, column, 2, BlockOrientation.HORIZONTAL, isKey = row == 2 && column == 4)
            }
        } + BlockEscapeBlock(21, 0, 6, 2, BlockOrientation.VERTICAL)
        val line = expertBoard(blocks)
        assertThrows(IllegalArgumentException::class.java) { BlockEscapeEngine.decodePuzzle(line) }
    }

    @Test
    fun slidingRejectsAOneSlideBoard() {
        rejects("sliding", "SL-EASY-fixture|3|1,2,3,4,5,6,7,0,8|EASY|d1", Pack.EASY)
    }

    @Test
    fun movedDealsOfAnotherPackAreRejected() {
        val freeCell = PlayBankLine.decode(game("freecell").generateLine(7L, Pack.EASY))
        rejects("freecell", freeCell.copy(pack = Pack.EXPERT, difficulty = "d4").encode(), Pack.EXPERT)

        val memory = PlayBankLine.decode(game("memory").generateLine(7L, Pack.EASY))
        rejects("memory", memory.copy(pack = Pack.MEDIUM, difficulty = "d2").encode(), Pack.MEDIUM)
    }

    @Test
    fun wordSearchRejectsABlockedWordInTheFillerAndAGridOfAnotherPack() {
        val line = game("wordsearch").generateLine(7L, Pack.EASY)
        val parts = PlayBankLine.decode(line)
        rejects("wordsearch", parts.copy(pack = Pack.MEDIUM, difficulty = "d2").encode(), Pack.MEDIUM)

        val puzzle = WordSearchEngine.decodePuzzle(line)
        val blocked = WordCuration.readCuration("block-list.txt").map { it.uppercase() }
            .first { it.length in 3..puzzle.width && it.all { letter -> letter in 'A'..'Z' } && it !in puzzle.words }
        val replaced = puzzle.rows.indices.firstNotNullOf { row ->
            val rows = puzzle.rows.toMutableList()
            rows[row] = blocked + rows[row].drop(blocked.length)
            runCatching { puzzle.copy(rows = rows) }.getOrNull()
        }
        rejects("wordsearch", WordSearchEngine.encodePuzzle(replaced), Pack.EASY)
    }

    private fun expertBoard(blocks: List<BlockEscapeBlock>): String =
        BlockEscapeEngine.encodePuzzle(BlockEscapePuzzle("BE-EXPERT-fixture", Pack.EXPERT, "d4", 7, blocks))

    private fun rejects(gameId: String, line: String, pack: Pack) {
        val failure = assertThrows(IllegalArgumentException::class.java) { game(gameId).validateLine(line, pack) }
        assertTrue(failure.message.orEmpty().contains("not winnable"), failure.message)
    }

    private fun game(id: String): BankGame = registeredBankGames().single { it.id == id }
}
