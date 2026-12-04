package com.datathecodie.witgrid.engine.tactics

import com.datathecodie.witgrid.engine.core.HintArg
import com.datathecodie.witgrid.engine.core.HintText
import com.datathecodie.witgrid.engine.core.RawEnglish
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TacticsHintTextTest {
    @Test
    fun everyHintShapeRetainsItsExactEnglish() {
        val action = text(TacticsHintKey.ACTION_CAPTURE, square("d8"))
        val move = text(TacticsHintKey.MOVE, square("g8"), square("f8"))
        val follow = text(TacticsHintKey.FOLLOW_MATE, text(TacticsHintKey.BACK_RANK_NAME), square("d8"))
        assertEquals("The capture on d8 forces g8 to f8 and sets up back-rank mate on d8.", text(TacticsHintKey.FORCES_ONE, action, move, follow).english())
        assertEquals("The checking move to e7 leaves a mating continuation against every reply, including a check on f8 after a capture on d8.", text(TacticsHintKey.FORCES_ALL, text(TacticsHintKey.ACTION_CHECK, square("e7")), text(TacticsHintKey.FOLLOW_CHECK, square("f8")), text(TacticsHintKey.FOLLOW_CAPTURE, square("d8"))).english())
        assertEquals("The knight on f7 delivers smothered mate because the king's own pieces block every escape square.", text(TacticsHintKey.SMOTHERED, square("f7")).english())
        assertEquals("The move to d8 delivers back-rank mate because the king's own pieces block escape from the rank.", text(TacticsHintKey.BACK_RANK, square("d8")).english())
        assertEquals("The rook on a8 delivers Anastasia's mate because the knight and pawn seal the neighbouring file.", text(TacticsHintKey.ANASTASIA, square("a8")).english())
        assertEquals("The rook on h8 delivers Arabian mate, protected by the knight that also cuts off the corner escape.", text(TacticsHintKey.ARABIAN, square("h8")).english())
        assertEquals("The move to d8 delivers checkmate because the king on e8 has no legal defence.", text(TacticsHintKey.CHECKMATE, square("d8"), square("e8")).english())
        assertEquals("anastasia's mate", text(TacticsHintKey.ANASTASIA_FOLLOW_NAME).english())
        assertEquals("arabian mate", text(TacticsHintKey.ARABIAN_FOLLOW_NAME).english())
    }

    private fun square(value: String) = HintArg.Nested(HintText(RawEnglish(value)))
    private fun text(key: TacticsHintKey, vararg args: Any) = HintText(key, args.map {
        when (it) {
            is HintArg -> it
            is HintText -> HintArg.Nested(it)
            else -> error("Unsupported hint argument")
        }
    })
}
