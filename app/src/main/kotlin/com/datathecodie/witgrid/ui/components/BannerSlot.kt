package com.datathecodie.witgrid.ui.components

import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.ads.BannerAdLoader
import com.datathecodie.witgrid.ads.BannerAdSession
import com.datathecodie.witgrid.domain.config.ConfigKeys
import com.datathecodie.witgrid.domain.config.DefaultConfig
import com.datathecodie.witgrid.domain.monetisation.BannerEligibilityPolicy
import com.datathecodie.witgrid.domain.monetisation.BannerEligibilityRequest
import com.datathecodie.witgrid.domain.monetisation.BannerPolicy
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/** Adaptive bottom ad slot, optionally keeping its measured space before an ad loads. */
@Composable
fun BannerSlot(
    premiumEnabled: Boolean? = null,
    reserveSpace: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (LocalInspectionMode.current) {
        if (reserveSpace) Box(Modifier.fillMaxWidth().height(FAKE_RESERVED_HEIGHT_DP.dp))
        return
    }
    val context = LocalContext.current
    val app = context.applicationContext as? WitgridApp ?: return
    val loader = app.bannerAdLoader
    val activity = LocalActivity.current ?: return
    val lifecycleOwner = LocalLifecycleOwner.current
    val playerData by app.playerDataRepository.playerData.collectAsState(initial = null)
    val isPremium = premiumEnabled ?: playerData?.premiumEnabled ?: false
    val minimumUptimeSeconds = DefaultConfig.int(ConfigKeys.BANNER_MIN_UPTIME_SEC)
    val enabled = DefaultConfig.boolean(ConfigKeys.BANNER_ENABLED)
    var uptimeMillis by remember(app) { mutableIntStateOf(0) }
    val adsReady by loader.ready.collectAsState()
    val online by loader.online.collectAsState()
    var loadedHeightPixels by remember(loader) { mutableIntStateOf(0) }
    var session by remember(loader) { mutableStateOf<BannerAdSession?>(null) }

    LaunchedEffect(app, lifecycleOwner, minimumUptimeSeconds) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val currentUptime = app.foregroundUptime.uptimeMillis(SystemClock.elapsedRealtime())
                uptimeMillis = currentUptime.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val remaining = BannerPolicy.millisUntilAllowed(currentUptime, minimumUptimeSeconds)
                if (remaining == 0L) return@repeatOnLifecycle
                delay(remaining)
            }
        }
    }

    val mayShow = BannerEligibilityPolicy.mayShow(
        BannerEligibilityRequest(
            enabled = enabled,
            foregroundUptimeMillis = uptimeMillis.toLong(),
            minimumUptimeSeconds = minimumUptimeSeconds,
            premiumEnabled = isPremium,
            online = online,
            consentAllowsAds = adsReady,
        ),
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value.toInt()
        val reservedHeightDp = if (reserveSpace && widthDp > 0) {
            loader.reservedHeightDp(activity, widthDp).coerceIn(0, MAX_RESERVED_HEIGHT_DP)
        } else {
            0
        }
        LaunchedEffect(loader, activity, widthDp, mayShow) {
            loadedHeightPixels = 0
            if (!mayShow || widthDp <= 0) {
                session = null
                return@LaunchedEffect
            }
            val loadedSession = loader.load(
                activity = activity,
                widthDp = widthDp,
                onLoaded = { heightPixels -> loadedHeightPixels = heightPixels },
                onFailed = { loadedHeightPixels = 0 },
            )
            session = loadedSession
            try {
                awaitCancellation()
            } finally {
                loadedSession.destroy()
                if (session === loadedSession) session = null
                loadedHeightPixels = 0
            }
        }
        val loadedSession = session
        if (mayShow && loadedSession != null && loadedHeightPixels > 0) {
            val loadedHeight = with(LocalDensity.current) { loadedHeightPixels.toDp() }
            val height = if (reserveSpace) loadedHeight.coerceAtMost(reservedHeightDp.dp) else loadedHeight
            if (reserveSpace) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(reservedHeightDp.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    key(loadedSession) {
                        AndroidView(factory = { loadedSession.view }, modifier = Modifier.height(height))
                    }
                }
            } else {
                key(loadedSession) {
                    AndroidView(
                        factory = { loadedSession.view },
                        modifier = Modifier.fillMaxWidth().height(height),
                    )
                }
            }
        } else if (reserveSpace && reservedHeightDp > 0) {
            Box(Modifier.fillMaxWidth().height(reservedHeightDp.dp))
        }
    }
}

private const val MAX_RESERVED_HEIGHT_DP = 90
private const val FAKE_RESERVED_HEIGHT_DP = 56
