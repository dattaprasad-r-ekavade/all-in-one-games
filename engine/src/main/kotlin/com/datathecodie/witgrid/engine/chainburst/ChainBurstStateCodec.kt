package com.datathecodie.witgrid.engine.chainburst

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

object ChainBurstStateCodec {
    private const val MAGIC = 0x57434253 // "WCBS"

    fun encode(state: ChainBurstState): ByteArray {
        ChainBurstRules.validate(state)
        return VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeByte(state.match.strength.ordinal)
            output.writeByte(state.turnPlayerId)
            output.writeInt(state.moveCount)
            output.writeInt(state.owners.size)
            state.owners.forEach(output::writeByte)
            state.orbs.forEach(output::writeByte)
        }
    }

    fun decode(bytes: ByteArray): ChainBurstState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val seed = input.readLong()
        val strength = Pack.values().getOrNull(input.readUnsignedByte())
            ?: throw IllegalArgumentException("Invalid strength")
        val turnPlayerId = input.readUnsignedByte()
        val moveCount = input.readInt()
        val cellCount = input.readInt()
        require(cellCount == ChainBurstRules.CELL_COUNT) { "Wrong board size" }
        val owners = List(cellCount) { input.readUnsignedByte() }
        val orbs = List(cellCount) { input.readUnsignedByte() }
        ChainBurstState(ChainBurstMatch(seed, strength), owners, orbs, turnPlayerId, moveCount)
            .also(ChainBurstRules::validate)
    }
}
