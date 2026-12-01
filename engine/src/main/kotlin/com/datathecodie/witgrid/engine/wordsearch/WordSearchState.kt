package com.datathecodie.witgrid.engine.wordsearch

/** In-progress word search; found words are stored in puzzle-list order by the rules. */
data class WordSearchState(
    val puzzle: WordSearchPuzzle,
    val foundWords: Set<String>,
    val foundLines: Map<String, Select> = foundWords.associateWith { word ->
        requireNotNull(WordSearchSolver.findSelection(puzzle, word))
    },
)
