package com.datathecodie.witgrid.engine.mancala

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

/** Versioned binary codec for a complete Mancala match position. */
object MancalaStateCodec {
    private const val MAGIC = 0x574D414E // "WMAN"

    fun encode(state: MancalaState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
        output.writeLong(state.match.seed)
        output.writeByte(state.match.strength.ordinal)
        output.writeByte(state.sideToMove)
        for (seedCount in state.seeds) output.writeByte(seedCount)
    }

    fun decode(bytes: ByteArray): MancalaState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val seed = input.readLong()
        val strengthOrdinal = input.readUnsignedByte()
        val strength = Pack.entries.getOrNull(strengthOrdinal)
            ?: throw IllegalArgumentException("Unknown Mancala strength: $strengthOrdinal")
        val sideToMove = input.readUnsignedByte()
        val seeds = List(MancalaRules.BOARD_SIZE) { input.readUnsignedByte() }
        MancalaState(MancalaMatch(seed, strength), seeds, sideToMove)
    }
}
