package com.datathecodie.witgrid.games.match

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.ProgressRepository
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.MatchGameModule
import java.io.IOException
import java.nio.ByteBuffer
import kotlinx.coroutines.flow.flowOf

internal data class FakeMatch(val seed: Long, val strength: Pack)

internal enum class FakeAction { PASS, WIN, LOSE, DRAW }

internal data class FakePosition(
    val match: FakeMatch,
    val step: Int,
    val choice: FakeAction = FakeAction.PASS,
)

internal object FakeMatchEngine : MatchEngine<FakeMatch, FakePosition, FakeAction> {
    private val seats = List(3) { MatchPlayer(id = it, isHuman = it == 0) }
    override val id = "test-match"

    override fun newMatch(seed: Long, strength: Pack) = FakeMatch(seed, strength)

    override fun initialState(match: FakeMatch): FakePosition =
        FakePosition(match, if (match.strength == Pack.HARD) -1 else 0)

    override fun matchOf(state: FakePosition) = state.match
    override fun players(match: FakeMatch) = seats
    override fun sideToMove(state: FakePosition): MatchPlayer? =
        if (state.step == 6) null else seats[state.step.mod(3)]

    override fun legalActions(state: FakePosition): List<FakeAction> = when (state.step) {
        3 -> listOf(FakeAction.WIN, FakeAction.LOSE, FakeAction.DRAW)
        6 -> emptyList()
        else -> listOf(FakeAction.PASS)
    }

    override fun applyAction(state: FakePosition, action: FakeAction): FakePosition {
        require(action in legalActions(state))
        return state.copy(step = state.step + 1, choice = if (state.step == 3) action else state.choice)
    }

    override fun outcome(state: FakePosition): MatchOutcome = when {
        state.step < 6 -> MatchOutcome.ONGOING
        state.choice == FakeAction.WIN -> MatchOutcome.WIN
        state.choice == FakeAction.LOSE -> MatchOutcome.LOSS
        else -> MatchOutcome.DRAW
    }

    override fun computerAction(state: FakePosition, strength: Pack): FakeAction? = when {
        state.step == 3 && strength == Pack.EXPERT -> FakeAction.WIN
        state.step == 3 -> FakeAction.DRAW
        else -> legalActions(state).firstOrNull()
    }

    override fun encodeState(state: FakePosition): ByteArray = ByteBuffer.allocate(21)
        .put(1).putLong(state.match.seed).putInt(state.match.strength.ordinal)
        .putInt(state.step).putInt(state.choice.ordinal).array()

    override fun decodeState(bytes: ByteArray): FakePosition {
        require(bytes.size == 21)
        val input = ByteBuffer.wrap(bytes)
        require(input.get().toInt() == 1)
        val match = FakeMatch(input.long, requireNotNull(Pack.entries.getOrNull(input.int)))
        val step = input.int
        require(step in -1..6)
        val choice = requireNotNull(FakeAction.entries.getOrNull(input.int))
        return FakePosition(match, step, choice)
    }
}

internal object FakeMatchModule : MatchGameModule<FakeMatch, FakePosition, FakeAction> {
    override val engine = FakeMatchEngine
    override val nameResourceId = R.string.game_unknown
    override val rulesResourceId = R.string.play_rules
    override val introCoachLineResourceId = R.string.play_rules

    @Composable
    override fun Board(state: FakePosition, enabled: Boolean, suggestedAction: FakeAction?, onAction: (FakeAction) -> Unit) = Unit

    @Composable
    override fun HintDescription(state: FakePosition, action: FakeAction) = action.name

    @Composable
    override fun Thumbnail(state: FakePosition, modifier: Modifier) = Unit
}

internal class MatchTestRepository : ProgressRepository {
    private val saved = linkedMapOf<Pair<String, String>, LevelProgress>()
    val progress get() = saved.values.toList()
    var failNextWrite = false

    override fun observeLevelProgress(gameId: String, levelId: String) = flowOf(saved[gameId to levelId])

    override suspend fun getLevelProgress(gameId: String, levelId: String) = saved[gameId to levelId]

    override suspend fun saveLevelProgress(progress: LevelProgress) {
        if (failNextWrite) {
            failNextWrite = false
            throw IOException("Test write failed")
        }
        saved[progress.gameId to progress.levelId] = progress
    }

    override suspend fun deleteLevelProgress(gameId: String, levelId: String) {
        saved.remove(gameId to levelId)
    }
}
