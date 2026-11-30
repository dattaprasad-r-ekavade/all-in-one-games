package com.datathecodie.witgrid.games.match

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.MatchGameModule
import java.nio.ByteBuffer

/** One ply in a scripted Family C match. [legalCount] is the size of the choice at that ply. */
internal data class CheckpointPly(val human: Boolean, val legalCount: Int)

internal data class CheckpointMatch(val seed: Long, val strength: Pack)

internal data class CheckpointAction(val index: Int)

internal data class CheckpointState(
    val match: CheckpointMatch,
    val ply: Int,
    val terminal: MatchOutcome,
)

/**
 * A linear match. Each ply has a fixed number of legal actions, and any of them advances one ply.
 * The script stays on the engine, so a saved position can reload on the same module.
 */
internal class CheckpointMatchEngine(
    private val plies: List<CheckpointPly>,
    private val terminalOutcome: MatchOutcome,
) : MatchEngine<CheckpointMatch, CheckpointState, CheckpointAction> {
    override val id = "checkpoint-match"
    private val human = MatchPlayer(id = 0, isHuman = true)
    private val computer = MatchPlayer(id = 1, isHuman = false)

    init {
        require(plies.isNotEmpty()) { "A checkpoint script needs at least one ply" }
        require(plies.all { it.legalCount >= 1 }) { "Every ply needs a legal action" }
        require(terminalOutcome != MatchOutcome.ONGOING) { "The script must end the match" }
        require(plies.any { it.human }) { "Continue needs a human decision" }
    }

    override fun newMatch(seed: Long, strength: Pack) = CheckpointMatch(seed, strength)

    override fun initialState(match: CheckpointMatch) =
        CheckpointState(match, ply = 0, terminal = MatchOutcome.ONGOING)

    override fun matchOf(state: CheckpointState) = state.match

    override fun players(match: CheckpointMatch) = listOf(human, computer)

    override fun sideToMove(state: CheckpointState): MatchPlayer? = when (plies.getOrNull(state.ply)?.human) {
        true -> human
        false -> computer
        null -> null
    }

    override fun legalActions(state: CheckpointState): List<CheckpointAction> {
        val ply = plies.getOrNull(state.ply) ?: return emptyList()
        return List(ply.legalCount) { CheckpointAction(it) }
    }

    override fun applyAction(state: CheckpointState, action: CheckpointAction): CheckpointState {
        val ply = plies.getOrNull(state.ply) ?: throw IllegalArgumentException("The match has ended")
        require(action.index in 0 until ply.legalCount) { "Illegal match action" }
        val nextPly = state.ply + 1
        return state.copy(
            ply = nextPly,
            terminal = if (nextPly == plies.size) terminalOutcome else MatchOutcome.ONGOING,
        )
    }

    override fun outcome(state: CheckpointState): MatchOutcome =
        if (state.ply == plies.size) state.terminal else MatchOutcome.ONGOING

    override fun computerAction(state: CheckpointState, strength: Pack): CheckpointAction? {
        val actions = legalActions(state)
        if (actions.isEmpty()) return null
        return actions[strength.ordinal % actions.size]
    }

    override fun encodeState(state: CheckpointState): ByteArray = ByteBuffer.allocate(21)
        .put(1)
        .putLong(state.match.seed)
        .putInt(state.match.strength.ordinal)
        .putInt(state.ply)
        .putInt(state.terminal.ordinal)
        .array()

    override fun decodeState(bytes: ByteArray): CheckpointState {
        require(bytes.size == 21)
        val input = ByteBuffer.wrap(bytes)
        require(input.get().toInt() == 1)
        val match = CheckpointMatch(
            seed = input.long,
            strength = requireNotNull(Pack.entries.getOrNull(input.int)),
        )
        val ply = input.int
        require(ply in 0..plies.size)
        val terminal = requireNotNull(MatchOutcome.entries.getOrNull(input.int))
        require(input.remaining() == 0)
        return CheckpointState(match, ply, terminal)
    }
}

internal class CheckpointMatchModule(
    plies: List<CheckpointPly>,
    terminal: MatchOutcome,
) : MatchGameModule<CheckpointMatch, CheckpointState, CheckpointAction> {
    override val engine = CheckpointMatchEngine(plies, terminal)
    override val nameResourceId = R.string.game_unknown
    override val rulesResourceId = R.string.play_rules
    override val introCoachLineResourceId = R.string.play_rules

    @Composable
    override fun Board(
        state: CheckpointState,
        enabled: Boolean,
        suggestedAction: CheckpointAction?,
        onAction: (CheckpointAction) -> Unit,
    ) = Unit

    @Composable
    override fun HintDescription(state: CheckpointState, action: CheckpointAction) = action.index.toString()

    @Composable
    override fun Thumbnail(state: CheckpointState, modifier: Modifier) = Unit
}
