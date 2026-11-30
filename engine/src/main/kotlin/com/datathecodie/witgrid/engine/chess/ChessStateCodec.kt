package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.TacticsBoard

/** Versioned save codec for chess match settings, position and draw history. */
object ChessStateCodec {
    private const val MAGIC = 0x57434853 // "WCHS"

    fun encode(state: ChessState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeUTF(state.match.strength.name)
        output.writeUTF(state.match.humanColor.name)
        output.writeUTF(state.board.toFen())
        output.writeInt(state.halfmoveClock)
        output.writeInt(state.positionHistory.size)
        state.positionHistory.forEach { position -> output.writeUTF(position) }
    }

    fun decode(bytes: ByteArray): ChessState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = ChessMatch(
            seed = input.readLong(),
            strength = enumValueOf<Pack>(input.readUTF()),
            humanColor = enumValueOf<PieceColor>(input.readUTF()),
        )
        val board = TacticsBoard.fromFen(input.readUTF())
        val halfmoveClock = input.readInt()
        require(halfmoveClock >= 0) { "Chess save has a negative halfmove clock" }
        val historyCount = input.readInt()
        require(historyCount in 1..101) { "Chess save has invalid repetition history size" }
        val history = List(historyCount) { input.readUTF() }
        require(history.all { isPositionKey(it) }) { "Chess save has an invalid repetition position" }
        ChessState(match, board, halfmoveClock, history)
    }

    private fun isPositionKey(value: String): Boolean = try {
        val parsed = TacticsBoard.fromFen(value)
        ChessEngine.positionKey(parsed) == value
    } catch (exception: IllegalArgumentException) {
        false
    }
}
