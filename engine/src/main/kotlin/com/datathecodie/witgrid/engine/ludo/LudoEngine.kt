package com.datathecodie.witgrid.engine.ludo

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** The deterministic rules and save format for a four-player Ludo match. */
object LudoEngine : MatchEngine<LudoMatch, LudoState, LudoAction> {
    override val id: String = "ludo"

    override fun newMatch(seed: Long, strength: Pack): LudoMatch = LudoMatch(seed, strength)

    override fun initialState(match: LudoMatch): LudoState = LudoState(
        match = match,
        tokenProgress = List(PLAYER_COUNT) { List(TOKENS_PER_PLAYER) { YARD } },
        currentPlayer = 0,
        diceRollCount = 0,
        pendingRoll = null,
        winner = null,
    )

    override fun matchOf(state: LudoState): LudoMatch = state.match

    override fun players(match: LudoMatch): List<MatchPlayer> = listOf(
        MatchPlayer(0, isHuman = true),
        MatchPlayer(1, isHuman = false),
        MatchPlayer(2, isHuman = false),
        MatchPlayer(3, isHuman = false),
    )

    override fun sideToMove(state: LudoState): MatchPlayer? =
        if (state.winner == null) players(state.match)[state.currentPlayer] else null

    override fun legalActions(state: LudoState): List<LudoAction> {
        if (state.winner != null) return emptyList()
        val roll = state.pendingRoll ?: return listOf(LudoAction.Roll)
        return state.tokenProgress[state.currentPlayer].indices
            .filter { canMove(state.tokenProgress[state.currentPlayer][it], roll) }
            .map(LudoAction::MoveToken)
    }

    override fun applyAction(state: LudoState, action: LudoAction): LudoState {
        require(action in legalActions(state)) { "Action is not legal in this position" }
        return when (action) {
            LudoAction.Roll -> roll(state)
            is LudoAction.MoveToken -> moveToken(state, action.token)
        }
    }

    override fun outcome(state: LudoState): MatchOutcome = when (state.winner) {
        null -> MatchOutcome.ONGOING
        0 -> MatchOutcome.WIN
        else -> MatchOutcome.LOSS
    }

    /** Uses bounded Monte Carlo search and a seed derived from the complete position. */
    override fun computerAction(state: LudoState, strength: Pack): LudoAction? =
        LudoAi.chooseAction(state, strength)

    override fun encodeState(state: LudoState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeUTF(state.match.strength.name)
        output.writeInt(state.currentPlayer)
        output.writeInt(state.diceRollCount)
        output.writeInt(state.pendingRoll ?: NO_ROLL)
        output.writeInt(state.winner ?: NO_PLAYER)
        state.tokenProgress.forEach { playerTokens ->
            playerTokens.forEach { progress -> output.writeInt(progress) }
        }
    }

