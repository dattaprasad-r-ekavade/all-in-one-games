package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.GameEngine
import com.datathecodie.witgrid.engine.core.Grade
import com.datathecodie.witgrid.engine.core.HintStep
import com.datathecodie.witgrid.engine.core.Mark
import com.datathecodie.witgrid.engine.core.Move
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.Technique
import com.datathecodie.witgrid.engine.minisudoku.MiniSudokuEngine
import com.datathecodie.witgrid.engine.minisudoku.MiniSudokuPuzzle
import com.datathecodie.witgrid.games.EngineGameModule
import com.datathecodie.witgrid.games.GameLevel
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.minisudoku.MiniSudokuGameModule
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PlayControllerTest {
    @Test
    fun groupedGestureCreatesOneHistoryEntryAndSavesAfterTheGesture() = runBlocking {
        val repository = FakeProgressRepository()
        val clock = FakeClock(10_000)
        val controller = PlayController.open(testModule, testLevel, repository, clock)
        clock.advance(250)

        val changed = controller.applyGesture(
            listOf(
                Move.SetMark(Cell(0), Mark.FILLED),
                Move.SetMark(Cell(1), Mark.FILLED),
            ),
        )

        assertTrue(changed)
        assertTrue(controller.snapshot.value.solved)
        assertTrue(controller.snapshot.value.canUndo)
        assertEquals(1, repository.writes.size)
        assertEquals(250, repository.lastSaved().elapsedTimeMillis)
        assertEquals(2, TestEngine.decodeState(repository.lastSaved().stateBytes).marks.count { it == Mark.FILLED })
        assertEquals(250, controller.solvedEvents.first().elapsedTimeMillis)

        assertTrue(controller.undo())
        assertFalse(controller.snapshot.value.solved)
        assertTrue(controller.snapshot.value.canRedo)
        assertTrue(controller.redo())
        assertTrue(controller.snapshot.value.solved)
        assertEquals(3, repository.writes.size)
    }

    @Test
    fun overlappingGesturesAreAppliedInOrder() = runBlocking {
        val repository = BlockingFirstSaveRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(10_000))
        val firstMove = launch { controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED)) }
        repository.firstSaveStarted.await()
        val secondMove = launch(start = CoroutineStart.UNDISPATCHED) {
            controller.applyMove(Move.SetMark(Cell(1), Mark.FILLED))
        }

        repository.allowFirstSave.complete(Unit)
        firstMove.join()
        secondMove.join()

        assertEquals(List(2) { Mark.FILLED }, controller.snapshot.value.state.marks)
        assertEquals(2, repository.writes.size)
        assertEquals(List(2) { Mark.FILLED }, TestEngine.decodeState(repository.writes.last().stateBytes).marks)
    }

    @Test
    fun backgroundSaveWaitsForAnInFlightMoveSave() = runBlocking {
        val repository = BlockingFirstSaveRepository()
        val clock = FakeClock(20_000)
        val controller = PlayController.open(testModule, testLevel, repository, clock)
        val move = launch { controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED)) }
        repository.firstSaveStarted.await()
        clock.advance(400)
        val pause = launch(start = CoroutineStart.UNDISPATCHED) { controller.pauseForBackground() }
        clock.advance(1_500)

        repository.allowFirstSave.complete(Unit)
        move.join()
        pause.join()

        assertEquals(2, repository.writes.size)
        assertTrue(repository.writes.all { saved ->
            TestEngine.decodeState(saved.stateBytes).marks[0] == Mark.FILLED
        })
        assertEquals(400, repository.writes.last().elapsedTimeMillis)
    }

    @Test
    fun applyingAHintUsesOneHistoryEntryAndIncrementsHintCount() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(50))
        val hint = controller.nextHint()

        assertNotNull(hint)
        assertTrue(controller.applyHint(requireNotNull(hint)))

        assertEquals(1, controller.snapshot.value.hintsUsed)
        assertTrue(controller.snapshot.value.canUndo)
        assertEquals(1, repository.writes.size)
        assertTrue(controller.undo())
        assertEquals(1, controller.snapshot.value.hintsUsed)
    }

    @Test
    fun applyingARevealedHintDoesNotChargeUsageTwice() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(50))
        val hint = requireNotNull(controller.nextHint())
        val boardKeyBeforeHint = controller.currentBoardFingerprint()

        controller.recordHintUse("revealed-hint")
        assertTrue(controller.applyRevealedHint(hint))

        assertEquals(1, controller.snapshot.value.hintsUsed)
        assertTrue(boardKeyBeforeHint != controller.currentBoardFingerprint())
        assertTrue(controller.snapshot.value.canUndo)
    }

    @Test
    fun reopeningRestoresProgressButStartsWithEmptyUndoHistory() = runBlocking {
        val repository = FakeProgressRepository()
        val savedState = testModule.newState(testLevel)
            .let { testModule.applyMove(it, Move.SetMark(Cell(0), Mark.FILLED)) }
        repository.saveLevelProgress(
            LevelProgress(
                gameId = testModule.id,
                levelId = testLevel.ref.levelId,
                stateBytes = testModule.encodeState(savedState),
                elapsedTimeMillis = 4_500,
                hintsUsed = 2,
                completed = false,
                bestTimeMillis = null,
            ),
        )

        val restored = PlayController.open(testModule, testLevel, repository, FakeClock(30_000))

        assertEquals(savedState, restored.snapshot.value.state)
        assertEquals(4_500, restored.elapsedTimeMillis)
        assertEquals(2, restored.snapshot.value.hintsUsed)
        assertFalse(restored.snapshot.value.canUndo)
    }

    @Test
    fun elapsedTimerPausesInBackgroundAndContinuesOnReturn() = runBlocking {
        val repository = FakeProgressRepository()
        val clock = FakeClock(100)
        val controller = PlayController.open(testModule, testLevel, repository, clock)
        clock.advance(500)

        controller.pauseForBackground()
        clock.advance(5_000)
        controller.refreshTimer()
        assertEquals(500, controller.snapshot.value.elapsedTimeMillis)
        assertEquals(500, repository.lastSaved().elapsedTimeMillis)

        controller.resumeFromBackground()
        clock.advance(250)
        controller.refreshTimer()
        assertEquals(750, controller.snapshot.value.elapsedTimeMillis)
    }

    @Test
    fun restartResetsTheAttemptButKeepsCompletionAndBestTime() = runBlocking {
        val repository = FakeProgressRepository()
        val clock = FakeClock(40_000)
        val controller = PlayController.open(testModule, testLevel, repository, clock)
        clock.advance(250)
        assertTrue(controller.applyHint(requireNotNull(controller.nextHint())))
        controller.applyMove(Move.SetMark(Cell(1), Mark.FILLED))
        assertEquals(250, controller.solvedEvents.first().elapsedTimeMillis)

        clock.advance(5_000)
        controller.restart()

        val restarted = controller.snapshot.value
        assertEquals(List(2) { Mark.EMPTY }, restarted.state.marks)
        assertFalse(restarted.solved)
        assertFalse(restarted.canUndo)
        assertFalse(restarted.canRedo)
        assertEquals(0, restarted.hintsUsed)
        assertTrue(restarted.completed)
        assertEquals(250, restarted.bestTimeMillis)
        assertEquals(0, restarted.elapsedTimeMillis)

        clock.advance(100)
        controller.refreshTimer()
        assertEquals(100, controller.snapshot.value.elapsedTimeMillis)
        val saved = repository.lastSaved()
        assertEquals(0, saved.elapsedTimeMillis)
        assertTrue(saved.completed)
        assertEquals(250, saved.bestTimeMillis)
        assertEquals(List(2) { Mark.EMPTY }, TestEngine.decodeState(saved.stateBytes).marks)

        controller.applyGesture(listOf(Move.SetMark(Cell(0), Mark.FILLED), Move.SetMark(Cell(1), Mark.FILLED)))
        val secondSolve = controller.solvedEvents.first()
        assertEquals(100, secondSolve.elapsedTimeMillis)
        assertEquals(0, secondSolve.hintsUsed)
        assertEquals(100, secondSolve.bestTimeMillis)
    }

    @Test
    fun restartWhilePausedStaysPausedUntilResume() = runBlocking {
        val repository = FakeProgressRepository()
        val clock = FakeClock(60_000)
        val controller = PlayController.open(testModule, testLevel, repository, clock)
        clock.advance(500)
        controller.pauseForBackground()

        controller.restart()
        clock.advance(5_000)
        controller.refreshTimer()
        assertEquals(0, controller.snapshot.value.elapsedTimeMillis)
        assertEquals(0, repository.lastSaved().elapsedTimeMillis)

        clock.advance(3_000)
        controller.refreshTimer()
        assertEquals(0, controller.snapshot.value.elapsedTimeMillis)

        controller.resumeFromBackground()
        clock.advance(250)
        controller.refreshTimer()
        assertEquals(250, controller.snapshot.value.elapsedTimeMillis)
    }

    @Test
    fun undoAndRedoEachSaveTheRestoredState() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(10_000))
        controller.applyGesture(solvingMoves())
        assertEquals(1, repository.writes.size)

        assertTrue(controller.undo())
        assertEquals(2, repository.writes.size)
        assertEquals(List(2) { Mark.EMPTY }, savedMarks(repository))

        assertTrue(controller.redo())
        assertEquals(3, repository.writes.size)
        assertEquals(List(2) { Mark.FILLED }, savedMarks(repository))
    }

    @Test
    fun solvedEventFiresOncePerAttempt() = runBlocking {
        val controller = PlayController.open(testModule, testLevel, FakeProgressRepository(), FakeClock(10_000))
        controller.applyGesture(solvingMoves())
        assertNotNull(withTimeoutOrNull(NO_EVENT_WAIT_MILLIS) { controller.solvedEvents.first() })

        controller.undo()
        controller.applyGesture(solvingMoves())
        assertNull(withTimeoutOrNull(NO_EVENT_WAIT_MILLIS) { controller.solvedEvents.first() })

        controller.restart()
        controller.applyGesture(solvingMoves())
        assertNotNull(withTimeoutOrNull(NO_EVENT_WAIT_MILLIS) { controller.solvedEvents.first() })
    }

    @Test
    fun mistakesMadeCountsNewWrongEntriesOnly() = runBlocking {
        val controller = PlayController.open(testModule, testLevel, FakeProgressRepository(), FakeClock(10_000))
        controller.applyMove(Move.SetMark(Cell(0), Mark.CROSSED))
        assertEquals(1, controller.snapshot.value.mistakesMade)
        controller.applyMove(Move.SetMark(Cell(1), Mark.CROSSED))
        assertEquals(2, controller.snapshot.value.mistakesMade)

        controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED))
        assertEquals(2, controller.snapshot.value.mistakesMade)
        controller.undo()
        controller.redo()
        assertEquals(2, controller.snapshot.value.mistakesMade)

        controller.restart()
        assertEquals(0, controller.snapshot.value.mistakesMade)
    }

    @Test
    fun changingWrongDigitCountsAgainButNoOpAndNotesDoNot() = runBlocking {
        val puzzle = MiniSudokuPuzzle(
            id = "mistake-test",
            givens = List(36) { null },
            solution = List(36) { index ->
                val row = index / 6
                val column = index % 6
                (row * 3 + row / 2 + column) % 6 + 1
            },
            pack = Pack.EASY,
            storedGrade = "easy",
        )
        val level = GameLevel(
            ref = LevelRef(MiniSudokuEngine.id, "mistake-test-easy", Pack.EASY),
            size = 6,
            puzzle = puzzle,
        )
        val repository = FakeProgressRepository()
        val controller = PlayController.open(
            gameModule = MiniSudokuGameModule,
            level = level,
            progressRepository = repository,
            clock = FakeClock(10_000),
            mistakeLimitEnabled = true,
        )

        controller.applyMove(Move.SetDigit(Cell(0), 2))
        controller.applyMove(Move.SetNotes(Cell(1), 1))
        controller.applyMove(Move.SetDigit(Cell(0), 3))
        controller.applyMove(Move.SetDigit(Cell(0), 3))

        assertEquals(2, controller.snapshot.value.mistakesMade)
        assertEquals(2, repository.lastSaved().mistakesMade)
        assertEquals(setOf(Cell(0)), controller.snapshot.value.mistakes.toSet())
    }

    @Test
    fun gestureStopsAtFailureThresholdSoContinueAddsAUsableMistake() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(10_000),
            mistakeLimitEnabled = true,
        )

        controller.applyGesture(List(4) { index -> Move.SetMark(Cell(index), Mark.CROSSED) })
        assertEquals(3, controller.snapshot.value.mistakesMade)
        assertEquals(Mark.EMPTY, controller.snapshot.value.state.marks[3])

        assertTrue(controller.continueAfterFailure("continue-transaction-1"))
        assertFalse(controller.applyMove(Move.SetMark(Cell(3), Mark.CROSSED)))
        assertTrue(controller.completeContinueTransaction("continue-transaction-1"))
        assertTrue(controller.applyMove(Move.SetMark(Cell(3), Mark.CROSSED)))
        assertEquals(4, controller.snapshot.value.mistakesMade)
        assertTrue(controller.snapshot.value.failed)
    }

    @Test
    fun enabledMistakeLimitFailsAtThreeAndLocksTheBoard() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(10_000),
            mistakeLimitEnabled = true,
        )

        assertTrue(
            controller.applyGesture(
                List(4) { index -> Move.SetMark(Cell(index), Mark.CROSSED) },
            ),
        )

        assertEquals(3, controller.snapshot.value.mistakesMade)
        assertEquals(3, controller.snapshot.value.mistakesAllowed)
        assertTrue(controller.snapshot.value.failed)
        assertEquals(3, controller.snapshot.value.mistakes.size)
        assertEquals(List(3) { Mark.CROSSED } + Mark.EMPTY, controller.snapshot.value.state.marks)
        assertFalse(controller.applyMove(Move.SetMark(Cell(3), Mark.CROSSED)))
        assertEquals(3, controller.snapshot.value.mistakesMade)
        assertEquals(3, repository.lastSaved().mistakesMade)
    }

    @Test
    fun continuingPreservesBoardAndAllowanceAcrossReopen() = runBlocking {
        val repository = FakeProgressRepository()
        val clock = FakeClock(10_000)
        val controller = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = clock,
            mistakeLimitEnabled = true,
        )
        repeat(3) { index -> controller.applyMove(Move.SetMark(Cell(index), Mark.CROSSED)) }
        val failedBoard = controller.snapshot.value.state
        clock.advance(1_000)
        controller.refreshTimer()
        assertEquals(0, controller.snapshot.value.elapsedTimeMillis)

        assertTrue(controller.continueAfterFailure("continue-transaction-1"))
        assertEquals("continue-transaction-1", repository.lastSaved().pendingContinueTransactionId)
        assertEquals(failedBoard, controller.snapshot.value.state)
        assertEquals(3, controller.snapshot.value.mistakesMade)
        assertEquals(4, controller.snapshot.value.mistakesAllowed)
        assertFalse(controller.snapshot.value.failed)
        assertEquals(1, repository.lastSaved().extraMistakesGranted)
        clock.advance(200)
        controller.refreshTimer()
        assertEquals(200, controller.snapshot.value.elapsedTimeMillis)

        val reopened = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(20_000),
            mistakeLimitEnabled = true,
        )
        assertEquals(failedBoard, reopened.snapshot.value.state)
        assertEquals(3, reopened.snapshot.value.mistakesMade)
        assertFalse(reopened.snapshot.value.failed)
        assertEquals("continue-transaction-1", reopened.snapshot.value.pendingContinueTransactionId)
        assertTrue(reopened.continueAfterFailure("continue-transaction-1"))
        assertEquals(4, reopened.snapshot.value.mistakesAllowed)
        assertTrue(reopened.completeContinueTransaction("continue-transaction-1"))
        assertNull(reopened.snapshot.value.pendingContinueTransactionId)

        assertTrue(reopened.applyMove(Move.SetMark(Cell(3), Mark.CROSSED)))
        assertTrue(reopened.snapshot.value.failed)
        assertEquals(4, reopened.snapshot.value.mistakesMade)
        assertTrue(reopened.continueAfterFailure("continue-transaction-2"))
        assertEquals(5, reopened.snapshot.value.mistakesAllowed)
        assertFalse(reopened.snapshot.value.failed)
    }

    @Test
    fun disabledMistakeLimitDoesNotFailAndRestartClearsMistakesAndContinues() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(10_000),
        )
        repeat(3) { index -> controller.applyMove(Move.SetMark(Cell(index), Mark.CROSSED)) }

        assertFalse(controller.snapshot.value.failed)
        assertEquals(3, controller.snapshot.value.mistakesMade)

        val enabledController = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(20_000),
            mistakeLimitEnabled = true,
        )
        assertTrue(enabledController.snapshot.value.failed)
        assertTrue(enabledController.continueAfterFailure("continue-transaction-1"))
        enabledController.restart()

        assertEquals(0, enabledController.snapshot.value.mistakesMade)
        assertEquals(3, enabledController.snapshot.value.mistakesAllowed)
        assertFalse(enabledController.snapshot.value.failed)
        assertEquals(0, repository.lastSaved().mistakesMade)
        assertEquals(0, repository.lastSaved().extraMistakesGranted)
        assertNull(repository.lastSaved().pendingContinueTransactionId)
    }

    @Test
    fun restartingFailedAttemptRestartsTheTimerAfterResettingTheMistakeLimit() = runBlocking {
        val clock = FakeClock(10_000)
        val controller = PlayController.open(
            gameModule = testModule,
            level = fourCellTestLevel,
            progressRepository = FakeProgressRepository(),
            clock = clock,
            mistakeLimitEnabled = true,
        )
        repeat(3) { index -> controller.applyMove(Move.SetMark(Cell(index), Mark.CROSSED)) }
        clock.advance(1_000)
        assertTrue(controller.snapshot.value.failed)

        controller.restart()
        clock.advance(150)
        controller.refreshTimer()

        assertFalse(controller.snapshot.value.failed)
        assertEquals(0, controller.snapshot.value.mistakesMade)
        assertEquals(150, controller.snapshot.value.elapsedTimeMillis)
    }

    @Test
    fun solvedBoardStopsTheTimer() = runBlocking {
        val clock = FakeClock(10_000)
        val controller = PlayController.open(testModule, testLevel, FakeProgressRepository(), clock)
        clock.advance(250)
        controller.applyGesture(solvingMoves())

        clock.advance(5_000)
        controller.refreshTimer()
        assertEquals(250, controller.snapshot.value.elapsedTimeMillis)

        controller.undo()
        clock.advance(100)
        controller.refreshTimer()
        assertEquals(350, controller.snapshot.value.elapsedTimeMillis)
    }

    @Test
    fun undoOutOfSolvedBoardStaysStoppedWhileInBackground() = runBlocking {
        val clock = FakeClock(10_000)
        val controller = PlayController.open(testModule, testLevel, FakeProgressRepository(), clock)
        clock.advance(250)
        controller.applyGesture(solvingMoves())
        controller.pauseForBackground()
        controller.undo()

        clock.advance(1_000)
        controller.refreshTimer()
        assertEquals(250, controller.snapshot.value.elapsedTimeMillis)

        controller.resumeFromBackground()
        clock.advance(100)
        controller.refreshTimer()
        assertEquals(350, controller.snapshot.value.elapsedTimeMillis)
    }

    @Test
    fun recordHintUseCountsAHintWithoutChangingTheBoard() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(50))

        controller.recordHintUse("test-hint")

        assertEquals(1, controller.snapshot.value.hintsUsed)
        assertEquals(1, repository.lastSaved().hintsUsed)
        assertEquals(List(2) { Mark.EMPTY }, controller.snapshot.value.state.marks)
        assertFalse(controller.snapshot.value.canUndo)
    }

    @Test
    fun appliedHintIsSavedWithItsStateAndCount() = runBlocking {
        val repository = FakeProgressRepository()
        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(50))
        val hint = requireNotNull(controller.nextHint())

        assertTrue(controller.applyHint(hint))

        assertEquals(1, controller.snapshot.value.hintsUsed)
        assertEquals(1, repository.lastSaved().hintsUsed)
        assertEquals(listOf(Mark.FILLED, Mark.EMPTY), savedMarks(repository))
    }

    @Test
    fun unreadableSaveStartsAFreshAttemptAndKeepsCompletion() = runBlocking {
        val repository = FakeProgressRepository()
        repository.saveLevelProgress(
            savedProgress(stateBytes = byteArrayOf(9), completed = true, bestTimeMillis = 3_000),
        )

        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(30_000))

        val snapshot = controller.snapshot.value
        assertEquals(List(2) { Mark.EMPTY }, snapshot.state.marks)
        assertEquals(0, snapshot.elapsedTimeMillis)
        assertEquals(0, snapshot.hintsUsed)
        assertTrue(snapshot.completed)
        assertEquals(3_000, snapshot.bestTimeMillis)
    }

    @Test
    fun saveForAnotherPuzzleStartsAFreshAttempt() = runBlocking {
        val repository = FakeProgressRepository()
        val otherPuzzleState = TestState(
            TestPuzzle(listOf(Mark.FILLED, Mark.CROSSED)),
            listOf(Mark.FILLED, Mark.EMPTY),
        )
        repository.saveLevelProgress(savedProgress(stateBytes = TestEngine.encodeState(otherPuzzleState)))

        val controller = PlayController.open(testModule, testLevel, repository, FakeClock(30_000))

        assertEquals(List(2) { Mark.EMPTY }, controller.snapshot.value.state.marks)
        assertFalse(controller.snapshot.value.completed)
    }

    @Test
    fun repeatedBankPuzzleStartsFreshKeepsBestAndResumesOnlyItsOwnAttempt() = runBlocking {
        val repository = FakeProgressRepository()
        val firstLevel = testLevel.copy(ref = testLevel.ref.copy(levelNumber = 1, bankIndex = 0))
        val clock = FakeClock(10_000)
        val first = PlayController.open(testModule, firstLevel, repository, clock)
        val firstEmptyFingerprint = first.currentBoardFingerprint()
        clock.advance(300)
        first.applyHint(requireNotNull(first.nextHint()))
        first.applyHint(requireNotNull(first.nextHint()))
        assertTrue(first.snapshot.value.completed)

        val loopLevel = firstLevel.copy(ref = firstLevel.ref.copy(levelNumber = 3))
        val repeated = PlayController.open(testModule, loopLevel, repository, clock)
        assertEquals(List(2) { Mark.EMPTY }, repeated.snapshot.value.state.marks)
        assertEquals(0L, repeated.snapshot.value.elapsedTimeMillis)
        assertEquals(0, repeated.snapshot.value.hintsUsed)
        assertEquals(0, repeated.snapshot.value.mistakesMade)
        assertEquals(null, repeated.snapshot.value.pendingContinueTransactionId)
        assertEquals(300L, repeated.snapshot.value.bestTimeMillis)
        assertFalse(repeated.snapshot.value.completed)
        assertFalse(repeated.snapshot.value.solved)
        assertFalse(repeated.snapshot.value.canUndo)
        assertTrue(firstEmptyFingerprint != repeated.currentBoardFingerprint())
        repeated.applyMove(solvingMoves().first())
        clock.advance(500)
        repeated.pauseForBackground()

        val resumed = PlayController.open(testModule, loopLevel, repository, clock)
        assertEquals(listOf(Mark.FILLED, Mark.EMPTY), resumed.snapshot.value.state.marks)
        assertEquals(500L, resumed.snapshot.value.elapsedTimeMillis)
        resumed.applyMove(solvingMoves().last())
        assertEquals(300L, resumed.solvedEvents.first().bestTimeMillis)
        assertEquals(3L, repository.lastSaved().attemptNumber)
        assertTrue(TestEngine.isSolved(firstLevel.puzzle, TestEngine.decodeState(
            requireNotNull(repository.getAttemptProgress(testModule.id, firstLevel.ref.levelId, 1)).stateBytes,
        )))
    }

    @Test
    fun legacyBankSaveResumesAtItsOneBasedIndexButCannotLeakIntoLaterLoop() = runBlocking {
        val repository = FakeProgressRepository()
        val legacyState = TestEngine.initialState(testLevel.puzzle).copy(marks = listOf(Mark.FILLED, Mark.EMPTY))
        repository.saveLevelProgress(savedProgress(TestEngine.encodeState(legacyState)))
        val numbered = testLevel.copy(ref = testLevel.ref.copy(levelNumber = 2, bankIndex = 1))
        val controller = PlayController.open(testModule, numbered, repository, FakeClock(10_000))
        assertEquals(legacyState.marks, controller.snapshot.value.state.marks)
        assertEquals(4_500L, controller.snapshot.value.elapsedTimeMillis)
        assertEquals(2, controller.snapshot.value.hintsUsed)
        controller.pauseForBackground()
        assertEquals(2L, repository.lastSaved().attemptNumber)

        val later = numbered.copy(ref = numbered.ref.copy(levelNumber = 5))
        val loop = PlayController.open(testModule, later, repository, FakeClock(20_000))
        assertEquals(List(2) { Mark.EMPTY }, loop.snapshot.value.state.marks)
        assertEquals(0, loop.snapshot.value.hintsUsed)
    }

    @Test
    fun hintSearchRunsOnBackgroundDispatcherAndDoesNotBlockMovesUndoRestartOrPause() = runBlocking {
        val callerThread = Thread.currentThread()
        val background = NamedTestDispatcher("play-hint-bg")
        try {
            val repository = FakeProgressRepository()
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            var searchThread: Thread? = null
            var capturedStateBySearch: TestState? = null
            val module = EngineGameModule(
                object : GameEngine<TestPuzzle, TestState> by TestEngine {
                    override fun nextStep(puzzle: TestPuzzle, state: TestState): HintStep? {
                        searchThread = Thread.currentThread()
                        capturedStateBySearch = state
                        searchStarted.countDown()
                        assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                        return TestEngine.nextStep(puzzle, state)
                    }
                },
                TestState::puzzle,
            ) { 1 }
            val controller = PlayController.open(
                gameModule = module,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            var result: PlayHintResult<TestState>? = null
            val hintJob = launch(start = CoroutineStart.UNDISPATCHED) { result = controller.requestHint(allowance) }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))

            assertTrue(controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED)))
            assertTrue(controller.undo())
            controller.pauseForBackground()
            controller.resumeFromBackground()
            controller.restart()

            releaseSearch.countDown()
            withTimeout(5_000) { hintJob.join() }

            assertNotEquals(callerThread, searchThread)
            assertEquals(List(4) { Mark.EMPTY }, capturedStateBySearch?.marks)
            assertEquals(PlayHintResult.Stale, result)
            assertEquals(0, allowance.hintKeys.size)
            assertEquals(0, controller.snapshot.value.hintsUsed)
        } finally {
            background.close()
        }
    }

    @Test
    fun hintOnStateThatChangedDuringSearchIsNotShownAndNotCharged() = runBlocking {
        val background = NamedTestDispatcher("play-stale-hint-bg")
        try {
            val repository = FakeProgressRepository()
            val searchStarted = CountDownLatch(1)
            val releaseSearch = CountDownLatch(1)
            val module = EngineGameModule(
                object : GameEngine<TestPuzzle, TestState> by TestEngine {
                    override fun nextStep(puzzle: TestPuzzle, state: TestState): HintStep? {
                        searchStarted.countDown()
                        assertTrue(releaseSearch.await(5, TimeUnit.SECONDS))
                        return TestEngine.nextStep(puzzle, state)
                    }
                },
                TestState::puzzle,
            ) { 1 }
            val controller = PlayController.open(
                gameModule = module,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            var result: PlayHintResult<TestState>? = null
            val hintJob = launch(start = CoroutineStart.UNDISPATCHED) { result = controller.requestHint(allowance) }
            assertTrue(searchStarted.await(5, TimeUnit.SECONDS))

            assertTrue(controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED)))
            val writesBeforeRelease = repository.writes.size
            releaseSearch.countDown()
            withTimeout(5_000) { hintJob.join() }

            assertEquals(PlayHintResult.Stale, result)
            assertEquals(0, allowance.hintKeys.size)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertEquals(writesBeforeRelease, repository.writes.size)
        } finally {
            background.close()
        }
    }

    @Test
    fun applyRevealedHintFromOldStateReturnsFalseWithoutSearchingAndSameStateHasNoSecondSearch() = runBlocking {
        val background = NamedTestDispatcher("play-apply-hint-bg")
        try {
            val repository = FakeProgressRepository()
            val searchCount = AtomicInteger(0)
            val module = EngineGameModule(
                object : GameEngine<TestPuzzle, TestState> by TestEngine {
                    override fun nextStep(puzzle: TestPuzzle, state: TestState): HintStep? {
                        searchCount.incrementAndGet()
                        return TestEngine.nextStep(puzzle, state)
                    }
                },
                TestState::puzzle,
            ) { 1 }
            val controller = PlayController.open(
                gameModule = module,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
                hintDispatcher = background,
            )
            val allowance = RecordingAllowance()

            val revealed = controller.requestHint(allowance) as PlayHintResult.Available
            val step = (revealed.hint as HintUi.Step).hintStep
            assertEquals(1, searchCount.get())
            assertEquals(1, controller.snapshot.value.hintsUsed)

            assertTrue(controller.applyRevealedHint(step, expectedState = revealed.state))
            assertEquals(1, searchCount.get())
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(Mark.FILLED, controller.snapshot.value.state.marks[0])

            val secondRevealed = controller.requestHint(allowance) as PlayHintResult.Available
            val secondStep = (secondRevealed.hint as HintUi.Step).hintStep
            assertEquals(2, searchCount.get())
            assertTrue(controller.applyMove(Move.SetMark(Cell(2), Mark.FILLED)))
            val writesBeforeStaleApply = repository.writes.size

            assertFalse(controller.applyRevealedHint(secondStep, expectedState = secondRevealed.state))
            assertEquals(2, searchCount.get())
            assertEquals(writesBeforeStaleApply, repository.writes.size)
            assertEquals(Mark.EMPTY, controller.snapshot.value.state.marks[1])
        } finally {
            background.close()
        }
    }

    @Test
    fun requestHintKeepsMistakePriorityAndAllowanceRules() = runBlocking {
        val repository = FakeProgressRepository()
        val searchCount = AtomicInteger(0)
        val module = EngineGameModule(
            object : GameEngine<TestPuzzle, TestState> by TestEngine {
                override fun nextStep(puzzle: TestPuzzle, state: TestState): HintStep? {
                    searchCount.incrementAndGet()
                    return TestEngine.nextStep(puzzle, state)
                }
            },
            TestState::puzzle,
        ) { 1 }
        val controller = PlayController.open(
            gameModule = module,
            level = fourCellTestLevel,
            progressRepository = repository,
            clock = FakeClock(10_000),
        )

        assertTrue(controller.applyMove(Move.SetMark(Cell(0), Mark.CROSSED)))
        val mistakeResult = controller.requestHint(RecordingAllowance())
        assertEquals(
            PlayHintResult.Available(HintUi.Mistake(listOf(Cell(0))), controller.snapshot.value.state),
            mistakeResult,
        )
        assertEquals(0, searchCount.get())
        assertEquals(1, controller.snapshot.value.hintsUsed)

        assertTrue(controller.undo())
        val alreadyCharged = object : Allowance {
            override suspend fun allowHint(hintKey: String): HintAllowanceDecision =
                HintAllowanceDecision.AlreadyCharged

            override suspend fun allowCheck(): Boolean = true
        }
        val repeated = controller.requestHint(alreadyCharged)
        assertTrue(repeated is PlayHintResult.Available)
        assertEquals(1, controller.snapshot.value.hintsUsed)

        val denied = object : Allowance {
            override suspend fun allowHint(hintKey: String): HintAllowanceDecision = HintAllowanceDecision.Denied

            override suspend fun allowCheck(): Boolean = false
        }
        assertEquals(PlayHintResult.NotAllowed, controller.requestHint(denied))
        assertEquals(1, controller.snapshot.value.hintsUsed)
    }

    @Test
    fun suspendingSaveAfterApprovalIgnoresMovesAndShowsHintWithUsageSaved() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val saveStarted = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val repository = FakeProgressRepository().apply {
                var suspendNextSave = true
                suspendOnSave = {
                    if (suspendNextSave) {
                        suspendNextSave = false
                        saveStarted.complete(Unit)
                        releaseSave.await()
                    }
                }
            }
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
            )
            val interactionMutex = Mutex()
            val hintSession = createPlayHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = interactionMutex,
                controller = controller,
                allowance = allowance,
            )
            var queuedInteraction = false
            fun performBoardInteraction(action: suspend () -> Unit) {
                if (hintSession.clearFeedback()) {
                    queuedInteraction = true
                    persistenceScope.launch { interactionMutex.withLock { action() } }
                }
            }

            hintSession.requestHint()
            withTimeout(5_000) { saveStarted.await() }

            assertEquals(1, allowance.chargedHintKeys.size)
            assertTrue(hintSession.state.value.pending)
            assertTrue(hintSession.state.value.committing)

            performBoardInteraction { controller.applyGesture(listOf(Move.SetMark(Cell(0), Mark.CROSSED))) }
            performBoardInteraction { controller.undo() }
            performBoardInteraction { controller.redo() }
            performBoardInteraction { controller.restart() }
            hintSession.requestHint()
            assertFalse(queuedInteraction)
            assertFalse(controller.applyMove(Move.SetMark(Cell(0), Mark.CROSSED)))

            releaseSave.complete(Unit)
            val settled = withTimeout(5_000) { hintSession.state.first { !it.pending } }

            assertFalse(settled.pending)
            assertFalse(settled.committing)
            assertTrue(settled.request is HintDialogState.Available)
            assertEquals(setOf(Cell(0)), settled.highlightedCells)
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(List(4) { Mark.EMPTY }, controller.snapshot.value.state.marks)
            assertFalse(controller.snapshot.value.canUndo)
            assertEquals(1, repository.writes.size)
            assertEquals(1, repository.lastSaved().hintsUsed)
            assertFalse(queuedInteraction)

            assertTrue(hintSession.clearFeedback())
            assertTrue(controller.applyMove(Move.SetMark(Cell(1), Mark.FILLED)))
            assertEquals(listOf(Mark.EMPTY, Mark.FILLED, Mark.EMPTY, Mark.EMPTY), controller.snapshot.value.state.marks)
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun invalidatingBeforeCommitPhaseChargesNothing() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val directRepository = FakeProgressRepository()
            val directAllowance = SuspendableTrackingAllowance()
            val directController = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = directRepository,
                clock = FakeClock(10_000),
            )
            assertEquals(
                PlayHintResult.Stale,
                directController.requestHint(directAllowance) { false },
            )
            assertTrue(directAllowance.requestedHintKeys.isEmpty())
            assertTrue(directAllowance.chargedHintKeys.isEmpty())
            assertEquals(0, directController.snapshot.value.hintsUsed)
            assertTrue(directRepository.writes.isEmpty())

            val repository = FakeProgressRepository()
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
            )
            lateinit var hintSession: HintSession<HintUi, TestState>
            var sessionResult: PlayHintResult<TestState>? = null
            val resultRecorded = CompletableDeferred<Unit>()
            hintSession = HintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                onSaveError = {},
                onSaveSuccess = {},
                search = { beginCommit ->
                    val result = controller.requestHint(allowance) {
                        assertTrue(hintSession.clearFeedback())
                        beginCommit()
                    }
                    sessionResult = result
                    resultRecorded.complete(Unit)
                    when (result) {
                        is PlayHintResult.Available -> HintSessionResult.Available(
                            hint = result.hint,
                            state = result.state,
                            highlightedCells = result.hint.cells.toSet(),
                        )
                        PlayHintResult.NoStep -> HintSessionResult.NoStep
                        PlayHintResult.NotAllowed -> HintSessionResult.NotAllowed
                        PlayHintResult.Stale -> HintSessionResult.Stale
                    }
                },
                apply = { _, _ -> false },
            )

            hintSession.requestHint()
            withTimeout(5_000) { resultRecorded.await() }
            val settled = withTimeout(5_000) { hintSession.state.first { !it.pending } }

            assertEquals(PlayHintResult.Stale, sessionResult)
            assertFalse(settled.committing)
            assertNull(settled.request)
            assertTrue(allowance.requestedHintKeys.isEmpty())
            assertTrue(allowance.chargedHintKeys.isEmpty())
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(repository.writes.isEmpty())
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun disposeDuringCommitPhaseFinishesNonCancellableChargeAndSaveAndSameBoardIsAlreadyCharged() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val allowStarted = CompletableDeferred<Unit>()
            val releaseAllow = CompletableDeferred<Unit>()
            val saveStarted = CompletableDeferred<Unit>()
            val releaseSave = CompletableDeferred<Unit>()
            val saveFinished = CompletableDeferred<Unit>()
            val allowance = SuspendableTrackingAllowance(
                suspendOnAllow = {
                    allowStarted.complete(Unit)
                    releaseAllow.await()
                },
            )
            val repository = FakeProgressRepository().apply {
                var suspendFirstSave = true
                suspendOnSave = {
                    if (suspendFirstSave) {
                        suspendFirstSave = false
                        saveStarted.complete(Unit)
                        releaseSave.await()
                    }
                }
                onSaveCompleted = { saveFinished.complete(Unit) }
            }
            val controller = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
            )
            val hintSession = createPlayHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                controller = controller,
                allowance = allowance,
            )

            hintSession.requestHint()
            withTimeout(5_000) { allowStarted.await() }
            hintSession.dispose()
            searchScope.cancel()
            assertFalse(hintSession.state.value.pending)
            assertFalse(hintSession.state.value.committing)

            releaseAllow.complete(Unit)
            withTimeout(5_000) { saveStarted.await() }
            releaseSave.complete(Unit)
            withTimeout(5_000) { saveFinished.await() }
            withTimeout(5_000) { controller.snapshot.first { it.hintsUsed == 1 } }
            controller.pauseForBackground()

            assertEquals(1, allowance.chargedHintKeys.size)
            assertEquals(1, controller.snapshot.value.hintsUsed)
            assertEquals(1, repository.lastSaved().hintsUsed)

            val reopened = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(20_000),
            )
            val repeatResult = reopened.requestHint(allowance)
            assertTrue(repeatResult is PlayHintResult.Available)
            assertEquals(1, allowance.chargedHintKeys.size)
            assertEquals(1, reopened.snapshot.value.hintsUsed)
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    @Test
    fun errorInAllowHintOrSaveEndsPendingAndCommitPhaseWithoutIncrementingHintsUsed() = runBlocking {
        val searchScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        val persistenceScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext[Job]))
        try {
            val repository = FakeProgressRepository().apply {
                throwOnSave = { IllegalStateException("disk full") }
            }
            val allowance = SuspendableTrackingAllowance()
            val controller = PlayController.open(
                gameModule = testModule,
                level = fourCellTestLevel,
                progressRepository = repository,
                clock = FakeClock(10_000),
            )
            var saveErrors = 0
            val hintSession = createPlayHintSession(
                searchScope = searchScope,
                persistenceScope = persistenceScope,
                interactionMutex = Mutex(),
                controller = controller,
                allowance = allowance,
                onSaveError = { saveErrors += 1 },
            )

            hintSession.requestHint()
            val afterSaveError = withTimeout(5_000) { hintSession.state.first { !it.pending } }
            assertFalse(afterSaveError.pending)
            assertFalse(afterSaveError.committing)
            assertNull(afterSaveError.request)
            assertEquals(1, saveErrors)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(hintSession.clearFeedback())

            repository.throwOnSave = null
            allowance.chargedHintKeys.clear()
            allowance.throwOnAllow = { IllegalStateException("allowance failure") }
            hintSession.requestHint()
            val afterAllowError = withTimeout(5_000) { hintSession.state.first { !it.pending } }
            assertFalse(afterAllowError.pending)
            assertFalse(afterAllowError.committing)
            assertNull(afterAllowError.request)
            assertEquals(2, saveErrors)
            assertEquals(0, controller.snapshot.value.hintsUsed)
            assertTrue(hintSession.clearFeedback())

            allowance.throwOnAllow = null
            assertTrue(controller.applyMove(Move.SetMark(Cell(0), Mark.FILLED)))
            assertEquals(Mark.FILLED, controller.snapshot.value.state.marks[0])
        } finally {
            searchScope.cancel()
            persistenceScope.cancel()
        }
    }

    private fun createPlayHintSession(
        searchScope: CoroutineScope,
        persistenceScope: CoroutineScope,
        interactionMutex: Mutex,
        controller: PlayController<TestPuzzle, TestState>,
        allowance: Allowance,
        onSaveError: () -> Unit = {},
    ): HintSession<HintUi, TestState> = HintSession(
        searchScope = searchScope,
        persistenceScope = persistenceScope,
        interactionMutex = interactionMutex,
        onSaveError = onSaveError,
        onSaveSuccess = {},
        search = { beginCommit ->
            when (val result = controller.requestHint(allowance, beginCommit)) {
                is PlayHintResult.Available -> HintSessionResult.Available(
                    hint = result.hint,
                    state = result.state,
                    highlightedCells = result.hint.cells.toSet(),
                )
                PlayHintResult.NoStep -> HintSessionResult.NoStep
                PlayHintResult.NotAllowed -> HintSessionResult.NotAllowed
                PlayHintResult.Stale -> HintSessionResult.Stale
            }
        },
        apply = { hint, state ->
            val step = hint as? HintUi.Step ?: return@HintSession false
            controller.applyRevealedHint(step.hintStep, state)
        },
    )

    private fun solvingMoves() = listOf(
        Move.SetMark(Cell(0), Mark.FILLED),
        Move.SetMark(Cell(1), Mark.FILLED),
    )

    private fun savedMarks(repository: FakeProgressRepository): List<Mark> =
        TestEngine.decodeState(repository.lastSaved().stateBytes).marks

    private fun savedProgress(
        stateBytes: ByteArray,
        completed: Boolean = false,
        bestTimeMillis: Long? = null,
    ) = LevelProgress(
        gameId = testModule.id,
        levelId = testLevel.ref.levelId,
        stateBytes = stateBytes,
        elapsedTimeMillis = 4_500,
        hintsUsed = 2,
        completed = completed,
        bestTimeMillis = bestTimeMillis,
    )

    private fun FakeProgressRepository.lastSaved(): LevelProgress = requireNotNull(writes.lastOrNull())

    private data class TestPuzzle(val solution: List<Mark>)

    private data class TestState(val puzzle: TestPuzzle, val marks: List<Mark>)

    private object TestEngine : GameEngine<TestPuzzle, TestState> {
        override val id = "test"

        override fun decodePuzzle(line: String) = TestPuzzle(List(2) { Mark.FILLED })

        override fun encodePuzzle(puzzle: TestPuzzle) =
            puzzle.solution.joinToString(separator = ",") { it.name }

        override fun initialState(puzzle: TestPuzzle) = TestState(puzzle, List(puzzle.solution.size) { Mark.EMPTY })

        override fun applyMove(state: TestState, move: Move): TestState {
            val setMark = move as? Move.SetMark
                ?: throw IllegalArgumentException("Test engine accepts mark moves only")
            require(setMark.cell.index < state.marks.size)
            val updated = state.marks.toMutableList()
            updated[setMark.cell.index] = setMark.mark
            return state.copy(marks = updated)
        }

        override fun isSolved(puzzle: TestPuzzle, state: TestState): Boolean =
            state.marks == puzzle.solution

        override fun mistakes(puzzle: TestPuzzle, state: TestState): List<Cell> =
            state.marks.indices.filter { index ->
                state.marks[index] != Mark.EMPTY && state.marks[index] != puzzle.solution[index]
            }.map(::Cell)

        override fun countSolutions(puzzle: TestPuzzle, limit: Int): Int {
            require(limit > 0)
            return minOf(1, limit)
        }

        override fun nextStep(puzzle: TestPuzzle, state: TestState): HintStep? {
            if (mistakes(puzzle, state).isNotEmpty()) return null
            val index = state.marks.indices.firstOrNull { state.marks[it] == Mark.EMPTY } ?: return null
            return HintStep(
                technique = Technique("fill", "Fill", 0),
                cells = listOf(Cell(index)),
                explanation = "Fill the next cell.",
                moves = listOf(Move.SetMark(Cell(index), puzzle.solution[index])),
            )
        }

        override fun grade(puzzle: TestPuzzle) = Grade(Technique("fill", "Fill", 0), 1, Pack.EASY)

        override fun generate(rng: SplitMix64, pack: Pack) = TestPuzzle(List(2) { Mark.FILLED })

        override fun encodeState(state: TestState): ByteArray {
            val bytes = ByteArrayOutputStream()
            DataOutputStream(bytes).use { output ->
                output.writeByte(1)
                output.writeInt(state.marks.size)
                state.puzzle.solution.forEach { output.writeByte(it.ordinal) }
                state.marks.forEach { output.writeByte(it.ordinal) }
            }
            return bytes.toByteArray()
        }

        override fun decodeState(bytes: ByteArray): TestState =
            DataInputStream(ByteArrayInputStream(bytes)).use { input ->
                require(input.readUnsignedByte() == 1)
                val size = input.readInt()
                val solution = List(size) { Mark.entries[input.readUnsignedByte()] }
                val marks = List(size) { Mark.entries[input.readUnsignedByte()] }
                require(input.available() == 0)
                TestState(TestPuzzle(solution), marks)
            }
    }

    private class FakeProgressRepository : ProgressRepository {
        private val saved = mutableMapOf<Triple<String, String, Long>, LevelProgress>()
        val writes = mutableListOf<LevelProgress>()
        var suspendOnSave: (suspend () -> Unit)? = null
        var throwOnSave: (() -> Throwable)? = null
        var onSaveCompleted: (() -> Unit)? = null

        override fun observeLevelProgress(gameId: String, levelId: String): Flow<LevelProgress?> =
            flowOf(latest(gameId, levelId))

        private fun latest(gameId: String, levelId: String): LevelProgress? =
            saved.values.filter { it.gameId == gameId && it.levelId == levelId }.maxByOrNull { it.attemptNumber }

        override suspend fun getLevelProgress(gameId: String, levelId: String): LevelProgress? =
            latest(gameId, levelId)

        override suspend fun getAttemptProgress(gameId: String, levelId: String, attemptNumber: Long): LevelProgress? =
            saved[Triple(gameId, levelId, attemptNumber)]

        override suspend fun getBestTimeMillis(gameId: String, levelId: String): Long? =
            saved.values.filter { it.gameId == gameId && it.levelId == levelId }.mapNotNull { it.bestTimeMillis }.minOrNull()

        override suspend fun saveLevelProgress(progress: LevelProgress) {
            suspendOnSave?.invoke()
            throwOnSave?.let { throw it() }
            val copy = progress.copy(stateBytes = progress.stateBytes.copyOf())
            saved[Triple(progress.gameId, progress.levelId, progress.attemptNumber)] = copy
            writes += copy
            onSaveCompleted?.invoke()
        }

        override suspend fun deleteLevelProgress(gameId: String, levelId: String) {
            saved.keys.removeAll { it.first == gameId && it.second == levelId }
        }
    }

    private class BlockingFirstSaveRepository : ProgressRepository {
        private val saved = mutableMapOf<Pair<String, String>, LevelProgress>()
        private var shouldBlockFirstSave = true
        val firstSaveStarted = CompletableDeferred<Unit>()
        val allowFirstSave = CompletableDeferred<Unit>()
        val writes = mutableListOf<LevelProgress>()

        override fun observeLevelProgress(gameId: String, levelId: String): Flow<LevelProgress?> =
            flowOf(saved[gameId to levelId])

        override suspend fun getLevelProgress(gameId: String, levelId: String): LevelProgress? =
            saved[gameId to levelId]

        override suspend fun saveLevelProgress(progress: LevelProgress) {
            if (shouldBlockFirstSave) {
                shouldBlockFirstSave = false
                firstSaveStarted.complete(Unit)
                allowFirstSave.await()
            }
            val copy = progress.copy(stateBytes = progress.stateBytes.copyOf())
            saved[progress.gameId to progress.levelId] = copy
            writes += copy
        }

        override suspend fun deleteLevelProgress(gameId: String, levelId: String) {
            saved.remove(gameId to levelId)
        }
    }

    private class FakeClock(var currentMillis: Long) : MonotonicClock {
        override fun nowMillis(): Long = currentMillis

        fun advance(milliseconds: Long) {
            currentMillis += milliseconds
        }
    }

    private class RecordingAllowance : Allowance {
        val hintKeys = mutableListOf<String>()

        override suspend fun allowHint(hintKey: String): HintAllowanceDecision {
            hintKeys += hintKey
            return HintAllowanceDecision.Allowed
        }

        override suspend fun allowCheck(): Boolean = true
    }

    private class SuspendableTrackingAllowance(
        var suspendOnAllow: (suspend () -> Unit)? = null,
        var throwOnAllow: (() -> Throwable)? = null,
    ) : Allowance {
        val chargedHintKeys = linkedSetOf<String>()
        val requestedHintKeys = mutableListOf<String>()

        override suspend fun allowHint(hintKey: String): HintAllowanceDecision {
            requestedHintKeys += hintKey
            if (hintKey in chargedHintKeys) {
                return HintAllowanceDecision.AlreadyCharged
            }
            suspendOnAllow?.invoke()
            throwOnAllow?.let { throw it() }
            chargedHintKeys += hintKey
            return HintAllowanceDecision.Allowed
        }

        override suspend fun allowCheck(): Boolean = true
    }

    private class NamedTestDispatcher(namePrefix: String) : CoroutineDispatcher() {
        private val executor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, namePrefix).apply { isDaemon = true }
        }

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            executor.execute(block)
        }

        fun close() {
            executor.shutdownNow()
        }
    }

    private companion object {
        const val NO_EVENT_WAIT_MILLIS = 100L
        val testModule = EngineGameModule(TestEngine, TestState::puzzle) { 1 }
        val testLevel = GameLevel(
            ref = LevelRef(TestEngine.id, "test-easy-001", Pack.EASY),
            size = 2,
            puzzle = TestPuzzle(List(2) { Mark.FILLED }),
        )
        val fourCellTestLevel = GameLevel(
            ref = LevelRef(TestEngine.id, "test-easy-004", Pack.EASY),
            size = 4,
            puzzle = TestPuzzle(List(4) { Mark.FILLED }),
        )
    }
}
