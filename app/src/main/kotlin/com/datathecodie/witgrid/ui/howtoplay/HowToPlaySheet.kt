package com.datathecodie.witgrid.ui.howtoplay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.datathecodie.witgrid.R
import com.datathecodie.witgrid.games.MatchRegistry
import com.datathecodie.witgrid.games.gameNameResourceId
import com.datathecodie.witgrid.ui.screens.home.GameBoardPreview
import com.datathecodie.witgrid.ui.screens.play.playRulesResource
import com.datathecodie.witgrid.ui.theme.WitgridTheme

@Composable
fun HowToPlaySheet(gameId: String, onDismiss: () -> Unit) {
    val colors = WitgridTheme.colors
    val content = HowToPlayContent.forGame(gameId)
    val match = MatchRegistry.find(gameId)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.card) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameBoardPreview(gameId, Modifier.size(96.dp))
            Text(
                stringResource(R.string.play_rules_title, stringResource(gameNameResourceId(gameId))),
                Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleLarge,
            )
            if (content == null) {
                Text(
                    stringResource(match?.rulesResourceId ?: playRulesResource(gameId)),
                    Modifier.fillMaxWidth().padding(top = 16.dp), style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Text(stringResource(content.goal), Modifier.fillMaxWidth().padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
                content.steps.forEachIndexed { index, step ->
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(colors.accent, CircleShape), contentAlignment = Alignment.Center) {
                            Text((index + 1).toString(), color = colors.onAccent, style = MaterialTheme.typography.labelLarge)
                        }
                        Text(stringResource(step), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                howToPlayFamilyLine(gameId)?.let { familyLine ->
                    Text(stringResource(familyLine), Modifier.fillMaxWidth().padding(top = 16.dp), color = colors.mutedInk, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp)) {
                Text(stringResource(R.string.htp_play))
            }
        }
    }
}
