package com.datathecodie.witgrid.domain.monetisation

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BannerEligibilityPolicyTest {
    @Test
    fun bannerMayShowAfterThresholdWhenEligible() {
        assertTrue(BannerEligibilityPolicy.mayShow(request()))
    }

    @Test
    fun bannerWaitsUntilMinimumForegroundUptime() {
        assertFalse(BannerEligibilityPolicy.mayShow(request(foregroundUptimeMillis = 89_999)))
    }

    @Test
    fun premiumDoesNotRequestBanner() {
        assertFalse(BannerEligibilityPolicy.mayShow(request(premiumEnabled = true)))
    }

    @Test
    fun disabledConfigDoesNotRequestBanner() {
        assertFalse(BannerEligibilityPolicy.mayShow(request(enabled = false)))
    }

    @Test
    fun offlineDoesNotRequestBanner() {
        assertFalse(BannerEligibilityPolicy.mayShow(request(online = false)))
    }

    @Test
    fun missingConsentDoesNotRequestBanner() {
        assertFalse(BannerEligibilityPolicy.mayShow(request(consentAllowsAds = false)))
    }

    private fun request(
        enabled: Boolean = true,
        foregroundUptimeMillis: Long = 90_000,
        premiumEnabled: Boolean = false,
        online: Boolean = true,
        consentAllowsAds: Boolean = true,
    ) = BannerEligibilityRequest(
        enabled = enabled,
        foregroundUptimeMillis = foregroundUptimeMillis,
        minimumUptimeSeconds = 90,
        premiumEnabled = premiumEnabled,
        online = online,
        consentAllowsAds = consentAllowsAds,
    )
}
