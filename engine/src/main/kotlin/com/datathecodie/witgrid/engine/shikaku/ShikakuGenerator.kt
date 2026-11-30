package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Builds seeded, unique Shikaku puzzles with a guess-free technique grade. */
object ShikakuGenerator {
    private const val MAX_ATTEMPTS = 5_000
    private const val SPLIT_WHEN_IN_RANGE_BOUND = 4

    /** Creates a puzzle in [pack], using only the supplied deterministic random stream. */
    fun generate(rng: SplitMix64, pack: Pack): ShikakuPuzzle {
        val size = ShikakuPackBands.sizeForPack(pack)
        val areaBand = areaBandForPack(pack)
        val requiredTechniqueRank = minimumTechniqueRankForPack(pack)

        repeat(MAX_ATTEMPTS) {
            val candidate = createCandidate(size, pack, areaBand, rng)

            // grade independently enforces countSolutions(candidate, limit = 2) == 1.
            val grade = try {
                ShikakuTechniqueSolver.grade(candidate)
            } catch (_: IllegalArgumentException) {
                return@repeat
            }
            val hardestRank = grade.hardestTechnique?.difficultyRank ?: 0
            if (hardestRank < requiredTechniqueRank) return@repeat

            val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
            val storedGrade = ShikakuGradeCodec.encode(grade)
            return ShikakuPuzzle(
                id = "SH-${pack.name}-$idSuffix",
                size = size,
                clues = candidate.clues,
                solution = candidate.solution,
                pack = pack,
                storedGrade = storedGrade,
            )
        }

        throw IllegalStateException(
            "Failed to generate a unique, technique-solvable $pack Shikaku puzzle after $MAX_ATTEMPTS attempts",
        )
    }

    private fun createCandidate(
        size: Int,
        pack: Pack,
        areaBand: AreaBand,
        rng: SplitMix64,
    ): ShikakuPuzzle {
        val rectangles = ArrayList<Rectangle>()
        partition(
            top = 0,
            left = 0,
            height = size,
            width = size,
            areaBand = areaBand,
            rng = rng,
            rectangles = rectangles,
        )

        val clueCells = rectangles.map { rectangle ->
            val offset = rng.nextInt(rectangle.area)
            (rectangle.top + offset / rectangle.width) * size + rectangle.left + offset % rectangle.width
        }
        val clueOrder = rectangles.indices.sortedBy { clueCells[it] }
        val clues = MutableList<Int?>(size * size) { null }
        val solution = MutableList(size * size) { 0 }

        clueOrder.forEachIndexed { clueIndex, rectangleIndex ->
            val rectangle = rectangles[rectangleIndex]
            val rectangleId = clueIndex + 1
            clues[clueCells[rectangleIndex]] = rectangle.area
            for (row in rectangle.top until rectangle.top + rectangle.height) {
                for (column in rectangle.left until rectangle.left + rectangle.width) {
                    solution[row * size + column] = rectangleId
                }
            }
        }

        return ShikakuPuzzle(
            id = "SH-CANDIDATE-${pack.name}",
            size = size,
            clues = clues,
            solution = solution,
            pack = pack,
            storedGrade = "single-fitting-rectangle:1",
        )
    }

    private fun partition(
        top: Int,
        left: Int,
        height: Int,
        width: Int,
        areaBand: AreaBand,
        rng: SplitMix64,
        rectangles: MutableList<Rectangle>,
    ) {
        val area = height * width
        if (area == 1) {
            rectangles.add(Rectangle(top, left, height, width))
            return
        }
        val splitSmallRegion = area >= areaBand.minimum && rng.nextInt(SPLIT_WHEN_IN_RANGE_BOUND) == 0
        if (area <= areaBand.maximum && !splitSmallRegion) {
            rectangles.add(Rectangle(top, left, height, width))
            return
        }

        val splitRows = when {
            height == 1 -> false
            width == 1 -> true
            else -> rng.nextInt(2) == 0
        }
        if (splitRows) {
            val firstHeight = 1 + rng.nextInt(height - 1)
            partition(top, left, firstHeight, width, areaBand, rng, rectangles)
            partition(top + firstHeight, left, height - firstHeight, width, areaBand, rng, rectangles)
        } else {
            val firstWidth = 1 + rng.nextInt(width - 1)
            partition(top, left, height, firstWidth, areaBand, rng, rectangles)
            partition(top, left + firstWidth, height, width - firstWidth, areaBand, rng, rectangles)
        }
    }

    private fun areaBandForPack(pack: Pack): AreaBand = when (pack) {
        Pack.EASY -> AreaBand(minimum = 1, maximum = 6)
        Pack.MEDIUM -> AreaBand(minimum = 2, maximum = 10)
        Pack.HARD -> AreaBand(minimum = 3, maximum = 15)
        Pack.EXPERT -> AreaBand(minimum = 4, maximum = 20)
    }

    private fun minimumTechniqueRankForPack(pack: Pack): Int = when (pack) {
        Pack.EASY -> 0
        Pack.MEDIUM -> 1
        Pack.HARD, Pack.EXPERT -> 2
    }

    private data class AreaBand(val minimum: Int, val maximum: Int)

    private data class Rectangle(val top: Int, val left: Int, val height: Int, val width: Int) {
        val area: Int get() = height * width
    }
}
