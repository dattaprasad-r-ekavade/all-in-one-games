package com.datathecodie.witgrid.engine.seabattle

import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.MatchPlayer
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import java.io.DataInputStream
import java.io.DataOutputStream

/** Hidden-fleet match rules for a 10 by 10 hunt-and-fire game. */
object SeaBattleEngine : MatchEngine<SeaBattleMatch, SeaBattleState, SeaBattleAction> {
    override val id: String = "seabattle"

    override fun newMatch(seed: Long, strength: Pack): SeaBattleMatch = SeaBattleMatch(seed, strength)

    override fun initialState(match: SeaBattleMatch): SeaBattleState =
        SeaBattleState(match = match, computerFleet = placementCells(createFleet(match.seed)))

    override fun matchOf(state: SeaBattleState): SeaBattleMatch = state.match

    override fun players(match: SeaBattleMatch): List<MatchPlayer> = listOf(HUMAN, COMPUTER)

    override fun sideToMove(state: SeaBattleState): MatchPlayer? = when (outcome(state)) {
        MatchOutcome.ONGOING -> if (state.humanToMove) HUMAN else COMPUTER
        MatchOutcome.WIN, MatchOutcome.LOSS, MatchOutcome.DRAW -> null
    }

    override fun legalActions(state: SeaBattleState): List<SeaBattleAction> {
        if (outcome(state) != MatchOutcome.ONGOING) return emptyList()
        if (state.humanFleet == null) {
            check(state.humanToMove)
            return listOf(SeaBattleAction.PlaceFleet(createFleet(state.match.seed xor HUMAN_FLEET_SEED_XOR)))
        }
        val fired = if (state.humanToMove) state.humanShots else state.computerShots
        return (0 until SeaBattleState.BOARD_CELLS)
            .filterNot(fired::contains)
            .map { cell -> SeaBattleAction.Fire(cell) }
    }

    override fun applyAction(state: SeaBattleState, action: SeaBattleAction): SeaBattleState {
        require(outcome(state) == MatchOutcome.ONGOING) { "Match has ended" }
        return when (action) {
            is SeaBattleAction.PlaceFleet -> {
                require(state.humanFleet == null && state.humanToMove) { "Fleet is already placed" }
                val cells = placementCells(action.ships)
                state.copy(humanFleet = cells)
            }
            is SeaBattleAction.Fire -> {
                require(state.humanFleet != null) { "Place the fleet before firing" }
                require(action.cell in 0 until SeaBattleState.BOARD_CELLS) { "Cell is outside the board" }
                if (state.humanToMove) {
                    require(action.cell !in state.humanShots) { "Cell has already been fired on" }
                    val hit = action.cell in state.computerFleet
                    state.copy(
                        humanShots = state.humanShots + action.cell,
                        humanHits = if (hit) state.humanHits + action.cell else state.humanHits,
                        humanToMove = false,
                    )
                } else {
                    require(action.cell !in state.computerShots) { "Cell has already been fired on" }
                    val hit = action.cell in checkNotNull(state.humanFleet)
                    state.copy(
                        computerShots = state.computerShots + action.cell,
                        computerHits = if (hit) state.computerHits + action.cell else state.computerHits,
                        humanToMove = true,
                    )
                }
            }
        }
    }

    override fun outcome(state: SeaBattleState): MatchOutcome {
        if (state.computerFleet.isNotEmpty() && state.computerFleet.all(state.humanShots::contains)) {
            return MatchOutcome.WIN
        }
        val humanFleet = state.humanFleet ?: return MatchOutcome.ONGOING
        if (state.humanShots.isNotEmpty() && humanFleet.isNotEmpty() && humanFleet.all(state.computerShots::contains)) {
            return MatchOutcome.LOSS
        }
        return MatchOutcome.ONGOING
    }

