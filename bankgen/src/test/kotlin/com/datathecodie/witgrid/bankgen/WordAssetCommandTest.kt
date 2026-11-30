package com.datathecodie.witgrid.bankgen

import com.datathecodie.witgrid.engine.words.WordLists
import java.nio.file.Files
import java.nio.file.Path
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class WordAssetCommandTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun commandFiltersBothSourcesAndPreservesTheAssetOnFailure() {
        val playable = directory.resolve("2of12.txt")
        val validity = directory.resolve("WORD.LST")
        val destination = directory.resolve("words/english.txt.gz")
        val blocked = "fuck"
        val themeWords = curation("themes.txt").flatMap { it.substringAfter('=').split(' ') }.toSet()
        Files.write(
            playable,
            themeWords + listOf("cat", "to", "Alice", "ice-cream", "inconspicuous", blocked, "sex", "murder", "gay"),
        )
        Files.write(validity, listOf("aalii", "CAT", "ab", blocked, "fuckery", "sex", "murder", "gay"))
        val errors = StringBuilder()
        val cli = BankgenCommandLine(BankgenService(emptyList(), directory), StringBuilder(), errors)
        val arguments = arrayOf("words", playable.toString(), validity.toString(), destination.toString())

        assertEquals(0, cli.run(arguments), errors.toString())
        val lists = WordLists.read(Files.newInputStream(destination))
        val playableWords = lists.playableByLength.values.flatten().toSet()
        val validityWords = lists.validityByLength.values.flatten().toSet()
        assertEquals(themeWords, playableWords)
        assertEquals(themeWords + setOf("aalii", "murder", "gay"), validityWords)
        assertFalse("fuckery" in validityWords)
        assertEquals(themeWords, lists.themes.values.flatten().toSet())
        assertTrue(playableWords.all { it in validityWords })
        val original = Files.readAllBytes(destination)

        Files.write(playable, listOf("cat"))
        assertEquals(1, cli.run(arguments))
        assertTrue(errors.contains("outside the playable pool"))
        assertArrayEquals(original, Files.readAllBytes(destination))
    }

    @Test
    fun committedAssetMeetsSizeCurationAndThemeRequirements() {
        val asset = defaultBankDirectory().resolveSibling("words").resolve("english.txt.gz")
        assertTrue(Files.size(asset) < 1_000_000)
        val lists = WordLists.read(Files.newInputStream(asset))
        val blocked = curation("block-list.txt").toSet()
        val playable = lists.playableByLength.values.flatten().toSet()
        val validity = lists.validityByLength.values.flatten().toSet()
        val leaked = (playable + validity).intersect(blocked)
        assertTrue(leaked.isEmpty(), "Blocked words in asset: $leaked")
        val stems = curation("block-stems.txt")
        val stemmed = (playable + validity).filter { word -> stems.any { word.startsWith(it) } }
        assertTrue(stemmed.isEmpty(), "Blocked stems in asset: $stemmed")
        val notPlayable = curation("not-playable.txt").toSet()
        assertTrue((playable.intersect(notPlayable)).isEmpty())
        assertTrue(playable.all { it in validity })

        assertTrue(lists.playableByLength.values.all { it.isNotEmpty() })
        assertTrue(lists.validityByLength.values.all { it.isNotEmpty() })
        assertTrue(playable.size > 35_000)
        assertTrue(validity.size > 150_000)
        assertTrue(lists.isValid("aalii"))
        assertTrue(lists.isValid("cat"))
        assertFalse("aalii" in playable)
        val validOnlyWords = listOf(
            "heroin", "opiate", "suicide", "murder", "homicidal",
            "gay", "oriental", "catholic", "atheist", "agnostic",
        )
        for (word in validOnlyWords) {
            assertFalse(word in playable, word)
            assertTrue(word in validity, word)
        }
        val removedWords = listOf(
            "jackass", "niggardly", "queer", "coolie", "sex", "porn", "erotic", "masturbation",
            "pederasty", "homoerotic", "postcoital",
        )
        for (word in removedWords) {
            assertFalse(word in playable, word)
            assertFalse(word in validity, word)
        }
        assertTrue(lists.themes.keys.containsAll(listOf("animals", "food", "nature")))
        assertTrue(lists.themes.size >= 5)
        val themes = curation("themes.txt").associate { line ->
            line.substringBefore('=') to line.substringAfter('=').split(' ').sorted()
        }
        assertEquals(themes, lists.themes)
        assertTrue(lists.themes.values.flatten().all { it in playable })
    }

    private fun curation(name: String): List<String> =
        checkNotNull(javaClass.getResourceAsStream("words/$name")).bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith('#') }.toList()
        }
}
