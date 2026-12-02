package com.datathecodie.witgrid.nav

import com.datathecodie.witgrid.data.settings.PlayerData
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AppNavigatorTest {
    @Test
    fun continueRequestFollowsThePlayDestinationUntilConsumed() {
        val navigator = AppNavigator()
        val levelRef = LevelRef("spades", "test", Pack.EASY)
        navigator.navigate(AppDestination.Play(levelRef))
        navigator.navigate(AppDestination.LevelFailed(levelRef))
        navigator.continueLevel(levelRef, "continue-1")

        assertEquals(AppDestination.Play(levelRef), navigator.destination.value)
        assertEquals("continue-1", navigator.continueRequestId(levelRef))
        assertNull(navigator.continueRequestId(levelRef.copy(levelId = "other")))
        navigator.consumeContinueRequest("old-request")
        assertEquals("continue-1", navigator.continueRequestId(levelRef))
        navigator.consumeContinueRequest("continue-1")
        assertNull(navigator.continueRequestId(levelRef))
    }

    @Test
    fun freshPlayerStartsOnHomeWithoutWelcomeBeingSeen() {
        val playerData = PlayerData()
        val navigator = AppNavigator()

        assertFalse(playerData.settings.welcomeSeen)
        assertEquals(AppDestination.Home, navigator.destination.value)
    }

    @Test
    fun gamePlayResultFlowSupportsBackNavigation() {
        val navigator = AppNavigator()
        val levelRef = LevelRef("binary", "BI-EASY-001", Pack.EASY)
        navigator.navigate(AppDestination.Game(levelRef.gameId))
        navigator.navigate(AppDestination.Play(levelRef))
        navigator.navigate(AppDestination.Result(levelRef))

        assertEquals(AppDestination.Result(levelRef), navigator.destination.value)
        assertTrue(navigator.goBack())
        assertEquals(AppDestination.Play(levelRef), navigator.destination.value)
        assertTrue(navigator.goBack())
        assertEquals(AppDestination.Game(levelRef.gameId), navigator.destination.value)
    }

    @Test
    fun backFromPlayReturnsHomeAndClearsTheStack() {
        val navigator = AppNavigator()
        val levelRef = LevelRef("binary", "BI-EASY-001", Pack.EASY)
        navigator.navigate(AppDestination.Game(levelRef.gameId))
        navigator.navigate(AppDestination.Play(levelRef))

        navigator.returnHome()

        assertEquals(AppDestination.Home, navigator.destination.value)
        assertFalse(navigator.canGoBack)
    }

    @Test
    fun homeIsTheLastBackDestinationAndUtilitiesCanReturnHome() {
        val navigator = AppNavigator()
        navigator.navigate(AppDestination.Settings)

        assertTrue(navigator.goBack())
        assertEquals(AppDestination.Home, navigator.destination.value)
        assertFalse(navigator.goBack())

        navigator.navigate(AppDestination.Calendar)
        navigator.returnHome()
        assertEquals(AppDestination.Home, navigator.destination.value)
        assertFalse(navigator.canGoBack)
    }
}
