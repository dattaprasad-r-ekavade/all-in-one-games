package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.BankLine

/** Compact bank codec: comma-separated clue areas and rectangle IDs in row-major order. */
object ShikakuCodec {
    /** Payload cells are `.` or a positive rectangle area; solution cells are one-based clue IDs. */
    fun decode(line: String): ShikakuPuzzle {
        val bankLine = BankLine.decode(line)
        ShikakuGradeCodec.validate(bankLine.grade)
        require(bankLine.size in SHIKAKU_SUPPORTED_SIZES) {
            "Unsupported Shikaku board size: ${bankLine.size}"
        }
        require(ShikakuPackBands.sizeForPack(bankLine.pack) == bankLine.size) {
            "Shikaku pack must match its board size"
        }
        val cellCount = bankLine.size * bankLine.size
        val clueTokens = bankLine.payload.split(',')
        val solutionTokens = bankLine.solution.split(',')
        require(clueTokens.size == cellCount) { "Shikaku payload needs one token per cell" }
        require(solutionTokens.size == cellCount) { "Shikaku solution needs one token per cell" }
        val clues = clueTokens.map { token ->
            if (token == ".") null else token.toIntOrNull()?.also {
                require(it in 1..cellCount) { "Shikaku clue area outside 1..$cellCount" }
            } ?: throw IllegalArgumentException("Shikaku clues must be . or positive areas")
        }
        val solution = solutionTokens.map { token ->
            token.toIntOrNull()?.also { require(it > 0) { "Shikaku solution IDs must be positive" } }
                ?: throw IllegalArgumentException("Shikaku solution must contain positive rectangle IDs")
        }
        val puzzle = ShikakuPuzzle(
            id = bankLine.id,
            size = bankLine.size,
            clues = clues,
            solution = solution,
            pack = bankLine.pack,
            storedGrade = bankLine.grade,
        )
        require(ShikakuRules.isValidSolution(puzzle)) { "Shikaku stored solution violates rectangle rules" }
        return puzzle
    }

    /** Encodes a valid puzzle as one canonical shared bank line. */
    fun encode(puzzle: ShikakuPuzzle): String {
        ShikakuGradeCodec.validate(puzzle.storedGrade)
        require(ShikakuRules.isValidSolution(puzzle)) { "Shikaku stored solution violates rectangle rules" }
        return BankLine(
            id = puzzle.id,
            size = puzzle.size,
            payload = puzzle.clues.joinToString(",") { it?.toString() ?: "." },
            solution = puzzle.solution.joinToString(","),
            pack = puzzle.pack,
            grade = puzzle.storedGrade,
        ).encode()
    }
}