    /** Uses the match seed and current shots so every match position has a reproducible AI choice. */
    override fun computerAction(state: SeaBattleState, strength: Pack): SeaBattleAction? {
        if (sideToMove(state) == null) return null
        if (state.humanFleet == null) return legalActions(state).firstOrNull()
        val shots = if (state.humanToMove) state.humanShots else state.computerShots
        val hits = if (state.humanToMove) state.humanHits else state.computerHits
        return SeaBattleAi.chooseShot(
            shots = shots,
            hits = hits,
            strength = strength,
            seed = aiSeed(state, shots),
        )?.let { cell -> SeaBattleAction.Fire(cell) }
    }

    override fun hintAction(state: SeaBattleState): SeaBattleAction? =
        if (sideToMove(state)?.isHuman == true) {
            if (state.humanFleet == null) {
                legalActions(state).firstOrNull()
            } else {
                SeaBattleAi.chooseShot(
                    shots = state.humanShots,
                    hits = state.humanHits,
                    strength = Pack.EXPERT,
                    seed = aiSeed(state, state.humanShots),
                )?.let { cell -> SeaBattleAction.Fire(cell) }
            }
        } else {
            null
        }

    override fun encodeState(state: SeaBattleState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        writeCells(output, state.computerFleet)
        output.writeBoolean(state.humanFleet != null)
        state.humanFleet?.let { writeCells(output, it) }
        writeCells(output, state.humanShots)
        writeCells(output, state.computerShots)
        output.writeBoolean(state.humanToMove)
        writeCells(output, state.humanHits)
        writeCells(output, state.computerHits)
    }

