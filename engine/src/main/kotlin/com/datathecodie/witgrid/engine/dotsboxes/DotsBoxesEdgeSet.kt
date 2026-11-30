package com.datathecodie.witgrid.engine.dotsboxes

/** Immutable set of drawn edge indexes, with content-based equality for saved match states. */
class DotsBoxesEdgeSet private constructor(
    internal val edgeCount: Int,
    private val words: LongArray,
) {

    internal fun containsEdge(edgeIndex: Int): Boolean {
        require(edgeIndex in 0 until edgeCount)
        val wordIndex = edgeIndex / Long.SIZE_BITS
        return words[wordIndex] and (1L shl (edgeIndex % Long.SIZE_BITS)) != 0L
    }

    internal fun withEdge(edgeIndex: Int): DotsBoxesEdgeSet {
        require(edgeIndex in 0 until edgeCount)
        val updatedWords = words.copyOf()
        val wordIndex = edgeIndex / Long.SIZE_BITS
        updatedWords[wordIndex] = updatedWords[wordIndex] or (1L shl (edgeIndex % Long.SIZE_BITS))
        return DotsBoxesEdgeSet(edgeCount, updatedWords)
    }

    internal fun withoutEdge(edgeIndex: Int): DotsBoxesEdgeSet {
        require(edgeIndex in 0 until edgeCount)
        val updatedWords = words.copyOf()
        val wordIndex = edgeIndex / Long.SIZE_BITS
        updatedWords[wordIndex] = updatedWords[wordIndex] and (1L shl (edgeIndex % Long.SIZE_BITS)).inv()
        return DotsBoxesEdgeSet(edgeCount, updatedWords)
    }

    internal fun count(): Int = words.sumOf { java.lang.Long.bitCount(it) }

    internal fun wordsCopy(): LongArray = words.copyOf()

    override fun equals(other: Any?): Boolean =
        this === other || (
            other is DotsBoxesEdgeSet && edgeCount == other.edgeCount && words.contentEquals(other.words)
            )

    override fun hashCode(): Int = 31 * edgeCount + words.contentHashCode()

    companion object {
        internal fun emptyForBoard(boxRows: Int): DotsBoxesEdgeSet {
            val edgeCount = dotsBoxesEdgeCount(boxRows)
            return DotsBoxesEdgeSet(edgeCount, LongArray(dotsBoxesWordCount(edgeCount)))
        }

        internal fun fromWordsForBoard(boxRows: Int, words: LongArray): DotsBoxesEdgeSet {
            val edgeCount = dotsBoxesEdgeCount(boxRows)
            require(words.size == dotsBoxesWordCount(edgeCount)) { "Wrong drawn edge word count" }
            val lastWordBitCount = edgeCount % Long.SIZE_BITS
            if (lastWordBitCount != 0) {
                require(words.last() ushr lastWordBitCount == 0L) { "Unknown drawn edge" }
            }
            return DotsBoxesEdgeSet(edgeCount, words.copyOf())
        }

        internal fun fromLegacyWordForBoard(boxRows: Int, word: Long): DotsBoxesEdgeSet {
            val words = LongArray(dotsBoxesWordCount(dotsBoxesEdgeCount(boxRows)))
            words[0] = word
            return fromWordsForBoard(boxRows, words)
        }
    }
}
