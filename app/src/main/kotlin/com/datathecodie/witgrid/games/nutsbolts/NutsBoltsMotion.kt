package com.datathecodie.witgrid.games.nutsbolts

/** Shared timing policy for visible bolt selection and nut transfers. */
internal object NutsBoltsMotion {
    fun selectionDurationMillis(reduceMotion: Boolean): Int = if (reduceMotion) 0 else SELECTION_DURATION_MILLIS

    fun transferDurationMillis(reduceMotion: Boolean): Int = if (reduceMotion) 0 else TRANSFER_DURATION_MILLIS

    private const val SELECTION_DURATION_MILLIS = 140
    private const val TRANSFER_DURATION_MILLIS = 220
}
