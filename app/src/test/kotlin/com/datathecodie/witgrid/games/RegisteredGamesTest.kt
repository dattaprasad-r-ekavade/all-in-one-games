package com.datathecodie.witgrid.games

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.domain.config.ConfigKeys
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.ui.screens.play.playRulesResource
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.util.zip.GZIPInputStream

class RegisteredGamesTest {
    private val bankGames = GameRegistry.games.map { it.id } + PlayRegistry.games.map { it.id }
    private val matchGames = MatchRegistry.games.map { it.id }

    @Test
    fun everyGameHasItsOwnNameAndRules() {
        val names = (bankGames + matchGames).map(::gameNameResourceId)
        assertTrue(R.string.game_unknown !in names)
        assertEquals(names.size, names.toSet().size)
        assertEquals(bankGames.size, bankGames.map(::playRulesResource).toSet().size)
        for (module in MatchRegistry.games) {
            assertEquals(gameNameResourceId(module.id), module.nameResourceId, module.id)
            assertNotEquals(R.string.play_rules, module.rulesResourceId, module.id)
            assertNotNull(module.introCoachLineResourceId, module.id)
        }
        assertEquals(matchGames.size, MatchRegistry.games.map { it.rulesResourceId }.toSet().size)
        assertEquals(R.string.play_rules_spider, playRulesResource("spider"))
        assertEquals(R.string.play_rules_freecell, playRulesResource("freecell"))
        assertEquals(R.string.play_rules_yatzy, playRulesResource("yatzy"))
        assertEquals(R.string.play_rules_shikaku, playRulesResource("shikaku"))
        assertEquals(R.string.play_rules_memory, playRulesResource("memory"))
        assertEquals(R.string.play_rules_wordsearch, playRulesResource("wordsearch"))
        assertEquals(R.string.play_rules_hangman, playRulesResource("hangman"))
    }

    @Test
    fun everySoloGameDecodesItsIntroItsLevelsAndItsDailyPuzzles() {
        // The modules cache bank files, so this test reads the files itself and leaves that cache empty.
        for (module in PlayRegistry.games) {
            val intro = PlayBankLine.decode(File("$BANK/${module.id}-intro.txt").readLines().single())
            assertEquals(Pack.EASY, intro.pack, module.id)
            module.engine.decodePuzzle(intro.encode())
            for (pack in Pack.entries) {
                val lines = bankLines(module.id, pack.name.lowercase())
                assertTrue(lines.size >= 150, "${module.id} $pack")
                lines.forEach { module.engine.decodePuzzle(it) }
                assertTrue(lines.none { PlayBankLine.decode(it).id == intro.id })
            }
            assertEquals(365, bankLines(module.id, "daily").size, module.id)
        }
        val shikaku = requireNotNull(GameRegistry.find("shikaku"))
        shikaku.engine.decodePuzzle(File("$BANK/shikaku-intro.txt").readLines().single())
        assertEquals(365, bankLines("shikaku", "daily").size)
    }

    @Test
    fun soloInterstitialIntervalsMatchTheConfigDefaults() {
        for (module in PlayRegistry.games) {
            assertEquals(ConfigKeys.intDefault("interstitial_levels_${module.id}"), module.sampleInterval(), module.id)
        }
    }

    private fun <P : Any, S : Any, A : Any> PlayGameModule<P, S, A>.sampleInterval(): Int {
        val line = PlayBankLine.decode(bankLines(id, "medium").first())
        val level = GameLevel(LevelRef(id, line.id, Pack.MEDIUM), line.size, engine.decodePuzzle(line.encode()))
        return levelsPerInterstitial(level)
    }

    private fun bankLines(gameId: String, file: String): List<String> =
        GZIPInputStream(File("$BANK/$gameId-$file.txt.gz").inputStream()).bufferedReader().readLines()

    private companion object {
        const val BANK = "src/main/assets/bank"
    }
}
