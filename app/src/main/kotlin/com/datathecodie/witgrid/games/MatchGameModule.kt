package com.datathecodie.witgrid.games

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.engine.core.MatchEngine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.SplitMix64
import com.datathecodie.witgrid.ui.theme.WitgridColors

/** A Family C module generates a match directly from its strength and increasing level number. */
interface MatchGameModule<P : Any, S : Any, A : Any> {
    val engine: MatchEngine<P, S, A>
    val id: String get() = engine.id
    val showsTimer: Boolean get() = false
    /** Most games against the computer are board games; card games such as Hearts override this. */
    val category: GameCategory get() = GameCategory.BOARD
    @get:StringRes val nameResourceId: Int
    @get:StringRes val rulesResourceId: Int
    @get:StringRes val introCoachLineResourceId: Int? get() = null
    /** Scores are ordered as human, computer. */
    fun scores(state: S): Pair<Int, Int>? = null
    fun humanSideColor(colors: WitgridColors): Color = colors.accent
    fun computerSideColor(colors: WitgridColors): Color = colors.ink
    /**
     * Games where the computer often plays several moves in a row keep its last move marked on the board
     * until the player moves. A mark that vanishes after a second read as a flicker on Dots and Boxes.
     */
    val keepsComputerMoveMark: Boolean get() = false

    fun levelRef(pack: Pack, number: Long): LevelRef = LevelRef(
        gameId = id,
        levelId = matchLevelId(pack, number),
        pack = pack,
        introCoachLineResourceId = introCoachLineResourceId.takeIf { pack == Pack.EASY && number == 1L },
        levelNumber = number,
    )

    fun nextLevelRef(current: LevelRef): LevelRef {
        val number = requireNumber(current)
        return levelRef(current.pack, Math.addExact(number, 1L))
    }

    fun nextPackLevel(pack: Pack, progress: List<LevelProgress>): LevelRef =
        resumeLevel(pack, latestLevel(pack, progress))

    fun nextGameLevel(progress: List<LevelProgress>): LevelRef {
        val latest = Pack.entries.map { pack -> pack to latestLevel(pack, progress) }
        val (pack, save) = latest.firstOrNull { (_, save) -> save?.completed == false }
            ?: latest.firstOrNull { (_, save) -> save != null }
            ?: return levelRef(Pack.EASY, 1L)
        return resumeLevel(pack, save)
    }

    fun matchFor(ref: LevelRef): P {
        val number = requireNumber(ref)
        val packSeed = SplitMix64(id.hashCode().toLong() shl 32 or ref.pack.name.hashCode().toUInt().toLong())
            .nextLong()
        return engine.newMatch(SplitMix64(packSeed xor number).nextLong(), ref.pack)
    }

    @Composable
    fun Board(state: S, enabled: Boolean, suggestedAction: A?, onAction: (A) -> Unit)

    @Composable
    fun BoardWithHighlight(
        state: S,
        enabled: Boolean,
        suggestedAction: A?,
        computerAction: A?,
        onAction: (A) -> Unit,
    ) {
        if (computerAction == null) {
            Board(state, enabled, suggestedAction, onAction)
        } else {
            Box(Modifier.border(2.dp, com.datathecodie.witgrid.ui.theme.WitgridTheme.colors.accent, RectangleShape)) {
                Board(state, enabled, suggestedAction, onAction)
            }
        }
    }

    @Composable
    fun TurnDetails(state: S) = Unit

    @Composable
    fun HintDescription(state: S, action: A): String

    @Composable
    fun Thumbnail(state: S, modifier: Modifier)

    private fun requireNumber(ref: LevelRef): Long {
        val number = requireNotNull(ref.levelNumber) { "Matches must be numbered" }
        require(ref.gameId == id && !ref.daily && ref.bankIndex == null &&
            ref.levelId == matchLevelId(ref.pack, number)
        ) { "Level reference does not identify a match in this game" }
        return number
    }

    private fun latestLevel(pack: Pack, progress: List<LevelProgress>): LevelProgress? = progress
        .asSequence()
        .filter { it.gameId == id && it.attemptNumber > 0 && it.levelId == matchLevelId(pack, it.attemptNumber) }
        .maxByOrNull(LevelProgress::attemptNumber)

    private fun resumeLevel(pack: Pack, save: LevelProgress?): LevelRef {
        val number = when {
            save == null -> 1L
            save.completed -> Math.addExact(save.attemptNumber, 1L)
            else -> save.attemptNumber
        }
        return levelRef(pack, number)
    }

    private fun matchLevelId(pack: Pack, number: Long): String = "match-${pack.name.lowercase()}-$number"
}
