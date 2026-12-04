package com.datathecodie.witgrid.ads

import android.app.Activity
import android.view.View
import kotlinx.coroutines.flow.StateFlow

/** Loads a banner only after the shared consent and SDK path has completed. */
interface BannerAdLoader {
    val online: StateFlow<Boolean>

    /** True once consent allows ads and the SDK is initialised; a load before that fails quietly. */
    val ready: StateFlow<Boolean>

    /** Adaptive banner height for the current orientation, limited to the reserved slot maximum. */
    fun reservedHeightDp(activity: Activity, widthDp: Int): Int

    /** Callbacks arrive on the main thread. Never throws: a load that cannot start calls [onFailed]. */
    fun load(
        activity: Activity,
        widthDp: Int,
        onLoaded: (heightPixels: Int) -> Unit,
        onFailed: () -> Unit,
    ): BannerAdSession
}

interface BannerAdSession {
    val view: View

    fun destroy()
}
