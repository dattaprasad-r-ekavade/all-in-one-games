package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds seeded, unique Shikaku puzzles whose clues solve with single-placement deductions. */
object ShikakuGenerator {
    private const val MAX_BAND_LENGTH = 2

    /** Creates a puzzle in [pack], using only the supplied deterministic random stream. */
    fun generate(rng: SplitMix64, pack: Pack): ShikakuPuzzle {
        val size = ShikakuPackBands.sizeForPack(pack)
        val rowBands = randomBandLengths(size, rng)
        val columnBands = randomBandLengths(size, rng)
        val clues = MutableList<Int?>(size * size) { null }
        val solution = MutableList(size * size) { 0 }

        // Top-left clues plus one- or two-cell bands make each tile force the next fitting placement.
        var rowStart = 0
        var rectangleId = 0
        for (bandHeight in rowBands) {
            var columnStart = 0
            for (bandWidth in columnBands) {
                rectangleId++
                val clueCell = rowStart * size + columnStart
                clues[clueCell] = bandHeight * bandWidth
                for (row in rowStart until rowStart + bandHeight) {
                    for (column in columnStart until columnStart + bandWidth) {
                        solution[row * size + column] = rectangleId
                    }
                }
                columnStart += bandWidth
            }
            rowStart += bandHeight
        }

        val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
        val stepCount = clues.count { area -> area != null && area > 1 }
        val grade = "${ShikakuTechniques.SINGLE_FITTING_RECTANGLE.id}:$stepCount"
        val puzzle = ShikakuPuzzle(
            id = "SH-${pack.name}-$idSuffix",
            size = size,
            clues = clues,
            solution = solution,
            pack = pack,
            storedGrade = grade,
        )

        check(ShikakuGradeCodec.encode(ShikakuTechniqueSolver.grade(puzzle)) == grade) {
            "Generated Shikaku puzzle did not match its stored technique grade"
        }
        return puzzle
    }

    private fun randomBandLengths(size: Int, rng: SplitMix64): List<Int> {
        // Start with two cells so every pack begins with a forced, multi-cell rectangle.
        val lengths = arrayListOf(MAX_BAND_LENGTH)
        var remaining = size - MAX_BAND_LENGTH
        while (remaining > 0) {
            val maximum = minOf(MAX_BAND_LENGTH, remaining)
            val bandLength = rng.nextInt(maximum) + 1
            lengths.add(bandLength)
            remaining -= bandLength
        }
        return lengths
    }
}
