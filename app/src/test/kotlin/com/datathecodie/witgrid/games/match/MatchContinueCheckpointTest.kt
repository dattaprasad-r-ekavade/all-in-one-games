package com.datathecodie.witgrid.games.match

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.play.MatchController
import com.datathecodie.witgrid.play.MatchPosition
import com.datathecodie.witgrid.play.MatchProgressCodec
import com.datathecodie.witgrid.play.MonotonicClock
import com.datathecodie.witgrid.play.continueCheckpoint
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MatchContinueCheckpointTest {
    @Test
    fun continueCheckpointKeepsAForcedActionAndReplacesAChoice() {
        assertEquals("saved", continueCheckpoint("now", "saved", legalActionCount = 1))
        assertEquals("now", continueCheckpoint("now", "saved", legalActionCount = 2))
        assertEquals("now", continueCheckpoint("now", "saved", legalActionCount = 3))
        assertEquals("now", continueCheckpoint("now", existing = null, legalActionCount = 1))
        assertEquals("now", continueCheckpoint("now", existing = null, legalActionCount = 4))
    }

    @Test
    fun forcedLastActionThenContinueReturnsToTheLastRealChoice() = runBlocking {
        val harness = CheckpointHarness(
            listOf(
                CheckpointPly(human = true, legalCount = 3),
                CheckpointPly(human = false, legalCount = 1),
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = false, legalCount = 2),
            ),
        )
        val controller = harness.open()
        val choice = controller.snapshot.value.state
        assertEquals(0, choice.ply)
        assertEquals(3, harness.legalCount(choice))

        playHuman(controller, index = 1)
        assertEquals(choice, harness.savedPosition().turnStart)
        assertFalse(controller.snapshot.value.humanTurn)

        playComputer(controller)
        val forced = controller.snapshot.value.state
        assertEquals(2, forced.ply)
        assertEquals(1, harness.legalCount(forced))
        assertTrue(controller.snapshot.value.humanTurn)
        playHuman(controller)
        assertEquals(choice, harness.savedPosition().turnStart)
        assertNotEquals(forced, harness.savedPosition().turnStart)

        playComputer(controller)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)
        assertEquals(choice, harness.savedPosition().turnStart)
        assertEquals(1, harness.savedPosition().losses)

        val reloaded = harness.open()
        assertEquals(MatchOutcome.LOSS, reloaded.snapshot.value.outcome)
        assertEquals(choice, harness.savedPosition().turnStart)
        assertTrue(reloaded.continueAfterFailure("forced-last") { true })
        assertEquals(choice, reloaded.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, reloaded.snapshot.value.outcome)
        assertTrue(reloaded.snapshot.value.humanTurn)
        assertNull(harness.savedPosition().turnStart)
        assertEquals(1, harness.savedPosition().losses)
    }

    @Test
    fun twoForcedActionsInOneTurnKeepTheEarlierCheckpoint() = runBlocking {
        val harness = CheckpointHarness(
            listOf(
                CheckpointPly(human = true, legalCount = 2),
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = true, legalCount = 1),
            ),
        )
        val controller = harness.open()
        val choice = controller.snapshot.value.state
        assertEquals(2, harness.legalCount(choice))

        playHuman(controller, index = 1)
        val firstForced = controller.snapshot.value.state
        assertEquals(1, firstForced.ply)
        assertEquals(1, harness.legalCount(firstForced))
        assertTrue(controller.snapshot.value.humanTurn)
        assertEquals(choice, harness.savedPosition().turnStart)

        playHuman(controller)
        val secondForced = controller.snapshot.value.state
        assertEquals(2, secondForced.ply)
        assertEquals(1, harness.legalCount(secondForced))
        assertTrue(controller.snapshot.value.humanTurn)
        assertEquals(choice, harness.savedPosition().turnStart)

        playHuman(controller)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)
        assertEquals(choice, harness.savedPosition().turnStart)
        assertNotEquals(firstForced, harness.savedPosition().turnStart)
        assertNotEquals(secondForced, harness.savedPosition().turnStart)

        val reloaded = harness.open()
        assertTrue(reloaded.continueAfterFailure("two-forced") { true })
        assertEquals(choice, reloaded.snapshot.value.state)
        assertNotEquals(firstForced, reloaded.snapshot.value.state)
        assertNotEquals(secondForced, reloaded.snapshot.value.state)
        assertTrue(reloaded.snapshot.value.humanTurn)
    }

    @Test
    fun firstForcedActionStillRecordsACheckpoint() = runBlocking {
        val harness = CheckpointHarness(
            listOf(
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = false, legalCount = 1),
            ),
        )
        val controller = harness.open()
        val opening = controller.snapshot.value.state
        assertEquals(1, harness.legalCount(opening))
        assertTrue(harness.repository.progress.isEmpty())

        playHuman(controller)
        assertEquals(opening, harness.savedPosition().turnStart)
        playComputer(controller)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)
        assertEquals(opening, harness.savedPosition().turnStart)

        val reloaded = harness.open()
        assertTrue(reloaded.continueAfterFailure("first-forced") { true })
        assertEquals(opening, reloaded.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, reloaded.snapshot.value.outcome)
        assertEquals(1, harness.legalCount(reloaded.snapshot.value.state))
    }

    @Test
    fun aLaterChoiceReplacesTheCheckpointFromAForcedOpening() = runBlocking {
        val harness = CheckpointHarness(
            listOf(
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = false, legalCount = 1),
                CheckpointPly(human = true, legalCount = 2),
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = false, legalCount = 1),
            ),
        )
        val controller = harness.open()
        val opening = controller.snapshot.value.state
        playHuman(controller)
        assertEquals(opening, harness.savedPosition().turnStart)
        playComputer(controller)

        val choice = controller.snapshot.value.state
        assertEquals(2, choice.ply)
        assertEquals(2, harness.legalCount(choice))
        assertEquals(opening, harness.savedPosition().turnStart)
        playHuman(controller, index = 1)
        assertEquals(choice, harness.savedPosition().turnStart)

        val forced = controller.snapshot.value.state
        assertEquals(1, harness.legalCount(forced))
        playHuman(controller)
        assertEquals(choice, harness.savedPosition().turnStart)
        playComputer(controller)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)

        val reloaded = harness.open()
        assertTrue(reloaded.continueAfterFailure("replaced") { true })
        assertEquals(choice, reloaded.snapshot.value.state)
        assertNotEquals(opening, reloaded.snapshot.value.state)
    }

    @Test
    fun saveAndLoadKeepsTheCheckpointAcrossTwoContinues() = runBlocking {
        val harness = CheckpointHarness(
            listOf(
                CheckpointPly(human = true, legalCount = 2),
                CheckpointPly(human = false, legalCount = 1),
                CheckpointPly(human = true, legalCount = 1),
                CheckpointPly(human = false, legalCount = 1),
            ),
        )
        val first = harness.open()
        val choice = first.snapshot.value.state
        playHuman(first)
        playComputer(first)
        playHuman(first)
        playComputer(first)
        assertEquals(MatchOutcome.LOSS, first.snapshot.value.outcome)
        assertEquals(choice, harness.savedPosition().turnStart)

        val loadedLoss = harness.open()
        assertEquals(MatchOutcome.LOSS, loadedLoss.snapshot.value.outcome)
        assertTrue(loadedLoss.continueAfterFailure("continue-1") { true })
        assertEquals(choice, loadedLoss.snapshot.value.state)
        assertEquals(1, harness.savedPosition().losses)
        assertNull(harness.savedPosition().turnStart)

        val loadedChoice = harness.open()
        assertEquals(choice, loadedChoice.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, loadedChoice.snapshot.value.outcome)
        assertFalse(loadedChoice.continueAfterFailure("continue-again") { error("No second credit") })
        assertEquals(choice, loadedChoice.snapshot.value.state)
        assertEquals(1, harness.savedPosition().losses)

        playHuman(loadedChoice)
        assertEquals(choice, harness.savedPosition().turnStart)
        playComputer(loadedChoice)
        playHuman(loadedChoice)
        assertEquals(choice, harness.savedPosition().turnStart)
        playComputer(loadedChoice)
        assertEquals(MatchOutcome.LOSS, loadedChoice.snapshot.value.outcome)
        assertEquals(2, harness.savedPosition().losses)

        val secondLoss = harness.open()
        assertEquals(choice, harness.savedPosition().turnStart)
        assertTrue(secondLoss.continueAfterFailure("continue-2") { true })
        assertEquals(choice, secondLoss.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, secondLoss.snapshot.value.outcome)
        assertTrue(secondLoss.snapshot.value.humanTurn)
        assertEquals(2, harness.savedPosition().losses)
        assertNull(harness.savedPosition().turnStart)
        assertFalse(secondLoss.continueAfterFailure("continue-3") { error("Ongoing matches cannot spend a credit") })
        assertEquals(choice, secondLoss.snapshot.value.state)
    }

    @Test
    fun oldVersionOneLossSaveStillLoadsAndContinues() = runBlocking {
        val module = FakeMatchModule
        val ref = module.levelRef(Pack.MEDIUM, 2)
        val match = module.matchFor(ref)
        val turnStart = FakePosition(match, step = 3, choice = FakeAction.PASS)
        val state = FakePosition(match, step = 6, choice = FakeAction.LOSE)
        val position = MatchPosition(state, turnStart, losses = 1)
        val bytes = versionOneMatchSave(module.engine, position)
        assertEquals(position, MatchProgressCodec.decode(module.engine, bytes))
        assertArrayEquals(bytes, MatchProgressCodec.encode(module.engine, position))

        val repository = MatchTestRepository()
        repository.saveLevelProgress(
            LevelProgress(
                gameId = ref.gameId,
                levelId = ref.levelId,
                stateBytes = bytes,
                elapsedTimeMillis = 80L,
                hintsUsed = 1,
                completed = false,
                bestTimeMillis = null,
                attemptNumber = checkNotNull(ref.levelNumber),
            ),
        )
        val controller = MatchController.open(module, ref, repository, MonotonicClock { 80L })
        assertEquals(state, controller.snapshot.value.state)
        assertEquals(MatchOutcome.LOSS, controller.snapshot.value.outcome)
        assertEquals(80L, controller.snapshot.value.elapsedTimeMillis)
        assertTrue(controller.continueAfterFailure("from-old-save") { true })
        assertEquals(turnStart, controller.snapshot.value.state)
        assertTrue(controller.snapshot.value.humanTurn)
        assertEquals(MatchOutcome.ONGOING, controller.snapshot.value.outcome)
        assertEquals(80L, controller.snapshot.value.elapsedTimeMillis)
        val saved = repository.progress.single()
        assertEquals(1, saved.hintsUsed)
        assertNull(saved.pendingContinueTransactionId)
        assertEquals(1, MatchProgressCodec.decode(module.engine, saved.stateBytes).losses)
    }

    @Test
    fun oldVersionOneOngoingSaveWithNoCheckpointStillLoads() = runBlocking {
        val module = FakeMatchModule
        val ref = module.levelRef(Pack.EASY, 1)
        val match = module.matchFor(ref)
        val opening = module.engine.initialState(match)
        val position = MatchPosition(opening)
        val bytes = versionOneMatchSave(module.engine, position)
        assertEquals(position, MatchProgressCodec.decode(module.engine, bytes))
        assertArrayEquals(bytes, MatchProgressCodec.encode(module.engine, position))

        val repository = MatchTestRepository()
        repository.saveLevelProgress(
            LevelProgress(
                gameId = ref.gameId,
                levelId = ref.levelId,
                stateBytes = bytes,
                elapsedTimeMillis = 0L,
                hintsUsed = 0,
                completed = false,
                bestTimeMillis = null,
                attemptNumber = checkNotNull(ref.levelNumber),
            ),
        )
        val controller = MatchController.open(module, ref, repository, MonotonicClock { 0L })
        assertEquals(opening, controller.snapshot.value.state)
        assertEquals(MatchOutcome.ONGOING, controller.snapshot.value.outcome)
        assertEquals(1, module.engine.legalActions(opening).size)
        assertTrue(controller.playHumanAction(FakeAction.PASS, controller.snapshot.value.revision))
        assertEquals(opening, MatchProgressCodec.decode(module.engine, repository.progress.single().stateBytes).turnStart)
    }
}

