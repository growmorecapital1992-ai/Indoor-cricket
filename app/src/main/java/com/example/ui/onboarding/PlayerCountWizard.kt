package com.example.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BattingHand
import com.example.model.BowlingStyle
import com.example.model.DefaultPresets
import com.example.model.Player
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.HairlineBorder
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

private data class DraftPlayer(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val nickname: String = "",
    val photoPath: String? = null,
    val avatarColorHex: String = "#F5C451",
    val bowlingStyle: BowlingStyle = BowlingStyle.FAST,
    val battingHand: BattingHand = BattingHand.RIGHTY
)

@Composable
fun PlayerCountWizard(
    canDismiss: Boolean,
    onCreatePlayers: (List<Player>) -> Unit,
    onLoadDemoSquad: () -> Unit,
    onDismiss: () -> Unit,
    compressUri: suspend (android.net.Uri) -> String?,
    compressFile: suspend (File) -> String?
) {
    if (canDismiss) {
        BackHandler(onBack = onDismiss)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) } // 0 = count, 1 = player details
    var selectedCount by remember { mutableIntStateOf(4) }
    val drafts = remember { mutableStateListOf<DraftPlayer>() }
    var activePhotoIndex by remember { mutableIntStateOf(-1) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && activePhotoIndex in drafts.indices) {
            val idx = activePhotoIndex
            scope.launch {
                val saved = compressUri(uri)
                if (saved != null && idx in drafts.indices) {
                    drafts[idx] = drafts[idx].copy(photoPath = saved)
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && activePhotoIndex in drafts.indices) {
            val idx = activePhotoIndex
            scope.launch {
                val saved = compressFile(file)
                if (saved != null && idx in drafts.indices) {
                    drafts[idx] = drafts[idx].copy(photoPath = saved)
                }
            }
        }
        pendingCameraFile = null
    }

    fun buildDraftSlots(count: Int) {
        val current = drafts.toList()
        drafts.clear()
        for (i in 0 until count) {
            val prev = current.getOrNull(i)
            drafts.add(
                prev ?: DraftPlayer(
                    avatarColorHex = DefaultPresets.avatarPalette[i % DefaultPresets.avatarPalette.size],
                    bowlingStyle = if (i % 2 == 0) BowlingStyle.FAST else BowlingStyle.SPIN
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(ObsidianBg, StadiumSurface.copy(alpha = 0.7f), ObsidianBg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (step == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (canDismiss) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close wizard", tint = TextSecondary)
                        }
                    }
                }

                // Trophy trio showcase
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-14).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrophyArtwork(
                        variant = com.example.model.TrophyVariant.BASEBALLS,
                        contentDescription = "Crick Baseballs trophy",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, EmberCrimson.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                    TrophyArtwork(
                        variant = com.example.model.TrophyVariant.LEGENDS,
                        contentDescription = "Legends of Legends trophy",
                        modifier = Modifier
                            .size(88.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(2.dp, ChampionshipGold.copy(alpha = 0.8f), RoundedCornerShape(20.dp))
                    )
                    TrophyArtwork(
                        variant = com.example.model.TrophyVariant.SINGLES,
                        contentDescription = "Singles Champion trophy",
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, PitchEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    text = "INDOOR CRICKET",
                    style = MaterialTheme.typography.displayLarge,
                    color = ChampionshipGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Scorecard, Player Cards & Series Builder",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(28.dp))

                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "HOW MANY PLAYERS ARE PLAYING?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Built for 2 to 7 offline indoor players — you can always add more later.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (2..7).forEach { count ->
                                val selected = selectedCount == count
                                Surface(
                                    color = if (selected) ChampionshipGold else SurfaceElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        1.5.dp,
                                        if (selected) ChampionshipGold else HairlineBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedCount = count }
                                        .testTag("wizard_count_$count")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = if (selected) ObsidianBg else TextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = {
                                buildDraftSlots(selectedCount)
                                step = 1
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampionshipGold,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wizard_continue_button")
                        ) {
                            Text(
                                text = "CREATE $selectedCount PLAYER CARDS",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onLoadDemoSquad,
                            border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("wizard_load_demo")
                        ) {
                            Icon(Icons.Filled.SportsCricket, null, tint = PitchEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Try Demo Squad (4 Players & 3 Series)", color = PitchEmerald)
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BUILD $selectedCount PLAYER CARDS",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ChampionshipGold
                        )
                        Text(
                            text = "Enter names, optional photos, and Fast/Spin bowling style",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    OutlinedButton(
                        onClick = { step = 0 },
                        modifier = Modifier.height(48.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Text("Back", color = TextSecondary)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(drafts, key = { _, d -> d.id }) { index, draft ->
                        val previewPlayer = Player(
                            id = draft.id,
                            name = draft.name.ifBlank { "P${index + 1}" },
                            photoPath = draft.photoPath,
                            avatarColorHex = draft.avatarColorHex,
                            primaryBowling = draft.bowlingStyle,
                            battingHand = draft.battingHand
                        )
                        Surface(
                            color = StadiumSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, parseHexColor(draft.avatarColorHex).copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatar(player = previewPlayer, size = 56.dp, borderColor = parseHexColor(draft.avatarColorHex))
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "PLAYER ${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = parseHexColor(draft.avatarColorHex)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            IconButton(
                                                onClick = {
                                                    activePhotoIndex = index
                                                    photoPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Filled.AddAPhoto, "Pick photo", tint = PitchEmerald, modifier = Modifier.size(20.dp))
                                            }
                                            IconButton(
                                                onClick = {
                                                    activePhotoIndex = index
                                                    val (file, uri) = PhotoStorage.createTempCameraUri(context)
                                                    pendingCameraFile = file
                                                    cameraLauncher.launch(uri)
                                                }
                                            ) {
                                                Icon(Icons.Filled.CameraAlt, "Take photo", tint = SapphireBlue, modifier = Modifier.size(20.dp))
                                            }
                                        }
                                    }
                                    // Palette swatch dots
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        DefaultPresets.avatarPalette.take(4).forEach { hex ->
                                            val c = parseHexColor(hex)
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(
                                                        if (draft.avatarColorHex == hex) 2.dp else 0.dp,
                                                        TextPrimary,
                                                        CircleShape
                                                    )
                                                    .clickable { drafts[index] = draft.copy(avatarColorHex = hex) }
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = draft.name,
                                        onValueChange = { drafts[index] = draft.copy(name = it) },
                                        label = { Text("Name *") },
                                        placeholder = { Text("e.g. Pankaj") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = ChampionshipGold,
                                            unfocusedBorderColor = HairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .testTag("wizard_name_$index")
                                    )
                                    OutlinedTextField(
                                        value = draft.nickname,
                                        onValueChange = { drafts[index] = draft.copy(nickname = it) },
                                        label = { Text("Tag") },
                                        placeholder = { Text("Optional") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = ChampionshipGold,
                                            unfocusedBorderColor = HairlineBorder
                                        ),
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BowlingStyle.entries.forEach { bs ->
                                        FilterChip(
                                            selected = draft.bowlingStyle == bs,
                                            onClick = { drafts[index] = draft.copy(bowlingStyle = bs) },
                                            label = { Text("${bs.label} Bowl") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (bs == BowlingStyle.FAST) EmberCrimson.copy(0.24f) else SapphireBlue.copy(0.24f),
                                                selectedLabelColor = if (bs == BowlingStyle.FAST) EmberCrimson else SapphireBlue
                                            )
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    FilterChip(
                                        selected = draft.battingHand == BattingHand.RIGHTY,
                                        onClick = {
                                            drafts[index] = draft.copy(
                                                battingHand = if (draft.battingHand == BattingHand.RIGHTY) BattingHand.LEFTY else BattingHand.RIGHTY
                                            )
                                        },
                                        label = { Text(draft.battingHand.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ChampionshipGold.copy(0.18f),
                                            selectedLabelColor = ChampionshipGold
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(color = ObsidianBg, shadowElevation = 8.dp) {
                    Button(
                        onClick = {
                            val built = drafts.mapIndexed { idx, d ->
                                Player(
                                    id = d.id,
                                    name = d.name.trim().ifBlank { "Player ${idx + 1}" },
                                    nickname = d.nickname.trim(),
                                    photoPath = d.photoPath,
                                    avatarColorHex = d.avatarColorHex,
                                    primaryBowling = d.bowlingStyle,
                                    battingHand = d.battingHand
                                )
                            }
                            onCreatePlayers(built)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PitchEmerald,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .height(54.dp)
                            .testTag("wizard_finish_button")
                    ) {
                        Text(
                            text = "GENERATE ALL $selectedCount PLAYER CARDS",
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
