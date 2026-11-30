package com.datathecodie.witgrid.engine.chess

import com.datathecodie.witgrid.engine.core.Cell
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.tactics.CastlingRights
import com.datathecodie.witgrid.engine.tactics.Piece
import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType
import com.datathecodie.witgrid.engine.tactics.TacticsBoard
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class ChessEngineTest {
    @Test
    fun startsStandardMatchAndAppliesLegalMoves() {
        val match = ChessEngine.newMatch(42L, Pack.HARD)
        val initial = ChessEngine.initialState(match)

        assertEquals("chess", ChessEngine.id)
        assertEquals(match, ChessEngine.matchOf(initial))
        assertEquals(20, ChessEngine.legalActions(initial).size)
        assertEquals(PieceColor.WHITE, initial.board.sideToMove)
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(initial))
        assertEquals(2, ChessEngine.players(match).size)
        assertEquals(ChessEngine.players(match).first(), ChessEngine.sideToMove(initial))
        val legalActions = ChessEngine.legalActions(initial)
        assertTrue(legalActions.contains(requireNotNull(ChessEngine.hintAction(initial))))
        assertTrue(legalActions.contains(requireNotNull(ChessEngine.computerAction(initial, Pack.HARD))))

        val moved = ChessEngine.applyAction(initial, Move(Cell(52), Cell(36)))
        assertEquals(PieceColor.BLACK, moved.board.sideToMove)
        assertEquals(0, moved.halfmoveClock)
        assertEquals(2, moved.positionHistory.size)
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(moved))
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.applyAction(moved, Move(Cell(52), Cell(36)))
        }
    }

    @Test
    fun detectsCheckmateStalemateAndDrawRules() {
        val match = ChessMatch(5L, Pack.EASY)
        val mateBoard = TacticsBoard.fromFen("7k/6Q1/5K2/8/8/8/8/8 b - -")
        val mate = state(match, mateBoard)
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(mate))
        assertTrue(ChessEngine.legalActions(mate).isEmpty())
        assertNull(ChessEngine.sideToMove(mate))

        val stalemateBoard = TacticsBoard.fromFen("7k/5Q2/5K2/8/8/8/8/8 b - -")
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(state(match, stalemateBoard)))

        val bareKings = TacticsBoard.fromFen("7k/8/8/8/8/8/8/K7 w - -")
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(state(match, bareKings)))

        val fiftyMoveBoard = TacticsBoard.fromFen("7k/8/8/8/8/8/8/KQ6 w - -")
        val fiftyMove = ChessState(
            match,
            fiftyMoveBoard,
            100,
            listOf(ChessEngine.positionKey(fiftyMoveBoard)),
        )
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(fiftyMove))

        var repetition = ChessEngine.initialState(match)
        val cycle = listOf(
            Move(Cell(62), Cell(45)), Move(Cell(6), Cell(21)),
            Move(Cell(45), Cell(62)), Move(Cell(21), Cell(6)),
        )
        repeat(2) { cycle.forEach { move -> repetition = ChessEngine.applyAction(repetition, move) } }
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(repetition))
    }

    @Test
    fun codecPreservesStateAndRejectsMalformedBytes() {
        var state = ChessEngine.initialState(ChessEngine.newMatch(-77L, Pack.EXPERT))
        val moves = listOf(
            Move(Cell(52), Cell(36)),
            Move(Cell(12), Cell(28)),
            Move(Cell(62), Cell(45)),
            Move(Cell(1), Cell(18)),
        )
        moves.forEach { move -> state = ChessEngine.applyAction(state, move) }
        val restored = ChessEngine.decodeState(ChessEngine.encodeState(state))

        assertEquals(state, restored)
        assertEquals(state.positionHistory, restored.positionHistory)
        assertThrows(IllegalArgumentException::class.java) { ChessEngine.decodeState(byteArrayOf()) }

        val encoded = ChessEngine.encodeState(state)
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(encoded.copyOf(encoded.size - 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(encoded + byteArrayOf(0))
        }
        val wrongMagic = encoded.copyOf()
        wrongMagic[0] = (wrongMagic[0].toInt() xor 1).toByte()
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(wrongMagic)
        }

        val fen = state.board.toFen()
        val key = ChessEngine.positionKey(state.board)
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(encodeRawPayload(state.match, fen, halfmoveClock = -1, history = listOf(key)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(encodeRawPayload(state.match, fen, halfmoveClock = 0, history = emptyList()))
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(
                encodeRawPayload(
                    state.match,
                    fen,
                    halfmoveClock = 0,
                    history = List(102) { key },
                ),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(
                encodeRawPayload(
                    state.match,
                    fen,
                    halfmoveClock = 0,
                    history = listOf("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq -"),
                ),
            )
        }
        val afterE4 = ChessEngine.applyAction(ChessEngine.initialState(state.match), Move(Cell(52), Cell(36)))
        assertThrows(IllegalArgumentException::class.java) {
            ChessEngine.decodeState(
                encodeRawPayload(
                    afterE4.match,
                    afterE4.board.toFen(),
                    halfmoveClock = 0,
                    history = listOf(afterE4.board.toFen()),
                ),
            )
        }
    }

    @Test
    fun repetitionIgnoresUncapturableEnPassantAndPreservesLegalEnPassant() {
        val match = ChessMatch(11L, Pack.EASY)
        var state = ChessEngine.initialState(match)
        val moves = listOf(
            Move(Cell(52), Cell(36)), // 1. e4 (no black pawn can capture e3)
            Move(Cell(1), Cell(18)), // 1... Nc6
            Move(Cell(62), Cell(45)), // 2. Nf3
            Move(Cell(18), Cell(1)), // 2... Nb8
            Move(Cell(45), Cell(62)), // 3. Ng1 (2nd time)
            Move(Cell(1), Cell(18)), // 3... Nc6
            Move(Cell(62), Cell(45)), // 4. Nf3
            Move(Cell(18), Cell(1)), // 4... Nb8
            Move(Cell(45), Cell(62)), // 5. Ng1 (3rd time)
        )
        moves.forEach { move -> state = ChessEngine.applyAction(state, move) }
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(state))

        val epBoard = TacticsBoard.fromFen("1n2k3/4p3/8/3P4/8/8/8/4K1N1 b - -")
        var epState = ChessEngine.applyAction(state(match, epBoard), Move(Cell(12), Cell(28))) // 1... e5 (d5xe6 legal)
        assertTrue(epState.positionHistory.last().endsWith(" e6"))

        val knightCycle = listOf(
            Move(Cell(62), Cell(45)),
            Move(Cell(1), Cell(18)),
            Move(Cell(45), Cell(62)),
            Move(Cell(18), Cell(1)),
        )
        repeat(2) { knightCycle.forEach { move -> epState = ChessEngine.applyAction(epState, move) } }
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(epState))

        epState = ChessEngine.applyAction(epState, knightCycle.first())
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(epState))
    }

    @Test
    fun repetitionIgnoresPinnedEnPassant() {
        val match = ChessMatch(13L, Pack.EASY)
        val pinnedEpBoard = TacticsBoard.fromFen("4k1n1/4p3/8/K2P3r/8/8/8/6N1 b - -")
        var pinnedEpState = ChessEngine.applyAction(
            state(match, pinnedEpBoard),
            Move(Cell(12), Cell(28)), // 1... e5 (d5xe6 would expose Ka5 to Rh5)
        )
        assertEquals(Cell(20), pinnedEpState.board.enPassant)
        assertFalse(Move(Cell(27), Cell(20)) in ChessEngine.legalActions(pinnedEpState))
        assertTrue(pinnedEpState.positionHistory.last().endsWith(" -"))

        val knightCycle = listOf(
            Move(Cell(62), Cell(45)), // Ng1-f3
            Move(Cell(6), Cell(21)),  // Ng8-f6
            Move(Cell(45), Cell(62)), // Nf3-g1
            Move(Cell(21), Cell(6)),  // Nf6-g8
        )
        knightCycle.forEach { move -> pinnedEpState = ChessEngine.applyAction(pinnedEpState, move) }
        assertEquals(MatchOutcome.ONGOING, ChessEngine.outcome(pinnedEpState))

        knightCycle.forEach { move -> pinnedEpState = ChessEngine.applyAction(pinnedEpState, move) }
        assertEquals(MatchOutcome.DRAW, ChessEngine.outcome(pinnedEpState))
    }

    @Test
    fun enPassantResetsHalfmoveClockAndCheckmateOverridesFiftyMoveDraw() {
        val match = ChessMatch(17L, Pack.EASY)
        val epBoard = TacticsBoard.fromFen("4k3/8/8/3Pp3/8/8/8/4K3 w - e6")
        val beforeEp = ChessState(match, epBoard, 12, listOf(ChessEngine.positionKey(epBoard)))
        val afterEp = ChessEngine.applyAction(beforeEp, Move(Cell(27), Cell(20)))
        assertEquals(0, afterEp.halfmoveClock)
        assertNull(afterEp.board.pieceAt(Cell(28)))

        val mateSetup = TacticsBoard.fromFen("7k/5Q2/5K2/8/8/8/8/8 w - -")
        val beforeMate = ChessState(match, mateSetup, 99, listOf(ChessEngine.positionKey(mateSetup)))
        val afterMate = ChessEngine.applyAction(beforeMate, Move(Cell(13), Cell(14)))
        assertEquals(100, afterMate.halfmoveClock)
        assertEquals(MatchOutcome.WIN, ChessEngine.outcome(afterMate))
    }

    @Test
    fun promotionIsQueenOnlyAndCastlingStateRoundTrips() {
        val match = ChessMatch(1L, Pack.MEDIUM)
        val pieces = MutableList<Piece?>(64) { null }
        pieces[Cell(60).index] = Piece(PieceColor.WHITE, PieceType.KING)
        pieces[Cell(4).index] = Piece(PieceColor.BLACK, PieceType.KING)
        pieces[Cell(8).index] = Piece(PieceColor.WHITE, PieceType.PAWN)
        val promotionBoard = TacticsBoard(pieces, PieceColor.WHITE, CastlingRights(), null)
        val promoted = ChessEngine.applyAction(state(match, promotionBoard), Move(Cell(8), Cell(0)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.QUEEN), promoted.board.pieceAt(Cell(0)))

        val start = ChessEngine.initialState(match)
        val restored = ChessEngine.decodeState(ChessEngine.encodeState(start))
        assertEquals(start.board.castling, restored.board.castling)
        assertFalse(start.board.legalMoves().any { it.from == Cell(60) && it.to == Cell(62) })

        val castlePieces = MutableList<Piece?>(64) { null }
        castlePieces[Cell(60).index] = Piece(PieceColor.WHITE, PieceType.KING)
        castlePieces[Cell(63).index] = Piece(PieceColor.WHITE, PieceType.ROOK)
        castlePieces[Cell(4).index] = Piece(PieceColor.BLACK, PieceType.KING)
        val castleBoard = TacticsBoard(castlePieces, PieceColor.WHITE, CastlingRights(whiteKingside = true), null)
        val castled = ChessEngine.applyAction(state(match, castleBoard), Move(Cell(60), Cell(62)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.KING), castled.board.pieceAt(Cell(62)))
        assertEquals(Piece(PieceColor.WHITE, PieceType.ROOK), castled.board.pieceAt(Cell(61)))
    }

    private fun state(match: ChessMatch, board: TacticsBoard): ChessState =
        ChessState(match, board, 0, listOf(ChessEngine.positionKey(board)))

    private fun encodeRawPayload(
        match: ChessMatch,
        fen: String,
        halfmoveClock: Int,
        history: List<String>,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(0x57434853)
            output.writeByte(1)
            output.writeLong(match.seed)
            output.writeUTF(match.strength.name)
            output.writeUTF(match.humanColor.name)
            output.writeUTF(fen)
            output.writeInt(halfmoveClock)
            output.writeInt(history.size)
            history.forEach(output::writeUTF)
        }
        return bytes.toByteArray()
    }
}
