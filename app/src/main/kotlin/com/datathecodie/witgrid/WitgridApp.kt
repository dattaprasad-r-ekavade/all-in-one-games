package com.datathecodie.witgrid

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import com.datathecodie.witgrid.ads.BannerAdLoader
import com.datathecodie.witgrid.ads.GoogleAdService
import com.datathecodie.witgrid.audio.AndroidGameAudio
import com.datathecodie.witgrid.billing.PlayBillingService
import com.datathecodie.witgrid.data.progress.WitgridDatabase
import com.datathecodie.witgrid.data.settings.DataStorePlayerDataRepository
import com.datathecodie.witgrid.domain.monetisation.ForegroundUptimeClock
import com.datathecodie.witgrid.nav.AppNavigator
import com.datathecodie.witgrid.ui.screens.play.PlayPersistenceScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map

/** Process-scoped navigator, storage, ads and billing so rotation does not rebuild them. */
class WitgridApp : Application() {
    val navigator by lazy { AppNavigator() }
    val playerDataRepository by lazy { DataStorePlayerDataRepository(this) }
    val gameAudio by lazy { AndroidGameAudio(this, playerDataRepository.playerData.map { it.settings }) }
    val database by lazy { WitgridDatabase.create(this) }
    val billingService by lazy { PlayBillingService(this, playerDataRepository) }
    val adService by lazy { GoogleAdService(this) }
    val bannerAdLoader: BannerAdLoader get() = adService
    val playPersistence by lazy { PlayPersistenceScope(Dispatchers.Main.immediate) }

    /** Foreground time for the banner delay (plan 8.1a). Read with `SystemClock.elapsedRealtime()`. */
    val foregroundUptime = ForegroundUptimeClock()

    override fun onCreate() {
        super.onCreate()
        gameAudio
        registerActivityLifecycleCallbacks(ForegroundUptimeCallbacks(foregroundUptime))
    }
}

/** Counts started activities so a rotation or a second activity does not pause the clock. */
private class ForegroundUptimeCallbacks(
    private val clock: ForegroundUptimeClock,
) : Application.ActivityLifecycleCallbacks {
    private var startedActivities = 0

    override fun onActivityStarted(activity: Activity) {
        startedActivities += 1
        if (startedActivities == 1) clock.onForeground(SystemClock.elapsedRealtime())
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities = (startedActivities - 1).coerceAtLeast(0)
        if (startedActivities == 0) clock.onBackground(SystemClock.elapsedRealtime())
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
