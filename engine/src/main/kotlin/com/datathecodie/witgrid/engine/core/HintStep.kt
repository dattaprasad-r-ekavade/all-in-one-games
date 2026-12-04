package com.datathecodie.witgrid.engine.core

/**
 * One logical deduction with a one-sentence [explanation] and ordered, absolute [moves].
 * [cells] identifies the evidence to highlight and may differ from the move targets.
 * Callers must supply immutable lists and retain no mutable aliases to them.
 */
data class HintStep(
    val technique: Technique,
    val cells: List<Cell>,
    val message: HintText,
    val moves: List<Move>,
) {
    /** Legacy path for solvers that have not migrated to keyed hint templates yet. */
    constructor(
        technique: Technique,
        cells: List<Cell>,
        explanation: String,
        moves: List<Move>,
    ) : this(technique, cells, HintText(RawEnglish(explanation)), moves)

    val explanation: String
        get() = message.english()

    init {
        require(cells.isNotEmpty()) { "A hint must highlight its evidence" }
        require(message.english().isNotBlank()) { "A hint must explain its deduction" }
        require(moves.isNotEmpty()) { "A hint must make progress" }
    }
}
