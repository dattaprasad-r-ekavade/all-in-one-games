package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import java.util.ArrayDeque

/**
 * Deterministic solver for FreeCell using packed integer board state, safe auto-foundation
 * collapse, order-independent canonical transposition keys, and multi-pass beam search.
 */
object FreeCellSolver {
    private const val TABLEAU_COLUMNS = FreeCellRules.TABLEAU_COLUMNS
    private const val FREE_CELL_COUNT = FreeCellRules.FREE_CELL_COUNT
    private const val SUIT_COUNT = 4
    private const val KING_RANK = FreeCellRules.KING_RANK
    private const val TOTAL_CARDS = FreeCellRules.TOTAL_CARDS

    private const val HINT_BREADTH_FIRST_NODES = 8_000
    private const val SMALL_HINT_STATE_CARDS = 10
    private const val HINT_CACHE_CAPACITY = 8_192

    private const val RANK_MASK = 0x0F
    private const val SUIT_SHIFT = 4
    private const val SUIT_MASK = 0x03
    private const val FACE_UP_FLAG = 64

    private const val MOVE_TABLEAU_TO_FOUNDATION = 0
    private const val MOVE_FREE_CELL_TO_FOUNDATION = 1
    private const val MOVE_FREE_CELL_TO_TABLEAU = 2
    private const val MOVE_TABLEAU_TO_TABLEAU = 3
    private const val MOVE_TABLEAU_TO_FREE_CELL = 4

    internal data class SolveResult(
        val moves: List<CardMove>,
        val exploredNodes: Int,
        val fewestEmptyFreeCells: Int,
    )

    private class PackedState(
        val tableau: Array<IntArray>,
        val freeCells: IntArray,
        val foundationRanks: IntArray,
        val foundationSizes: IntArray,
        val totalFoundationCards: Int,
        val emptyFreeCells: Int,
        val emptyColumns: Int,
    ) {
        fun isWon(): Boolean =
            foundationSizes[0] == KING_RANK &&
                foundationSizes[1] == KING_RANK &&
                foundationSizes[2] == KING_RANK &&
                foundationSizes[3] == KING_RANK
    }

    private class StateKey(private val bytes: ByteArray) {
        private val hash: Int = bytes.contentHashCode()

        override fun equals(other: Any?): Boolean =
            other is StateKey && bytes.contentEquals(other.bytes)

        override fun hashCode(): Int = hash
    }

    private class SafeCollapseResult(
        val state: PackedState,
        val moves: List<CardMove>,
        val fewestEmptyFreeCells: Int,
    )

    private class BreadthFirstNode(
        val state: PackedState,
        val parentIndex: Int,
        val action: CardMove?,
        val fewestEmptyFreeCells: Int,
    )

    private class BeamNode(
        val state: PackedState,
        val parent: BeamNode?,
        val primaryMove: CardMove?,
        val safeMoves: List<CardMove>,
        val totalCardMoves: Int,
        val fewestEmptyFreeCells: Int,
        val score: Int,
        val order: Long,
    )

    private class ScoreProfile(
        val beamWidth: Int,
        val maxSteps: Int,
        val maxExpandedNodes: Int,
        val emptyFreeCellBonuses: IntArray,
        val emptyColumnBonuses: IntArray,
        val orderedLinkWeight: Int,
        val kingAtBaseBonus: Int,
        val unsafeFoundationPenalty: Int,
        val buriedWeightMultiplier: Int,
        val fewestEmptyWeight: Int,
        val moveCostWeight: Int,
    )

    private interface MoveVisitor {
        /** Processes one legal successor state; returning `false` halts expansion early. */
        fun visit(
            afterPrimary: PackedState,
            moveType: Int,
            arg0: Int,
            arg1: Int,
            arg2: Int,
        ): Boolean
    }

    private val passProfiles = listOf(
        // Fast balanced beam preferring fewer free cells where cheap.
        ScoreProfile(
            beamWidth = 220,
            maxSteps = 160,
            maxExpandedNodes = 24_000,
            emptyFreeCellBonuses = intArrayOf(0, 80, 150, 210, 260),
            emptyColumnBonuses = intArrayOf(0, 140, 260, 360, 440, 510, 570, 620, 660),
            orderedLinkWeight = 35,
            kingAtBaseBonus = 20,
            unsafeFoundationPenalty = 80,
            buriedWeightMultiplier = 1,
            fewestEmptyWeight = 20,
            moveCostWeight = 5,
        ),
        // Wider rescue beam for deals requiring deeper lookahead or full free-cell usage.
        ScoreProfile(
            beamWidth = 650,
            maxSteps = 180,
            maxExpandedNodes = 55_000,
            emptyFreeCellBonuses = intArrayOf(0, 60, 115, 165, 210),
            emptyColumnBonuses = intArrayOf(0, 140, 260, 360, 440, 510, 570, 620, 660),
            orderedLinkWeight = 35,
            kingAtBaseBonus = 20,
            unsafeFoundationPenalty = 60,
            buriedWeightMultiplier = 1,
            fewestEmptyWeight = 10,
            moveCostWeight = 5,
        ),
        // Aggressive unburying and empty-column rescue pass for stubborn deals.
        ScoreProfile(
            beamWidth = 220,
            maxSteps = 180,
            maxExpandedNodes = 20_000,
            emptyFreeCellBonuses = intArrayOf(0, 40, 80, 120, 160),
            emptyColumnBonuses = intArrayOf(0, 170, 310, 420, 510, 580, 640, 690, 730),
            orderedLinkWeight = 30,
            kingAtBaseBonus = 15,
            unsafeFoundationPenalty = 30,
            buriedWeightMultiplier = 2,
            fewestEmptyWeight = 5,
            moveCostWeight = 4,
        ),
    )

