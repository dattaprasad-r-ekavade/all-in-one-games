package com.datathecodie.witgrid.engine.blockescape

import com.datathecodie.witgrid.engine.core.PlayBankLine

object BlockEscapeCodec {
    fun encodePayload(boardSize: Int, blocks: List<BlockEscapeBlock>): String {
        BlockEscapeRules.validateLayout(boardSize, blocks)
        return blocks.joinToString(";") { block ->
            "${block.id},${block.row},${block.column},${block.length},${block.orientation.name},${if (block.isKey) 1 else 0}"
        }
    }

    fun decodePayload(boardSize: Int, payload: String): List<BlockEscapeBlock> {
        require(payload.isNotBlank()) { "Layout payload must not be blank" }
        val blocks = payload.split(';').map { encoded ->
            val fields = encoded.split(',')
            require(fields.size == 6) { "Each block must have six fields" }
            val id = fields[0].toIntOrNull() ?: throw IllegalArgumentException("Invalid block id")
            val row = fields[1].toIntOrNull() ?: throw IllegalArgumentException("Invalid block row")
            val column = fields[2].toIntOrNull() ?: throw IllegalArgumentException("Invalid block column")
            val length = fields[3].toIntOrNull() ?: throw IllegalArgumentException("Invalid block length")
            val orientation = try {
                BlockOrientation.valueOf(fields[4])
            } catch (exception: IllegalArgumentException) {
                throw IllegalArgumentException("Invalid block orientation", exception)
            }
            val isKey = when (fields[5]) {
                "0" -> false
                "1" -> true
                else -> throw IllegalArgumentException("Invalid key marker")
            }
            BlockEscapeBlock(id, row, column, length, orientation, isKey)
        }
        BlockEscapeRules.validateLayout(boardSize, blocks)
        return blocks
    }

    fun decodeLine(line: String): BlockEscapePuzzle {
        val bank = PlayBankLine.decode(line)
        val boardSize = BlockEscapeRules.boardSizeFor(bank.pack)
        require(bank.size > 0) { "Layout must contain blocks" }
        val blocks = decodePayload(boardSize, bank.payload)
        require(blocks.size <= BlockEscapeSearch.MAX_BLOCKS) { "Layout has too many blocks" }
        require(blocks.size == bank.size) { "Bank size must equal the block count" }
        return BlockEscapePuzzle(bank.id, bank.pack, bank.difficulty, boardSize, blocks)
    }

    fun encodePuzzle(puzzle: BlockEscapePuzzle): String = PlayBankLine(
        id = puzzle.bankId,
        size = puzzle.blocks.size,
        payload = encodePayload(puzzle.boardSize, puzzle.blocks),
        pack = puzzle.pack,
        difficulty = puzzle.difficulty,
    ).encode()
}
