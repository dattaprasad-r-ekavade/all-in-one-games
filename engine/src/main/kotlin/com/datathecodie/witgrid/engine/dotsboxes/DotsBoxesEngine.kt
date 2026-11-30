package com.datathecodie.witgrid.engine.dotsboxes

import com.datathecodie.witgrid.engine.ai.AiStrength
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object DotsBoxesEngine : MatchEngine<DotsBoxesMatch, DotsBoxesState, DrawLine> {
    override val id: String = "dotsboxes"

    private val human = MatchPlayer(id = 0, isHuman = true)
    private val computer = MatchPlayer(id = 1, isHuman = false)

    override fun newMatch(seed: Long, strength: Pack): DotsBoxesMatch = DotsBoxesMatch(
        seed = seed,
        strength = strength,
        boxRows = when (strength) {
            Pack.EASY -> 4
            Pack.MEDIUM -> 5
            Pack.HARD -> 5
            Pack.EXPERT -> 6
        },
    )

    override fun initialState(match: DotsBoxesMatch): DotsBoxesState = DotsBoxesState(
        match = match,
        drawnEdges = 0L,
        boxOwners = List(match.boxRows * match.boxRows) { 0 },
        playerToMoveId = human.id,
        turnCount = 0,
    )

    override fun matchOf(state: DotsBoxesState): DotsBoxesMatch = state.match

    override fun players(match: DotsBoxesMatch): List<MatchPlayer> = listOf(human, computer)

    override fun sideToMove(state: DotsBoxesState): MatchPlayer? =
        if (isFinished(state)) null else players(state.match).single { it.id == state.playerToMoveId }

    override fun legalActions(state: DotsBoxesState): List<DrawLine> {
        if (isFinished(state)) return emptyList()
        val rows = state.match.boxRows
        return buildList {
            for (row in 0..rows) {
                for (column in 0 until rows) {
                    val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column)
                    if (!isDrawn(state, edge)) add(DrawLine(edge))
                }
            }
            for (row in 0 until rows) {
                for (column in 0..rows) {
                    val edge = DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column)
                    if (!isDrawn(state, edge)) add(DrawLine(edge))
                }
            }
        }
    }

    override fun applyAction(state: DotsBoxesState, action: DrawLine): DotsBoxesState {
        require(!isFinished(state)) { "The match has ended" }
        val edgeIndex = edgeIndex(state.match.boxRows, action.edge)
        val edgeMask = 1L shl edgeIndex
        require(state.drawnEdges and edgeMask == 0L) { "Edge has already been drawn" }

        val drawnEdges = state.drawnEdges or edgeMask
        val boxOwners = state.boxOwners.toMutableList()
        val actor = state.playerToMoveId + 1
        var completedBox = false
        for (box in adjacentBoxes(state.match.boxRows, action.edge)) {
            if (boxOwners[box] == 0 && boxEdges(state.match.boxRows, box).all { edge ->
                    drawnEdges and (1L shl edge) != 0L
                }
            ) {
                boxOwners[box] = actor
                completedBox = true
            }
        }

        return DotsBoxesState(
            match = state.match,
            drawnEdges = drawnEdges,
            boxOwners = boxOwners.toList(),
            playerToMoveId = if (completedBox) state.playerToMoveId else 1 - state.playerToMoveId,
            turnCount = state.turnCount + 1,
        )
    }

    override fun outcome(state: DotsBoxesState): MatchOutcome {
        if (!isFinished(state)) return MatchOutcome.ONGOING
        val humanScore = state.boxOwners.count { it == 1 }
        val computerScore = state.boxOwners.count { it == 2 }
        return when {
            humanScore > computerScore -> MatchOutcome.WIN
            humanScore < computerScore -> MatchOutcome.LOSS
            else -> MatchOutcome.DRAW
        }
    }

    /** Uses the selected search budget and derives tie-breaking randomness from this match state. */
    override fun computerAction(state: DotsBoxesState, strength: Pack): DrawLine? =
        DotsBoxesAi.chooseAction(state, AiStrength.forPack(strength))

    fun isDrawn(state: DotsBoxesState, edge: DotsBoxesEdge): Boolean {
        val index = edgeIndex(state.match.boxRows, edge)
        return state.drawnEdges and (1L shl index) != 0L
    }

    fun score(state: DotsBoxesState, playerId: Int): Int {
        require(playerId in 0..1)
        return state.boxOwners.count { it == playerId + 1 }
    }

    override fun encodeState(state: DotsBoxesState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeUTF(state.match.strength.name)
            output.writeInt(state.match.boxRows)
            output.writeLong(state.drawnEdges)
            output.writeInt(state.playerToMoveId)
            output.writeInt(state.turnCount)
            state.boxOwners.forEach(output::writeByte)
        }

    override fun decodeState(bytes: ByteArray): DotsBoxesState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val seed = input.readLong()
            val strength = try {
                Pack.valueOf(input.readUTF())
            } catch (exception: IllegalArgumentException) {
                throw IllegalArgumentException("Unknown match strength", exception)
            }
            val match = DotsBoxesMatch(seed, strength, input.readInt())
            val drawnEdges = input.readLong()
            val playerToMoveId = input.readInt()
            val turnCount = input.readInt()
            val boxOwners = List(match.boxRows * match.boxRows) { input.readUnsignedByte() }
            val state = DotsBoxesState(match, drawnEdges, boxOwners, playerToMoveId, turnCount)
            require(drawnEdges and validEdgeMask(match.boxRows).inv() == 0L) { "Unknown drawn edge" }
            require(turnCount == java.lang.Long.bitCount(drawnEdges)) { "Turn count does not match drawn lines" }
            require(boxOwners.count { it != 0 } <= turnCount) { "More boxes than turns" }
            for (box in boxOwners.indices) {
                val closed = boxEdges(match.boxRows, box).all { edge -> drawnEdges and (1L shl edge) != 0L }
                require(closed == (boxOwners[box] != 0)) { "Box ownership does not match drawn lines" }
            }
            state
        }

    private fun isFinished(state: DotsBoxesState): Boolean =
        state.boxOwners.none { it == 0 }

    private fun edgeIndex(rows: Int, edge: DotsBoxesEdge): Int = when (edge.orientation) {
        DotsBoxesEdgeOrientation.HORIZONTAL -> {
            require(edge.row in 0..rows && edge.column in 0 until rows) { "Horizontal edge is outside the board" }
            edge.row * rows + edge.column
        }
        DotsBoxesEdgeOrientation.VERTICAL -> {
            require(edge.row in 0 until rows && edge.column in 0..rows) { "Vertical edge is outside the board" }
            rows * (rows + 1) + edge.row * (rows + 1) + edge.column
        }
    }

    private fun adjacentBoxes(rows: Int, edge: DotsBoxesEdge): List<Int> = when (edge.orientation) {
        DotsBoxesEdgeOrientation.HORIZONTAL -> buildList {
            if (edge.row > 0) add((edge.row - 1) * rows + edge.column)
            if (edge.row < rows) add(edge.row * rows + edge.column)
        }
        DotsBoxesEdgeOrientation.VERTICAL -> buildList {
            if (edge.column > 0) add(edge.row * rows + edge.column - 1)
            if (edge.column < rows) add(edge.row * rows + edge.column)
        }
    }

    private fun boxEdges(rows: Int, box: Int): List<Int> {
        val row = box / rows
        val column = box % rows
        return listOf(
            edgeIndex(rows, DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row, column)),
            edgeIndex(rows, DotsBoxesEdge(DotsBoxesEdgeOrientation.HORIZONTAL, row + 1, column)),
            edgeIndex(rows, DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column)),
            edgeIndex(rows, DotsBoxesEdge(DotsBoxesEdgeOrientation.VERTICAL, row, column + 1)),
        )
    }

    private fun edgeCount(rows: Int): Int = 2 * rows * (rows + 1)

    private fun validEdgeMask(rows: Int): Long = (1L shl edgeCount(rows)) - 1L

    private const val MAGIC = 0x44424F58
}
