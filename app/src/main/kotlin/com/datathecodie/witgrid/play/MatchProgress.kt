package com.datathecodie.witgrid.play

import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.MatchOutcome
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.MatchGameModule
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

internal data class MatchPosition<S : Any>(
    val state: S,
    val turnStart: S? = null,
    // A loss is still counted if the player restarts or takes back the turn.
    val losses: Int = 0,
)

/**
 * Keep the retry point when the human has only one legal action.
 * A forced card or a forced draw must not make Continue replay that same loss.
 * The first action still records a point when none exists.
 */
internal fun <S> continueCheckpoint(state: S, existing: S?, legalActionCount: Int): S =
    if (legalActionCount == 1 && existing != null) existing else state

/** The app stores the retry checkpoint alongside the lane's versioned position. */
internal object MatchProgressCodec {
    private const val MAGIC = 0x574D4154
    private const val VERSION = 1

    fun <S : Any> encode(engine: MatchEngine<*, S, *>, position: MatchPosition<S>): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { output ->
            output.writeInt(MAGIC)
            output.writeByte(VERSION)
            output.writeInt(position.losses)
            output.writeState(engine.encodeState(position.state))
            position.turnStart?.let { output.writeState(engine.encodeState(it)) } ?: output.writeInt(0)
        }
        return bytes.toByteArray()
    }

    fun <S : Any> decode(engine: MatchEngine<*, S, *>, bytes: ByteArray): MatchPosition<S> = try {
        DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == MAGIC && input.readUnsignedByte() == VERSION)
            val losses = input.readInt()
            require(losses >= 0)
            val state = engine.decodeState(requireNotNull(input.readState()))
            val turnStart = input.readState()?.let(engine::decodeState)
            require(input.available() == 0) { "Match save contains trailing data" }
            require(turnStart == null ||
                (engine.matchOf(turnStart) == engine.matchOf(state) &&
                    engine.outcome(turnStart) == MatchOutcome.ONGOING && engine.sideToMove(turnStart)?.isHuman == true)
            ) { "Invalid match checkpoint" }
            require(engine.outcome(state) != MatchOutcome.LOSS || (turnStart != null && losses > 0))
            MatchPosition(state, turnStart, losses)
        }
    } catch (exception: IOException) {
        throw IllegalArgumentException("Malformed match save", exception)
    }

    private fun DataOutputStream.writeState(bytes: ByteArray) {
        require(bytes.isNotEmpty()) { "A match state must have a versioned encoding" }
        writeInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readState(): ByteArray? {
        val length = readInt()
        require(length in 0..available()) { "Invalid match state length" }
        if (length == 0) return null
        return ByteArray(length).also(::readFully)
    }
}

internal fun <P : Any, S : Any, A : Any> MatchGameModule<P, S, A>.restoreMatch(
    ref: LevelRef,
    saved: LevelProgress,
    match: P = matchFor(ref),
): MatchPosition<S>? = try {
    require(saved.gameId == id && saved.levelId == ref.levelId && saved.attemptNumber == ref.levelNumber)
    require(saved.pendingContinueTransactionId?.isNotBlank() != false)
    MatchProgressCodec.decode(engine, saved.stateBytes).takeIf {
        engine.matchOf(it.state) == match &&
            (saved.pendingContinueTransactionId == null || engine.outcome(it.state) == MatchOutcome.LOSS)
    }
} catch (_: IllegalArgumentException) {
    null
}

internal fun MatchGameModule<*, *, *>.savedMatchRef(saved: LevelProgress): LevelRef? {
    if (saved.gameId != id || saved.attemptNumber <= 0) return null
    return Pack.entries.asSequence().map { levelRef(it, saved.attemptNumber) }
        .firstOrNull { it.levelId == saved.levelId }
}
