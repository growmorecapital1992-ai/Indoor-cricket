package com.example.ui.career

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BowlingStyle
import com.example.model.MatchRecord
import com.example.model.MatchStatus
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.StatCellStyle
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class LedgerTab(val label: String) {
    STANDINGS("Leaderboards"),
    SPLITS("Fast vs Spin"),
    RIVALRIES("Head-to-Head"),
    HISTORY("Matches")
}

@Composable
fun CareerLedgerScreen(
    state: IndoorCricketUiState,
    onOpenMatchSummary: (MatchRecord) -> Unit,
    onShareMatchPoster: (MatchRecord) -> Unit,
    onDeleteMatch: (String) -> Unit,
    onLoadDemo: () -> Unit
) {
    var activeTab by remember { mutableStateOf(LedgerTab.STANDINGS) }
    var scopeFilter by remember { mutableStateOf("CAREER") }

    val statsMap = remember(state.players, state.matches, state.deliveries, scopeFilter) {
        state.statsForScope(scopeFilter)
    }

    val rankedPlayers = remember(state.players, statsMap) {
        state.players.sortedWith(
            compareByDescending<com.example.model.Player> { statsMap[it.id]?.points ?: 0 }
                .thenByDescending { statsMap[it.id]?.batting?.runs ?: 0 }
                .thenByDescending { statsMap[it.id]?.bowling?.wickets ?: 0 }
        )
    }

    val completedMatches = remember(state.matches, scopeFilter) {
        state.matches.filter {
            it.status == MatchStatus.COMPLETED && (scopeFilter == "CAREER" || it.seriesId == scopeFilter)
        }.sortedByDescending { it.completedAt ?: it.createdAt }
    }

    val rivalries = remember(state.matches, state.deliveries, scopeFilter) {
        state.headToHead(if (scopeFilter == "CAREER") null else scopeFilter)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Scope Picker (Overall Career vs Series-Specific)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = scopeFilter == "CAREER",
                onClick = { scopeFilter = "CAREER" },
                label = { Text("Full Career") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ChampionshipGold.copy(0.22f),
                    selectedLabelColor = ChampionshipGold
                )
            )
            state.series.forEach { s ->
                val acc = parseHexColor(s.trophy.accentHex)
                FilterChip(
                    selected = scopeFilter == s.id,
                    onClick = { scopeFilter = s.id },
                    label = { Text(s.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = acc.copy(0.22f),
                        selectedLabelColor = acc
                    )
                )
            }
        }

        // Sub-Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LedgerTab.entries.forEach { tab ->
                val sel = activeTab == tab
                Surface(
                    color = if (sel) SurfaceElevated else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (sel) ChampionshipGold else HairlineBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activeTab = tab }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Text(tab.label, style = MaterialTheme.typography.labelLarge, color = if (sel) ChampionshipGold else TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        if (state.players.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Filled.EmojiEvents,
                    title = "Ledger Is Ready",
                    message = "Complete indoor matches to populate Career totals, Series-specific tables, Fast/Spin splits, and Head-to-Head rivalries.",
                    actionLabel = "Load Demo Squad & Matches",
                    onAction = onLoadDemo
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                LedgerTab.STANDINGS -> {
                    item {
                        Surface(
                            color = StadiumSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("PLAYER", style = MaterialTheme.typography.labelSmall, color = TextMuted, modifier = Modifier.weight(1.4f))
                                    HeaderCell("M", Modifier.width(28.dp))
                                    HeaderCell("R", Modifier.width(36.dp))
                                    HeaderCell("HS", Modifier.width(38.dp))
                                    HeaderCell("SR", Modifier.width(46.dp))
                                    HeaderCell("W", Modifier.width(28.dp))
                                    HeaderCell("PT", Modifier.width(32.dp))
                                }
                                HorizontalDivider(color = HairlineBorder)
                                rankedPlayers.forEachIndexed { idx, p ->
                                    val s = statsMap[p.id] ?: return@forEachIndexed
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(modifier = Modifier.weight(1.4f), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                "${idx + 1}",
                                                fontFamily = JetBrainsMono,
                                                fontSize = 11.sp,
                                                color = if (idx == 0) ChampionshipGold else TextMuted,
                                                modifier = Modifier.width(16.dp)
                                            )
                                            PlayerAvatar(p, size = 28.dp)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                p.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        DataCell("${s.batting.matches}", TextSecondary, Modifier.width(28.dp))
                                        DataCell("${s.batting.runs}", ChampionshipGold, Modifier.width(36.dp))
                                        DataCell(s.batting.highestScoreText, PitchEmerald, Modifier.width(38.dp))
                                        DataCell(String.format(Locale.US, "%.0f", s.batting.strikeRate), TextSecondary, Modifier.width(46.dp))
                                        DataCell("${s.bowling.wickets}", EmberCrimson, Modifier.width(28.dp))
                                        DataCell("${s.points}", SapphireBlue, Modifier.width(32.dp))
                                    }
                                    if (idx < rankedPlayers.lastIndex) HorizontalDivider(color = HairlineBorder.copy(0.45f))
                                }
                            }
                        }
                    }
                }

                LedgerTab.SPLITS -> {
                    items(rankedPlayers, key = { "split_${it.id}" }) { p ->
                        val s = statsMap[p.id] ?: return@items
                        val fast = s.bowling.byStyle[BowlingStyle.FAST]
                        val spin = s.bowling.byStyle[BowlingStyle.SPIN]
                        Surface(
                            color = StadiumSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatar(p, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(p.name.uppercase(), style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Text("Total: ${s.bowling.wickets}W • ${s.bowling.oversText} ov", style = MaterialTheme.typography.labelMedium, color = ChampionshipGold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SplitCard("FAST", fast?.oversText ?: "0.0", fast?.wickets ?: 0, fast?.runsConceded ?: 0, fast?.economy ?: 0.0, EmberCrimson, Modifier.weight(1f))
                                    SplitCard("SPIN", spin?.oversText ?: "0.0", spin?.wickets ?: 0, spin?.runsConceded ?: 0, spin?.economy ?: 0.0, SapphireBlue, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                LedgerTab.RIVALRIES -> {
                    if (rivalries.isEmpty()) {
                        item {
                            Text("No ball-by-ball matchups recorded yet in this view.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                    } else {
                        items(rivalries, key = { "${it.batterId}_${it.bowlerId}" }) { r ->
                            val bat = state.playersById[r.batterId]
                            val bowl = state.playersById[r.bowlerId]
                            Surface(
                                color = StadiumSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        PlayerAvatar(bat, size = 30.dp)
                                        Spacer(Modifier.width(6.dp))
                                        Text(bat?.name ?: "Batter", style = MaterialTheme.typography.titleSmall, color = ChampionshipGold)
                                        Text("  vs  ", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        Text(bowl?.name ?: "Bowler", style = MaterialTheme.typography.titleSmall, color = EmberCrimson)
                                        Spacer(Modifier.weight(1f))
                                        Text("${r.runs} (${r.balls}) • ${r.dismissals}W", fontFamily = JetBrainsMono, fontSize = 12.sp, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Fast: ${r.fastRuns} (${r.fastBalls}) • ${r.fastDismissals}W", style = MaterialTheme.typography.labelSmall, color = EmberCrimson)
                                        Text("Spin: ${r.spinRuns} (${r.spinBalls}) • ${r.spinDismissals}W", style = MaterialTheme.typography.labelSmall, color = SapphireBlue)
                                        Text("Dots ${r.dotPct}%", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                LedgerTab.HISTORY -> {
                    if (completedMatches.isEmpty()) {
                        item {
                            Text("No completed matches in this filter yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        }
                    } else {
                        items(completedMatches, key = { it.id }) { m ->
                            val s = state.seriesById[m.seriesId]
                            val acc = parseHexColor(s?.trophy?.accentHex ?: "#F5C451")
                            Surface(
                                color = StadiumSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, acc.copy(0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenMatchSummary(m) }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s?.name?.uppercase() ?: "INDOOR", style = MaterialTheme.typography.labelSmall, color = acc)
                                        Text(m.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(m.summaryText, style = MaterialTheme.typography.bodySmall, color = PitchEmerald)
                                    }
                                    IconButton(onClick = { onShareMatchPoster(m) }) {
                                        Icon(Icons.Filled.Share, "Share poster", tint = ChampionshipGold)
                                    }
                                    IconButton(onClick = { onDeleteMatch(m.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, "Delete match", tint = EmberCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        textAlign = TextAlign.End,
        modifier = modifier
    )
}

@Composable
private fun DataCell(text: String, color: Color, modifier: Modifier) {
    Text(
        text = text,
        style = StatCellStyle,
        color = color,
        textAlign = TextAlign.End,
        modifier = modifier
    )
}

@Composable
private fun SplitCard(
    label: String,
    overs: String,
    wkts: Int,
    runs: Int,
    econ: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text("$wkts WKT • $runs R", fontFamily = JetBrainsMono, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text("$overs ov • Ec ${String.format(Locale.US, "%.1f", econ)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
