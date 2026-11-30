package com.datathecodie.witgrid.engine.words

import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WordListsTest {
    @Test
    fun keepsIndependentPoolsAndGroupsSortedWordsByLength() {
        val lists = WordLists.create(
            playable = listOf("wolf", "cat", "ant", "cat", "hippopotamus"),
            validity = listOf("wolf", "aalii"),
            themes = mapOf("animals" to listOf("wolf", "cat", "ant", "cat")),
        )

        assertEquals((3..12).toList(), lists.playableByLength.keys.toList())
        assertEquals((3..12).toList(), lists.validityByLength.keys.toList())
        assertEquals(listOf("ant", "cat"), lists.playableByLength[3])
        assertEquals(emptyList<String>(), lists.playableByLength[5])
        assertEquals(listOf("hippopotamus"), lists.playableByLength[12])
        assertEquals(listOf("ant", "cat", "wolf"), lists.themes["animals"])
        assertTrue(lists.isValid("aalii"))
        assertFalse(lists.isValid("cat"))
        assertFalse(lists.isValid("WOLF"))
        assertFalse(lists.isValid("aa"))
    }

    @Test
    fun rejectsInvalidEntriesAndThemes() {
        for (word in listOf("at", "inconspicuous", "Alice", "ice-cream", "café")) {
            assertThrows(IllegalArgumentException::class.java) {
                WordLists.create(listOf(word), emptyList(), emptyMap())
            }
        }
        for (themes in listOf(mapOf("animals" to listOf("dog")), mapOf("empty" to emptyList()))) {
            assertThrows(IllegalArgumentException::class.java) {
                WordLists.create(listOf("cat"), listOf("dog"), themes)
            }
        }
    }

    @Test
    fun serializesCanonicallyAndRoundTrips() {
        val first = WordLists.create(
            listOf("cat", "apple"), listOf("cat", "pear"),
            linkedMapOf("food" to listOf("apple"), "animals" to listOf("cat")),
        )
        val second = WordLists.create(
            listOf("apple", "cat", "cat"), listOf("pear", "cat"),
            linkedMapOf("animals" to listOf("cat"), "food" to listOf("apple", "apple")),
        )
        val gzip = ByteArrayOutputStream().also(first::write).toByteArray()
        assertArrayEquals(gzip, ByteArrayOutputStream().also(second::write).toByteArray())

        val decoded = WordLists.read(gzip.inputStream())
        assertEquals(first.playableByLength, decoded.playableByLength)
        assertEquals(first.validityByLength, decoded.validityByLength)
        assertEquals(first.themes, decoded.themes)
    }

    @Test
    fun rejectsMalformedAssetSections() {
        for (text in listOf(
            "cat\n[playable]\ncat\n[validity]\ncat\n",
            "[playable]\ncat\n",
            "[playable]\ncat\n[validity]\ncat\n[playable]\ncat\n",
            "[playable]\ncat\n[validity]\ncat\n[other]\ncat\n",
        )) {
            val compressed = ByteArrayOutputStream()
            GZIPOutputStream(compressed).use { it.write(text.toByteArray(Charsets.US_ASCII)) }
            assertThrows(IllegalArgumentException::class.java) {
                WordLists.read(compressed.toByteArray().inputStream())
            }
        }
    }
}
