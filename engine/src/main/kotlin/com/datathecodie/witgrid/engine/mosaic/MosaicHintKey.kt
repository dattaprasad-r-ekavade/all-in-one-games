package com.datathecodie.witgrid.engine.mosaic

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class MosaicHintKey(override val id: String, override val english: String) : HintKey {
    EMPTY_AREA("hint_mosaic_empty_area", "A clue of 0 means every cell in its 3x3 area must be crossed."),
    FULL_AREA("hint_mosaic_full_area", "A clue of %1\$s in an area of %2\$s cells means every cell in its 3x3 area must be filled."),
    REMAINING_ZERO("hint_mosaic_remaining_zero", "A clue of %1\$s already has all its filled cells, so its remaining unknown cells must be crossed."),
    REMAINING_ALL("hint_mosaic_remaining_all", "A clue of %1\$s needs %2\$s more filled cells and has only %2\$s unknown cells left, so they must all be filled."),
    OVERLAP_EQUAL("hint_mosaic_overlap_equal", "The clues at row %1\$s, column %2\$s and row %3\$s, column %4\$s both have a remaining fill count of %5\$s, and all unmarked cells in the first area are shared, so cross the unmarked cells exclusive to the second area."),
    OVERLAP_FILL("hint_mosaic_overlap_fill", "The clues at row %1\$s, column %2\$s and row %3\$s, column %4\$s overlap, and the second clue needs more fills by exactly the number of unmarked cells exclusive to the second area, so fill all unmarked cells exclusive to the second area%5\$s"),
    OVERLAP_SUFFIX("hint_mosaic_overlap_suffix", " and cross all unmarked cells exclusive to the first area."),
    PERIOD("hint_mosaic_period", ".");
}
