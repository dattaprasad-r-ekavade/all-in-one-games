package com.datathecodie.witgrid.ui.components

import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.datathecodie.witgrid.WitgridApp
import com.datathecodie.witgrid.audio.SoundCue
import kotlinx.coroutines.flow.collect

/** Returns the target scale for press feedback, while keeping motion-free users at rest. */
internal fun pressedScale(isPressed: Boolean, reduceMotion: Boolean): Float =
    if (isPressed && !reduceMotion) 0.96f else 1f

/** Adds a shared scale, surface tint and light haptic while an interaction is pressed. */
@Composable
fun Modifier.pressFeedback(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    isDark: Boolean = false,
    hapticsEnabled: Boolean = LocalPressHapticsEnabled.current,
    reduceMotion: Boolean = LocalPressReduceMotion.current,
    tint: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val view = LocalView.current
    val gameAudio = (LocalContext.current.applicationContext as? WitgridApp)?.gameAudio
    val systemReduceMotion = Settings.Global.getFloat(
        view.context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f
    val targetScale = pressedScale(pressed && enabled, reduceMotion || systemReduceMotion)
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "pressScale",
    )

    LaunchedEffect(pressed, enabled, hapticsEnabled) {
        if (pressed && enabled && hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    LaunchedEffect(interactionSource, enabled, gameAudio) {
        if (enabled && gameAudio != null) {
            interactionSource.interactions.collect { interaction ->
                if (interaction is PressInteraction.Release) gameAudio.playCue(SoundCue.TAP)
            }
        }
    }

    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawWithContent {
            drawContent()
            if (tint && pressed && enabled) {
                drawRect(if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f))
            }
        }
}

/** Setting bridge for shared components; the app shell supplies its persisted settings. */
val LocalPressHapticsEnabled = androidx.compose.runtime.staticCompositionLocalOf { true }

/** Allows the app shell to disable motion alongside the system animator scale setting. */
val LocalPressReduceMotion = androidx.compose.runtime.staticCompositionLocalOf { false }

