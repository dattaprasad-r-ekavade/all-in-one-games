package com.datathecodie.witgrid.engine.wordsearch

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/** Seeded grid construction using only words from the selected theme. */
object WordSearchGenerator {
    private const val MAX_PUZZLE_ATTEMPTS = 100
    private const val PLACEMENT_TRIES_PER_WORD = 300
    private val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"

    /** Fallback theme for pure-engine callers; app and bank generation can supply F5 theme words. */
    val DEFAULT_WORDS: List<String> = listOf(
        "ant", "apple", "badger", "bear", "berry", "bird", "blue", "bread", "bridge", "brook",
        "butter", "cabin", "cactus", "camel", "carrot", "cedar", "cheese", "cherry", "cloud",
        "cocoa", "copper", "coral", "crane", "creek", "dance", "daisy", "dolphin", "donkey",
        "dragon", "eagle", "earth", "elbow", "falcon", "feather", "fern", "field", "flame",
        "forest", "garden", "garlic", "glacier", "grape", "grass", "hamster", "harbor", "hazel",
        "heron", "honey", "island", "jacket", "jaguar", "jasmine", "jelly", "jungle", "kernel",
        "kitten", "ladder", "lagoon", "lemon", "lizard", "maple", "marble", "meadow", "melon",
        "monkey", "moss", "mountain", "muffin", "nectar", "ocean", "olive", "otter", "panda",
        "peach", "peanut", "pepper", "pigeon", "planet", "plum", "rabbit", "raven", "river",
        "robin", "sail", "salmon", "sandal", "scooter", "shadow", "shell", "silver", "sparrow",
        "spider", "sprout", "squirrel", "stone", "sunset", "tiger", "tomato", "tulip", "turtle",
        "valley", "violet", "walnut", "water", "willow", "winter", "zebra",
    )

    data class PackConfig(
        val gridSize: Int,
        val wordCount: Int,
        val difficulty: String,
        val allowedDirections: Set<WordSearchDirection>,
    )

    fun configFor(pack: Pack): PackConfig = when (pack) {
        Pack.EASY -> PackConfig(
            8,
            5,
            "d1",
            setOf(WordSearchDirection.EAST, WordSearchDirection.SOUTH),
        )
        Pack.MEDIUM -> PackConfig(
            10,
            7,
            "d2",
            setOf(
                WordSearchDirection.EAST,
                WordSearchDirection.SOUTH,
                WordSearchDirection.SOUTH_EAST,
                WordSearchDirection.SOUTH_WEST,
            ),
        )
        Pack.HARD -> PackConfig(
            12,
            9,
            "d3",
            setOf(
                WordSearchDirection.EAST,
                WordSearchDirection.SOUTH,
                WordSearchDirection.SOUTH_EAST,
                WordSearchDirection.SOUTH_WEST,
                WordSearchDirection.WEST,
                WordSearchDirection.NORTH,
            ),
        )
        Pack.EXPERT -> PackConfig(14, 11, "d4", WordSearchDirection.entries.toSet())
    }

    fun generate(
        rng: SplitMix64,
        pack: Pack,
        themeWords: List<String>,
        forbiddenWords: Set<String> = emptySet(),
    ): WordSearchPuzzle {
        val config = configFor(pack)
        val blocked = forbiddenWords.map { it.uppercase() }.toSet()
        val candidates = themeWords.map { it.uppercase() }.distinct().filter { word ->
            word.length in 3..config.gridSize && word.all { it in 'A'..'Z' } && word !in blocked
        }
        require(candidates.size >= config.wordCount) { "Theme must contain at least ${config.wordCount} fitting words" }
        repeat(MAX_PUZZLE_ATTEMPTS) {
            val words = shuffled(candidates, rng).take(config.wordCount)
            val letters = Array(config.gridSize * config.gridSize) { '\u0000' }
            // A pack fits in one bit mask, so shared cells can retain every placement they belong to.
            val placementsByCell = IntArray(letters.size)
            val placedWords = ArrayList<String>(config.wordCount)
            for ((index, word) in words.withIndex()) {
                if (place(word, letters, config, rng, placementsByCell, 1 shl index)) {
                    placedWords += word
                }
            }
            if (placedWords.size != config.wordCount) return@repeat

            for (cell in letters.indices) {
                if (letters[cell] == '\u0000') letters[cell] = alphabet[rng.nextInt(alphabet.length)]
            }
            val rows = letters.toList().chunked(config.gridSize).map { row -> row.joinToString("") }
            if (containsAccidentalBlockedWord(rows, config.gridSize, blocked, placementsByCell)) return@repeat

            val idSuffix = rng.nextLong().toULong().toString(16).padStart(16, '0')
            return WordSearchPuzzle(
                bankId = "WS-${pack.name}-$idSuffix",
                pack = pack,
                difficulty = config.difficulty,
                rows = rows,
                words = placedWords,
                allowedDirections = config.allowedDirections,
            )
        }
        throw IllegalStateException("Failed to generate a Word Search puzzle for pack $pack")
    }

