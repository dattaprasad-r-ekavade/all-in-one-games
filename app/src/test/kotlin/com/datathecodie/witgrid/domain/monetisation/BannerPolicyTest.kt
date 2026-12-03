package com.datathecodie.witgrid.domain.monetisation

import com.datathecodie.witgrid.domain.config.ConfigKeys
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertThrows

class BannerPolicyTest {
    private fun request(
        uptimeMillis: Long = 90_000,
        premium: Boolean = false,
        enabled: Boolean = true,
    ) = BannerRequest(
        enabled = enabled,
        foregroundUptimeMillis = uptimeMillis,
        minimumUptimeSeconds = ConfigKeys.intDefault(ConfigKeys.BANNER_MIN_UPTIME_SEC),
        premiumEnabled = premium,
    )

    @Test
    fun defaultsAreOnWithANinetySecondDelay() {
        assertTrue(ConfigKeys.booleanDefault(ConfigKeys.BANNER_ENABLED))
        assertEquals(90, ConfigKeys.intDefault(ConfigKeys.BANNER_MIN_UPTIME_SEC))
    }

    @Test
    fun noBannerBeforeNinetySecondsOfForegroundTime() {
        assertFalse(BannerPolicy.shouldRequest(request(uptimeMillis = 0)))
        assertFalse(BannerPolicy.shouldRequest(request(uptimeMillis = 89_999)))
        assertTrue(BannerPolicy.shouldRequest(request(uptimeMillis = 90_000)))
    }

    @Test
    fun premiumAndRemoteSwitchTurnTheBannerOff() {
        assertFalse(BannerPolicy.shouldRequest(request(premium = true)))
        assertFalse(BannerPolicy.shouldRequest(request(enabled = false)))
    }

    @Test
    fun remainingTimeCountsDownToZero() {
        assertEquals(90_000L, BannerPolicy.millisUntilAllowed(0, 90))
        assertEquals(1L, BannerPolicy.millisUntilAllowed(89_999, 90))
        assertEquals(0L, BannerPolicy.millisUntilAllowed(120_000, 90))
    }

    @Test
    fun negativeInputsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { BannerPolicy.shouldRequest(request(uptimeMillis = -1)) }
    }

    @Test
    fun backgroundTimeDoesNotCount() {
        val clock = ForegroundUptimeClock()
        clock.onForeground(1_000)
        clock.onBackground(31_000)
        assertEquals(30_000L, clock.uptimeMillis(500_000))
        clock.onForeground(500_000)
        assertEquals(90_000L, clock.uptimeMillis(560_000))
        assertTrue(BannerPolicy.shouldRequest(request(uptimeMillis = clock.uptimeMillis(560_000))))
    }

    @Test
    fun repeatedForegroundCallsDoNotResetTheStart() {
        val clock = ForegroundUptimeClock()
        clock.onForeground(0)
        clock.onForeground(50_000)
        assertEquals(60_000L, clock.uptimeMillis(60_000))
        clock.onBackground(60_000)
        clock.onBackground(70_000)
        assertEquals(60_000L, clock.uptimeMillis(100_000))
        assertFalse(clock.isForeground)
    }
}
