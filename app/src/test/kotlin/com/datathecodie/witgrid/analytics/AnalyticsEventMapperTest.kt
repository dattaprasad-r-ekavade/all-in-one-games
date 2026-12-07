package com.datathecodie.witgrid.analytics

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AnalyticsEventMapperTest {
    @Test
    fun mapsEveryPlanEventToItsNameAndExactParameters() {
        val examples = listOf(
            AnalyticsEvent.LevelStart("crowns", "easy", "E-1", 4L, 2, 1) to "level_start",
            AnalyticsEvent.LevelComplete("crowns", "easy", "E-1", 4L, 2, 1) to "level_complete",
            AnalyticsEvent.LevelFail("crowns", "easy", "E-1", 4L, 2, 1) to "level_fail",
            AnalyticsEvent.HintUsed("crowns", "free") to "hint_used",
            AnalyticsEvent.CheckUsed("crowns", "offline") to "check_used",
            AnalyticsEvent.InterstitialShown("crowns", "eligible") to "ad_interstitial_shown",
            AnalyticsEvent.InterstitialSkipped("crowns", "offline") to "ad_interstitial_skipped",
            AnalyticsEvent.RewardedOffered("hint") to "ad_rewarded_offered",
            AnalyticsEvent.RewardedCompleted("hint") to "ad_rewarded_completed",
            AnalyticsEvent.RewardedUnavailable("continue") to "ad_rewarded_unavailable",
            AnalyticsEvent.PremiumOfferShown("home") to "premium_offer_shown",
            AnalyticsEvent.PremiumPurchased("settings") to "premium_purchased",
            AnalyticsEvent.DailyComplete("crowns", 3) to "daily_complete",
            AnalyticsEvent.StreakChanged("crowns", 3) to "streak_changed",
            AnalyticsEvent.StreakFreezeUsed("crowns", 3) to "streak_freeze_used",
            AnalyticsEvent.OfflineSession to "offline_session",
        )
        examples.forEach { (event, expectedName) ->
            assertEquals(expectedName, AnalyticsEventMapper.map(event).name)
        }
        val parameterKeys = listOf(
            setOf("game", "pack", "level_id", "time_sec", "hints_used", "mistakes"),
            setOf("game", "pack", "level_id", "time_sec", "hints_used", "mistakes"),
            setOf("game", "pack", "level_id", "time_sec", "hints_used", "mistakes"),
            setOf("game", "source"), setOf("game", "source"),
            setOf("game", "reason"), setOf("game", "reason"),
            setOf("placement"), setOf("placement"), setOf("placement"),
            setOf("source_screen"), setOf("source_screen"),
            setOf("game", "streak_length"), setOf("game", "streak_length"),
            setOf("game", "streak_length"), emptySet(),
        )
        examples.forEachIndexed { index, (event, _) ->
            assertEquals(parameterKeys[index], AnalyticsEventMapper.map(event).parameters.keys)
        }
        assertEquals(emptyMap<String, Any>(), AnalyticsEventMapper.map(AnalyticsEvent.OfflineSession).parameters)
    }
}