    override fun decodeState(bytes: ByteArray): LudoState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = LudoMatch(input.readLong(), Pack.valueOf(input.readUTF()))
        val currentPlayer = input.readInt()
        val diceRollCount = input.readInt()
        val encodedRoll = input.readInt()
        val encodedWinner = input.readInt()
        val progress = List(PLAYER_COUNT) {
            List(TOKENS_PER_PLAYER) { input.readInt() }
        }
        LudoState(
            match = match,
            tokenProgress = progress,
            currentPlayer = currentPlayer,
            diceRollCount = diceRollCount,
            pendingRoll = encodedRoll.takeUnless { it == NO_ROLL },
            winner = encodedWinner.takeUnless { it == NO_PLAYER },
        )
    }

    private fun roll(state: LudoState): LudoState {
        val random = SplitMix64(state.match.seed)
        repeat(state.diceRollCount) { random.nextInt(DIE_SIDES) }
        val value = random.nextInt(DIE_SIDES) + 1
        val rolled = state.copy(diceRollCount = state.diceRollCount + 1, pendingRoll = value)
        return if (legalMoveTokens(rolled, value).isEmpty()) {
            rolled.copy(currentPlayer = nextPlayer(state.currentPlayer), pendingRoll = null)
        } else {
            rolled
        }
    }

    private fun moveToken(state: LudoState, token: Int): LudoState {
        val player = state.currentPlayer
        val roll = checkNotNull(state.pendingRoll)
        val oldProgress = state.tokenProgress[player][token]
        val newProgress = if (oldProgress == YARD) 0 else oldProgress + roll
        val updated = state.tokenProgress.map { it.toMutableList() }
        updated[player][token] = newProgress

        val captured = if (newProgress in 0 until TRACK_LENGTH) {
            val landingCell = trackCell(player, newProgress)
            if (landingCell in SAFE_CELLS) {
                false
            } else {
                var didCapture = false
                for (opponent in 0 until PLAYER_COUNT) {
                    if (opponent == player) continue
                    for (opponentToken in updated[opponent].indices) {
                        val opponentProgress = updated[opponent][opponentToken]
                        if (opponentProgress in 0 until TRACK_LENGTH &&
                            trackCell(opponent, opponentProgress) == landingCell
                        ) {
                            updated[opponent][opponentToken] = YARD
                            didCapture = true
                        }
                    }
                }
                didCapture
            }
        } else {
            false
        }
        val won = updated[player].all { it == FINISHED }
        val getsAnotherTurn = roll == DIE_SIDES || captured
        return state.copy(
            tokenProgress = updated.map { it.toList() },
            currentPlayer = if (won || getsAnotherTurn) player else nextPlayer(player),
            pendingRoll = null,
            winner = player.takeIf { won },
        )
    }

    private fun legalMoveTokens(state: LudoState, roll: Int): List<Int> =
        state.tokenProgress[state.currentPlayer].indices.filter {
            canMove(state.tokenProgress[state.currentPlayer][it], roll)
        }

    private fun canMove(progress: Int, roll: Int): Boolean = when (progress) {
        YARD -> roll == DIE_SIDES
        FINISHED -> false
        else -> progress + roll <= FINISH_PROGRESS
    }

    private fun trackCell(player: Int, progress: Int): Int =
        (START_CELLS[player] + progress) % TRACK_LENGTH

    private fun nextPlayer(player: Int): Int = (player + 1) % PLAYER_COUNT

    private const val PLAYER_COUNT = 4
    private const val TOKENS_PER_PLAYER = 4
    private const val TRACK_LENGTH = 52
    private const val FINISH_PROGRESS = 57
    private const val DIE_SIDES = 6
    private const val YARD = -1
    private const val FINISHED = FINISH_PROGRESS
    private const val NO_ROLL = 0
    private const val NO_PLAYER = -1
    private const val MAGIC = 0x4C55444F
    private val START_CELLS = listOf(0, 13, 26, 39)
    private val SAFE_CELLS = START_CELLS.toSet() + setOf(8, 21, 34, 47)
}

/** A match seed and the computer strength selected for this game. */
data class LudoMatch(val seed: Long, val strength: Pack)

/** Token progress is -1 in the yard, 0..56 on route, and 57 at home. */
data class LudoState(
    val match: LudoMatch,
    val tokenProgress: List<List<Int>>,
    val currentPlayer: Int,
    val diceRollCount: Int,
    val pendingRoll: Int?,
    val winner: Int?,
) {
    init {
        require(tokenProgress.size == 4 && tokenProgress.all { it.size == 4 })
        require(tokenProgress.flatten().all { it in -1..57 })
        require(currentPlayer in 0..3)
        require(diceRollCount >= 0)
        require(pendingRoll == null || pendingRoll in 1..6)
        val roll = pendingRoll
        require(winner == null || winner in 0..3)
        require(winner == null || roll == null)
        require(roll == null || tokenProgress[currentPlayer].any { progress ->
            if (progress == -1) roll == 6 else progress < 57 && progress + roll <= 57
        })
        require(winner == null || tokenProgress[winner].all { it == 57 })
        require(winner != null || tokenProgress.none { playerTokens -> playerTokens.all { it == 57 } })
    }
}

/** Rolling is a separate action; a token move completes that player's turn decision. */
sealed interface LudoAction {
    data object Roll : LudoAction

    data class MoveToken(val token: Int) : LudoAction {
        init {
            require(token in 0..3)
        }
    }
}