/** Version 1 layout written before this task. The codec must still read it. */
private fun <S : Any> versionOneMatchSave(engine: MatchEngine<*, S, *>, position: MatchPosition<S>): ByteArray {
    val buffer = ByteArrayOutputStream()
    DataOutputStream(buffer).use { output ->
        output.writeInt(0x574D4154)
        output.writeByte(1)
        output.writeInt(position.losses)
        writeVersionedState(output, engine.encodeState(position.state))
        val checkpoint = position.turnStart
        if (checkpoint == null) output.writeInt(0) else writeVersionedState(output, engine.encodeState(checkpoint))
    }
    return buffer.toByteArray()
}

private fun writeVersionedState(output: DataOutputStream, bytes: ByteArray) {
    output.writeInt(bytes.size)
    output.write(bytes)
}

private class CheckpointHarness(plies: List<CheckpointPly>) {
    val module = CheckpointMatchModule(plies, MatchOutcome.LOSS)
    val repository = MatchTestRepository()
    private val ref = module.levelRef(Pack.EASY, 1)
    private val clock = MonotonicClock { 0L }

    suspend fun open() = MatchController.open(module, ref, repository, clock)

    fun legalCount(state: CheckpointState) = module.engine.legalActions(state).size

    fun savedPosition(): MatchPosition<CheckpointState> =
        MatchProgressCodec.decode(module.engine, repository.progress.single().stateBytes)
}

private suspend fun playHuman(
    controller: MatchController<CheckpointMatch, CheckpointState, CheckpointAction>,
    index: Int = 0,
) {
    assertTrue(controller.snapshot.value.humanTurn)
    assertTrue(controller.playHumanAction(CheckpointAction(index), controller.snapshot.value.revision))
}

private suspend fun playComputer(
    controller: MatchController<CheckpointMatch, CheckpointState, CheckpointAction>,
) {
    assertFalse(controller.snapshot.value.humanTurn)
    assertTrue(controller.playComputerAction(controller.snapshot.value.revision))
}
