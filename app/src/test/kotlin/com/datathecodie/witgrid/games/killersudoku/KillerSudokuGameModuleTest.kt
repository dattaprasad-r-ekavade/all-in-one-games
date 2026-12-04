package com.datathecodie.witgrid.games.killersudoku

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.Registry
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameRegistry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

class KillerSudokuGameModuleTest {
    @Test
    fun registersKillerSudokuWithOneLevelAdInterval() {
        val module = KillerSudokuGameModule
        val regularLine = java.util.zip.GZIPInputStream(
            java.io.File("src/main/assets/bank/killersudoku-easy.txt.gz").inputStream(),
        ).bufferedReader().readLine()
        val bank = FakeBankSource(
            mapOf(
                                "bank/killersudoku-easy.txt.gz" to regularLine,
            ),
        )

        assertEquals(module, GameRegistry.find("killersudoku"))
        assertTrue(Registry.engines.any { it.id == "killersudoku" })

        val firstReference = module.firstLevelRef(Pack.EASY, bank)
        assertEquals(1L, firstReference.levelNumber)

        val level = module.loadLevel(firstReference, bank)
        assertEquals(1, module.levelsPerInterstitial(level))
        assertEquals(9, level.size)
        assertNotNull(level.puzzle)
    }

    private class FakeBankSource(private val files: Map<String, String>) : BankSource {
        override fun open(path: String): InputStream {
            val contents = files[path] ?: throw FileNotFoundException(path)
            return ByteArrayInputStream("$contents\n".toByteArray(Charsets.UTF_8))
        }
    }
}
