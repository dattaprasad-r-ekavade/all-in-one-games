package com.datathecodie.witgrid.domain.config

import com.datathecodie.witgrid.data.settings.PlayerData
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ConfigKeysTest {
    @Test
    fun defaultsIncludeEveryBooleanAndIntegerKey() {
        val keys = ConfigKeys.allDefaults()
        keys.forEach { (key, value) ->
            when (value) {
                is Boolean -> assertEquals(value, ConfigKeys.booleanDefault(key))
                is Int -> assertEquals(value, ConfigKeys.intDefault(key))
            }
        }
        assertEquals(true, keys[ConfigKeys.INTERSTITIAL_ENABLED])
        assertEquals(90, keys[ConfigKeys.INTERSTITIAL_MIN_GAP_SEC])
        assertEquals(90, keys[ConfigKeys.BANNER_MIN_UPTIME_SEC])
        assertEquals(1, keys[ConfigKeys.FREE_HINTS_PER_DAY])
        assertEquals(3, keys[ConfigKeys.OFFLINE_FREE_HINTS_PER_DAY])
        assertEquals(1, keys[ConfigKeys.STREAK_FREE_FREEZES_PER_WEEK])
        assertEquals(false, PlayerData().analyticsOptIn)
    }
}
