package com.example.ui.series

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DefaultPresets
import com.example.model.MatchStatus
import com.example.model.MilestoneConfig
import com.example.model.SeriesDefinition
import com.example.model.StrikeBehavior
import com.example.model.TrophyVariant
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.RuleBadge
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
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
fun SeriesHubScreen(
    state: IndoorCricketUiState,
    onCreateSeriesClick: () -> Unit,
    onTogglePlayerInSeries: (SeriesDefinition, String) -> Unit,
    onDeleteSeries: (String) -> Unit,
    onPlaySeries: (SeriesDefinition) -> Unit
) {
    var rosterSeriesId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("SERIES & TROPHIES", style = MaterialTheme.typography.headlineLarge, color = ChampionshipGold)
                    Text(
                        "3 flagship formats included + build unlimited custom series",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Button(
                    onClick = onCreateSeriesClick,
                    colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = ObsidianBg),
                    modifier = Modifier.height(48.dp).testTag("series_create_button")
                ) {
                    Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Series", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        items(state.series, key = { it.id }) { series ->
            val accent = parseHexColor(series.trophy.accentHex)
            val matchCount = state.matches.count { it.seriesId == series.id && it.status == MatchStatus.COMPLETED }
            val leader = remember(state.players, state.matches, state.deliveries, series.id) {
                val scopeStats = state.statsForScope(series.id)
                state.players
                    .mapNotNull { p -> scopeStats[p.id]?.let { p to it } }
                    .filter { it.second.batting.matches > 0 }
                    .maxByOrNull { it.second.points * 1000 + it.second.batting.runs }
            }

            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(listOf(accent.copy(alpha = 0.14f), StadiumSurface, ObsidianBg))
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrophyArtwork(
                            variant = series.trophy.variant,
                            contentDescription = series.trophy.title,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = series.name.uppercase(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!series.isBuiltIn) {
                                    IconButton(onClick = { onDeleteSeries(series.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, "Delete series", tint = EmberCrimson, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Text(
                                text = series.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "${matchCount} matches • ${series.playerIds.size} players • ${series.trophy.title}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }

                    // Active Rule Pills
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RuleBadge(
                            series.rules.oversLimit?.let { "$it Overs" } ?: "No Limit Overs",
                            accent = PitchEmerald
                        )
                        RuleBadge(series.rules.defaultStrikeBehavior.label, accent = SapphireBlue)
                        if (series.rules.leaveWithoutContactIsOut) {
                            RuleBadge("Leave = OUT", accent = EmberCrimson)
                        }
                        if (series.rules.widesCountAsBall) {
                            RuleBadge("Wide = Legal Ball", accent = FloodlightAmber)
                        }
                        series.rules.milestones.forEach { m ->
                            RuleBadge("${m.shortLabel}: ${m.thresholdRuns}r", accent = ChampionshipGold)
                        }
                    }

                    if (leader != null) {
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.EmojiEvents, null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Leader: ${leader.first.name} (${leader.second.wins}W • ${leader.second.batting.runs}R • ${leader.second.bowling.wickets}W)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { rosterSeriesId = series.id },
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.People, null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text("Roster (${series.playerIds.size})", color = TextPrimary)
                        }
                        Button(
                            onClick = { onPlaySeries(series) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.SportsCricket, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Match", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val rosterSeries = rosterSeriesId?.let { state.seriesById[it] }
    if (rosterSeries != null) {
        SeriesRosterSheet(
            series = rosterSeries,
            state = state,
            onTogglePlayer = { pid -> onTogglePlayerInSeries(rosterSeries, pid) },
            onDismiss = { rosterSeriesId = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeriesRosterSheet(
    series: SeriesDefinition,
    state: IndoorCricketUiState,
    onTogglePlayer: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = StadiumSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("${series.name.uppercase()} ROSTER", style = MaterialTheme.typography.headlineMedium, color = ChampionshipGold)
            Text("Tap players to add or remove them from this series.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            if (state.players.isEmpty()) {
                Text("Add players first using the + Player button in the top bar.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            } else {
                state.players.forEach { p ->
                    val included = p.id in series.playerIds
                    Surface(
                        color = if (included) PitchEmerald.copy(0.14f) else SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (included) PitchEmerald else HairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTogglePlayer(p.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatar(p, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("${p.primaryBowling.label} • ${p.battingHand.label}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Text(
                                if (included) "IN" else "ADD",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (included) PitchEmerald else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateSeriesSheet(
    state: IndoorCricketUiState,
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        code: String,
        description: String,
        playerIds: List<String>,
        oversLimit: Int?,
        strikeBehavior: StrikeBehavior,
        widesCountAsBall: Boolean,
        leaveWithoutContactIsOut: Boolean,
        milestones: List<MilestoneConfig>,
        trophyVariant: TrophyVariant,
        trophyTitle: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var trophyVariant by remember { mutableStateOf(TrophyVariant.CUSTOM) }
    var trophyTitle by remember { mutableStateOf("") }
    var noLimitOvers by remember { mutableStateOf(false) }
    var oversText by remember { mutableStateOf("6") }
    var strikeBehavior by remember { mutableStateOf(StrikeBehavior.NO_ROTATION_INDOOR) }
    var widesCountAsBall by remember { mutableStateOf(false) }
    var leaveOutRule by remember { mutableStateOf(false) }
    var halfLabel by remember { mutableStateOf("3-Over Half-Ton") }
    var halfThreshold by remember { mutableStateOf("25") }
    var fullLabel by remember { mutableStateOf("6-Over Full Ton") }
    var fullThreshold by remember { mutableStateOf("50") }
    val selectedPlayers = remember { mutableStateListOf<String>().apply { addAll(state.players.map { it.id }) } }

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
            Text("CREATE NEW SERIES", style = MaterialTheme.typography.headlineLarge, color = ChampionshipGold)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Series Name *") },
                    placeholder = { Text("e.g. Friday Night Cup") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f).testTag("create_series_name")
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(4) },
                    label = { Text("Code") },
                    placeholder = { Text("FNC") },
                    singleLine = true,
                    modifier = Modifier.weight(0.6f)
                )
            }
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("House Rule Notes") },
                placeholder = { Text("e.g. One-bounce catch allowed...") },
                modifier = Modifier.fillMaxWidth()
            )

            // Trophy Studio Preset Picker (No cloud AI needed — instant offline studio art!)
            Text("TROPHY ARTWORK STUDIO", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TrophyVariant.entries.forEach { variant ->
                    val selected = trophyVariant == variant
                    val accent = parseHexColor(variant.accentHex)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(if (selected) 2.dp else 1.dp, if (selected) accent else HairlineBorder, RoundedCornerShape(14.dp))
                            .background(if (selected) accent.copy(0.16f) else ObsidianBg)
                            .clickable { trophyVariant = variant }
                            .padding(6.dp)
                    ) {
                        TrophyArtwork(
                            variant = variant,
                            contentDescription = variant.label,
                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(variant.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = if (selected) accent else TextSecondary)
                    }
                }
            }
            OutlinedTextField(
                value = trophyTitle,
                onValueChange = { trophyTitle = it },
                label = { Text("Trophy Name") },
                placeholder = { Text("e.g. Golden Garage Shield") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = HairlineBorder)
            Text("INDOOR RULES", style = MaterialTheme.typography.labelSmall, color = TextMuted)

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("No Limit / Continuous Overs", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = noLimitOvers, onCheckedChange = { noLimitOvers = it })
            }
            if (!noLimitOvers) {
                OutlinedTextField(
                    value = oversText,
                    onValueChange = { oversText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Overs Limit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                Text("Leave Without Contact = OUT", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = leaveOutRule, onCheckedChange = { leaveOutRule = it })
            }

            HorizontalDivider(color = HairlineBorder)
            Text("CUSTOM MILESTONES", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = halfLabel, onValueChange = { halfLabel = it }, label = { Text("Mini Milestone") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(value = halfThreshold, onValueChange = { halfThreshold = it.filter(Char::isDigit).take(3) }, label = { Text("Runs") }, singleLine = true, modifier = Modifier.weight(0.6f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullLabel, onValueChange = { fullLabel = it }, label = { Text("Full Milestone") }, singleLine = true, modifier = Modifier.weight(1.4f))
                OutlinedTextField(value = fullThreshold, onValueChange = { fullThreshold = it.filter(Char::isDigit).take(3) }, label = { Text("Runs") }, singleLine = true, modifier = Modifier.weight(0.6f))
            }

            if (state.players.isNotEmpty()) {
                Text("SELECT PLAYERS (${selectedPlayers.size})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.players.forEach { p ->
                        val picked = p.id in selectedPlayers
                        FilterChip(
                            selected = picked,
                            onClick = { if (picked) selectedPlayers.remove(p.id) else selectedPlayers.add(p.id) },
                            label = { Text(p.name) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val milestones = listOf(
                        MilestoneConfig(
                            id = "ms_custom_1_${name.hashCode()}",
                            label = halfLabel.ifBlank { "Mini-Fifty" },
                            shortLabel = halfLabel.take(8).ifBlank { "Mini" },
                            thresholdRuns = halfThreshold.toIntOrNull()?.coerceAtLeast(1) ?: 25,
                            overBasis = 3,
                            badgeColorHex = "#27D17F"
                        ),
                        MilestoneConfig(
                            id = "ms_custom_2_${name.hashCode()}",
                            label = fullLabel.ifBlank { "Full Ton" },
                            shortLabel = fullLabel.take(8).ifBlank { "Full" },
                            thresholdRuns = fullThreshold.toIntOrNull()?.coerceAtLeast(1) ?: 50,
                            overBasis = 6,
                            badgeColorHex = "#F5C451"
                        )
                    )
                    onCreate(
                        name.trim(),
                        code,
                        desc,
                        selectedPlayers.toList(),
                        if (noLimitOvers) null else oversText.toIntOrNull()?.coerceIn(1, 50) ?: 6,
                        strikeBehavior,
                        widesCountAsBall,
                        leaveOutRule,
                        milestones,
                        trophyVariant,
                        trophyTitle
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_series_submit")
            ) {
                Text("SAVE SERIES & TROPHY", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
