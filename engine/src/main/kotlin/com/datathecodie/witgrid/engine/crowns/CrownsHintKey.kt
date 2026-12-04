package com.datathecodie.witgrid.engine.crowns

import com.datathecodie.witgrid.engine.core.HintKey

internal enum class CrownsHintKey(override val id: String, override val english: String) : HintKey {
    TOUCH("hint_crowns_touch", "A crown excludes every cell that touches it, including diagonals."),
    REGION_SINGLE("hint_crowns_region_single", "Region %1\$s has only one legal cell, so place a crown there."),
    REGION_LINE("hint_crowns_region_line", "Region %1\$s is confined to %2\$s %3\$s, so other regions cannot use that line."),
    REGIONS_ROWS("hint_crowns_regions_rows", "Regions %1\$s can place their crowns only in rows %2\$s, so other regions cannot use those rows."),
    REGIONS_COLUMNS("hint_crowns_regions_columns", "Regions %1\$s can place their crowns only in columns %2\$s, so other regions cannot use those columns."),
    AND_SEPARATOR("hint_crowns_and_separator", " and "),
    ROW("hint_crowns_row", "row"),
    COLUMN("hint_crowns_column", "column"),
    LINE_NUMBER("hint_crowns_line_number", "%1\$s"),
    REGION_A("hint_crowns_region_a", "A"),
    REGION_B("hint_crowns_region_b", "B"),
    REGION_C("hint_crowns_region_c", "C"),
    REGION_D("hint_crowns_region_d", "D"),
    REGION_E("hint_crowns_region_e", "E"),
    REGION_F("hint_crowns_region_f", "F"),
    REGION_G("hint_crowns_region_g", "G"),
    REGION_H("hint_crowns_region_h", "H"),
    REGION_I("hint_crowns_region_i", "I"),
    LIST_TWO("hint_crowns_list_two", "%1\$s and %2\$s"),
    LIST_THREE("hint_crowns_list_three", "%1\$s and %2\$s and %3\$s"),
    LIST_FOUR("hint_crowns_list_four", "%1\$s and %2\$s and %3\$s and %4\$s"),
    LIST_FIVE("hint_crowns_list_five", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s"),
    LIST_SIX("hint_crowns_list_six", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s"),
    LIST_SEVEN("hint_crowns_list_seven", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s"),
    LIST_EIGHT("hint_crowns_list_eight", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s"),
    LIST_NINE("hint_crowns_list_nine", "%1\$s and %2\$s and %3\$s and %4\$s and %5\$s and %6\$s and %7\$s and %8\$s and %9\$s"),
    REGION_J("hint_crowns_region_j", "J");
}
