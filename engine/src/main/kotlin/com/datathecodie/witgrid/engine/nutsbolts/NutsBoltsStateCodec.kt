package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object NutsBoltsStateCodec {
    private const val MAGIC = 0x574E4253 // "WNBS"

    fun encode(state: NutsBoltsState): ByteArray =
        VersionedStateCodec.encode(MAGIC) { output ->
            output.writeUTF(NutsBoltsCodec.encodePuzzle(state.puzzle))
            output.writeInt(state.bolts.size)
            state.bolts.forEach { bolt ->
                output.writeInt(bolt.size)
                bolt.forEach { colour -> output.writeByte(colour) }
            }
            output.writeInt(state.moveCount)
        }

    fun decode(bytes: ByteArray): NutsBoltsState =
        VersionedStateCodec.decode(bytes, MAGIC) { input ->
            val puzzle = NutsBoltsCodec.decodeLine(input.readUTF())
            val capacity = NutsBoltsRules.capacityFor(puzzle.pack)
            val boltCount = input.readInt()
            require(boltCount >= puzzle.initialBolts.size) { "Save has fewer bolts than the deal" }
            val bolts = ArrayList<List<Int>>(boltCount)
            repeat(boltCount) {
                val depth = input.readInt()
                require(depth in 0..capacity) { "Bolt depth out of range" }
                val stack = ArrayList<Int>(depth)
                repeat(depth) {
                    val colour = input.readUnsignedByte()
                    require(colour in 1..9) { "Invalid colour in save" }
                    stack += colour
                }
                bolts += stack.toList()
            }
            val moveCount = input.readInt()
            require(moveCount >= 0) { "Invalid move count" }
            require(colourCounts(bolts).contentEquals(colourCounts(puzzle.initialBolts))) {
                "Save colour counts do not match the deal"
            }
            NutsBoltsState(puzzle, bolts, moveCount)
        }

    private fun colourCounts(bolts: List<List<Int>>): IntArray {
        val counts = IntArray(10)
        for (bolt in bolts) {
            for (colour in bolt) {
                counts[colour]++
            }
        }
        return counts
    }
}
