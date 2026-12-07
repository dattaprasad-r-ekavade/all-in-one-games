package com.datathecodie.witgrid.analytics

import com.google.firebase.analytics.FirebaseAnalytics
import android.os.Bundle

class FirebaseAnalyticsService(private val firebase: FirebaseAnalytics) : Analytics {
    override fun log(event: AnalyticsEvent) {
        val mapped = AnalyticsEventMapper.map(event)
        val bundle = Bundle().apply { mapped.parameters.forEach { (key, value) -> put(key, value) } }
        firebase.logEvent(mapped.name, bundle)
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        firebase.setAnalyticsCollectionEnabled(enabled)
    }

    private fun Bundle.put(key: String, value: Any) {
        when (value) {
            is String -> putString(key, value)
            is Int -> putInt(key, value)
            is Long -> putLong(key, value)
            is Boolean -> putBoolean(key, value)
        }
    }
}
