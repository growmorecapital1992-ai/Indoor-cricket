package com.example.ui.roster

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.StatsEngine
import com.example.model.AggregatedPlayerStats
import com.example.model.BattingHand
import com.example.model.BowlingStyle
import com.example.model.CardTier
import com.example.model.DefaultPresets
import com.example.model.Player
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.parseHexColor
import com.example.ui.components.tierColor
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PhotoStorage
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class CardSort(val label: String) {
    RUNS("Most Runs"),
    WICKETS("Wickets"),
    SR("Strike Rate"),
    MATCHES("Matches"),
    WINS("Win %")
}

@Composable
fun CardsHubScreen(
    state: IndoorCricketUiState,
    onOpenWizard: () -> Unit,
    onLoadDemo: () -> Unit,
    onUpdatePhotoUri: (Player, Uri) -> Unit,
    onUpdatePhotoFile: (Player, File) -> Unit,
    onUpdateTier: (Player, CardTier?) -> Unit,
    onDeletePlayer: (String) -> Unit,
    onShareCard: (Player, AggregatedPlayerStats, String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedLens by remember { mutableStateOf("CAREER") } // CAREER, SPLIT, or seriesId
    var selectedSort by remember { mutableStateOf(CardSort.RUNS) }
    var inspectedPlayerId by remember { mutableStateOf<String?>(null) }

    val statsScope = if (selectedLens == "SPLIT") "CAREER" else selectedLens
    val scopeStats = remember(state.players, state.matches, state.deliveries, statsScope) {
        state.statsForScope(statsScope)
    }
    val scopeLabel = when (selectedLens) {
        "CAREER" -> "Full Career"
        "SPLIT" -> "Fast vs Spin"
        else -> state.seriesById[selectedLens]?.name ?: "Series"
    }

    val filteredPlayers = remember(state.players, scopeStats, search, selectedSort) {
        state.players
            .filter {
                search.isBlank() ||
                    it.name.contains(search, ignoreCase = true) ||
                    it.nickname.contains(search, ignoreCase = true)
            }
            .sortedByDescending { p ->
                val s = scopeStats[p.id]
                when (selectedSort) {
                    CardSort.RUNS -> (s?.batting?.runs ?: 0).toDouble()
                    CardSort.WICKETS -> (s?.bowling?.wickets ?: 0).toDouble()
                    CardSort.SR -> s?.batting?.strikeRate ?: 0.0
                    CardSort.MATCHES -> (s?.batting?.matches ?: 0).toDouble()
                    CardSort.WINS -> (s?.winPct ?: 0).toDouble()
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (state.players.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyStatePanel(
                    icon = Icons.Filled.GroupAdd,
                    title = "No Player Cards Yet",
                    message = "Add 2 to 7 offline players to generate flip-able broadcast trading cards with Fast/Spin bowling splits.",
                    actionLabel = "Launch Squad Wizard",
                    onAction = onOpenWizard
                )
            }
            return@Column
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search players or nicknames...") },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChampionshipGold,
                        unfocusedBorderColor = HairlineBorder,
                        focusedContainerColor = StadiumSurface,
                        unfocusedContainerColor = StadiumSurface
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("cards_search_input")
                )
            }

            // Lens Switcher
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LensChip("Full Career", selectedLens == "CAREER", ChampionshipGold) { selectedLens = "CAREER" }
                    LensChip("Fast vs Spin", selectedLens == "SPLIT", SapphireBlue) { selectedLens = "SPLIT" }
                    state.series.forEach { s ->
                        LensChip(s.code, selectedLens == s.id, parseHexColor(s.trophy.accentHex)) {
                            selectedLens = s.id
                        }
                    }
                }
            }

            // Sort chips + helper
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SORT:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    CardSort.entries.forEach { sort ->
                        FilterChip(
                            selected = selectedSort == sort,
                            onClick = { selectedSort = sort },
                            label = { Text(sort.label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SurfaceElevated,
                                selectedLabelColor = ChampionshipGold
                            )
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Tap any card to flip between front profile & Fast/Spin breakdown • ${filteredPlayers.size} players",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            items(filteredPlayers, key = { it.id }) { player ->
                val stats = scopeStats[player.id] ?: AggregatedPlayerStats(player.id, statsScope)
                FlipPlayerCard(
                    player = player,
                    stats = stats,
                    scopeLabel = scopeLabel,
                    highlightSplitLens = selectedLens == "SPLIT",
                    onInspect = { inspectedPlayerId = player.id }
                )
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val inspectedPlayer = inspectedPlayerId?.let { state.playersById[it] }
    if (inspectedPlayer != null) {
        val stats = scopeStats[inspectedPlayer.id] ?: AggregatedPlayerStats(inspectedPlayer.id, statsScope)
        PlayerDossierSheet(
            player = inspectedPlayer,
            stats = stats,
            scopeLabel = scopeLabel,
            state = state,
            onDismiss = { inspectedPlayerId = null },
            onUpdatePhotoUri = { uri -> onUpdatePhotoUri(inspectedPlayer, uri) },
            onUpdatePhotoFile = { file -> onUpdatePhotoFile(inspectedPlayer, file) },
            onUpdateTier = { tier -> onUpdateTier(inspectedPlayer, tier) },
            onDelete = {
                onDeletePlayer(inspectedPlayer.id)
                inspectedPlayerId = null
            },
            onShare = { onShareCard(inspectedPlayer, stats, scopeLabel) }
        )
    }
}

@Composable
private fun LensChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.2f) else StadiumSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) accent else HairlineBorder),
        modifier = Modifier
            .height(48.dp)
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlayerSheet(
    onDismiss: () -> Unit,
    onSave: (Player) -> Unit,
    compressUri: suspend (Uri) -> String?,
    compressFile: suspend (File) -> String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }
    var bowlingStyle by remember { mutableStateOf(BowlingStyle.FAST) }
    var battingHand by remember { mutableStateOf(BattingHand.RIGHTY) }
    var avatarColor by remember { mutableStateOf(DefaultPresets.avatarPalette.first()) }
    var photoPath by remember { mutableStateOf<String?>(null) }
    var pendingCamFile by remember { mutableStateOf<File?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch { photoPath = compressUri(uri) }
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCamFile
        if (ok && file != null) {
            scope.launch { photoPath = compressFile(file) }
        }
        pendingCamFile = null
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("ADD OFFLINE PLAYER", style = MaterialTheme.typography.headlineMedium, color = ChampionshipGold)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayerAvatar(
                    player = Player(
                        name = name.ifBlank { "P" },
                        photoPath = photoPath,
                        avatarColorHex = avatarColor
                    ),
                    size = 68.dp,
                    borderColor = parseHexColor(avatarColor)
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Filled.AddAPhoto, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery")
                        }
                        OutlinedButton(onClick = {
                            val (file, uri) = PhotoStorage.createTempCameraUri(context)
                            pendingCamFile = file
                            camera.launch(uri)
                        }) {
                            Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Camera")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultPresets.avatarPalette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(if (avatarColor == hex) 2.dp else 0.dp, TextPrimary, CircleShape)
                                    .clickable { avatarColor = hex }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Player Name *") },
                placeholder = { Text("e.g. Siddharth") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("add_player_name_input")
            )
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Nickname (Optional)") },
                placeholder = { Text("e.g. The Wall") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Bowl:", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                BowlingStyle.entries.forEach { style ->
                    FilterChip(
                        selected = bowlingStyle == style,
                        onClick = { bowlingStyle = style },
                        label = { Text(style.label) }
                    )
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = true,
                    onClick = {
                        battingHand = if (battingHand == BattingHand.RIGHTY) BattingHand.LEFTY else BattingHand.RIGHTY
                    },
                    label = { Text(battingHand.label) }
                )
            }

            Button(
                onClick = {
                    val clean = name.trim()
                    if (clean.isNotEmpty()) {
                        onSave(
                            Player(
                                name = clean,
                                nickname = nickname.trim(),
                                photoPath = photoPath,
                                avatarColorHex = avatarColor,
                                primaryBowling = bowlingStyle,
                                battingHand = battingHand
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("add_player_save_button")
            ) {
                Text("CREATE PLAYER CARD", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerDossierSheet(
    player: Player,
    stats: AggregatedPlayerStats,
    scopeLabel: String,
    state: IndoorCricketUiState,
    onDismiss: () -> Unit,
    onUpdatePhotoUri: (Uri) -> Unit,
    onUpdatePhotoFile: (File) -> Unit,
    onUpdateTier: (CardTier?) -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    var pendingCamFile by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onUpdatePhotoUri(uri)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCamFile
        if (ok && file != null) onUpdatePhotoFile(file)
        pendingCamFile = null
    }
    val history = remember(state.matches, state.deliveries, player.id) {
        StatsEngine.computePlayerMatchHistory(player.id, state.matches, state.deliveriesByMatch)
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(player, size = 64.dp, borderColor = parseHexColor(player.avatarColorHex))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(player.name.uppercase(), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("${scopeLabel} • ${player.primaryBowling.label} • ${player.battingHand.label}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, "Share card PNG", tint = ChampionshipGold)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.DeleteOutline, "Delete player", tint = EmberCrimson)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AddAPhoto, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Change Photo")
                }
                OutlinedButton(onClick = {
                    val (file, uri) = PhotoStorage.createTempCameraUri(context)
                    pendingCamFile = file
                    camera.launch(uri)
                }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CameraAlt, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            // Manual Tier Override
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CARD FRAME TIER (AUTO: ${stats.autoTier.label.uppercase()})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = player.manualTierOverride == null,
                        onClick = { onUpdateTier(null) },
                        label = { Text("Auto") }
                    )
                    CardTier.entries.forEach { t ->
                        FilterChip(
                            selected = player.manualTierOverride == t,
                            onClick = { onUpdateTier(t) },
                            label = { Text(t.label.substringAfter(" ")) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = tierColor(t).copy(0.22f),
                                selectedLabelColor = tierColor(t)
                            )
                        )
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)
            Text("RECENT MATCHES (${history.size})", style = MaterialTheme.typography.titleSmall, color = ChampionshipGold)

            if (history.isEmpty()) {
                Text("No completed matches recorded for ${player.name} yet.", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            } else {
                history.take(10).forEach { perf ->
                    val sName = state.seriesById[perf.seriesId]?.code ?: "SR"
                    val resColor = when (perf.resultLabel) {
                        "WIN" -> PitchEmerald
                        "LOSS" -> EmberCrimson
                        else -> ChampionshipGold
                    }
                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(perf.matchTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text("$sName • ${dateFmt.format(Date(perf.dateMillis))}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "${perf.runsScored}${if (perf.wasOut) "" else "*"} (${perf.ballsFaced})  •  ${perf.wicketsTaken}/${perf.runsConceded}",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(perf.resultLabel, style = MaterialTheme.typography.labelSmall, color = resColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
