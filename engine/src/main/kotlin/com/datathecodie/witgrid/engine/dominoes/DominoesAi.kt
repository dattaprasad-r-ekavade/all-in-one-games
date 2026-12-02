package com.datathecodie.witgrid.engine.dominoes

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.ai.NodeBudget
import com.datathecodie.witgrid.engine.ai.selectScoredAction
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64

/**
 * Determinised Monte Carlo search for double-six dominoes using a compact bitmask playout state
 * while keeping the exact budgets, random sequence, and scoring of the shared search.
 */
internal object DominoesAi {
    fun chooseAction(state: DominoesState, strength: Pack): DominoesAction? {
        val player = DominoesEngine.sideToMove(state) ?: return null
        val legal = DominoesEngine.legalActions(state)
        check(legal.isNotEmpty())
        if (legal.size == 1) return legal.single()

        return searchAction(
            state = state,
            player = player,
            legal = legal,
            strength = AiStrength.forPack(strength),
            seed = aiSeed(state, strength),
        )
    }

    internal fun determinise(
        state: DominoesState,
        player: MatchPlayer,
        rng: SplitMix64,
    ): DominoesState {
        require(player.id in state.hands.indices)
        val opponentSeat = 1 - player.id
        val knownTiles = state.hands[player.id] + state.chain.map(DominoPlacement::tile)
        val unknownTiles = DominoesRules.fullSet
            .filterNot { tile -> tile in knownTiles }
            .toMutableList()
        for (index in unknownTiles.lastIndex downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val tile = unknownTiles[index]
            unknownTiles[index] = unknownTiles[swapIndex]
            unknownTiles[swapIndex] = tile
        }

        val hands = state.hands.toMutableList()
        val opponentHandSize = state.hands[opponentSeat].size
        hands[opponentSeat] = unknownTiles.take(opponentHandSize)
        val sampled = state.copy(
            hands = hands,
            boneyard = unknownTiles.drop(opponentHandSize),
            turn = player.id,
        )
        DominoesRules.validate(sampled)
        return sampled
    }

    private fun searchAction(
        state: DominoesState,
        player: MatchPlayer,
        legal: List<DominoesAction>,
        strength: AiStrength,
        seed: Long,
    ): DominoesAction? {
        val playerId = player.id
        require(playerId in 0 until DominoesRules.PLAYER_COUNT)
        val opponentSeat = 1 - playerId
        for (index in 0 until state.chain.size - 1) {
            require(state.chain[index].rightPip == state.chain[index + 1].leftPip)
        }

        val sampledBase = buildBaseState(state, playerId, opponentSeat)
        val unknownBase = buildUnknownTiles(
            base = sampledBase,
            playerId = playerId,
            chain = state.chain,
            opponentHandSize = state.hands[opponentSeat].size,
            boneyardSize = state.boneyard.size,
        )
        val unknownWork = IntArray(unknownBase.size)
        sampledBase.boneyardOrder = unknownWork

        val opponentHandSize = sampledBase.handCounts[opponentSeat]
        val maximumSteps = (
            sampledBase.handCounts[playerId] +
                opponentHandSize +
                2 * sampledBase.boneyardCount
            ).coerceAtLeast(1)

        val candidateCount = legal.size
        val encodedRootActions = IntArray(candidateCount) { index ->
            DominoesTileTable.encodeAction(legal[index])
        }
        val candidates = List(candidateCount) { index -> SampledAction(legal[index]) }
        val playoutStates = Array(candidateCount) { DominoesPlayoutState() }
        val playoutRngs = Array<SplitMix64?>(candidateCount) { null }
        val playoutSteps = IntArray(candidateCount)
        val playoutFinished = BooleanArray(candidateCount)
        val scratchActions = IntArray(DominoesTileTable.MAX_LEGAL_ACTIONS)

        val rng = SplitMix64(seed)
        val budget = NodeBudget(strength.playoutStepBudget)
        // A partial final pass must not always give the first legal actions extra steps.
        var firstActionIndex = rng.nextInt(candidateCount)

        while (!budget.exhausted) {
            determiniseInto(
                unknownBase = unknownBase,
                unknownWork = unknownWork,
                opponentSeat = opponentSeat,
                opponentHandSize = opponentHandSize,
                sampledBase = sampledBase,
                rng = rng,
            )
            firstActionIndex = runRound(
                playerId = playerId,
                candidateCount = candidateCount,
                encodedRootActions = encodedRootActions,
                candidates = candidates,
                sampledBase = sampledBase,
                playoutStates = playoutStates,
                playoutRngs = playoutRngs,
                playoutSteps = playoutSteps,
                playoutFinished = playoutFinished,
                scratchActions = scratchActions,
                maximumSteps = maximumSteps,
                firstActionIndex = firstActionIndex,
                budget = budget,
                roundSeed = rng.nextLong(),
            )
        }

        val scores = Comparator<SampledAction> { first, second ->
            first.compareMean(second)
        }
        return selectScoredAction(candidates.filter { it.samples > 0 }, scores, strength, rng)?.action
    }

