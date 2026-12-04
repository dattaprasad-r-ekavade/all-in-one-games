package com.datathecodie.witgrid.engine.crowns

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class CrownsHintKey(override val id: String, override val english: String) : HintKey {
    TOUCH("hint_crowns_touch", "A crown excludes every cell that touches it, including diagonals."),
    REGION_SINGLE("hint_crowns_region_single", "Region %1\$s has only one legal cell, so place a crown there."),
    REGION_LINE("hint_crowns_region_line", "Region %1\$s is confined to %2\$s %3\$s, so other regions cannot use that line."),
    REGIONS_ROWS("hint_crowns_regions_rows", "Regions %1\$s can place their crowns only in rows %2\$s, so other regions cannot use those rows."),
    REGIONS_COLUMNS("hint_crowns_regions_columns", "Regions %1\$s can place their crowns only in columns %2\$s, so other regions cannot use those columns."),
    AND_SEPARATOR("hint_crowns_and_separator", " and ");
}
