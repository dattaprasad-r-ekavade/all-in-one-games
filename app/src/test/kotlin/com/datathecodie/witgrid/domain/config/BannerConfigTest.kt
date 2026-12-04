package com.datathecodie.witgrid.domain.config

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BannerConfigTest {
    @Test
    fun bannerIsEnabledByDefault() {
        assertTrue(ConfigKeys.booleanDefault(ConfigKeys.BANNER_ENABLED))
    }

    @Test
    fun bannerMinimumUptimeDefaultsToNinetySeconds() {
        assertEquals(90, ConfigKeys.intDefault(ConfigKeys.BANNER_MIN_UPTIME_SEC))
    }
}
