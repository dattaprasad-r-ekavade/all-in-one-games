package com.datathecodie.witgrid.engine.nutsbolts

import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine

object NutsBoltsCodec {
    fun expectedBoltCount(pack: Pack): Int = when (pack) {
        Pack.EASY -> 4
        Pack.MEDIUM -> 6
        Pack.HARD -> 8
        Pack.EXPERT -> 10
    }

    fun decodePayload(payload: String, expectedBolts: Int, capacity: Int): List<List<Int>> {
        val segments = payload.split('/')
        require(segments.size == expectedBolts) {
            "Payload must have $expectedBolts bolts separated by '/'"
        }
        return segments.map { segment -> decodeBolt(segment, capacity) }
    }

    fun encodePayload(bolts: List<List<Int>>, capacity: Int): String =
        bolts.joinToString(separator = "/") { encodeBolt(it, capacity) }

    private fun decodeBolt(segment: String, capacity: Int): List<Int> {
        require(segment.length == capacity) {
            "Each bolt must encode exactly $capacity slots"
        }
        val stack = ArrayList<Int>(capacity)
        for (ch in segment) {
            when (ch) {
                '.' -> break
                in '1'..'9' -> stack += ch.code - '0'.code
                else -> throw IllegalArgumentException("Invalid bolt character: $ch")
            }
        }
        var seenEmpty = false
        for (ch in segment) {
            when (ch) {
                '.' -> seenEmpty = true
                in '1'..'9' -> require(!seenEmpty) { "Colour below an empty slot in a bolt" }
                else -> throw IllegalArgumentException("Invalid bolt character: $ch")
            }
        }
        require(stack.size <= capacity) { "Bolt exceeds capacity" }
        return stack.toList()
    }

    private fun encodeBolt(bolt: List<Int>, capacity: Int): String {
        require(bolt.size <= capacity) { "Bolt exceeds capacity" }
        val chars = CharArray(capacity) { '.' }
        bolt.forEachIndexed { index, colour ->
            require(colour in 1..9) { "Colour must be 1..9" }
            chars[index] = ('0'.code + colour).toChar()
        }
        return String(chars)
    }

    fun decodeLine(line: String): NutsBoltsPuzzle {
        val bank = PlayBankLine.decode(line)
        require(bank.size == expectedBoltCount(bank.pack)) {
            "Pack ${bank.pack} requires ${expectedBoltCount(bank.pack)} bolts, not ${bank.size}"
        }
        val capacity = NutsBoltsRules.capacityFor(bank.pack)
        val bolts = decodePayload(bank.payload, bank.size, capacity)
        return NutsBoltsPuzzle(bank.id, bank.pack, bank.difficulty, bolts)
    }

    fun encodePuzzle(puzzle: NutsBoltsPuzzle): String {
        require(puzzle.initialBolts.size == expectedBoltCount(puzzle.pack)) {
            "Pack ${puzzle.pack} requires ${expectedBoltCount(puzzle.pack)} bolts"
        }
        val capacity = NutsBoltsRules.capacityFor(puzzle.pack)
        return PlayBankLine(
            id = puzzle.bankId,
            size = puzzle.initialBolts.size,
            payload = encodePayload(puzzle.initialBolts, capacity),
            pack = puzzle.pack,
            difficulty = puzzle.difficulty,
        ).encode()
    }
}
