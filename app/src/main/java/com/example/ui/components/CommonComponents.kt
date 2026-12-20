package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BowlingStyle
import com.example.model.CardTier
import com.example.model.Player
import com.example.model.TrophyVariant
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
import com.example.ui.theme.TierBronze
import com.example.ui.theme.TierGold
import com.example.ui.theme.TierLegendA
import com.example.ui.theme.TierLegendB
import com.example.ui.theme.TierSilver
import java.io.File

fun parseHexColor(hex: String, fallback: Color = ChampionshipGold): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun trophyDrawableFor(variant: TrophyVariant): Int = when (variant) {
    TrophyVariant.LEGENDS -> R.drawable.img_trophy_legends
    TrophyVariant.BASEBALLS -> R.drawable.img_trophy_baseballs
    TrophyVariant.SINGLES -> R.drawable.img_trophy_singles
    TrophyVariant.CUSTOM -> R.drawable.img_trophy_custom
}

fun tierColor(tier: CardTier): Color = when (tier) {
    CardTier.BRONZE -> TierBronze
    CardTier.SILVER -> TierSilver
    CardTier.GOLD -> TierGold
    CardTier.LEGEND -> TierLegendA
}

fun tierBorderBrush(tier: CardTier): Brush = when (tier) {
    CardTier.BRONZE -> Brush.linearGradient(listOf(TierBronze, Color(0xFF7D4B1E), TierBronze))
    CardTier.SILVER -> Brush.linearGradient(listOf(TierSilver, Color(0xFF6B7C93), Color(0xFFE7EEF6)))
    CardTier.GOLD -> Brush.linearGradient(listOf(TierGold, Color(0xFFC58A16), Color(0xFFFFE58F)))
    CardTier.LEGEND -> Brush.linearGradient(listOf(TierLegendA, PitchEmerald, TierLegendB, TierLegendA))
}

@Composable
fun TrophyArtwork(
    variant: TrophyVariant,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    Image(
        painter = painterResource(id = trophyDrawableFor(variant)),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}

@Composable
fun PlayerAvatar(
    player: Player?,
    size: Dp = 48.dp,
    shape: Shape = CircleShape,
    borderColor: Color? = null,
    borderWidth: Dp = 2.dp,
    modifier: Modifier = Modifier
) {
    val accent = player?.let { parseHexColor(it.avatarColorHex) } ?: ChampionshipGold
    val initials = player?.name
        ?.trim()
        ?.split(" ")
        ?.filter { it.isNotBlank() }
        ?.take(2)
        ?.joinToString("") { it.first().uppercase() }
        ?.ifBlank { "?" } ?: "?"
    val photoFile = remember(player?.photoPath) {
        player?.photoPath?.let { File(it) }?.takeIf { it.exists() }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.28f), SurfaceElevated)
                )
            )
            .then(
                if (borderColor != null) Modifier.border(borderWidth, borderColor, shape)
                else Modifier.border(1.dp, accent.copy(alpha = 0.45f), shape)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (photoFile != null) {
            AsyncImage(
                model = photoFile,
                contentDescription = player?.name ?: "Player photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = initials,
                fontFamily = BarlowCondensed,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StadiumTopBar(
    title: String,
    subtitle: String? = null,
    isMuted: Boolean,
    onAddPlayer: () -> Unit,
    onAddSeries: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenWizard: () -> Unit,
    onLoadDemo: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onResetAll: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = ObsidianBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChampionshipGold.copy(alpha = 0.16f))
                        .border(1.dp, ChampionshipGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.SportsCricket,
                        contentDescription = null,
                        tint = ChampionshipGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Persistent Corner Action: + Player
                FilledTonalButton(
                    onClick = onAddPlayer,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = PitchEmerald.copy(alpha = 0.16f),
                        contentColor = PitchEmerald
                    ),
                    border = BorderStroke(1.dp, PitchEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(vertical = 6.dp)
                        .testTag("topbar_add_player")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add player", modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Player", style = MaterialTheme.typography.labelLarge, fontSize = 11.sp)
                }
                Spacer(Modifier.width(6.dp))
                // Persistent Corner Action: + Series
                IconButton(
                    onClick = onAddSeries,
                    modifier = Modifier.testTag("topbar_add_series")
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = "New Series",
                        tint = ChampionshipGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
                // Mute toggle
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("topbar_mute_toggle")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute sound cues" else "Mute sound cues",
                        tint = if (isMuted) TextMuted else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                // Backup / Demo / Reset overflow
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("topbar_menu")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options",
                            tint = TextSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = StadiumSurface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add Squad Wizard (2–7)") },
                            leadingIcon = { Icon(Icons.Filled.GroupAdd, null, tint = PitchEmerald) },
                            onClick = { menuExpanded = false; onOpenWizard() }
                        )
                        DropdownMenuItem(
                            text = { Text("New Series") },
                            leadingIcon = { Icon(Icons.Filled.Add, null, tint = ChampionshipGold) },
                            onClick = { menuExpanded = false; onAddSeries() }
                        )
                        DropdownMenuItem(
                            text = { Text("Load Demo Squad & Matches") },
                            leadingIcon = { Icon(Icons.Filled.SportsCricket, null, tint = SapphireBlue) },
                            onClick = { menuExpanded = false; onLoadDemo() }
                        )
                        HorizontalDivider(color = HairlineBorder)
                        DropdownMenuItem(
                            text = { Text("Export JSON Backup") },
                            leadingIcon = { Icon(Icons.Filled.Upload, null, tint = TextSecondary) },
                            onClick = { menuExpanded = false; onExportJson() }
                        )
                        DropdownMenuItem(
                            text = { Text("Import JSON Backup") },
                            leadingIcon = { Icon(Icons.Filled.Download, null, tint = TextSecondary) },
                            onClick = { menuExpanded = false; onImportJson() }
                        )
                        HorizontalDivider(color = HairlineBorder)
                        DropdownMenuItem(
                            text = { Text("Reset All Data", color = EmberCrimson) },
                            leadingIcon = { Icon(Icons.Filled.RestartAlt, null, tint = EmberCrimson) },
                            onClick = { menuExpanded = false; onResetAll() }
                        )
                    }
                }
            }
            HorizontalDivider(color = HairlineBorder.copy(alpha = 0.7f))
        }
    }
}

@Composable
fun BowlingStylePill(style: BowlingStyle, modifier: Modifier = Modifier) {
    val color = if (style == BowlingStyle.FAST) EmberCrimson else SapphireBlue
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = style.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun RuleBadge(text: String, accent: Color = FloodlightAmber, modifier: Modifier = Modifier) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = StadiumSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ChampionshipGold.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = ChampionshipGold, modifier = Modifier.size(28.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = onAction,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = ChampionshipGold,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
