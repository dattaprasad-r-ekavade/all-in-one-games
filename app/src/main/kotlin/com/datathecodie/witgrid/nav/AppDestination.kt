package com.datathecodie.witgrid.nav

import com.datathecodie.witgrid.games.LevelRef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface AppDestination {
    data object Home : AppDestination
    data class Game(val gameId: String) : AppDestination
    data class Play(val levelRef: LevelRef) : AppDestination
    data class Result(val levelRef: LevelRef) : AppDestination
    data class LevelFailed(val levelRef: LevelRef) : AppDestination
    data object Calendar : AppDestination
    data object Statistics : AppDestination
    data object Settings : AppDestination
}

class AppNavigator(startDestination: AppDestination = AppDestination.Home) {
    private val backStack = mutableListOf(startDestination)
    private val mutableDestination = MutableStateFlow(startDestination)
    private var pendingContinue: Pair<LevelRef, String>? = null

    val destination: StateFlow<AppDestination> = mutableDestination.asStateFlow()

    val canGoBack: Boolean
        get() = backStack.size > 1

    fun navigate(destination: AppDestination) {
        backStack += destination
        mutableDestination.value = destination
    }

    fun goBack(): Boolean {
        if (!canGoBack) return false
        val leaving = backStack.removeAt(backStack.lastIndex)
        if (leaving is AppDestination.Play && pendingContinue?.first == leaving.levelRef) {
            pendingContinue = null
        }
        mutableDestination.value = backStack.last()
        return true
    }

    internal fun continueLevel(levelRef: LevelRef, transactionId: String) {
        pendingContinue = levelRef to transactionId
        goBack()
    }

    internal fun continueRequestId(levelRef: LevelRef): String? =
        pendingContinue?.takeIf { it.first == levelRef }?.second

    internal fun consumeContinueRequest(transactionId: String) {
        if (pendingContinue?.second == transactionId) pendingContinue = null
    }

    fun returnHome() {
        pendingContinue = null
        backStack.clear()
        backStack += AppDestination.Home
        mutableDestination.value = AppDestination.Home
    }
}
