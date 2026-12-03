package com.datathecodie.witgrid.domain.monetisation

data class BannerRequest(
    val enabled: Boolean,
    val foregroundUptimeMillis: Long,
    val minimumUptimeSeconds: Int,
    val premiumEnabled: Boolean,
)

/**
 * Plan 8.1a: one bottom banner on Home and play, never before the minimum foreground uptime,
 * never for Premium. Whether an ad actually loaded only decides if the slot has height.
 */
object BannerPolicy {
    fun shouldRequest(request: BannerRequest): Boolean {
        require(request.foregroundUptimeMillis >= 0) { "Uptime must not be negative" }
        require(request.minimumUptimeSeconds >= 0) { "Banner uptime threshold must not be negative" }
        return request.enabled &&
            !request.premiumEnabled &&
            request.foregroundUptimeMillis >= request.minimumUptimeSeconds * MILLIS_PER_SECOND
    }

    /** Time left before the banner may load; zero once the threshold has passed. */
    fun millisUntilAllowed(foregroundUptimeMillis: Long, minimumUptimeSeconds: Int): Long =
        (minimumUptimeSeconds * MILLIS_PER_SECOND - foregroundUptimeMillis).coerceAtLeast(0)

    private const val MILLIS_PER_SECOND = 1_000L
}
