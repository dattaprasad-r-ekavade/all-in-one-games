package com.datathecodie.witgrid.ads

import android.app.Activity
import android.view.View
import kotlinx.coroutines.flow.StateFlow

/** Loads a banner only after the shared consent and SDK path has completed. */
interface BannerAdLoader {
    val online: StateFlow<Boolean>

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
