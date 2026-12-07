package com.datathecodie.witgrid.analytics

interface Analytics {
    fun log(event: AnalyticsEvent)

    fun setCollectionEnabled(enabled: Boolean)
}

sealed interface AnalyticsEvent {
    data class LevelStart(val game: String, val pack: String, val levelId: String, val timeSec: Long, val hintsUsed: Int, val mistakes: Int) : AnalyticsEvent
    data class LevelComplete(val game: String, val pack: String, val levelId: String, val timeSec: Long, val hintsUsed: Int, val mistakes: Int) : AnalyticsEvent
    data class LevelFail(val game: String, val pack: String, val levelId: String, val timeSec: Long, val hintsUsed: Int, val mistakes: Int) : AnalyticsEvent
    data class HintUsed(val game: String, val source: String) : AnalyticsEvent
    data class CheckUsed(val game: String, val source: String) : AnalyticsEvent
    data class InterstitialShown(val game: String, val reason: String) : AnalyticsEvent
    data class InterstitialSkipped(val game: String, val reason: String) : AnalyticsEvent
    data class RewardedOffered(val placement: String) : AnalyticsEvent
    data class RewardedCompleted(val placement: String) : AnalyticsEvent
    data class RewardedUnavailable(val placement: String) : AnalyticsEvent
    data class PremiumOfferShown(val sourceScreen: String) : AnalyticsEvent
    data class PremiumPurchased(val sourceScreen: String) : AnalyticsEvent
    data class DailyComplete(val game: String, val streakLength: Int) : AnalyticsEvent
    data class StreakChanged(val game: String, val streakLength: Int) : AnalyticsEvent
    data class StreakFreezeUsed(val game: String, val streakLength: Int) : AnalyticsEvent
    data object OfflineSession : AnalyticsEvent
}

data class MappedAnalyticsEvent(val name: String, val parameters: Map<String, Any>)

object AnalyticsEventMapper {
    fun map(event: AnalyticsEvent): MappedAnalyticsEvent = when (event) {
        is AnalyticsEvent.LevelStart -> level("level_start", event)
        is AnalyticsEvent.LevelComplete -> level("level_complete", event)
        is AnalyticsEvent.LevelFail -> level("level_fail", event)
        is AnalyticsEvent.HintUsed -> MappedAnalyticsEvent("hint_used", mapOf("game" to event.game, "source" to event.source))
        is AnalyticsEvent.CheckUsed -> MappedAnalyticsEvent("check_used", mapOf("game" to event.game, "source" to event.source))
        is AnalyticsEvent.InterstitialShown -> MappedAnalyticsEvent("ad_interstitial_shown", mapOf("game" to event.game, "reason" to event.reason))
        is AnalyticsEvent.InterstitialSkipped -> MappedAnalyticsEvent("ad_interstitial_skipped", mapOf("game" to event.game, "reason" to event.reason))
        is AnalyticsEvent.RewardedOffered -> MappedAnalyticsEvent("ad_rewarded_offered", mapOf("placement" to event.placement))
        is AnalyticsEvent.RewardedCompleted -> MappedAnalyticsEvent("ad_rewarded_completed", mapOf("placement" to event.placement))
        is AnalyticsEvent.RewardedUnavailable -> MappedAnalyticsEvent("ad_rewarded_unavailable", mapOf("placement" to event.placement))
        is AnalyticsEvent.PremiumOfferShown -> MappedAnalyticsEvent("premium_offer_shown", mapOf("source_screen" to event.sourceScreen))
        is AnalyticsEvent.PremiumPurchased -> MappedAnalyticsEvent("premium_purchased", mapOf("source_screen" to event.sourceScreen))
        is AnalyticsEvent.DailyComplete -> MappedAnalyticsEvent("daily_complete", mapOf("game" to event.game, "streak_length" to event.streakLength))
        is AnalyticsEvent.StreakChanged -> MappedAnalyticsEvent("streak_changed", mapOf("game" to event.game, "streak_length" to event.streakLength))
        is AnalyticsEvent.StreakFreezeUsed -> MappedAnalyticsEvent("streak_freeze_used", mapOf("game" to event.game, "streak_length" to event.streakLength))
        AnalyticsEvent.OfflineSession -> MappedAnalyticsEvent("offline_session", emptyMap())
    }

    private fun level(name: String, event: AnalyticsEvent): MappedAnalyticsEvent {
        val values = when (event) {
            is AnalyticsEvent.LevelStart -> listOf(event.game, event.pack, event.levelId, event.timeSec, event.hintsUsed, event.mistakes)
            is AnalyticsEvent.LevelComplete -> listOf(event.game, event.pack, event.levelId, event.timeSec, event.hintsUsed, event.mistakes)
            is AnalyticsEvent.LevelFail -> listOf(event.game, event.pack, event.levelId, event.timeSec, event.hintsUsed, event.mistakes)
            else -> error("Expected level event")
        }
        return MappedAnalyticsEvent(name, mapOf("game" to values[0], "pack" to values[1], "level_id" to values[2], "time_sec" to values[3], "hints_used" to values[4], "mistakes" to values[5]))
    }
}

class FakeAnalytics : Analytics {
    val events = mutableListOf<AnalyticsEvent>()
    var collectionEnabled: Boolean = false
        private set
    override fun log(event: AnalyticsEvent) { events += event }
    override fun setCollectionEnabled(enabled: Boolean) { collectionEnabled = enabled }
}

object NoOpAnalytics : Analytics {
    override fun log(event: AnalyticsEvent) = Unit
    override fun setCollectionEnabled(enabled: Boolean) = Unit
}
