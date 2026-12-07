package com.datathecodie.witgrid.ads.flow

import android.app.Activity
import com.datathecodie.witgrid.ads.AdService
import com.datathecodie.witgrid.ads.AdShowResult
import com.datathecodie.witgrid.analytics.Analytics
import com.datathecodie.witgrid.analytics.AnalyticsEvent
import com.datathecodie.witgrid.analytics.NoOpAnalytics
import com.datathecodie.witgrid.data.settings.RewardType
import com.datathecodie.witgrid.domain.monetisation.AllowanceLedger

class RewardedAdFlow(
    private val adService: AdService,
    private val allowanceLedger: AllowanceLedger,
    private val analytics: Analytics = NoOpAnalytics,
) {
    suspend fun grantReward(activity: Activity, rewardType: RewardType): AdShowResult {
        val placement = rewardType.storageKey
        analytics.log(AnalyticsEvent.RewardedOffered(placement))
        if (!adService.consentState.value.canRequestAds) {
            analytics.log(AnalyticsEvent.RewardedUnavailable(placement))
            return AdShowResult.Unavailable
        }
        val result = adService.showRewarded(activity) { grantId ->
            allowanceLedger.grantReward(grantId, rewardType)
        }
        when (result) {
            AdShowResult.RewardGranted -> analytics.log(AnalyticsEvent.RewardedCompleted(placement))
            AdShowResult.Unavailable, AdShowResult.Failed -> analytics.log(AnalyticsEvent.RewardedUnavailable(placement))
            AdShowResult.DismissedWithoutReward, AdShowResult.Shown -> Unit
        }
        return result
    }
}