    override fun decodeState(bytes: ByteArray): SeaBattleState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val seed = input.readLong()
        val strength = Pack.entries.getOrNull(input.readUnsignedByte())
            ?: throw IllegalArgumentException("Invalid match strength")
        val computerFleet = readCells(input)
        val humanFleet = if (input.readBoolean()) readCells(input) else null
        val humanShots = readCells(input)
        val computerShots = readCells(input)
        val humanToMove = input.readBoolean()
        val humanHits = readCells(input)
        val computerHits = readCells(input)
        validateDecodedState(computerFleet, humanFleet, humanShots, computerShots, humanToMove, humanHits, computerHits)
        SeaBattleState(
            match = SeaBattleMatch(seed, strength),
            computerFleet = computerFleet,
            humanFleet = humanFleet,
            humanShots = humanShots,
            computerShots = computerShots,
            humanToMove = humanToMove,
            humanHits = humanHits,
            computerHits = computerHits,
        )
    }

    private fun aiSeed(state: SeaBattleState, shots: Set<Int>): Long =
        state.match.seed xor (shots.hashCode().toLong() shl 32) xor shots.size.toLong()

    private fun createFleet(seed: Long): List<ShipPlacement> {
        val candidates = mutableListOf<ShipPlacement>()
        for (length in SeaBattleState.SHIP_LENGTHS) {
            for (cell in 0 until SeaBattleState.BOARD_CELLS) {
                candidates += ShipPlacement(length, cell, ShipOrientation.HORIZONTAL)
                candidates += ShipPlacement(length, cell, ShipOrientation.VERTICAL)
            }
        }
        val rng = SplitMix64(seed)
        for (index in candidates.lastIndex downTo 1) {
            val swap = rng.nextInt(index + 1)
            val placement = candidates[index]
            candidates[index] = candidates[swap]
            candidates[swap] = placement
        }
        val fleet = placeShips(SeaBattleState.SHIP_LENGTHS, candidates, 0, emptySet(), emptyList())
        checkNotNull(fleet)
        return fleet
    }

    private fun placeShips(
        lengths: List<Int>,
        candidates: List<ShipPlacement>,
        shipIndex: Int,
        occupied: Set<Int>,
        selected: List<ShipPlacement>,
    ): List<ShipPlacement>? {
        if (shipIndex == lengths.size) return selected
        val length = lengths[shipIndex]
        for (placement in candidates) {
            if (placement.length != length) continue
            val cells = cellsFor(placement) ?: continue
            if (cells.any(occupied::contains)) continue
            val result = placeShips(lengths, candidates, shipIndex + 1, occupied + cells, selected + placement)
            if (result != null) return result
        }
        return null
    }

    private fun placementCells(ships: List<ShipPlacement>): Set<Int> {
        require(ships.map(ShipPlacement::length).sorted() == SeaBattleState.SHIP_LENGTHS.sorted()) {
            "Fleet must contain ships of lengths 2, 3, 3, 4 and 5"
        }
        val occupied = mutableSetOf<Int>()
        for (ship in ships) {
            val cells = cellsFor(ship) ?: throw IllegalArgumentException("Ship extends beyond the board")
            require(cells.none(occupied::contains)) { "Ships cannot overlap" }
            occupied.addAll(cells)
        }
        return occupied
    }

    private fun cellsFor(placement: ShipPlacement): Set<Int>? {
        if (placement.length <= 0 || placement.startCell !in 0 until SeaBattleState.BOARD_CELLS) return null
        val row = placement.startCell / SeaBattleState.BOARD_SIZE
        val column = placement.startCell % SeaBattleState.BOARD_SIZE
        val endRow = row + if (placement.orientation == ShipOrientation.VERTICAL) placement.length - 1 else 0
        val endColumn = column + if (placement.orientation == ShipOrientation.HORIZONTAL) placement.length - 1 else 0
        if (endRow >= SeaBattleState.BOARD_SIZE || endColumn >= SeaBattleState.BOARD_SIZE) return null
        return (0 until placement.length).mapTo(mutableSetOf()) { offset ->
            if (placement.orientation == ShipOrientation.HORIZONTAL) placement.startCell + offset
            else placement.startCell + offset * SeaBattleState.BOARD_SIZE
        }
    }

    private fun writeCells(output: DataOutputStream, cells: Set<Int>) {
        output.writeByte(cells.size)
        cells.sorted().forEach(output::writeByte)
    }

    private fun readCells(input: DataInputStream): Set<Int> {
        val count = input.readUnsignedByte()
        require(count <= SeaBattleState.BOARD_CELLS) { "Too many cells in save" }
        val cells = (0 until count).mapTo(mutableSetOf()) { input.readUnsignedByte() }
        require(cells.size == count && cells.all { it in 0 until SeaBattleState.BOARD_CELLS }) {
            "Invalid cells in save"
        }
        return cells
    }

    private fun validateDecodedState(
        computerFleet: Set<Int>,
        humanFleet: Set<Int>?,
        humanShots: Set<Int>,
        computerShots: Set<Int>,
        humanToMove: Boolean,
        humanHits: Set<Int>,
        computerHits: Set<Int>,
    ) {
        val expectedFleetCells = SeaBattleState.SHIP_LENGTHS.sum()
        require(computerFleet.size == expectedFleetCells) { "Invalid computer fleet in save" }
        require(humanFleet == null || humanFleet.size == expectedFleetCells) { "Invalid human fleet in save" }
        require(humanFleet != null || (humanShots.isEmpty() && computerShots.isEmpty() && humanToMove)) {
            "Shots cannot precede fleet placement"
        }
        require(humanShots.all { it in 0 until SeaBattleState.BOARD_CELLS })
        require(computerShots.all { it in 0 until SeaBattleState.BOARD_CELLS })
        require(humanHits == humanShots.intersect(computerFleet)) {
            "Human hits must equal shots on the computer fleet"
        }
        require(computerHits == computerShots.intersect(humanFleet.orEmpty())) {
            "Computer hits must equal shots on the human fleet"
        }
    }

    private val HUMAN = MatchPlayer(id = 0, isHuman = true)
    private val COMPUTER = MatchPlayer(id = 1, isHuman = false)
    private const val MAGIC = 0x53425432
    private const val HUMAN_FLEET_SEED_XOR = 0x5EA_BA771E1L
}
