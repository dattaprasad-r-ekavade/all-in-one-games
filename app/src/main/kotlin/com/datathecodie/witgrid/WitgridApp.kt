package com.datathecodie.witgrid

import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import com.datathecodie.witgrid.ads.BannerAdLoader
import com.datathecodie.witgrid.ads.GoogleAdService
import com.datathecodie.witgrid.analytics.Analytics
import com.datathecodie.witgrid.analytics.AnalyticsEvent
import com.datathecodie.witgrid.analytics.FirebaseAnalyticsService
import com.datathecodie.witgrid.analytics.NoOpAnalytics
import com.datathecodie.witgrid.audio.AndroidGameAudio
import com.datathecodie.witgrid.billing.PlayBillingService
import com.datathecodie.witgrid.data.progress.WitgridDatabase
import com.datathecodie.witgrid.data.settings.DataStorePlayerDataRepository
import com.datathecodie.witgrid.domain.config.Config
import com.datathecodie.witgrid.domain.config.DefaultConfig
import com.datathecodie.witgrid.domain.config.RemoteConfig
import com.datathecodie.witgrid.domain.monetisation.ForegroundUptimeClock
import com.datathecodie.witgrid.nav.AppNavigator
import com.datathecodie.witgrid.ui.screens.play.PlayPersistenceScope
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import com.datathecodie.witgrid.billing.BillingNotice

/** Process-scoped navigator, storage, ads and billing so rotation does not rebuild them. */
class WitgridApp : Application() {
    val navigator by lazy { AppNavigator() }
    private val appScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    private val hasFirebaseApp by lazy { FirebaseApp.getApps(this).isNotEmpty() }
    val analytics: Analytics by lazy {
        if (hasFirebaseApp) FirebaseAnalyticsService(FirebaseAnalytics.getInstance(this)) else NoOpAnalytics
    }
    val config: Config by lazy {
        if (hasFirebaseApp) RemoteConfig(FirebaseRemoteConfig.getInstance()) else DefaultConfig
    }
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
        appScope.launch {
            var sessionLogged = false
            playerDataRepository.playerData.collect { data ->
                analytics.setCollectionEnabled(data.analyticsOptIn)
                if (hasFirebaseApp) FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(data.analyticsOptIn)
                // Logged once the stored opt-in is applied, so an opted-in player's event is not dropped.
                if (!sessionLogged) {
                    sessionLogged = true
                    if (!isOnline()) analytics.log(AnalyticsEvent.OfflineSession)
                }
            }
        }
        config
        registerActivityLifecycleCallbacks(ForegroundUptimeCallbacks(foregroundUptime))
    }

    private var premiumPurchaseWatch: Job? = null

    /** Starts the Play purchase and logs `premium_purchased` with [sourceScreen] if it completes. */
    fun launchPremiumPurchase(activity: Activity, sourceScreen: String) {
        premiumPurchaseWatch?.cancel()
        premiumPurchaseWatch = appScope.launch {
            val outcome = billingService.state.drop(1).first { state ->
                !state.isProcessing && state.notice in PURCHASE_OUTCOMES
            }
            if (outcome.notice == BillingNotice.PURCHASE_COMPLETE) {
                analytics.log(AnalyticsEvent.PremiumPurchased(sourceScreen))
            }
        }
        billingService.launchPurchase(activity)
    }

    private fun isOnline(): Boolean {
        val manager = getSystemService(ConnectivityManager::class.java) ?: return false
        val network = manager.activeNetwork ?: return false
        return manager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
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

private val PURCHASE_OUTCOMES = setOf(
    BillingNotice.PURCHASE_COMPLETE,
    BillingNotice.PURCHASE_PENDING,
    BillingNotice.PURCHASE_CANCELLED,
    BillingNotice.PURCHASE_FAILED,
    BillingNotice.PRODUCT_UNAVAILABLE,
    BillingNotice.STORE_UNAVAILABLE,
)
