package com.datathecodie.witgrid.ads

import android.app.Activity
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A test and preview loader that deliberately never produces a visible ad. */
class FakeBannerAdLoader : BannerAdLoader {
    private val mutableOnline = MutableStateFlow(true)
    override val online = mutableOnline.asStateFlow()
    override val ready = MutableStateFlow(false).asStateFlow()

    override fun reservedHeightDp(activity: Activity, widthDp: Int): Int = FAKE_RESERVED_HEIGHT_DP

    override fun load(
        activity: Activity,
        widthDp: Int,
        onLoaded: (heightPixels: Int) -> Unit,
        onFailed: () -> Unit,
    ): BannerAdSession = object : BannerAdSession {
        override val view: View = View(activity)
        override fun destroy() = Unit
    }

    fun setOnline(value: Boolean) {
        mutableOnline.value = value
    }

    private companion object {
        const val FAKE_RESERVED_HEIGHT_DP = 56
    }
}
