package com.datathecodie.witgrid.ads

import com.datathecodie.witgrid.BuildConfig

/**
 * The AdMob IDs this build uses. Gradle sets them: Google's test IDs ([TestAdIds]) in every build except a
 * release bundle built with `-PwitgridProductionAds=true`, which takes the live IDs from the root gradle.properties.
 */
internal object AdUnitIds {
    const val APPLICATION = BuildConfig.ADMOB_APP_ID
    const val INTERSTITIAL = BuildConfig.ADMOB_INTERSTITIAL
    const val REWARDED = BuildConfig.ADMOB_REWARDED
    const val BANNER = BuildConfig.ADMOB_BANNER
}
