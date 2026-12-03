package com.datathecodie.witgrid

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.datathecodie.witgrid.nav.WitgridNavigation
import com.datathecodie.witgrid.data.settings.PlayerData
import com.datathecodie.witgrid.data.settings.ThemeMode
import androidx.compose.runtime.CompositionLocalProvider
import com.datathecodie.witgrid.ui.components.LocalPressHapticsEnabled
import com.datathecodie.witgrid.ui.components.LocalPressReduceMotion
import com.datathecodie.witgrid.ui.theme.Colourway
import com.datathecodie.witgrid.ui.theme.WitgridTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as WitgridApp
        enableEdgeToEdge()
        setContent {
            val playerData by app.playerDataRepository
                .playerData.collectAsState(initial = PlayerData())
            val settings = playerData.settings
            val colourway = Colourway.entries.firstOrNull { it.id == settings.colourwayId }
                ?: Colourway.INDIGO
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            WitgridTheme(colourway = colourway, darkTheme = darkTheme) {
                CompositionLocalProvider(
                    LocalPressHapticsEnabled provides settings.hapticsEnabled,
                    LocalPressReduceMotion provides settings.reduceMotion,
                ) {
                // Surface sets the content colour; a plain background left text black in dark mode.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .imePadding(),
                    ) {
                        WitgridNavigation(app.navigator)
                    }
                }
                }
            }
        }
    }
}
