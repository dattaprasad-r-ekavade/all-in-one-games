package com.datathecodie.witgrid.engine.shikaku

import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.Technique

/** Stable Shikaku technique IDs, names, and relative difficulty ranks. */
internal object ShikakuTechniques {
    val SINGLE_FITTING_RECTANGLE = Technique("single-fitting-rectangle", "Single fitting rectangle", 0)
    val CELL_REACHABILITY = Technique("cell-reachability", "Cell reachable by one clue", 1)
    val PLACEMENT_OVERLAP = Technique("placement-overlap", "Overlap of all placements", 2)

    val all: List<Technique> = listOf(
        SINGLE_FITTING_RECTANGLE,
        CELL_REACHABILITY,
        PLACEMENT_OVERLAP,
    )

    fun byId(id: String): Technique? = all.firstOrNull { it.id == id }
}

/** Encodes and validates the technique and hint-count metadata stored in Shikaku bank lines. */
object ShikakuGradeCodec {
    /** Encodes the hardest technique and number of hint steps; a solved-in-place board uses `none:0`. */
    fun encode(grade: Grade): String {
        val techniqueId = grade.hardestTechnique?.id ?: "none"
        require(grade.hardestTechnique == null || ShikakuTechniques.byId(techniqueId) != null) {
            "Unknown Shikaku technique ID"
        }
        return "$techniqueId:${grade.stepCount}"
    }

    /** Rejects malformed step counts and techniques not supported by this lane. */
    fun validate(value: String) {
        val fields = value.split(':')
        require(fields.size == 2) { "Shikaku grade must be technique-id:step-count" }
        val stepCount = requireNotNull(fields[1].toIntOrNull()) { "Invalid Shikaku grade step count" }
        require(stepCount >= 0) { "Shikaku grade step count must not be negative" }
        if (stepCount == 0) {
            require(fields[0] == "none") { "A zero-step Shikaku grade must use the none technique" }
        } else {
            require(ShikakuTechniques.byId(fields[0]) != null) { "Unknown Shikaku technique ID" }
        }
    }
}