    /**
     * True when the grid has the pack's size, word count and directions, and every blocked word in it
     * is inside a listed word.
     */
    fun isInPack(puzzle: WordSearchPuzzle, forbiddenWords: Set<String>): Boolean {
        val config = configFor(puzzle.pack)
        if (puzzle.width != config.gridSize || puzzle.height != config.gridSize) return false
        if (puzzle.words.size != config.wordCount || puzzle.allowedDirections != config.allowedDirections) return false
        val blocked = forbiddenWords.map { it.uppercase() }.toSet()
        if (puzzle.words.any { it in blocked }) return false
        // A listed word is placed once. A second copy is filler, so it must not cover a blocked word.
        val listed = puzzle.words.mapNotNull { word ->
            occurrences(puzzle, setOf(word), puzzle.allowedDirections).map { it.toSet() }.distinct().singleOrNull()
        }
        return occurrences(puzzle, blocked.filter { it.length >= 3 }.toSet(), WordSearchDirection.entries)
            .all { cells -> listed.any { it.containsAll(cells) } }
    }

    private fun occurrences(
        puzzle: WordSearchPuzzle,
        words: Set<String>,
        directions: Collection<WordSearchDirection>,
    ): List<List<Int>> {
        val found = ArrayList<List<Int>>()
        for (start in 0 until puzzle.cellCount) {
            for (direction in directions) {
                val run = StringBuilder()
                val cells = ArrayList<Int>()
                while (true) {
                    val cell = direction.step(start, cells.size, puzzle.width, puzzle.height) ?: break
                    cells.add(cell)
                    run.append(puzzle.rows[cell / puzzle.width][cell % puzzle.width])
                    if (run.toString() in words) found.add(cells.toList())
                }
            }
        }
        return found
    }

    private fun place(
        word: String,
        letters: Array<Char>,
        config: PackConfig,
        rng: SplitMix64,
        placementsByCell: IntArray,
        placementBit: Int,
    ): Boolean {
        val width = config.gridSize
        val directionList = config.allowedDirections.toList()
        repeat(PLACEMENT_TRIES_PER_WORD) {
            val start = rng.nextInt(letters.size)
            val direction = directionList[rng.nextInt(directionList.size)]
            val cells = word.indices.map { offset -> direction.step(start, offset, width, width) ?: return@map null }
            if (cells.any { it == null }) return@repeat
            val positions = cells.filterNotNull()
            if (positions.indices.any { index ->
                    val existing = letters[positions[index]]
                    existing != '\u0000' && existing != word[index]
                }
            ) return@repeat
            for ((index, cell) in positions.withIndex()) {
                letters[cell] = word[index]
                placementsByCell[cell] = placementsByCell[cell] or placementBit
            }
            return true
        }
        return false
    }

    private fun containsAccidentalBlockedWord(
        rows: List<String>,
        width: Int,
        words: Set<String>,
        placementsByCell: IntArray,
    ): Boolean {
        if (words.isEmpty()) return false
        for (start in 0 until width * rows.size) {
            for (direction in WordSearchDirection.entries) {
                val run = StringBuilder()
                var cell = start
                var sharedPlacements = placementsByCell[start]
                while (true) {
                    val row = cell / width
                    val column = cell % width
                    run.append(rows[row][column])
                    // Any shared bit means one placed word accounts for the entire run.
                    sharedPlacements = sharedPlacements and placementsByCell[cell]
                    if (sharedPlacements == 0 && run.length >= 3 && run.toString() in words) return true
                    cell = direction.step(start, run.length, width, rows.size) ?: break
                }
            }
        }
        return false
    }

    private fun <T> shuffled(values: List<T>, rng: SplitMix64): List<T> {
        val result = values.toMutableList()
        for (index in result.indices) {
            val swapIndex = index + rng.nextInt(result.size - index)
            val held = result[index]
            result[index] = result[swapIndex]
            result[swapIndex] = held
        }
        return result
    }
}
