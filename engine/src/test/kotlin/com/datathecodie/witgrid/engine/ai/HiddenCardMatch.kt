package com.datathecodie.witgrid.engine.ai

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

internal data class HiddenCardMatch(val seed: Long, val strength: Pack)

internal data class HiddenCardPosition(
    val match: HiddenCardMatch,
    val targetSeed: Long,
    val turnIndex: Int,
    val firstScore: Int,
    val secondScore: Int,
    val lastScorerId: Int,
)

/** A hidden target is drawn each turn; players score by guessing it from three possible values. */
internal object HiddenCardGame : MatchEngine<HiddenCardMatch, HiddenCardPosition, Int> {
    private val seats = listOf(MatchPlayer(0, true), MatchPlayer(1, false))
    private val search = DeterminisedMonteCarlo(
        engine = this,
        determinise = { state, _, rng ->
            state.copy(targetSeed = rng.nextLong())
        },
        terminalOutcome = ::outcomeFor,
        stepCap = { state, _ -> minOf(PLAYOUT_STEP_CAP, TOTAL_TURNS - state.turnIndex) },
        estimate = ::estimate,
    )

    override val id = "test-hidden-card"

    override fun newMatch(seed: Long, strength: Pack) = HiddenCardMatch(seed, strength)

    override fun initialState(match: HiddenCardMatch): HiddenCardPosition {
        val rng = SplitMix64(match.seed)
        return HiddenCardPosition(
            match = match,
            targetSeed = rng.nextLong(),
            turnIndex = 0,
            firstScore = 0,
            secondScore = 0,
            lastScorerId = -1,
        )
    }

    override fun matchOf(state: HiddenCardPosition) = state.match

    override fun players(match: HiddenCardMatch) = seats

    override fun sideToMove(state: HiddenCardPosition): MatchPlayer? =
        seats[state.turnIndex % seats.size].takeIf { state.turnIndex < TOTAL_TURNS }

    override fun legalActions(state: HiddenCardPosition): List<Int> =
        if (state.turnIndex < TOTAL_TURNS) ACTIONS else emptyList()

    override fun applyAction(state: HiddenCardPosition, action: Int): HiddenCardPosition {
        require(action in legalActions(state))
        val actorId = state.turnIndex % seats.size
        val matchesTarget = action == targetFor(state.targetSeed, state.turnIndex)
        val scoresFirst = state.firstScore + if (actorId == 0 && matchesTarget) 1 else 0
        val scoresSecond = state.secondScore + if (actorId == 1 && matchesTarget) 1 else 0
        return state.copy(
            turnIndex = state.turnIndex + 1,
            firstScore = scoresFirst,
            secondScore = scoresSecond,
            lastScorerId = if (matchesTarget) actorId else state.lastScorerId,
        )
    }

    override fun outcome(state: HiddenCardPosition): MatchOutcome = outcomeFor(state, seats.first())

    fun outcomeFor(state: HiddenCardPosition, player: MatchPlayer): MatchOutcome {
        if (state.turnIndex < TOTAL_TURNS) return MatchOutcome.ONGOING
        val ownScore = scoreFor(state, player)
        val otherScore = scoreFor(state, seats.first { it.id != player.id })
        return when {
            ownScore > otherScore -> MatchOutcome.WIN
            ownScore < otherScore -> MatchOutcome.LOSS
            state.lastScorerId == player.id -> MatchOutcome.WIN
            state.lastScorerId >= 0 -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    override fun computerAction(state: HiddenCardPosition, strength: Pack): Int? =
        search.chooseAction(state, AiStrength.forPack(strength), state.match.seed xor state.turnIndex.toLong())

    override fun encodeState(state: HiddenCardPosition): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeUTF(state.match.strength.name)
            output.writeLong(state.targetSeed)
            output.writeInt(state.turnIndex)
            output.writeInt(state.firstScore)
            output.writeInt(state.secondScore)
            output.writeInt(state.lastScorerId)
        }

    override fun decodeState(bytes: ByteArray): HiddenCardPosition =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val match = HiddenCardMatch(input.readLong(), Pack.valueOf(input.readUTF()))
            val targetSeed = input.readLong()
            val turnIndex = input.readInt()
            val firstScore = input.readInt()
            val secondScore = input.readInt()
            val lastScorerId = input.readInt()
            require(turnIndex in 0..TOTAL_TURNS)
            require(firstScore >= 0 && secondScore >= 0 && firstScore + secondScore <= turnIndex)
            require(lastScorerId in -1..1)
            HiddenCardPosition(match, targetSeed, turnIndex, firstScore, secondScore, lastScorerId)
        }

    private fun estimate(state: HiddenCardPosition, player: MatchPlayer): Int {
        val other = seats.first { it.id != player.id }
        return ((scoreFor(state, player) - scoreFor(state, other)) * POINT_ESTIMATE)
            .coerceIn(-TERMINAL_SCORE, TERMINAL_SCORE)
    }

    private fun scoreFor(state: HiddenCardPosition, player: MatchPlayer): Int =
        if (player.id == 0) state.firstScore else state.secondScore

    private fun sampleTarget(rng: SplitMix64): Int = when (rng.nextInt(20)) {
        in 0..17 -> 0
        18 -> 1
        else -> 2
    }

    private fun targetFor(seed: Long, turnIndex: Int): Int =
        sampleTarget(SplitMix64(seed xor turnIndex.toLong()))

    private const val TOTAL_TURNS = 12
    private const val PLAYOUT_STEP_CAP = 6
    private const val TERMINAL_SCORE = 100
    private const val POINT_ESTIMATE = 10
    private const val MAGIC = 0x48434731
    private val ACTIONS = listOf(0, 1, 2)
}