    private val hintCache = object : LinkedHashMap<StateKey, CardMove>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<StateKey, CardMove>?): Boolean =
            size > HINT_CACHE_CAPACITY
    }

    /**
     * Returns a winning sequence of [CardMove]s starting from [state], or `null` if no winning
     * line is found within the solver budget.
     */
    fun solve(state: FreeCellState): List<CardMove>? {
        if (FreeCellRules.isWon(state)) return emptyList()

        val canonical = canonicalState(state)
        if (TOTAL_CARDS - canonical.totalFoundationCards <= SMALL_HINT_STATE_CARDS) {
            solveDetailed(canonical, HINT_BREADTH_FIRST_NODES)?.let { return it.moves }
        }

        val startPacked = packState(canonical)
        cachedWinningLine(startPacked)?.let { return it }

        val result = solveWithBeamPasses(canonical, startPacked) ?: return null
        rememberWinningLine(startPacked, result.moves)
        return result.moves
    }

    internal fun solveForGeneration(state: FreeCellState): SolveResult? {
        val canonical = canonicalState(state)
        val startPacked = packState(canonical)
        return solveWithBeamPasses(canonical, startPacked)
    }

    /** Returns the shortest line within [maxNodes], used for small remaining hint states. */
    internal fun solveDetailed(state: FreeCellState, maxNodes: Int): SolveResult? {
        require(maxNodes > 0) { "Search limit must be positive" }

        val canonical = canonicalState(state)
        val startPacked = packState(canonical)
        val nodes = ArrayList<BreadthFirstNode>()
        val frontier = ArrayDeque<Int>()
        val visited = HashSet<StateKey>()
        val keyOrderScratch = IntArray(TABLEAU_COLUMNS)

        nodes.add(
            BreadthFirstNode(
                state = startPacked,
                parentIndex = -1,
                action = null,
                fewestEmptyFreeCells = startPacked.emptyFreeCells,
            ),
        )
        frontier.addLast(0)
        visited.add(canonicalStateKey(startPacked, keyOrderScratch))

        var explored = 0
        var activeNodeIndex = 0
        var activeFewestEmpty = startPacked.emptyFreeCells
        val visitor = object : MoveVisitor {
            override fun visit(
                afterPrimary: PackedState,
                moveType: Int,
                arg0: Int,
                arg1: Int,
                arg2: Int,
            ): Boolean {
                val key = canonicalStateKey(afterPrimary, keyOrderScratch)
                if (!visited.add(key)) return true
                if (nodes.size >= maxNodes) return false

                val nextIndex = nodes.size
                nodes.add(
                    BreadthFirstNode(
                        state = afterPrimary,
                        parentIndex = activeNodeIndex,
                        action = buildMove(moveType, arg0, arg1, arg2),
                        fewestEmptyFreeCells = minOf(activeFewestEmpty, afterPrimary.emptyFreeCells),
                    ),
                )
                frontier.addLast(nextIndex)
                return true
            }
        }

        while (frontier.isNotEmpty() && explored < maxNodes) {
            val nodeIndex = frontier.removeFirst()
            val node = nodes[nodeIndex]
            explored++

            if (node.state.isWon()) {
                val moves = reconstructBreadthFirstPath(nodes, nodeIndex)
                val fewestEmpty = computeFewestEmptyFreeCells(canonical, moves)
                return SolveResult(
                    moves = moves,
                    exploredNodes = explored,
                    fewestEmptyFreeCells = fewestEmpty,
                )
            }

            activeNodeIndex = nodeIndex
            activeFewestEmpty = node.fewestEmptyFreeCells
            if (!forEachLegalMove(node.state, visitor)) {
                return null
            }
        }
        return null
    }

    private fun solveWithBeamPasses(canonicalStart: FreeCellState, startPacked: PackedState): SolveResult? {
        if (startPacked.isWon()) {
            return SolveResult(
                moves = emptyList(),
                exploredNodes = 0,
                fewestEmptyFreeCells = startPacked.emptyFreeCells,
            )
        }

        val initialCollapse = collapseSafeFoundationMoves(startPacked)
        if (initialCollapse.state.isWon()) {
            val fewestEmpty = computeFewestEmptyFreeCells(canonicalStart, initialCollapse.moves)
            return SolveResult(
                moves = initialCollapse.moves,
                exploredNodes = 0,
                fewestEmptyFreeCells = fewestEmpty,
            )
        }

        var totalExplored = 0
        for (profile in passProfiles) {
            val runner = BeamSearchRunner(profile)
            val outcome = runner.search(initialCollapse)
            totalExplored += runner.explored
            if (outcome != null) {
                val moves = reconstructBeamPath(outcome)
                val fewestEmpty = computeFewestEmptyFreeCells(canonicalStart, moves)
                return SolveResult(
                    moves = moves,
                    exploredNodes = totalExplored,
                    fewestEmptyFreeCells = fewestEmpty,
                )
            }
        }
        return null
    }

    private class BeamSearchRunner(
        private val profile: ScoreProfile,
    ) : MoveVisitor {
        private val visited = HashSet<StateKey>()
        private val keyOrderScratch = IntArray(TABLEAU_COLUMNS)
        private var sequence = 0L
        private var bestGoal: BeamNode? = null
        private var activeNode: BeamNode? = null
        private var activeLayerMap: LinkedHashMap<StateKey, BeamNode>? = null

        var explored: Int = 0
            private set

        fun search(initialCollapse: SafeCollapseResult): BeamNode? {
            val rootState = initialCollapse.state
            val rootKey = canonicalStateKey(rootState, keyOrderScratch)
            visited.add(rootKey)

            val rootNode = BeamNode(
                state = rootState,
                parent = null,
                primaryMove = null,
                safeMoves = initialCollapse.moves,
                totalCardMoves = initialCollapse.moves.size,
                fewestEmptyFreeCells = initialCollapse.fewestEmptyFreeCells,
                score = scoreState(
                    state = rootState,
                    totalCardMoves = initialCollapse.moves.size,
                    fewestEmptyFreeCells = initialCollapse.fewestEmptyFreeCells,
                    profile = profile,
                ),
                order = sequence++,
            )

            var beam: List<BeamNode> = listOf(rootNode)
            var step = 0
            while (step < profile.maxSteps && beam.isNotEmpty() && explored < profile.maxExpandedNodes) {
                step++

                val layerMap = LinkedHashMap<StateKey, BeamNode>(beam.size * 4)
                activeLayerMap = layerMap
                for (current in beam) {
                    if (explored >= profile.maxExpandedNodes) break
                    explored++
                    activeNode = current
                    forEachLegalMove(current.state, this)
                }

                val goal = bestGoal
                if (goal != null) return goal
                if (layerMap.isEmpty()) break

                visited.addAll(layerMap.keys)
                val nextLayer = ArrayList(layerMap.values)
                nextLayer.sortWith { first, second -> compareBeamNodes(first, second) }
                beam = if (nextLayer.size > profile.beamWidth) {
                    nextLayer.subList(0, profile.beamWidth)
                } else {
                    nextLayer
                }
            }

            return bestGoal
        }

        override fun visit(
            afterPrimary: PackedState,
            moveType: Int,
            arg0: Int,
            arg1: Int,
            arg2: Int,
        ): Boolean {
            val current = requireNotNull(activeNode)
            val layerMap = requireNotNull(activeLayerMap)
            val collapsed = collapseSafeFoundationMoves(afterPrimary)
            val nextState = collapsed.state
            val fewestEmpty = minOf(current.fewestEmptyFreeCells, afterPrimary.emptyFreeCells)
            val totalMoves = current.totalCardMoves + 1 + collapsed.moves.size

            if (nextState.isWon()) {
                val goalCandidate = BeamNode(
                    state = nextState,
                    parent = current,
                    primaryMove = buildMove(moveType, arg0, arg1, arg2),
                    safeMoves = collapsed.moves,
                    totalCardMoves = totalMoves,
                    fewestEmptyFreeCells = fewestEmpty,
                    score = Int.MAX_VALUE,
                    order = sequence++,
                )
                val existingGoal = bestGoal
                if (existingGoal == null || compareWinningNodes(goalCandidate, existingGoal) < 0) {
                    bestGoal = goalCandidate
                }
                return true
            }

            val key = canonicalStateKey(nextState, keyOrderScratch)
            if (visited.contains(key)) return true

            val score = scoreState(
                state = nextState,
                totalCardMoves = totalMoves,
                fewestEmptyFreeCells = fewestEmpty,
                profile = profile,
            )
            val existing = layerMap[key]
            if (existing != null) {
                if (score < existing.score) return true
                if (score == existing.score &&
                    compareSameStateTie(fewestEmpty, totalMoves, existing) >= 0
                ) {
                    return true
                }
            }

            layerMap[key] = BeamNode(
                state = nextState,
                parent = current,
                primaryMove = buildMove(moveType, arg0, arg1, arg2),
                safeMoves = collapsed.moves,
                totalCardMoves = totalMoves,
                fewestEmptyFreeCells = fewestEmpty,
                score = score,
                order = sequence++,
            )
            return true
        }
    }

    private fun forEachLegalMove(state: PackedState, visitor: MoveVisitor): Boolean {
        for (freeCellIndex in 0 until FREE_CELL_COUNT) {
            val card = state.freeCells[freeCellIndex]
            if (card != 0 && isCardFaceUp(card) && canPlaceOnFoundation(state, card)) {
                if (!visitor.visit(
                        afterPrimary = moveFreeCellToFoundation(state, freeCellIndex),
                        moveType = MOVE_FREE_CELL_TO_FOUNDATION,
                        arg0 = freeCellIndex,
                        arg1 = 0,
                        arg2 = 0,
                    )
                ) {
                    return false
                }
            }
        }

        for (column in 0 until TABLEAU_COLUMNS) {
            val pile = state.tableau[column]
            if (pile.isEmpty()) continue
            val topCard = pile[pile.lastIndex]
            if (isCardFaceUp(topCard) && canPlaceOnFoundation(state, topCard)) {
                if (!visitor.visit(
                        afterPrimary = moveTableauToFoundation(state, column),
                        moveType = MOVE_TABLEAU_TO_FOUNDATION,
                        arg0 = column,
                        arg1 = 0,
                        arg2 = 0,
                    )
                ) {
                    return false
                }
            }
        }

        val firstEmptyColumn = firstEmptyTableauColumn(state.tableau)

        for (freeCellIndex in 0 until FREE_CELL_COUNT) {
            val card = state.freeCells[freeCellIndex]
            if (card == 0 || !isCardFaceUp(card)) continue
            for (toColumn in 0 until TABLEAU_COLUMNS) {
                val target = state.tableau[toColumn]
                if (target.isEmpty()) {
                    if (toColumn != firstEmptyColumn) continue
                } else if (!canPlaceOnNonEmptyTableau(target[target.lastIndex], card)) {
                    continue
                }
                if (!visitor.visit(
                        afterPrimary = moveFreeCellToTableau(state, freeCellIndex, toColumn),
                        moveType = MOVE_FREE_CELL_TO_TABLEAU,
                        arg0 = freeCellIndex,
                        arg1 = toColumn,
                        arg2 = 0,
                    )
                ) {
                    return false
                }
            }
        }

        val firstEmptyFreeCell = firstEmptyFreeCell(state.freeCells)
        for (fromColumn in 0 until TABLEAU_COLUMNS) {
            val pile = state.tableau[fromColumn]
            if (pile.isEmpty()) continue

            if (firstEmptyFreeCell >= 0 && isCardFaceUp(pile[pile.lastIndex])) {
                if (!visitor.visit(
                        afterPrimary = moveTableauToFreeCell(state, fromColumn, firstEmptyFreeCell),
                        moveType = MOVE_TABLEAU_TO_FREE_CELL,
                        arg0 = fromColumn,
                        arg1 = firstEmptyFreeCell,
                        arg2 = 0,
                    )
                ) {
                    return false
                }
            }

            for (startIndex in pile.lastIndex downTo 0) {
                val baseCard = pile[startIndex]
                if (!isCardFaceUp(baseCard)) break
                if (startIndex < pile.lastIndex) {
                    val lower = pile[startIndex + 1]
                    if (isCardRed(baseCard) == isCardRed(lower) ||
                        cardRank(baseCard) != cardRank(lower) + 1
                    ) {
                        break
                    }
                }

                val runSize = pile.size - startIndex
                for (toColumn in 0 until TABLEAU_COLUMNS) {
                    if (toColumn == fromColumn) continue
                    val target = state.tableau[toColumn]
                    if (target.isEmpty()) {
                        // Moving a full column onto an empty column only permutes column positions.
                        if (toColumn != firstEmptyColumn || startIndex == 0) continue
                    } else if (!canPlaceOnNonEmptyTableau(target[target.lastIndex], baseCard)) {
                        continue
                    }
                    if (runSize > maxMovableRunSize(state, toColumn)) continue

                    if (!visitor.visit(
                            afterPrimary = moveTableauRun(state, fromColumn, startIndex, toColumn),
                            moveType = MOVE_TABLEAU_TO_TABLEAU,
                            arg0 = fromColumn,
                            arg1 = startIndex,
                            arg2 = toColumn,
                        )
                    ) {
                        return false
                    }
                }
            }
        }

        return true
    }

    private fun compareBeamNodes(first: BeamNode, second: BeamNode): Int {
        val scoreCmp = second.score.compareTo(first.score)
        if (scoreCmp != 0) return scoreCmp
        val freeCmp = second.fewestEmptyFreeCells.compareTo(first.fewestEmptyFreeCells)
        if (freeCmp != 0) return freeCmp
        val moveCmp = first.totalCardMoves.compareTo(second.totalCardMoves)
        if (moveCmp != 0) return moveCmp
        return first.order.compareTo(second.order)
    }

    private fun compareWinningNodes(first: BeamNode, second: BeamNode): Int {
        val freeCmp = second.fewestEmptyFreeCells.compareTo(first.fewestEmptyFreeCells)
        if (freeCmp != 0) return freeCmp
        val moveCmp = first.totalCardMoves.compareTo(second.totalCardMoves)
        if (moveCmp != 0) return moveCmp
        return first.order.compareTo(second.order)
    }

    private fun compareSameStateTie(fewestEmpty: Int, totalMoves: Int, existing: BeamNode): Int {
        val freeCmp = existing.fewestEmptyFreeCells.compareTo(fewestEmpty)
        if (freeCmp != 0) return freeCmp
        return totalMoves.compareTo(existing.totalCardMoves)
    }

    private fun buildMove(moveType: Int, arg0: Int, arg1: Int, arg2: Int): CardMove = when (moveType) {
        MOVE_TABLEAU_TO_FOUNDATION -> CardMove.TableauToFoundation(arg0)
        MOVE_FREE_CELL_TO_FOUNDATION -> CardMove.FreeCellToFoundation(arg0)
        MOVE_FREE_CELL_TO_TABLEAU -> CardMove.FreeCellToTableau(arg0, arg1)
        MOVE_TABLEAU_TO_TABLEAU -> CardMove.TableauToTableau(arg0, arg1, arg2)
        MOVE_TABLEAU_TO_FREE_CELL -> CardMove.TableauToFreeCell(arg0, arg1)
        else -> throw IllegalArgumentException("Unknown move type: $moveType")
    }

    private fun scoreState(
        state: PackedState,
        totalCardMoves: Int,
        fewestEmptyFreeCells: Int,
        profile: ScoreProfile,
    ): Int {
        val foundationScore = state.totalFoundationCards * 200

        var unsafePenalty = 0
        val minBlack = minOf(state.foundationRanks[0], state.foundationRanks[3])
        val minRed = minOf(state.foundationRanks[1], state.foundationRanks[2])
        for (suit in 0 until SUIT_COUNT) {
            val rank = state.foundationRanks[suit]
            if (rank <= 2) continue
            val minOpposite = if (isSuitRed(suit)) minBlack else minRed
            val excess = rank - (minOpposite + 1)
            if (excess > 0) {
                unsafePenalty += excess * profile.unsafeFoundationPenalty
            }
        }

        val emptyColBonus = profile.emptyColumnBonuses[state.emptyColumns.coerceAtMost(TABLEAU_COLUMNS)]
        val emptyFreeBonus = profile.emptyFreeCellBonuses[state.emptyFreeCells.coerceAtMost(FREE_CELL_COUNT)]

        var orderedLinks = 0
        var kingAtBase = 0
        var buriedPenalty = 0

        for (column in 0 until TABLEAU_COLUMNS) {
            val pile = state.tableau[column]
            val size = pile.size
            if (size == 0) continue

            if (cardRank(pile[0]) == KING_RANK) {
                kingAtBase++
            }

            for (i in 0 until size - 1) {
                val upper = pile[i]
                val lower = pile[i + 1]
                if (isCardFaceUp(upper) &&
                    isCardFaceUp(lower) &&
                    isCardRed(upper) != isCardRed(lower) &&
                    cardRank(upper) == cardRank(lower) + 1
                ) {
                    orderedLinks++
                }

                val upperRank = cardRank(upper)
                val upperSuit = cardSuit(upper)
                var higherAbove = 0
                for (j in i + 1 until size) {
                    if (cardRank(pile[j]) > upperRank) {
                        higherAbove++
                    }
                }
                if (higherAbove > 0) {
                    val rankWeight = if (upperRank < 10) 11 - upperRank else 1
                    val diffToFoundation = upperRank - state.foundationRanks[upperSuit]
                    val nextNeededBonus = when (diffToFoundation) {
                        1 -> 8
                        2 -> 4
                        else -> 0
                    }
                    buriedPenalty += higherAbove * (rankWeight + nextNeededBonus)
                }
            }
        }

        return foundationScore -
            unsafePenalty +
            emptyColBonus +
            emptyFreeBonus +
            orderedLinks * profile.orderedLinkWeight +
            kingAtBase * profile.kingAtBaseBonus -
            buriedPenalty * profile.buriedWeightMultiplier +
            fewestEmptyFreeCells * profile.fewestEmptyWeight -
            totalCardMoves * profile.moveCostWeight
    }

    private fun collapseSafeFoundationMoves(initialState: PackedState): SafeCollapseResult {
        var current = initialState
        var moves: ArrayList<CardMove>? = null
        val fewestEmpty = current.emptyFreeCells

        while (true) {
            var progressed = false
            for (freeCellIndex in 0 until FREE_CELL_COUNT) {
                val card = current.freeCells[freeCellIndex]
                if (card != 0 &&
                    isCardFaceUp(card) &&
                    canPlaceOnFoundation(current, card) &&
                    isSafeFoundationCard(current, card)
                ) {
                    current = moveFreeCellToFoundation(current, freeCellIndex)
                    if (moves == null) moves = ArrayList(4)
                    moves.add(CardMove.FreeCellToFoundation(freeCellIndex))
                    progressed = true
                    break
                }
            }
            if (progressed) continue

            for (column in 0 until TABLEAU_COLUMNS) {
                val pile = current.tableau[column]
                if (pile.isEmpty()) continue
                val card = pile[pile.lastIndex]
                if (isCardFaceUp(card) &&
                    canPlaceOnFoundation(current, card) &&
                    isSafeFoundationCard(current, card)
                ) {
                    current = moveTableauToFoundation(current, column)
                    if (moves == null) moves = ArrayList(4)
                    moves.add(CardMove.TableauToFoundation(column))
                    progressed = true
                    break
                }
            }
            if (!progressed) break
        }

        return SafeCollapseResult(current, moves ?: emptyList(), fewestEmpty)
    }

    private fun isSafeFoundationCard(state: PackedState, card: Int): Boolean {
        val rank = cardRank(card)
        if (rank <= 2) return true
        val lowestOpposite = if (isCardRed(card)) {
            minOf(state.foundationRanks[0], state.foundationRanks[3])
        } else {
            minOf(state.foundationRanks[1], state.foundationRanks[2])
        }
        return rank <= lowestOpposite + 1
    }

    private fun canPlaceOnFoundation(state: PackedState, card: Int): Boolean {
        val suit = cardSuit(card)
        val rank = cardRank(card)
        return if (state.foundationSizes[suit] == 0) {
            rank == FreeCellRules.ACE_RANK
        } else {
            state.foundationRanks[suit] + 1 == rank
        }
    }

    private fun canPlaceOnNonEmptyTableau(topCard: Int, card: Int): Boolean =
        isCardFaceUp(topCard) &&
            isCardRed(topCard) != isCardRed(card) &&
            cardRank(topCard) == cardRank(card) + 1

    private fun maxMovableRunSize(state: PackedState, targetColumn: Int): Int {
        val emptyOtherColumns = if (state.tableau[targetColumn].isEmpty()) {
            state.emptyColumns - 1
        } else {
            state.emptyColumns
        }
        return (state.emptyFreeCells + 1) shl emptyOtherColumns
    }

    private fun firstEmptyTableauColumn(tableau: Array<IntArray>): Int {
        for (column in 0 until TABLEAU_COLUMNS) {
            if (tableau[column].isEmpty()) return column
        }
        return -1
    }

    private fun firstEmptyFreeCell(freeCells: IntArray): Int {
        for (index in 0 until FREE_CELL_COUNT) {
            if (freeCells[index] == 0) return index
        }
        return -1
    }

    private fun moveTableauToFoundation(state: PackedState, column: Int): PackedState {
        val pile = state.tableau[column]
        val card = pile[pile.lastIndex]
        val nextTableau = state.tableau.copyOf()
        val remaining = pile.copyOf(pile.size - 1)
        nextTableau[column] = remaining
        val nextRanks = state.foundationRanks.copyOf()
        val nextSizes = state.foundationSizes.copyOf()
        val suit = cardSuit(card)
        nextRanks[suit] = cardRank(card)
        nextSizes[suit]++
        val nextEmptyColumns = if (remaining.isEmpty()) state.emptyColumns + 1 else state.emptyColumns
        return PackedState(
            tableau = nextTableau,
            freeCells = state.freeCells,
            foundationRanks = nextRanks,
            foundationSizes = nextSizes,
            totalFoundationCards = state.totalFoundationCards + 1,
            emptyFreeCells = state.emptyFreeCells,
            emptyColumns = nextEmptyColumns,
        )
    }

    private fun moveFreeCellToFoundation(state: PackedState, freeCellIndex: Int): PackedState {
        val card = state.freeCells[freeCellIndex]
        val nextFreeCells = state.freeCells.copyOf()
        nextFreeCells[freeCellIndex] = 0
        val nextRanks = state.foundationRanks.copyOf()
        val nextSizes = state.foundationSizes.copyOf()
        val suit = cardSuit(card)
        nextRanks[suit] = cardRank(card)
        nextSizes[suit]++
        return PackedState(
            tableau = state.tableau,
            freeCells = nextFreeCells,
            foundationRanks = nextRanks,
            foundationSizes = nextSizes,
            totalFoundationCards = state.totalFoundationCards + 1,
            emptyFreeCells = state.emptyFreeCells + 1,
            emptyColumns = state.emptyColumns,
        )
    }

    private fun moveTableauToFreeCell(
        state: PackedState,
        fromColumn: Int,
        freeCellIndex: Int,
    ): PackedState {
        val pile = state.tableau[fromColumn]
        val card = pile[pile.lastIndex]
        val nextTableau = state.tableau.copyOf()
        val remaining = pile.copyOf(pile.size - 1)
        nextTableau[fromColumn] = remaining
        val nextFreeCells = state.freeCells.copyOf()
        nextFreeCells[freeCellIndex] = card
        val nextEmptyColumns = if (remaining.isEmpty()) state.emptyColumns + 1 else state.emptyColumns
        return PackedState(
            tableau = nextTableau,
            freeCells = nextFreeCells,
            foundationRanks = state.foundationRanks,
            foundationSizes = state.foundationSizes,
            totalFoundationCards = state.totalFoundationCards,
            emptyFreeCells = state.emptyFreeCells - 1,
            emptyColumns = nextEmptyColumns,
        )
    }

    private fun moveFreeCellToTableau(
        state: PackedState,
        freeCellIndex: Int,
        toColumn: Int,
    ): PackedState {
        val card = state.freeCells[freeCellIndex]
        val nextFreeCells = state.freeCells.copyOf()
        nextFreeCells[freeCellIndex] = 0
        val targetPile = state.tableau[toColumn]
        val nextTableau = state.tableau.copyOf()
        val nextTarget = targetPile.copyOf(targetPile.size + 1)
        nextTarget[targetPile.size] = card
        nextTableau[toColumn] = nextTarget
        val nextEmptyColumns = if (targetPile.isEmpty()) state.emptyColumns - 1 else state.emptyColumns
        return PackedState(
            tableau = nextTableau,
            freeCells = nextFreeCells,
            foundationRanks = state.foundationRanks,
            foundationSizes = state.foundationSizes,
            totalFoundationCards = state.totalFoundationCards,
            emptyFreeCells = state.emptyFreeCells + 1,
            emptyColumns = nextEmptyColumns,
        )
    }

    private fun moveTableauRun(
        state: PackedState,
        fromColumn: Int,
        startIndex: Int,
        toColumn: Int,
    ): PackedState {
        val sourcePile = state.tableau[fromColumn]
        val targetPile = state.tableau[toColumn]
        val runLength = sourcePile.size - startIndex

        val nextSource = sourcePile.copyOf(startIndex)
        val nextTarget = IntArray(targetPile.size + runLength)
        targetPile.copyInto(nextTarget, destinationOffset = 0)
        sourcePile.copyInto(nextTarget, destinationOffset = targetPile.size, startIndex = startIndex)

        val nextTableau = state.tableau.copyOf()
        nextTableau[fromColumn] = nextSource
        nextTableau[toColumn] = nextTarget

        var nextEmptyColumns = state.emptyColumns
        if (nextSource.isEmpty()) nextEmptyColumns++
        if (targetPile.isEmpty()) nextEmptyColumns--

        return PackedState(
            tableau = nextTableau,
            freeCells = state.freeCells,
            foundationRanks = state.foundationRanks,
            foundationSizes = state.foundationSizes,
            totalFoundationCards = state.totalFoundationCards,
            emptyFreeCells = state.emptyFreeCells,
            emptyColumns = nextEmptyColumns,
        )
    }

    private fun canonicalStateKey(state: PackedState, orderScratch: IntArray): StateKey {
        var f0 = state.freeCells[0]
        var f1 = state.freeCells[1]
        var f2 = state.freeCells[2]
        var f3 = state.freeCells[3]
        if (f0 > f1) {
            val tmp = f0
            f0 = f1
            f1 = tmp
        }
        if (f2 > f3) {
            val tmp = f2
            f2 = f3
            f3 = tmp
        }
        if (f0 > f2) {
            val tmp = f0
            f0 = f2
            f2 = tmp
        }
        if (f1 > f3) {
            val tmp = f1
            f1 = f3
            f3 = tmp
        }
        if (f1 > f2) {
            val tmp = f1
            f1 = f2
            f2 = tmp
        }

        for (i in 0 until TABLEAU_COLUMNS) {
            orderScratch[i] = i
        }
        for (i in 1 until TABLEAU_COLUMNS) {
            val keyCol = orderScratch[i]
            val keyPile = state.tableau[keyCol]
            var j = i - 1
            while (j >= 0 && comparePiles(state.tableau[orderScratch[j]], keyPile) > 0) {
                orderScratch[j + 1] = orderScratch[j]
                j--
            }
            orderScratch[j + 1] = keyCol
        }

        return encodeStateKey(state, f0, f1, f2, f3, orderScratch)
    }

    private fun concreteStateKey(state: PackedState): StateKey =
        encodeStateKey(
            state = state,
            f0 = state.freeCells[0],
            f1 = state.freeCells[1],
            f2 = state.freeCells[2],
            f3 = state.freeCells[3],
            columnOrder = null,
        )

    private fun encodeStateKey(
        state: PackedState,
        f0: Int,
        f1: Int,
        f2: Int,
        f3: Int,
        columnOrder: IntArray?,
    ): StateKey {
        var totalCards = 0
        for (column in 0 until TABLEAU_COLUMNS) {
            totalCards += state.tableau[column].size
        }
        val bytes = ByteArray(SUIT_COUNT + FREE_CELL_COUNT + TABLEAU_COLUMNS + totalCards)
        var offset = 0
        for (suit in 0 until SUIT_COUNT) {
            bytes[offset++] = ((state.foundationSizes[suit] shl 4) or state.foundationRanks[suit]).toByte()
        }
        bytes[offset++] = f0.toByte()
        bytes[offset++] = f1.toByte()
        bytes[offset++] = f2.toByte()
        bytes[offset++] = f3.toByte()
        for (i in 0 until TABLEAU_COLUMNS) {
            val column = columnOrder?.get(i) ?: i
            val pile = state.tableau[column]
            bytes[offset++] = pile.size.toByte()
            for (card in pile) {
                bytes[offset++] = card.toByte()
            }
        }
        return StateKey(bytes)
    }

    private fun comparePiles(first: IntArray, second: IntArray): Int {
        val sizeCmp = first.size.compareTo(second.size)
        if (sizeCmp != 0) return sizeCmp
        for (i in first.indices) {
            val cardCmp = first[i].compareTo(second[i])
            if (cardCmp != 0) return cardCmp
        }
        return 0
    }

    private fun cachedWinningLine(start: PackedState): List<CardMove>? {
        var current = start
        val moves = ArrayList<CardMove>()
        val seen = HashSet<StateKey>()
        synchronized(hintCache) {
            while (!current.isWon()) {
                val key = concreteStateKey(current)
                if (!seen.add(key)) return null
                val move = hintCache[key] ?: return null
                val next = tryApplyPackedMove(current, move) ?: return null
                moves.add(move)
                current = next
            }
        }
        return moves
    }

    private fun rememberWinningLine(start: PackedState, moves: List<CardMove>) {
        var current = start
        synchronized(hintCache) {
            for (move in moves) {
                hintCache[concreteStateKey(current)] = move
                current = tryApplyPackedMove(current, move) ?: return
            }
        }
    }

    private fun tryApplyPackedMove(state: PackedState, move: CardMove): PackedState? = when (move) {
        is CardMove.TableauToTableau -> {
            if (move.fromColumn !in 0 until TABLEAU_COLUMNS ||
                move.toColumn !in 0 until TABLEAU_COLUMNS ||
                move.fromColumn == move.toColumn
            ) {
                null
            } else {
                val source = state.tableau[move.fromColumn]
                val resolvedIndex = if (move.cardIndex == -1) source.lastIndex else move.cardIndex
                if (resolvedIndex !in source.indices || !isValidPackedRun(source, resolvedIndex)) {
                    null
                } else {
                    val runSize = source.size - resolvedIndex
                    val target = state.tableau[move.toColumn]
                    val baseCard = source[resolvedIndex]
                    val targetLegal = target.isEmpty() || canPlaceOnNonEmptyTableau(target[target.lastIndex], baseCard)
                    if (targetLegal && runSize <= maxMovableRunSize(state, move.toColumn)) {
                        moveTableauRun(state, move.fromColumn, resolvedIndex, move.toColumn)
                    } else {
                        null
                    }
                }
            }
        }
        is CardMove.TableauToFreeCell -> {
            if (move.fromColumn !in 0 until TABLEAU_COLUMNS ||
                move.freeCellIndex !in 0 until FREE_CELL_COUNT ||
                state.freeCells[move.freeCellIndex] != 0
            ) {
                null
            } else {
                val source = state.tableau[move.fromColumn]
                if (source.isEmpty() || !isCardFaceUp(source[source.lastIndex])) {
                    null
                } else {
                    moveTableauToFreeCell(state, move.fromColumn, move.freeCellIndex)
                }
            }
        }
        is CardMove.TableauToFoundation -> {
            if (move.fromColumn !in 0 until TABLEAU_COLUMNS) {
                null
            } else {
                val source = state.tableau[move.fromColumn]
                if (source.isEmpty()) {
                    null
                } else {
                    val card = source[source.lastIndex]
                    if (isCardFaceUp(card) && canPlaceOnFoundation(state, card)) {
                        moveTableauToFoundation(state, move.fromColumn)
                    } else {
                        null
                    }
                }
            }
        }
        is CardMove.FreeCellToTableau -> {
            if (move.freeCellIndex !in 0 until FREE_CELL_COUNT ||
                move.toColumn !in 0 until TABLEAU_COLUMNS
            ) {
                null
            } else {
                val card = state.freeCells[move.freeCellIndex]
                val target = state.tableau[move.toColumn]
                val targetLegal = target.isEmpty() || canPlaceOnNonEmptyTableau(target[target.lastIndex], card)
                if (card != 0 && isCardFaceUp(card) && targetLegal) {
                    moveFreeCellToTableau(state, move.freeCellIndex, move.toColumn)
                } else {
                    null
                }
            }
        }
        is CardMove.FreeCellToFoundation -> {
            if (move.freeCellIndex !in 0 until FREE_CELL_COUNT) {
                null
            } else {
                val card = state.freeCells[move.freeCellIndex]
                if (card != 0 && isCardFaceUp(card) && canPlaceOnFoundation(state, card)) {
                    moveFreeCellToFoundation(state, move.freeCellIndex)
                } else {
                    null
                }
            }
        }
        is CardMove.FreeCellToFreeCell -> {
            if (move.fromIndex !in 0 until FREE_CELL_COUNT ||
                move.toIndex !in 0 until FREE_CELL_COUNT ||
                move.fromIndex == move.toIndex ||
                state.freeCells[move.fromIndex] == 0 ||
                state.freeCells[move.toIndex] != 0
            ) {
                null
            } else {
                val nextFreeCells = state.freeCells.copyOf()
                nextFreeCells[move.toIndex] = nextFreeCells[move.fromIndex]
                nextFreeCells[move.fromIndex] = 0
                PackedState(
                    tableau = state.tableau,
                    freeCells = nextFreeCells,
                    foundationRanks = state.foundationRanks,
                    foundationSizes = state.foundationSizes,
                    totalFoundationCards = state.totalFoundationCards,
                    emptyFreeCells = state.emptyFreeCells,
                    emptyColumns = state.emptyColumns,
                )
            }
        }
    }

    private fun isValidPackedRun(pile: IntArray, startIndex: Int): Boolean {
        for (index in startIndex until pile.size) {
            if (!isCardFaceUp(pile[index])) return false
            if (index < pile.lastIndex) {
                val current = pile[index]
                val next = pile[index + 1]
                if (isCardRed(current) == isCardRed(next) ||
                    cardRank(current) != cardRank(next) + 1
                ) {
                    return false
                }
            }
        }
        return true
    }

    private fun computeFewestEmptyFreeCells(startState: FreeCellState, moves: List<CardMove>): Int {
        var current = startState
        var fewest = current.emptyFreeCellCount
        for (move in moves) {
            current = FreeCellRules.applyAction(current, move).copy(
                moveCount = 0,
                previousState = null,
                extraUndos = 0,
            )
            fewest = minOf(fewest, current.emptyFreeCellCount)
        }
        return fewest
    }

    private fun reconstructBreadthFirstPath(nodes: List<BreadthFirstNode>, goalIndex: Int): List<CardMove> {
        val reversed = ArrayList<CardMove>()
        var currentIndex = goalIndex
        while (nodes[currentIndex].parentIndex >= 0) {
            reversed.add(requireNotNull(nodes[currentIndex].action))
            currentIndex = nodes[currentIndex].parentIndex
        }
        reversed.reverse()
        return reversed
    }

    private fun reconstructBeamPath(goalNode: BeamNode): List<CardMove> {
        val segments = ArrayList<BeamNode>()
        var current: BeamNode? = goalNode
        while (current != null) {
            segments.add(current)
            current = current.parent
        }
        segments.reverse()
        val moves = ArrayList<CardMove>(goalNode.totalCardMoves)
        for (node in segments) {
            node.primaryMove?.let(moves::add)
            if (node.safeMoves.isNotEmpty()) {
                moves.addAll(node.safeMoves)
            }
        }
        return moves
    }

    private fun canonicalState(state: FreeCellState): FreeCellState =
        state.copy(moveCount = 0, previousState = null, extraUndos = 0)

    private fun packState(state: FreeCellState): PackedState {
        val tableau = Array(TABLEAU_COLUMNS) { column ->
            val pile = state.tableau[column]
            IntArray(pile.size) { index -> packCard(pile[index]) }
        }
        val freeCells = IntArray(FREE_CELL_COUNT) { index ->
            state.freeCells[index]?.let { packCard(it) } ?: 0
        }
        val foundationRanks = IntArray(SUIT_COUNT)
        val foundationSizes = IntArray(SUIT_COUNT)
        var totalFoundationCards = 0
        for (suitOrdinal in 0 until SUIT_COUNT) {
            val pile = state.foundations[Suit.entries[suitOrdinal]] ?: emptyList()
            foundationRanks[suitOrdinal] = pile.lastOrNull()?.rank ?: 0
            foundationSizes[suitOrdinal] = pile.size
            totalFoundationCards += pile.size
        }
        var emptyFreeCells = 0
        for (card in freeCells) {
            if (card == 0) emptyFreeCells++
        }
        var emptyColumns = 0
        for (pile in tableau) {
            if (pile.isEmpty()) emptyColumns++
        }
        return PackedState(
            tableau = tableau,
            freeCells = freeCells,
            foundationRanks = foundationRanks,
            foundationSizes = foundationSizes,
            totalFoundationCards = totalFoundationCards,
            emptyFreeCells = emptyFreeCells,
            emptyColumns = emptyColumns,
        )
    }

    private fun packCard(card: Card): Int =
        (if (card.faceUp) FACE_UP_FLAG else 0) or (card.suit.ordinal shl SUIT_SHIFT) or card.rank

    private fun cardRank(packed: Int): Int = packed and RANK_MASK

    private fun cardSuit(packed: Int): Int = (packed ushr SUIT_SHIFT) and SUIT_MASK

    private fun isSuitRed(suitOrdinal: Int): Boolean = suitOrdinal == 1 || suitOrdinal == 2

    private fun isCardRed(packed: Int): Boolean = isSuitRed(cardSuit(packed))

    private fun isCardFaceUp(packed: Int): Boolean = (packed and FACE_UP_FLAG) != 0
}
