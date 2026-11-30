package com.datathecodie.witgrid.engine.dominoes

import java.io.DataInputStream
import java.io.DataOutputStream
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.VersionedStateCodec

internal object DominoesCodec {
    fun encode(state: DominoesState): ByteArray {
        DominoesRules.validate(state)
        return writeUnchecked(state)
    }

    internal fun writeUnchecked(state: DominoesState): ByteArray = VersionedStateCodec.encode(MAGIC) { output ->
            output.writeLong(state.match.seed)
            output.writeUTF(state.match.strength.name)
            output.writeInt(state.hands.size)
            state.hands.forEach { hand -> writeTiles(output, hand) }
            output.writeInt(state.chain.size)
            state.chain.forEach { placement ->
                writeTile(output, placement.tile)
                output.writeByte(placement.leftPip)
                output.writeByte(placement.rightPip)
            }
            writeTiles(output, state.boneyard)
            output.writeByte(state.turn)
            output.writeInt(state.winnerSeat ?: NO_WINNER)
            output.writeInt(state.actionCount)
        }

    fun decode(bytes: ByteArray): DominoesState = VersionedStateCodec.decode(bytes, MAGIC) { input ->
        val match = DominoesMatch(input.readLong(), Pack.valueOf(input.readUTF()))
        val handCount = input.readInt().also { require(it == DominoesRules.PLAYER_COUNT) }
        val hands = List(handCount) { readTiles(input, MAX_TILES) }
        val chainCount = input.readInt().also { require(it in 0..MAX_TILES) }
        val chain = List(chainCount) {
            val tile = readTile(input)
            val leftPip = input.readUnsignedByte()
            val rightPip = input.readUnsignedByte()
            DominoPlacement(tile, leftPip, rightPip)
        }
        val boneyard = readTiles(input, MAX_TILES)
        val turn = input.readUnsignedByte()
        val winner = input.readInt().let { if (it == NO_WINNER) null else it }
        val actionCount = input.readInt()
        DominoesState(match, hands, chain, boneyard, turn, winner, actionCount)
            .also(DominoesRules::validate)
    }

    private fun writeTiles(output: DataOutputStream, tiles: List<DominoTile>) {
        output.writeInt(tiles.size)
        tiles.forEach { writeTile(output, it) }
    }

    private fun readTiles(input: DataInputStream, maxSize: Int): List<DominoTile> {
        val count = input.readInt().also { require(it in 0..maxSize) }
        return List(count) { readTile(input) }
    }

    private fun writeTile(output: DataOutputStream, tile: DominoTile) {
        output.writeByte(tile.low)
        output.writeByte(tile.high)
    }

    private fun readTile(input: DataInputStream): DominoTile =
        DominoTile(input.readUnsignedByte(), input.readUnsignedByte())

    private const val MAGIC = 0x444F4D4F
    private const val MAX_TILES = 28
    private const val NO_WINNER = -1
}
