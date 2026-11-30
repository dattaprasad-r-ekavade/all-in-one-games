package com.datathecodie.witgrid.games.nutsbolts

import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsAction
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsRules
import com.datathecodie.witgrid.engine.nutsbolts.NutsBoltsState

internal enum class BoltTapFeedback {
    NONE,
    SELECTED,
    DESELECTED,
    MOVED,
}

internal data class BoltTapResult(
    val selectedBolt: Int?,
    val action: NutsBoltsAction?,
    val feedback: BoltTapFeedback,
)

/** Turns bolt taps into selection changes and legal top-run moves. */
internal object NutsBoltsBoardInput {
    fun tapBolt(state: NutsBoltsState, selectedBolt: Int?, tappedBolt: Int): BoltTapResult {
        require(tappedBolt in state.bolts.indices) { "Tapped bolt $tappedBolt outside board" }
        val capacity = NutsBoltsRules.capacityFor(state.puzzle.pack)
        if (NutsBoltsRules.isWon(state.bolts, capacity) ||
            NutsBoltsRules.isStuckAfterPlay(state.bolts, state.moveCount, capacity)
        ) {
            return BoltTapResult(null, null, BoltTapFeedback.NONE)
        }

        val selection = selectedBolt?.takeIf { it in state.bolts.indices && state.bolts[it].isNotEmpty() }
        if (selection == null) {
            return if (state.bolts[tappedBolt].isEmpty()) {
                BoltTapResult(null, null, BoltTapFeedback.NONE)
            } else {
                BoltTapResult(tappedBolt, null, BoltTapFeedback.SELECTED)
            }
        }
        if (tappedBolt == selection) return BoltTapResult(null, null, BoltTapFeedback.DESELECTED)

        if (NutsBoltsRules.isMoveLegal(state.bolts, selection, tappedBolt, capacity)) {
            return BoltTapResult(null, NutsBoltsAction(selection, tappedBolt), BoltTapFeedback.MOVED)
        }
        return if (state.bolts[tappedBolt].isNotEmpty()) {
            BoltTapResult(tappedBolt, null, BoltTapFeedback.SELECTED)
        } else {
            BoltTapResult(null, null, BoltTapFeedback.NONE)
        }
    }

    fun isLegalDestination(state: NutsBoltsState, selectedBolt: Int?, candidateBolt: Int): Boolean {
        if (selectedBolt == null || selectedBolt !in state.bolts.indices || candidateBolt !in state.bolts.indices) {
            return false
        }
        if (NutsBoltsRules.isWon(state.bolts, NutsBoltsRules.capacityFor(state.puzzle.pack))) return false
        return NutsBoltsRules.isMoveLegal(
            state.bolts,
            selectedBolt,
            candidateBolt,
            NutsBoltsRules.capacityFor(state.puzzle.pack),
        )
    }

    /** Colour of the nuts in flight. Null when undo has already emptied the source bolt. */
    fun movingRunColour(state: NutsBoltsState, action: NutsBoltsAction): Int? =
        state.bolts.getOrNull(action.from)?.lastOrNull()

    /** False after the board changes underneath a transfer, even when the same move is legal there. */
    fun transferStillValid(startBolts: List<List<Int>>, state: NutsBoltsState, action: NutsBoltsAction): Boolean {
        if (state.bolts != startBolts) return false
        if (action.from !in state.bolts.indices || action.to !in state.bolts.indices) return false
        val capacity = NutsBoltsRules.capacityFor(state.puzzle.pack)
        return NutsBoltsRules.isMoveLegal(state.bolts, action.from, action.to, capacity)
    }
}
