package com.example.ui.match

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MatchStatus
import com.example.model.SeriesDefinition
import com.example.model.StrikeBehavior
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RuleBadge
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.theme.BarlowCondensed
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MatchSetupScreen(
    state: IndoorCricketUiState,
    preselectedSeriesId: String?,
    onStartMatch: (
        series: SeriesDefinition,
        title: String,
        teamAIds: List<String>,
        teamBIds: List<String>,
        tossWinnerSide: String,
        battingFirstSide: String,
        oversLimit: Int?,
        strikeBehavior: StrikeBehavior,
        widesCountAsBall: Boolean,
        leaveWithoutContactIsOut: Boolean
    ) -> Unit,
    onResumeMatch: (String) -> Unit,
    onAddPlayer: () -> Unit,
    onOpenWizard: () -> Unit,
    onLoadDemo: () -> Unit
) {
    if (state.players.size < 2) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStatePanel(
                icon = Icons.Filled.SportsCricket,
                title = "Add at Least 2 Players",
                message = "Indoor matches need at least 2 players for Side A and Side B face-offs.",
                actionLabel = "Add Offline Players (2–7)",
                onAction = onOpenWizard
            )
        }
        return
    }

    var selectedSeriesId by remember(preselectedSeriesId, state.series) {
        mutableStateOf(preselectedSeriesId ?: state.series.firstOrNull()?.id.orEmpty())
    }
    val selectedSeries = state.seriesById[selectedSeriesId] ?: state.series.first()

    val teamA = remember { mutableStateListOf<String>() }
    val teamB = remember { mutableStateListOf<String>() }
    var customTitle by remember { mutableStateOf("") }
    var tossWinnerSide by remember { mutableStateOf("A") }
    var battingFirstSide by remember { mutableStateOf("A") }
    var noLimitOvers by remember(selectedSeries.id) { mutableStateOf(selectedSeries.rules.oversLimit == null) }
    var oversValue by remember(selectedSeries.id) { mutableStateOf(selectedSeries.rules.oversLimit?.toString() ?: "6") }
    var strikeBehavior by remember(selectedSeries.id) { mutableStateOf(selectedSeries.rules.defaultStrikeBehavior) }
    var widesCountAsBall by remember(selectedSeries.id) { mutableStateOf(selectedSeries.rules.widesCountAsBall) }
    var leaveOutRule by remember(selectedSeries.id) { mutableStateOf(selectedSeries.rules.leaveWithoutContactIsOut) }

    LaunchedEffect(state.players.size) {
        if (teamA.isEmpty() && state.players.isNotEmpty()) teamA.add(state.players.first().id)
        if (teamB.isEmpty() && state.players.size >= 2) teamB.add(state.players[1].id)
    }

    val autoTitle = remember(teamA.toList(), teamB.toList(), state.players) {
        val aNames = teamA.joinToString(" & ") { state.playersById[it]?.name ?: "P" }
        val bNames = teamB.joinToString(" & ") { state.playersById[it]?.name ?: "P" }
        if (aNames.isNotBlank() && bNames.isNotBlank()) "$aNames vs $bNames" else "Indoor Match"
    }

    val accent = parseHexColor(selectedSeries.trophy.accentHex)
    val inProgressMatch = state.matches.firstOrNull { it.status == MatchStatus.IN_PROGRESS }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active Match Resume Banner
        if (inProgressMatch != null) {
            item {
                Surface(
                    color = PitchEmerald.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, PitchEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onResumeMatch(inProgressMatch.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("MATCH IN PROGRESS", style = MaterialTheme.typography.labelSmall, color = PitchEmerald)
                            Text(inProgressMatch.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Button(
                            onClick = { onResumeMatch(inProgressMatch.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = ObsidianBg),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Resume")
                        }
                    }
                }
            }
        }

        // Step 1: Choose Series
        item {
            Text("1. CHOOSE SERIES", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                state.series.forEach { s ->
                    val sAccent = parseHexColor(s.trophy.accentHex)
                    val isSel = s.id == selectedSeries.id
                    Surface(
                        color = if (isSel) sAccent.copy(alpha = 0.18f) else StadiumSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) sAccent else HairlineBorder),
                        modifier = Modifier
                            .width(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedSeriesId = s.id }
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            TrophyArtwork(
                                variant = s.trophy.variant,
                                contentDescription = s.name,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, sAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = s.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isSel) sAccent else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            RuleBadge(
                                text = s.rules.oversLimit?.let { "$it Ov" } ?: "No Limit",
                                accent = sAccent
                            )
                        }
                    }
                }
            }
        }

        // Live Face-Off Banner!
        item {
            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(accent.copy(0.14f), ObsidianBg, PitchEmerald.copy(0.12f))))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = selectedSeries.name.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FaceOffSide(
                            label = "SIDE A",
                            ids = teamA,
                            playersById = state.playersById,
                            accent = ChampionshipGold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "VS",
                            fontFamily = BarlowCondensed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 32.sp,
                            color = accent
                        )
                        FaceOffSide(
                            label = "SIDE B",
                            ids = teamB,
                            playersById = state.playersById,
                            accent = PitchEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Step 2: Matchup Title & Player Pickers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("2. MATCHUP & PLAYERS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                FilterChip(
                    selected = false,
                    onClick = onAddPlayer,
                    label = { Text("+ Add Player", fontSize = 11.sp) }
                )
            }
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                label = { Text("Match Title (optional)") },
                placeholder = { Text(autoTitle) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text("Side A (${teamA.size} selected):", style = MaterialTheme.typography.labelLarge, color = ChampionshipGold)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.players.forEach { p ->
                    val picked = p.id in teamA
                    FilterChip(
                        selected = picked,
                        onClick = {
                            if (picked) {
                                teamA.remove(p.id)
                            } else {
                                teamB.remove(p.id)
                                teamA.add(p.id)
                            }
                        },
                        label = { Text(p.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChampionshipGold.copy(0.22f),
                            selectedLabelColor = ChampionshipGold
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Side B (${teamB.size} selected):", style = MaterialTheme.typography.labelLarge, color = PitchEmerald)
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.players.forEach { p ->
                    val picked = p.id in teamB
                    FilterChip(
                        selected = picked,
                        onClick = {
                            if (picked) {
                                teamB.remove(p.id)
                            } else {
                                teamA.remove(p.id)
                                teamB.add(p.id)
                            }
                        },
                        label = { Text(p.name) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PitchEmerald.copy(0.22f),
                            selectedLabelColor = PitchEmerald
                        )
                    )
                }
            }
        }

        // Step 3: Toss, Overs & House Rules
        item {
            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3. TOSS, OVERS & INDOOR RULES", style = MaterialTheme.typography.labelSmall, color = TextMuted)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Toss:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        FilterChip(selected = tossWinnerSide == "A", onClick = { tossWinnerSide = "A" }, label = { Text("Side A") })
                        FilterChip(selected = tossWinnerSide == "B", onClick = { tossWinnerSide = "B" }, label = { Text("Side B") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Bats 1st:", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        FilterChip(selected = battingFirstSide == "A", onClick = { battingFirstSide = "A" }, label = { Text("Side A") })
                        FilterChip(selected = battingFirstSide == "B", onClick = { battingFirstSide = "B" }, label = { Text("Side B") })
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("No Limit (Continuous Overs)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = noLimitOvers, onCheckedChange = { noLimitOvers = it })
                    }
                    if (!noLimitOvers) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf("2", "3", "4", "6", "8", "10").forEach { ov ->
                                FilterChip(
                                    selected = oversValue == ov,
                                    onClick = { oversValue = ov },
                                    label = { Text("$ov") }
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StrikeBehavior.entries.forEach { sb ->
                            FilterChip(
                                selected = strikeBehavior == sb,
                                onClick = { strikeBehavior = sb },
                                label = { Text(sb.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SapphireBlue.copy(0.22f),
                                    selectedLabelColor = SapphireBlue
                                )
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Wides Count as Legal Ball", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = widesCountAsBall, onCheckedChange = { widesCountAsBall = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Crick Baseballs: Leave Out = OUT", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Switch(checked = leaveOutRule, onCheckedChange = { leaveOutRule = it })
                    }
                }
            }
        }

        // Start Match Button + Active Rule Summary
        item {
            val valid = teamA.isNotEmpty() && teamB.isNotEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RuleBadge(if (noLimitOvers) "No Limit Overs" else "$oversValue Overs", accent = PitchEmerald)
                RuleBadge(strikeBehavior.label, accent = SapphireBlue)
                RuleBadge(if (widesCountAsBall) "Wide = Legal Ball" else "Wide = Re-bowl", accent = FloodlightAmber)
                if (leaveOutRule) {
                    RuleBadge("Leave = OUT", accent = EmberCrimson)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    onStartMatch(
                        selectedSeries,
                        customTitle.ifBlank { autoTitle },
                        teamA.toList(),
                        teamB.toList(),
                        tossWinnerSide,
                        battingFirstSide,
                        if (noLimitOvers) null else oversValue.toIntOrNull()?.coerceIn(1, 50) ?: 6,
                        strikeBehavior,
                        widesCountAsBall,
                        leaveOutRule
                    )
                },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = ObsidianBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_match_button")
            ) {
                Icon(Icons.Filled.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text("START LIVE MATCH", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun FaceOffSide(
    label: String,
    ids: List<String>,
    playersById: Map<String, com.example.model.Player>,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
            if (ids.isEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceElevated)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("?", color = TextMuted)
                }
            } else {
                ids.take(3).forEach { pid ->
                    PlayerAvatar(
                        player = playersById[pid],
                        size = 50.dp,
                        shape = RoundedCornerShape(14.dp),
                        borderColor = accent
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (ids.isEmpty()) "Select" else ids.joinToString(" & ") { playersById[it]?.name ?: "P" },
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
