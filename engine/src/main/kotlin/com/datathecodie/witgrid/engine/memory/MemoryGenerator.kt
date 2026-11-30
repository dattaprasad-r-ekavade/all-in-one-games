package com.datathecodie.witgrid.engine.memory

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Pack sizing and reproducible seeded deal creation for Memory Pairs. */
object MemoryGenerator {
    data class PackConfig(
        val width: Int,
        val height: Int,
        val difficulty: String,
        val flipLimit: Int?,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(4, 4, "d1", null)
        Pack.MEDIUM -> PackConfig(4, 6, "d2", null)
        Pack.HARD -> PackConfig(5, 6, "d3", 36)
        Pack.EXPERT -> PackConfig(6, 6, "d4", 42)
    }

    /** True when the board and the flip limit are those of the pack. */
    fun isInPack(puzzle: MemoryPuzzle): Boolean {
        val config = configFor(puzzle.pack)
        return puzzle.width == config.width && puzzle.height == config.height && puzzle.flipLimit == config.flipLimit
    }

    fun generate(rng: SplitMix64, pack: Pack): MemoryPuzzle {
        val config = configFor(pack)
        val seed = rng.nextLong()
        val id = "ME-${pack.name}-${seed.toULong().toString(16).padStart(16, '0')}"
        return MemoryPuzzle(
            bankId = id,
            pack = pack,
            difficulty = config.difficulty,
            width = config.width,
            height = config.height,
            seed = seed,
            flipLimit = config.flipLimit,
        )
    }
}
