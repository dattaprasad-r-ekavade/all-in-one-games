package com.datathecodie.witgrid.ads.flow

import android.app.Activity
import com.datathecodie.witgrid.ads.AdService
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.analytics.Analytics
import com.datathecodie.witgrid.analytics.AnalyticsEvent
import com.datathecodie.witgrid.analytics.NoOpAnalytics
import com.datathecodie.witgrid.domain.monetisation.InterstitialTracker

class InterstitialAdFlow(
    private val adService: AdService,
    private val interstitialTracker: InterstitialTracker,
    private val analytics: Analytics = NoOpAnalytics,
) {
    suspend fun afterResultNext(
        activity: Activity,
        gameId: String,
        boardSize: Int,
        firstSessionAfterInstall: Boolean,
    ): Boolean {
        val eligible = interstitialTracker.shouldShow(
            gameId = gameId,
            boardSize = boardSize,
            levelCompleted = true,
            resultNextTapped = true,
            firstSessionAfterInstall = firstSessionAfterInstall,
            adLoaded = adService.consentState.value.canRequestAds,
        )
        if (!eligible) {
            analytics.log(AnalyticsEvent.InterstitialSkipped(gameId, "not_eligible"))
            return false
        }

        val result = adService.showInterstitial(activity)
        if (result != AdShowResult.Shown) {
            analytics.log(AnalyticsEvent.InterstitialSkipped(gameId, "unavailable"))
            return false
        }
        analytics.log(AnalyticsEvent.InterstitialShown(gameId, "eligible"))
        interstitialTracker.recordInterstitialShown(gameId)
        return true
    }
}
