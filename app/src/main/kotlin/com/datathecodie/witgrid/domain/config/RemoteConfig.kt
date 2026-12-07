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

    override fun boolean(key: String): Boolean = remote.getBoolean(key)
    override fun int(key: String): Int = remote.getLong(key).toInt()
}
