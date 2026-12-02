package com.datathecodie.witgrid.ui.screens.game

import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.data.progress.GameProgressSummaryRepository
import com.datathecodie.witgrid.data.progress.LevelProgress
import com.datathecodie.witgrid.data.progress.nextGameLevel
import com.datathecodie.witgrid.data.progress.nextPackLevel
import com.datathecodie.witgrid.engine.core.BankLine
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.core.PlayBankLine
import com.datathecodie.witgrid.games.BankSource
import com.datathecodie.witgrid.games.GameRegistry
import com.datathecodie.witgrid.games.LevelRef
import com.datathecodie.witgrid.games.PlayRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class PackProgress(
    val pack: Pack,
    val nextLevelRef: LevelRef?,
    val boardSizes: IntRange? = null,
)

data class PackLabel(val resourceId: Int, val arguments: List<Int> = emptyList())

internal fun packLabel(gameId: String, sizes: IntRange): PackLabel = when (gameId) {
    "coloursort" -> if (sizes.first == sizes.last) {
        PackLabel(R.string.game_tube_count, listOf(sizes.first))
    } else {
        PackLabel(R.string.game_tube_count_range, listOf(sizes.first, sizes.last))
    }
    "klondike" -> PackLabel(R.string.game_klondike_deal)
    "spider", "freecell", "memory" -> countLabel(R.string.game_card_count, R.string.game_card_count_range, sizes)
    "nutsbolts" -> countLabel(R.string.game_bolt_count, R.string.game_bolt_count_range, sizes)
    "minesweeper", "mazepaint" -> countLabel(R.string.game_cell_count, R.string.game_cell_count_range, sizes)
    "blockescape" -> countLabel(R.string.game_block_count, R.string.game_block_count_range, sizes)
    "yatzy" -> countLabel(R.string.game_dice_count, R.string.game_dice_count_range, sizes)
    else -> if (sizes.first == sizes.last) {
        PackLabel(R.string.game_board_size, listOf(sizes.first))
    } else {
        PackLabel(R.string.game_board_size_range, listOf(sizes.first, sizes.last))
    }
}

private fun countLabel(single: Int, range: Int, sizes: IntRange): PackLabel =
    if (sizes.first == sizes.last) PackLabel(single, listOf(sizes.first)) else PackLabel(range, listOf(sizes.first, sizes.last))

data class GameUiState(
    val gameId: String,
    val packs: List<PackProgress> = emptyList(),
    val defaultPack: Pack = Pack.EASY,
    val coachLineResourceId: Int? = null,
    val continueLevelRef: LevelRef? = null,
    val isLoading: Boolean = true,
    val continueProgress: LevelProgress? = null,
    val continueState: Any? = null,
)

internal fun defaultGamePack(availablePacks: List<Pack>, mostRecentPack: Pack?): Pack {
    require(availablePacks.isNotEmpty()) { "At least one pack must be available" }
    return mostRecentPack?.takeIf { it in availablePacks }
        ?: Pack.EASY.takeIf { it in availablePacks }
        ?: availablePacks.first()
}

class GameViewModel(
    private val gameId: String,
    private val levelRefsByPack: Map<Pack, List<LevelRef>>,
    private val progressRepository: GameProgressSummaryRepository,
    private val bankSource: BankSource? = null,
) {
    private val mutableState = MutableStateFlow(GameUiState(gameId = gameId))
    val state: StateFlow<GameUiState> = mutableState.asStateFlow()

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val progress = progressRepository.getProgressForGame(gameId).filter { it.gameId == gameId }
        val orderedRefs = Pack.entries.flatMap { levelRefsByPack[it].orEmpty() }
        val continueLevelRef = nextGameLevel(orderedRefs, progress)
        val availablePacks = Pack.entries.filter { levelRefsByPack[it].orEmpty().any { ref -> !ref.isIntro } }
            .ifEmpty { Pack.entries.filter { levelRefsByPack[it].orEmpty().isNotEmpty() } }
        val mostRecentPack = progress.asSequence()
            .filter { it.gameId == gameId && it.attemptNumber > 0 }
            .maxByOrNull(LevelProgress::attemptNumber)
            ?.let { saved -> orderedRefs.firstOrNull { it.levelId == saved.levelId }?.pack }
        val coachLineResourceId = orderedRefs.firstNotNullOfOrNull(LevelRef::introCoachLineResourceId)
        val saved = continueLevelRef?.let { ref ->
            progress.firstOrNull { saved ->
                !saved.completed && saved.levelId == ref.levelId &&
                    (ref.isIntro || saved.attemptNumber == ref.levelNumber ||
                        (saved.attemptNumber == 0L && ref.levelNumber == (ref.bankIndex ?: -1) + 1L))
            }
        }
        val module = GameRegistry.find(gameId)
        val playModule = PlayRegistry.find(gameId)
        val packs = Pack.entries.map { pack ->
            val refs = levelRefsByPack[pack].orEmpty()
            val sizes = if (bankSource != null && refs.any { !it.isIntro }) {
                bankSource.open(bankAssetPath(gameId, pack)).bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.map { line ->
                        if (playModule != null) PlayBankLine.decode(line).size else BankLine.decode(line).size
                    }.toList()
                }
            } else emptyList()
            PackProgress(pack, nextPackLevel(refs, progress),
                if (sizes.isEmpty()) null else sizes.min()..sizes.max())
        }
        mutableState.value = GameUiState(
            gameId = gameId,
            packs = packs,
            defaultPack = defaultGamePack(availablePacks, mostRecentPack),
            coachLineResourceId = coachLineResourceId,
            continueLevelRef = continueLevelRef,
            isLoading = false,
            continueProgress = saved,
            continueState = saved?.let {
                runCatching {
                    module?.decodeState(it.stateBytes) ?: playModule?.decodeState(it.stateBytes)
                }.getOrNull()
            },
        )
    }

    private fun bankAssetPath(gameId: String, pack: Pack): String =
        "bank/$gameId-${pack.name.lowercase()}.txt.gz"
}
