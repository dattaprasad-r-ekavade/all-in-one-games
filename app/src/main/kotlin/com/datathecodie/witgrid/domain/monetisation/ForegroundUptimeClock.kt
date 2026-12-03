package com.datathecodie.witgrid.domain.monetisation

/**
 * Counts time the app spends in the foreground in this process. Time in the background does not
 * count, so a player who leaves the app open in the background does not skip the banner delay.
 * The caller passes a monotonic clock (for example `SystemClock.elapsedRealtime()`).
 */
class ForegroundUptimeClock {
    private var accumulatedMillis = 0L
    private var foregroundSinceMillis: Long? = null

    fun onForeground(nowMillis: Long) {
        if (foregroundSinceMillis == null) foregroundSinceMillis = nowMillis
    }

    fun onBackground(nowMillis: Long) {
        val since = foregroundSinceMillis ?: return
        accumulatedMillis += (nowMillis - since).coerceAtLeast(0)
        foregroundSinceMillis = null
    }

    fun uptimeMillis(nowMillis: Long): Long =
        accumulatedMillis + (foregroundSinceMillis?.let { (nowMillis - it).coerceAtLeast(0) } ?: 0L)

    val isForeground: Boolean get() = foregroundSinceMillis != null
}
