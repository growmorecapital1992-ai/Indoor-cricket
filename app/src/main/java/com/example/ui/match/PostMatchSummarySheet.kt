package com.example.ui.match

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.StatsEngine
import com.example.model.MatchRecord
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostMatchSummarySheet(
    match: MatchRecord,
    state: IndoorCricketUiState,
    onSharePoster: () -> Unit,
    onDismiss: () -> Unit
) {
    val series = state.seriesById[match.seriesId]
    val accent = parseHexColor(series?.trophy?.accentHex ?: "#F5C451")
    val deliveries = state.deliveriesByMatch[match.id].orEmpty()
    val inn0 = remember(deliveries) { StatsEngine.summarizeInnings(deliveries, 0) }
    val inn1 = remember(deliveries) { StatsEngine.summarizeInnings(deliveries, 1) }
    val mvp = remember(deliveries) { StatsEngine.computeMvpLeaderboard(match, deliveries).firstOrNull() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StadiumSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrophyArtwork(
                    variant = series?.trophy?.variant ?: com.example.model.TrophyVariant.LEGENDS,
                    contentDescription = "Series trophy",
                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("MATCH COMPLETE • ${series?.code ?: "IND"}", style = MaterialTheme.typography.labelSmall, color = accent)
                    Text(match.title.uppercase(), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                }
            }

            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(match.summaryText.ifBlank { "Match Finished" }, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1st Inn: ${inn0.runs}/${inn0.wickets} (${inn0.oversText})", fontFamily = JetBrainsMono, fontSize = 12.sp, color = TextPrimary)
                        Text("2nd Inn: ${inn1.runs}/${inn1.wickets} (${inn1.oversText})", fontFamily = JetBrainsMono, fontSize = 12.sp, color = TextPrimary)
                    }
                }
            }

            if (mvp != null) {
                val mvpPlayer = state.playersById[mvp.playerId]
                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ChampionshipGold.copy(0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .background(Brush.horizontalGradient(listOf(ChampionshipGold.copy(0.14f), ObsidianBg)))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerAvatar(mvpPlayer, size = 56.dp, borderColor = ChampionshipGold)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.EmojiEvents, null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                Text("PLAYER OF THE MATCH", style = MaterialTheme.typography.labelSmall, color = ChampionshipGold)
                            }
                            Text(mvpPlayer?.name ?: "MVP", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                            Text(
                                "${mvp.runs} (${mvp.ballsFaced})  •  ${mvp.wickets}/${mvp.runsConceded}  •  ${String.format(Locale.US, "%.1f", mvp.points)} pts",
                                style = MaterialTheme.typography.labelMedium,
                                color = PitchEmerald
                            )
                        }
                    }
                }
            }

            listOf(0 to "1ST INNINGS", 1 to "2ND INNINGS").forEach { (idx, label) ->
                val bats = StatsEngine.batterLinesForInnings(deliveries, idx)
                val bowls = StatsEngine.bowlerLinesForInnings(deliveries, idx)
                if (bats.isNotEmpty()) {
                    HorizontalDivider(color = HairlineBorder)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    bats.forEach { b ->
                        val name = state.playersById[b.playerId]?.name ?: "Batter"
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(b.dismissalText ?: "not out", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.padding(end = 10.dp))
                            Text("${b.runs} (${b.balls})", fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ChampionshipGold)
                        }
                    }
                    bowls.forEach { w ->
                        val name = state.playersById[w.playerId]?.name ?: "Bowler"
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("$name (bowl)", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                            if (w.fastBalls > 0) Text("F:${w.fastWickets}/${w.fastRuns} ", style = MaterialTheme.typography.labelSmall, color = EmberCrimson)
                            if (w.spinBalls > 0) Text("S:${w.spinWickets}/${w.spinRuns} ", style = MaterialTheme.typography.labelSmall, color = SapphireBlue)
                            Text("${w.wickets}/${w.runsConceded} (${w.oversText})", fontFamily = JetBrainsMono, fontSize = 12.sp, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Done")
                }
                Button(
                    onClick = onSharePoster,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = ObsidianBg),
                    modifier = Modifier.weight(1.4f).height(50.dp)
                ) {
                    Icon(Icons.Filled.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Poster PNG", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
