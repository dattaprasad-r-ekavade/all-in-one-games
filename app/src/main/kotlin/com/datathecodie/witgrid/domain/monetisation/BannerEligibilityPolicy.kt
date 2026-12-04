package com.datathecodie.witgrid.domain.monetisation

data class BannerEligibilityRequest(
    val enabled: Boolean,
    val foregroundUptimeMillis: Long,
    val minimumUptimeSeconds: Int,
    val premiumEnabled: Boolean,
    val online: Boolean,
    val consentAllowsAds: Boolean,
)

/** Keeps ads out of previews, offline sessions, Premium sessions, and pre-consent sessions. */
object BannerEligibilityPolicy {
    fun mayShow(request: BannerEligibilityRequest): Boolean =
        request.online && request.consentAllowsAds && BannerPolicy.shouldRequest(
            BannerRequest(
                enabled = request.enabled,
                foregroundUptimeMillis = request.foregroundUptimeMillis,
                minimumUptimeSeconds = request.minimumUptimeSeconds,
                premiumEnabled = request.premiumEnabled,
            ),
        )
}