    private fun runRound(
        playerId: Int,
        candidateCount: Int,
        encodedRootActions: IntArray,
        candidates: List<SampledAction>,
        sampledBase: DominoesPlayoutState,
        playoutStates: Array<DominoesPlayoutState>,
        playoutRngs: Array<SplitMix64?>,
        playoutSteps: IntArray,
        playoutFinished: BooleanArray,
        scratchActions: IntArray,
        maximumSteps: Int,
        firstActionIndex: Int,
        budget: NodeBudget,
        roundSeed: Long,
    ): Int {
        for (index in 0 until candidateCount) {
            playoutStates[index].loadFrom(sampledBase)
            playoutRngs[index] = null
            playoutSteps[index] = 0
            playoutFinished[index] = false
        }

        var currentFirstIndex = firstActionIndex
        var hasActivePlayout = true
        while (hasActivePlayout && !budget.exhausted) {
            hasActivePlayout = false
            for (offset in 0 until candidateCount) {
                val index = (currentFirstIndex + offset) % candidateCount
                if (playoutFinished[index]) continue
                hasActivePlayout = true
                if (!budget.visit()) break

                val playoutState = playoutStates[index]
                val step = playoutSteps[index]
                val encodedAction = if (step == 0) {
                    encodedRootActions[index]
                } else {
                    var playoutRng = playoutRngs[index]
                    if (playoutRng == null) {
                        playoutRng = SplitMix64(roundSeed)
                        playoutRngs[index] = playoutRng
                    }
                    playoutState.chooseRandomAction(playoutRng, scratchActions)
                }
                playoutState.applyEncodedAction(encodedAction)
                val nextStep = step + 1
                playoutSteps[index] = nextStep

                if (playoutState.isTerminal()) {
                    candidates[index].record(playoutState.terminalScore(playerId))
                    playoutFinished[index] = true
                } else if (nextStep >= maximumSteps) {
                    candidates[index].record(playoutState.estimate(playerId))
                    playoutFinished[index] = true
                }
            }
            currentFirstIndex = (currentFirstIndex + 1) % candidateCount
        }

        if (budget.exhausted) {
            for (index in 0 until candidateCount) {
                if (!playoutFinished[index] && playoutSteps[index] > 0) {
                    candidates[index].record(playoutStates[index].estimate(playerId))
                    playoutFinished[index] = true
                }
            }
        }
        return currentFirstIndex
    }

