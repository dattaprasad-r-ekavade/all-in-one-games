package com.datathecodie.witgrid.games.tactics

import com.datathecodie.witgrid.engine.tactics.PieceColor
import com.datathecodie.witgrid.engine.tactics.PieceType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class ChessPieceArtTest {
    @Test
    fun everyColourAndTypeHasItsOwnDrawable() {
        val drawables = PieceColor.entries.flatMap { color ->
            PieceType.entries.map { type -> chessPieceDrawable(color, type) }
        }
        assertEquals(PieceColor.entries.size * PieceType.entries.size, drawables.toSet().size)
    }

    @Test
    fun coordinatesUseTheOtherSquareColour() {
        assertEquals(ChessBoardPalette.darkSquare, ChessBoardPalette.coordinateOn(light = true))
        assertEquals(ChessBoardPalette.lightSquare, ChessBoardPalette.coordinateOn(light = false))
        assertNotEquals(ChessBoardPalette.square(light = true), ChessBoardPalette.square(light = false))
    }
}
