package com.example.ui.roster

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.OpenInFull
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AggregatedPlayerStats
import com.example.model.BowlingStyle
import com.example.model.Player
import com.example.model.TrophyVariant
import com.example.ui.components.BowlingStylePill
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.components.tierBorderBrush
import com.example.ui.components.tierColor
import com.example.ui.theme.BarlowCondensed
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
import java.util.Locale

@Composable
fun FlipPlayerCard(
    player: Player,
    stats: AggregatedPlayerStats,
    scopeLabel: String,
    highlightSplitLens: Boolean = false,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipped by remember(highlightSplitLens) { mutableStateOf(highlightSplitLens) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "card_flip"
    )
    val density = LocalDensity.current.density
    val activeTier = player.manualTierOverride ?: stats.autoTier
    val tColor = tierColor(activeTier)
    val borderBrush = tierBorderBrush(activeTier)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(252.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(22.dp))
            .border(2.dp, borderBrush, RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        StadiumSurface,
                        parseHexColor(player.avatarColorHex).copy(alpha = 0.14f),
                        ObsidianBg
                    )
                )
            )
            .clickable { flipped = !flipped }
            .testTag("player_card_${player.id}")
    ) {
        if (rotation <= 90f) {
            CardFront(
                player = player,
                stats = stats,
                tierName = activeTier.label,
                tierAccent = tColor,
                scopeLabel = scopeLabel,
                onFlip = { flipped = true },
                onInspect = onInspect
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f }
            ) {
                CardBack(
                    player = player,
                    stats = stats,
                    scopeLabel = scopeLabel,
                    onFlip = { flipped = false },
                    onInspect = onInspect
                )
            }
        }
    }
}

@Composable
private fun CardFront(
    player: Player,
    stats: AggregatedPlayerStats,
    tierName: String,
    tierAccent: Color,
    scopeLabel: String,
    onFlip: () -> Unit,
    onInspect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header strip: Tier + Scope + Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = tierAccent.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, tierAccent.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "${tierName.uppercase()} • ${scopeLabel.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tierAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onFlip) {
                Icon(Icons.Filled.Flip, contentDescription = "Flip card for Fast/Spin stats", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onInspect) {
                Icon(Icons.Filled.OpenInFull, contentDescription = "Inspect player dossier", tint = ChampionshipGold, modifier = Modifier.size(18.dp))
            }
        }

        // Portrait + Name + Badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatar(
                player = player,
                size = 76.dp,
                shape = RoundedCornerShape(18.dp),
                borderColor = tierAccent,
                borderWidth = 2.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name.uppercase(),
                    fontFamily = BarlowCondensed,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (player.nickname.isNotBlank()) {
                    Text(
                        text = "\"${player.nickname}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = tierAccent,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    BowlingStylePill(player.primaryBowling)
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Text(
                            text = "${player.battingHand.label.uppercase()} BAT",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            // Trophy patches
            if (stats.trophyPatches.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    stats.trophyPatches.take(2).forEach { patch ->
                        TrophyArtwork(
                            variant = patch.variant,
                            contentDescription = "Series leader ${patch.seriesCode}",
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(1.dp, parseHexColor(patch.accentHex), CircleShape)
                        )
                    }
                }
            }
        }

        // Headline Stats Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianBg.copy(alpha = 0.72f))
                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CardMiniStat("MAT", "${stats.batting.matches}", TextPrimary)
            CardMiniStat("RUNS", "${stats.batting.runs}", ChampionshipGold)
            CardMiniStat("HS", stats.batting.highestScoreText, PitchEmerald)
            CardMiniStat("WKT", "${stats.bowling.wickets}", EmberCrimson)
            CardMiniStat("WIN%", "${stats.winPct}%", SapphireBlue)
        }
    }
}

@Composable
private fun CardBack(
    player: Player,
    stats: AggregatedPlayerStats,
    scopeLabel: String,
    onFlip: () -> Unit,
    onInspect: () -> Unit
) {
    val fast = stats.bowling.byStyle[BowlingStyle.FAST]
    val spin = stats.bowling.byStyle[BowlingStyle.SPIN]
    val totalBalls = ((fast?.balls ?: 0) + (spin?.balls ?: 0)).coerceAtLeast(1)
    val fastShare = (fast?.balls ?: 0).toFloat() / totalBalls.toFloat()
    val spinShare = (spin?.balls ?: 0).toFloat() / totalBalls.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${player.name.uppercase()}  •  ${scopeLabel.uppercase()}",
                style = MaterialTheme.typography.titleSmall,
                color = ChampionshipGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onFlip) {
                Icon(Icons.Filled.Flip, contentDescription = "Flip to front", tint = TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onInspect) {
                Icon(Icons.Filled.OpenInFull, contentDescription = "Open dossier", tint = ChampionshipGold, modifier = Modifier.size(18.dp))
            }
        }

        // Fast vs Spin Bowling Split Meter
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianBg.copy(alpha = 0.78f))
                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "FAST VS SPIN BOWLING SPLIT",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(SurfaceElevated)
            ) {
                if ((fast?.balls ?: 0) > 0) {
                    Box(
                        modifier = Modifier
                            .weight(fastShare.coerceAtLeast(0.05f))
                            .fillMaxSize()
                            .background(EmberCrimson)
                    )
                }
                if ((spin?.balls ?: 0) > 0) {
                    Box(
                        modifier = Modifier
                            .weight(spinShare.coerceAtLeast(0.05f))
                            .fillMaxSize()
                            .background(SapphireBlue)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SplitLine("FAST", "${fast?.oversText ?: "0.0"} ov", "${fast?.wickets ?: 0}W", "Ec ${String.format(Locale.US, "%.1f", fast?.economy ?: 0.0)}", EmberCrimson)
                SplitLine("SPIN", "${spin?.oversText ?: "0.0"} ov", "${spin?.wickets ?: 0}W", "Ec ${String.format(Locale.US, "%.1f", spin?.economy ?: 0.0)}", SapphireBlue)
            }
        }

        // Batting detail strip + Milestones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceElevated.copy(alpha = 0.7f))
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            CardMiniStat("AVG", stats.batting.averageText, TextPrimary)
            CardMiniStat("SR", stats.batting.strikeRateText, PitchEmerald)
            CardMiniStat("1s", "${stats.batting.singles}", TextSecondary)
            CardMiniStat("2s", "${stats.batting.twos}", TextSecondary)
            CardMiniStat("MILEST.", "${stats.batting.totalMilestones}", ChampionshipGold)
        }
    }
}

@Composable
private fun CardMiniStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            fontSize = 9.sp
        )
    }
}

@Composable
private fun SplitLine(tag: String, overs: String, wkts: String, econ: String, color: Color) {
    Column {
        Text(text = "$tag  $wkts", style = MaterialTheme.typography.labelMedium, color = color)
        Text(text = "$overs • $econ", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
