package com.datathecodie.witgrid.domain.config

import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings

class RemoteConfig(private val remote: FirebaseRemoteConfig) : Config {
    init {
        remote.setConfigSettingsAsync(
            FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(43_200)
                .build(),
        )
        remote.setDefaultsAsync(ConfigKeys.allDefaults())
        remote.fetchAndActivate()
    }

    // Until setDefaultsAsync lands, Firebase answers with its static false/0, which would switch ads off;
    // fall back to the in-app default for any value that did not come from defaults or the server.
    override fun boolean(key: String): Boolean {
        val value = remote.getValue(key)
        return if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) DefaultConfig.boolean(key) else value.asBoolean()
    }

    override fun int(key: String): Int {
        val value = remote.getValue(key)
        return if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) DefaultConfig.int(key) else value.asLong().toInt()
    }
}
