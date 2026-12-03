package com.datathecodie.witgrid.ui.screens.play

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.datathecodie.witgrid.R

internal enum class PlayIcon { UNDO, REDO, RESTART, HINT, CHECK, ZOOM, FIT, NOTES, ERASE }

@DrawableRes
internal fun playIconDrawable(icon: PlayIcon): Int = when (icon) {
    PlayIcon.UNDO -> R.drawable.ic_undo
    PlayIcon.REDO -> R.drawable.ic_redo
    PlayIcon.RESTART -> R.drawable.ic_restart
    PlayIcon.HINT -> R.drawable.ic_hint
    PlayIcon.CHECK -> R.drawable.ic_check
    PlayIcon.ZOOM -> R.drawable.ic_zoom_in
    PlayIcon.FIT -> R.drawable.ic_fit
    PlayIcon.NOTES -> R.drawable.ic_notes
    PlayIcon.ERASE -> R.drawable.ic_erase
}

@Composable
internal fun playIcon(icon: PlayIcon): Painter = painterResource(playIconDrawable(icon))
