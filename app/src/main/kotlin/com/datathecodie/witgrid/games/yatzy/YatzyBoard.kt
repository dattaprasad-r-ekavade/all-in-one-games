package com.datathecodie.witgrid.games.yatzy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.engine.yatzy.YatzyAction
import com.datathecodie.witgrid.engine.yatzy.YatzyCategory
import com.datathecodie.witgrid.engine.yatzy.YatzyRules
import com.datathecodie.witgrid.engine.yatzy.YatzyState
import com.datathecodie.witgrid.ui.board.rememberBoardHaptics
import com.datathecodie.witgrid.ui.theme.Spacing
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun YatzyBoard(
    state: YatzyState,
    onAction: (YatzyAction) -> Unit,
    options: YatzyBoardOptions = LocalYatzyBoardOptions.current,
    modifier: Modifier = Modifier,
) {
    var keepMask by remember(state.puzzle.bankId, state.turnsPlayed, state.rollsUsed) { mutableIntStateOf(0) }
    val latestOnAction = rememberUpdatedState(onAction)
    val haptics = rememberBoardHaptics(options.hapticsEnabled)
    val colors = WitgridTheme.colors
    val isFinished = state.scores.all { it != null }
    val upperScore = YatzyRules.upperScore(state.scores)
    val totalScore = YatzyRules.totalScore(state.scores)
    val canKeep = YatzyBoardInput.canKeepDice(state)
    val promptScore = YatzyBoardInput.promptsToScore(state)
    val maximumRolls = YatzyRules.rollCeiling(state.rollsUsed, state.continued)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenMargin, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.yatzy_score, totalScore, state.puzzle.targetScore),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            stringResource(
                R.string.yatzy_upper_score,
                upperScore,
                YatzyRules.UPPER_BONUS_THRESHOLD,
                YatzyRules.UPPER_BONUS_POINTS,
            ),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.dice.forEachIndexed { index, value ->
                DieButton(
                    value = value,
                    index = index,
                    selected = keepMask and (1 shl index) != 0,
                    enabled = canKeep,
                    onClick = {
                        keepMask = YatzyBoardInput.toggleKeptDie(keepMask, index)
                        haptics.mark()
                    },
                    modifier = Modifier.size(YATZY_DIE_MIN_TARGET_SIZE_DP.dp),
                )
            }
        }
        Text(
            stringResource(
                if (promptScore) R.string.yatzy_score_prompt else R.string.yatzy_roll_status,
                state.rollsUsed,
                maximumRolls,
            ),
            modifier = Modifier.padding(top = 8.dp),
        )
        Button(
            onClick = {
                latestOnAction.value(YatzyAction.Roll(keepMask))
                keepMask = 0
                haptics.placement()
            },
            enabled = canKeep,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(stringResource(R.string.yatzy_roll))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.yatzy_scorecard),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        YatzyCategory.entries.forEach { category ->
            val score = state.scores[category.ordinal]
            val preview = YatzyRules.score(state.dice, category)
            ScoreRow(
                category = category,
                score = score,
                preview = preview,
                enabled = !isFinished && score == null,
                onClick = {
                    val action = YatzyBoardInput.scoreAction(state, category) ?: return@ScoreRow
                    latestOnAction.value(action)
                    keepMask = 0
                    haptics.clear()
                },
                ink = colors.ink,
                card = colors.card,
                accent = colors.accent,
            )
        }
    }
}

internal const val YATZY_DIE_MIN_TARGET_SIZE_DP = 48

@Composable
private fun DieButton(
    value: Int,
    index: Int,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = WitgridTheme.colors
    val keptLabel = if (selected) stringResource(R.string.yatzy_die_kept) else ""
    val accessibilityLabel = stringResource(R.string.yatzy_die_accessibility, index + 1, value, keptLabel)
    Box(
        modifier = modifier
            .semantics {
                this.selected = selected
                contentDescription = accessibilityLabel
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = size.minDimension * 0.08f
            drawRoundRect(
                color = if (selected) colors.accent.copy(alpha = 0.2f) else colors.card,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.16f),
            )
            drawRoundRect(
                color = if (selected) colors.accent else colors.ink,
                topLeft = Offset(inset, inset),
                size = androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.16f),
                style = Stroke(width = if (selected) 3.dp.toPx() else 1.5.dp.toPx()),
            )
            val center = Offset(size.width / 2f, size.height / 2f)
            val left = size.width * 0.3f
            val right = size.width * 0.7f
            val top = size.height * 0.3f
            val bottom = size.height * 0.7f
            val dots = when (value) {
                1 -> listOf(center)
                2 -> listOf(Offset(left, top), Offset(right, bottom))
                3 -> listOf(Offset(left, top), center, Offset(right, bottom))
                4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
                5 -> listOf(Offset(left, top), Offset(right, top), center, Offset(left, bottom), Offset(right, bottom))
                else -> listOf(
                    Offset(left, top),
                    Offset(right, top),
                    Offset(left, center.y),
                    Offset(right, center.y),
                    Offset(left, bottom),
                    Offset(right, bottom),
                )
            }
            dots.forEach { drawCircle(colors.ink, radius = size.minDimension * 0.055f, center = it) }
        }
    }
}

@Composable
private fun ScoreRow(
    category: YatzyCategory,
    score: Int?,
    preview: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    ink: Color,
    card: Color,
    accent: Color,
) {
    val categoryLabel = stringResource(category.labelResource())
    val rowDescription = if (score != null) {
        stringResource(R.string.yatzy_row_scored, categoryLabel, score)
    } else {
        stringResource(R.string.yatzy_row_available, categoryLabel, preview)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .background(if (enabled) card else card.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .semantics { contentDescription = rowDescription }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(categoryLabel, color = ink, modifier = Modifier.weight(1f), fontSize = 14.sp)
        Text(score?.toString() ?: preview.toString(), color = if (enabled) accent else ink, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
    }
}

internal fun YatzyCategory.labelResource(): Int = when (this) {
    YatzyCategory.ONES -> R.string.yatzy_category_ones
    YatzyCategory.TWOS -> R.string.yatzy_category_twos
    YatzyCategory.THREES -> R.string.yatzy_category_threes
    YatzyCategory.FOURS -> R.string.yatzy_category_fours
    YatzyCategory.FIVES -> R.string.yatzy_category_fives
    YatzyCategory.SIXES -> R.string.yatzy_category_sixes
    YatzyCategory.ONE_PAIR -> R.string.yatzy_category_one_pair
    YatzyCategory.TWO_PAIRS -> R.string.yatzy_category_two_pairs
    YatzyCategory.THREE_OF_A_KIND -> R.string.yatzy_category_three_of_a_kind
    YatzyCategory.FOUR_OF_A_KIND -> R.string.yatzy_category_four_of_a_kind
    YatzyCategory.SMALL_STRAIGHT -> R.string.yatzy_category_small_straight
    YatzyCategory.LARGE_STRAIGHT -> R.string.yatzy_category_large_straight
    YatzyCategory.FULL_HOUSE -> R.string.yatzy_category_full_house
    YatzyCategory.CHANCE -> R.string.yatzy_category_chance
    YatzyCategory.FIVE_OF_A_KIND -> R.string.yatzy_category_five_of_a_kind
}