    private fun buildBaseState(
        state: DominoesState,
        playerId: Int,
        opponentSeat: Int,
    ): DominoesPlayoutState {
        require(state.hands.size == DominoesRules.PLAYER_COUNT)
        require(state.winnerSeat == null)
        require(state.actionCount >= 0)

        val ownHand = state.hands[playerId]
        val ownHandCount = ownHand.size
        val opponentHandSize = state.hands[opponentSeat].size
        require(ownHandCount > 0 && opponentHandSize > 0) { "Empty hand without a winner" }

        val base = DominoesPlayoutState()
        val ownOrder = base.handOrders[playerId]
        var ownMask = 0
        var ownPips = 0
        for (index in 0 until ownHandCount) {
            val tileId = DominoesTileTable.tileId(ownHand[index])
            val bit = 1 shl tileId
            require((ownMask and bit) == 0) { "Duplicate tile in hand" }
            ownOrder[index] = tileId
            ownMask = ownMask or bit
            ownPips += DominoesTileTable.tilePips[tileId]
        }
        base.handMasks[playerId] = ownMask
        base.handCounts[playerId] = ownHandCount
        base.handPips[playerId] = ownPips
        base.handCounts[opponentSeat] = opponentHandSize
        base.boneyardHead = opponentHandSize
        base.boneyardCount = state.boneyard.size
        if (state.chain.isEmpty()) {
            base.chainEmpty = true
        } else {
            base.chainEmpty = false
            base.leftPip = state.chain.first().leftPip
            base.rightPip = state.chain.last().rightPip
        }
        base.turn = playerId
        base.winnerSeat = DominoesPlayoutState.NO_WINNER
        return base
    }

    private fun buildUnknownTiles(
        base: DominoesPlayoutState,
        playerId: Int,
        chain: List<DominoPlacement>,
        opponentHandSize: Int,
        boneyardSize: Int,
    ): IntArray {
        var knownMask = base.handMasks[playerId]
        for (placement in chain) {
            val tileId = DominoesTileTable.tileId(placement.tile)
            val bit = 1 shl tileId
            require((knownMask and bit) == 0) { "Duplicate tile across hand and chain" }
            knownMask = knownMask or bit
        }
        val unknownMask = DominoesTileTable.ALL_TILES_MASK and knownMask.inv()
        val unknownCount = unknownMask.countOneBits()
        require(unknownCount == opponentHandSize + boneyardSize) {
            "A domino deal must contain each of the 28 tiles once"
        }
        val unknownBase = IntArray(unknownCount)
        var writeIndex = 0
        for (tileId in 0 until DominoesTileTable.TILE_COUNT) {
            if ((unknownMask and (1 shl tileId)) != 0) {
                unknownBase[writeIndex++] = tileId
            }
        }
        return unknownBase
    }

    private fun determiniseInto(
        unknownBase: IntArray,
        unknownWork: IntArray,
        opponentSeat: Int,
        opponentHandSize: Int,
        sampledBase: DominoesPlayoutState,
        rng: SplitMix64,
    ) {
        val unknownCount = unknownBase.size
        unknownBase.copyInto(unknownWork, 0, 0, unknownCount)
        for (index in unknownCount - 1 downTo 1) {
            val swapIndex = rng.nextInt(index + 1)
            val tileId = unknownWork[index]
            unknownWork[index] = unknownWork[swapIndex]
            unknownWork[swapIndex] = tileId
        }
        var opponentMask = 0
        var opponentPips = 0
        val opponentOrder = sampledBase.handOrders[opponentSeat]
        for (index in 0 until opponentHandSize) {
            val tileId = unknownWork[index]
            opponentOrder[index] = tileId
            opponentMask = opponentMask or (1 shl tileId)
            opponentPips += DominoesTileTable.tilePips[tileId]
        }
        sampledBase.handMasks[opponentSeat] = opponentMask
        sampledBase.handPips[opponentSeat] = opponentPips
    }

    private fun aiSeed(state: DominoesState, strength: Pack): Long =
        state.match.seed xor
            (state.actionCount.toLong() * ACTION_SEED_MULTIPLIER) xor
            (state.turn.toLong() shl 32) xor
            strength.ordinal.toLong()

    private class SampledAction(val action: DominoesAction) {
        var total = 0L
            private set
        var samples = 0
            private set

        fun record(score: Int) {
            total += score.toLong()
            samples++
        }

        fun compareMean(other: SampledAction): Int {
            val thisWhole = total / samples
            val otherWhole = other.total / other.samples
            if (thisWhole != otherWhole) return thisWhole.compareTo(otherWhole)
            val thisRemainder = total % samples
            val otherRemainder = other.total % other.samples
            return (thisRemainder * other.samples.toLong())
                .compareTo(otherRemainder * samples.toLong())
        }
    }

    private const val ACTION_SEED_MULTIPLIER = -7046029254386353131L
}
