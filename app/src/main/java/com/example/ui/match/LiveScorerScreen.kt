package com.example.ui.match

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.StatsEngine
import com.example.model.BowlingStyle
import com.example.model.DeliveryEvent
import com.example.model.DismissalType
import com.example.model.ExtrasType
import com.example.model.Player
import com.example.model.StrikeBehavior
import com.example.model.WicketInfo
import com.example.ui.IndoorCricketUiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.TrophyArtwork
import com.example.ui.components.parseHexColor
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.FloodlightAmber
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.ScoreHeroStyle
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun LiveScorerScreen(
    state: IndoorCricketUiState,
    onGoToSetup: () -> Unit,
    onRecordBall: (Int, ExtrasType?, Int?, Boolean?, WicketInfo?) -> Unit,
    onUpdateDelivery: (DeliveryEvent) -> Unit,
    onUndo: () -> Unit,
    onSetBowlingStyle: (BowlingStyle) -> Unit,
    onSetWidePending: (Boolean) -> Unit,
    onSetBallCounted: (Boolean) -> Unit,
    onSwapStrike: () -> Unit,
    onChangeBatter: (String) -> Unit,
    onChangeBowler: (String) -> Unit,
    onStartSecondInnings: () -> Unit,
    onFinishMatch: () -> Unit
) {
    val match = state.activeMatch
    if (match == null) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            EmptyStatePanel(
                icon = Icons.Filled.SportsCricket,
                title = "No Live Match",
                message = "Pick a series, select your indoor squad, and start scoring every ball with Fast/Spin tracking.",
                actionLabel = "Go to Match Setup",
                onAction = onGoToSetup
            )
        }
        return
    }

    val series = state.seriesById[match.seriesId]
    val accent = parseHexColor(series?.trophy?.accentHex ?: "#F5C451")
    val matchDeliveries = state.deliveriesByMatch[match.id].orEmpty().sortedBy { it.sequenceNumber }
    val inn0 = remember(matchDeliveries) { StatsEngine.summarizeInnings(matchDeliveries, 0) }
    val curInn = remember(matchDeliveries, match.currentInningsIndex) {
        StatsEngine.summarizeInnings(matchDeliveries, match.currentInningsIndex)
    }
    val batterLines = remember(matchDeliveries, match.currentInningsIndex) {
        StatsEngine.batterLinesForInnings(matchDeliveries, match.currentInningsIndex).associateBy { it.playerId }
    }
    val bowlerLines = remember(matchDeliveries, match.currentInningsIndex) {
        StatsEngine.bowlerLinesForInnings(matchDeliveries, match.currentInningsIndex).associateBy { it.playerId }
    }

    val isSolo = match.rulesSnapshot.defaultStrikeBehavior == StrikeBehavior.SOLO_BATTER
    val striker = state.playersById[match.currentStrikerId]
    val nonStriker = if (!isSolo) state.playersById[match.currentNonStrikerId] else null
    val bowler = state.playersById[match.currentBowlerId]
    val strikerLine = striker?.let { batterLines[it.id] }
    val nonStrikerLine = nonStriker?.let { batterLines[it.id] }
    val bowlerLine = bowler?.let { bowlerLines[it.id] }

    val target = if (match.currentInningsIndex == 1) inn0.runs + 1 else null
    val needRuns = target?.let { (it - curInn.runs).coerceAtLeast(0) }
    val maxBalls = match.rulesSnapshot.oversLimit?.times(6)
    val ballsLeft = maxBalls?.let { (it - curInn.legalBalls).coerceAtLeast(0) }

    val proximity = strikerLine?.let {
        StatsEngine.nextMilestoneProximity(it.runs, match.rulesSnapshot.milestones)
    }

    // Current over balls (show up to last 10 deliveries in current over)
    val currentOverNumber = curInn.legalBalls / 6
    val currentOverBalls = curInn.deliveries.filter {
        it.overNumber == currentOverNumber || (curInn.legalBalls % 6 == 0 && it.overNumber == currentOverNumber - 1 && curInn.deliveries.lastOrNull()?.overNumber == currentOverNumber - 1)
    }

    var showWicketSheet by remember { mutableStateOf(false) }
    var showEndConfirm by remember { mutableStateOf(false) }
    var editingDelivery by remember { mutableStateOf<DeliveryEvent?>(null) }
    var pickingBatter by remember { mutableStateOf(false) }
    var pickingBowler by remember { mutableStateOf(false) }
    val oversReached = maxBalls != null && curInn.legalBalls >= maxBalls

    val batTeamPlayers = match.battingTeamFor(match.currentInningsIndex).mapNotNull { state.playersById[it] }
    val bowlTeamPlayers = match.bowlingTeamFor(match.currentInningsIndex).mapNotNull { state.playersById[it] }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Broadcast Scorebug
        item {
            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(accent.copy(0.14f), StadiumSurface, ObsidianBg)))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TrophyArtwork(
                            variant = series?.trophy?.variant ?: com.example.model.TrophyVariant.LEGENDS,
                            contentDescription = "Series trophy",
                            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${series?.code ?: "IND"} • ${if (match.currentInningsIndex == 0) "1ST INNINGS" else "2ND INNINGS"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = match.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (match.currentInningsIndex == 0) {
                            OutlinedButton(
                                onClick = { showEndConfirm = true },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                border = BorderStroke(1.dp, ChampionshipGold.copy(0.6f)),
                                modifier = Modifier.height(48.dp).padding(vertical = 4.dp)
                            ) {
                                Text("End Inn", fontSize = 11.sp, color = ChampionshipGold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showEndConfirm = true },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                border = BorderStroke(1.dp, PitchEmerald.copy(0.6f)),
                                modifier = Modifier.height(48.dp).padding(vertical = 4.dp)
                            ) {
                                Icon(Icons.Filled.Flag, null, modifier = Modifier.size(14.dp), tint = PitchEmerald)
                                Spacer(Modifier.width(4.dp))
                                Text("Finish", fontSize = 11.sp, color = PitchEmerald)
                            }
                        }
                    }

                    // Main Score Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "${curInn.runs}/${curInn.wickets}",
                                style = ScoreHeroStyle,
                                color = TextPrimary,
                                modifier = Modifier.testTag("live_score_text")
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.padding(bottom = 5.dp)) {
                                Text(
                                    text = "${curInn.oversText}${if (match.rulesSnapshot.oversLimit == null) " (No Limit)" else "/${match.rulesSnapshot.oversLimit} ov"}",
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = accent
                                )
                                Text(
                                    text = "CRR ${curInn.runRateText}  •  Ext ${curInn.extrasTotal}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        if (target != null && needRuns != null) {
                            Surface(
                                color = PitchEmerald.copy(0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, PitchEmerald.copy(0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text("NEED $needRuns", fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PitchEmerald)
                                    Text(
                                        text = if (ballsLeft != null) "$ballsLeft balls left" else "Target $target",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Milestone Proximity Ticker
                    AnimatedVisibility(visible = proximity != null && striker != null) {
                        if (proximity != null && striker != null) {
                            Surface(
                                color = ChampionshipGold.copy(0.14f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "★ ${striker.name} needs ${proximity.second} run${if (proximity.second == 1) "" else "s"} for ${proximity.first.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampionshipGold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = HairlineBorder.copy(0.7f))

                    // Active Batter(s) & Bowler Photo Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActiveSlotCard(
                            role = if (isSolo) "SOLO *" else "STRIKER *",
                            player = striker,
                            stat = "${strikerLine?.runs ?: 0} (${strikerLine?.balls ?: 0})",
                            accent = ChampionshipGold,
                            onClick = { pickingBatter = true },
                            modifier = Modifier.weight(1f)
                        )
                        if (!isSolo) {
                            ActiveSlotCard(
                                role = "NON-STRIKER",
                                player = nonStriker,
                                stat = "${nonStrikerLine?.runs ?: 0} (${nonStrikerLine?.balls ?: 0})",
                                accent = TextSecondary,
                                onClick = onSwapStrike,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ActiveSlotCard(
                            role = "BOWLER (${match.selectedBowlingStyle.shortCode})",
                            player = bowler,
                            stat = "${bowlerLine?.wickets ?: 0}/${bowlerLine?.runsConceded ?: 0} (${bowlerLine?.oversText ?: "0.0"})",
                            accent = if (match.selectedBowlingStyle == BowlingStyle.FAST) EmberCrimson else SapphireBlue,
                            onClick = { pickingBowler = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Over Limit Reached Action Banner
        item {
            AnimatedVisibility(visible = oversReached) {
                Surface(
                    color = ChampionshipGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, ChampionshipGold),
                    modifier = Modifier.fillMaxWidth().animateContentSize()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OVERS COMPLETE (${curInn.oversText})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampionshipGold
                            )
                            Text(
                                text = if (match.currentInningsIndex == 0) "Ready to start the chase!" else "Ready to finalize result.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Button(
                            onClick = {
                                if (match.currentInningsIndex == 0) onStartSecondInnings() else onFinishMatch()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ChampionshipGold, contentColor = ObsidianBg),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (match.currentInningsIndex == 0) "Start 2nd" else "Finish")
                        }
                    }
                }
            }
        }

        // 2. Live Over Timeline Strip (tap any ball to edit!)
        item {
            Surface(
                color = StadiumSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "OV ${currentOverNumber + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (currentOverBalls.isEmpty()) {
                        Text("Ready for first delivery...", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    } else {
                        currentOverBalls.forEach { d ->
                            BallPill(delivery = d, onClick = { editingDelivery = d })
                        }
                    }
                }
            }
        }

        // 3. Bowling Discipline Toggle (FAST vs SPIN) + Indoor State Switches
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BowlingStyle.entries.forEach { style ->
                        val selected = match.selectedBowlingStyle == style
                        val sColor = if (style == BowlingStyle.FAST) EmberCrimson else SapphireBlue
                        Surface(
                            color = if (selected) sColor else StadiumSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, if (selected) sColor else HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetBowlingStyle(style) }
                                .testTag("bowl_style_${style.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${style.label.uppercase()} BOWLING",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ObsidianBg else sColor
                                )
                            }
                        }
                    }
                }

                // Decoupled Ball Counted + Wide Pending + Return/Swap + Undo
                Surface(
                    color = StadiumSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Count Ball",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (state.ballCountedToggle) PitchEmerald else FloodlightAmber
                            )
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = state.ballCountedToggle,
                                onCheckedChange = onSetBallCounted,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = PitchEmerald,
                                    uncheckedThumbColor = ObsidianBg,
                                    uncheckedTrackColor = FloodlightAmber
                                )
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!isSolo) {
                                OutlinedButton(
                                    onClick = onSwapStrike,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    border = BorderStroke(1.dp, ChampionshipGold.copy(0.45f)),
                                    modifier = Modifier.height(48.dp).testTag("swap_strike_button")
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, null, tint = ChampionshipGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Swap", color = ChampionshipGold, fontSize = 11.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = onUndo,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.height(48.dp).testTag("undo_ball_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Undo, null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Undo", color = TextPrimary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // 4. Primary Indoor Speed Pad: • DOT | 1 | 2 | WIDE
        item {
            val statusColor = when {
                state.widePending -> FloodlightAmber
                !state.ballCountedToggle -> FloodlightAmber
                match.selectedBowlingStyle == BowlingStyle.FAST -> EmberCrimson
                else -> SapphireBlue
            }
            val statusLabel = when {
                state.widePending -> "WIDE ARMED (+1 extra) • tap runs or WD to log"
                state.ballCountedToggle -> "NEXT BALL: ${match.selectedBowlingStyle.label.uppercase()} • COUNTS IN OVER"
                else -> "NEXT BALL: ${match.selectedBowlingStyle.label.uppercase()} • RE-BOWL (NOT COUNTED)"
            }
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScoreKeyButton(
                    main = "•",
                    sub = "DOT",
                    bg = SurfaceElevated,
                    fg = TextPrimary,
                    border = TextPrimary.copy(alpha = 0.55f),
                    onClick = { onRecordBall(0, null, null, null, null) },
                    modifier = Modifier.weight(1f).height(82.dp).testTag("score_dot")
                )
                ScoreKeyButton(
                    main = "1",
                    sub = if (isSolo) "SINGLE" else "RETURN",
                    bg = PitchEmerald.copy(0.18f),
                    fg = PitchEmerald,
                    border = PitchEmerald.copy(0.6f),
                    onClick = { onRecordBall(1, null, null, null, null) },
                    modifier = Modifier.weight(1f).height(82.dp).testTag("score_1")
                )
                ScoreKeyButton(
                    main = "2",
                    sub = "TWO",
                    bg = SapphireBlue.copy(0.20f),
                    fg = SapphireBlue,
                    border = SapphireBlue.copy(0.6f),
                    onClick = { onRecordBall(2, null, null, null, null) },
                    modifier = Modifier.weight(1f).height(82.dp).testTag("score_2")
                )
                ScoreKeyButton(
                    main = "WD",
                    sub = if (state.ballCountedToggle && state.widePending) "LEGAL" else "+1 WIDE",
                    bg = if (state.widePending) FloodlightAmber else FloodlightAmber.copy(0.20f),
                    fg = if (state.widePending) ObsidianBg else FloodlightAmber,
                    border = FloodlightAmber,
                    onClick = {
                        if (state.widePending) {
                            onRecordBall(0, ExtrasType.WIDE, 1, state.ballCountedToggle, null)
                        } else {
                            // One-tap instant wide respecting rule snapshot & toggle!
                            onRecordBall(0, ExtrasType.WIDE, 1, if (!state.ballCountedToggle) false else match.rulesSnapshot.widesCountAsBall, null)
                        }
                    },
                    modifier = Modifier.weight(1f).height(82.dp).testTag("score_wide")
                )
            }

            Spacer(Modifier.height(8.dp))
            // Secondary quick row (3, 4, 6, No Ball, Arm Wide)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallScoreKey("3", TextSecondary) { onRecordBall(3, null, null, null, null) }
                SmallScoreKey("4", PitchEmerald) { onRecordBall(4, null, null, null, null) }
                SmallScoreKey("6", ChampionshipGold) { onRecordBall(6, null, null, null, null) }
                SmallScoreKey("NB", FloodlightAmber) {
                    onRecordBall(0, ExtrasType.NO_BALL, 1, match.rulesSnapshot.noBallsCountAsBall, null)
                }
                SmallScoreKey(
                    label = if (state.widePending) "CANCEL" else "WD+R",
                    color = if (state.widePending) EmberCrimson else FloodlightAmber
                ) { onSetWidePending(!state.widePending) }
            }
        }

        // 5. Wicket Action Bar (with highlighted Leave Out in Crick Baseballs!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showWicketSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmberCrimson, contentColor = TextPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(58.dp)
                        .testTag("wicket_button")
                ) {
                    Icon(Icons.Filled.Warning, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("WICKET / OUT", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
                }

                if (match.rulesSnapshot.leaveWithoutContactIsOut) {
                    Button(
                        onClick = {
                            val dismissedId = match.currentStrikerId
                            onRecordBall(0, ExtrasType.NONE, 0, true, WicketInfo(dismissedId, DismissalType.LEAVE_OUT))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmberCrimson.copy(0.24f), contentColor = EmberCrimson),
                        border = BorderStroke(1.5.dp, EmberCrimson),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .testTag("quick_leave_out")
                    ) {
                        Text("LEAVE OUT", style = MaterialTheme.typography.labelLarge, fontSize = 13.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    // Wicket Type Sheet (All Indoor Dismissal Types requested!)
    if (showWicketSheet) {
        WicketBottomSheet(
            striker = striker,
            highlightLeaveOut = match.rulesSnapshot.leaveWithoutContactIsOut,
            batTeamPlayers = batTeamPlayers,
            onDismiss = { showWicketSheet = false },
            onConfirm = { type, nextBatterId ->
                showWicketSheet = false
                val dismissedId = match.currentStrikerId
                onRecordBall(0, ExtrasType.NONE, 0, true, WicketInfo(dismissedId, type))
                if (nextBatterId != null && nextBatterId != dismissedId) {
                    onChangeBatter(nextBatterId)
                }
            }
        )
    }

    // Inline Ball Editor Sheet
    editingDelivery?.let { d ->
        EditDeliverySheet(
            delivery = d,
            onDismiss = { editingDelivery = null },
            onSave = { updated ->
                onUpdateDelivery(updated)
                editingDelivery = null
            }
        )
    }

    // Change Batter Sheet
    if (pickingBatter) {
        PickPlayerSheet(
            title = "SELECT ACTIVE BATTER",
            players = batTeamPlayers,
            selectedId = match.currentStrikerId,
            onSelect = { onChangeBatter(it); pickingBatter = false },
            onDismiss = { pickingBatter = false }
        )
    }

    // Change Bowler Sheet
    if (pickingBowler) {
        PickPlayerSheet(
            title = "SELECT ACTIVE BOWLER",
            players = bowlTeamPlayers,
            selectedId = match.currentBowlerId,
            onSelect = { onChangeBowler(it); pickingBowler = false },
            onDismiss = { pickingBowler = false }
        )
    }

    // End Innings / Finish Match Confirmation Dialog
    if (showEndConfirm) {
        val isFirst = match.currentInningsIndex == 0
        AlertDialog(
            onDismissRequest = { showEndConfirm = false },
            containerColor = StadiumSurface,
            title = {
                Text(
                    text = if (isFirst) "End 1st Innings?" else "Finish Match?",
                    color = if (isFirst) ChampionshipGold else PitchEmerald
                )
            },
            text = {
                Text(
                    text = if (isFirst) {
                        "Target will be set to ${curInn.runs + 1} runs and teams will switch sides."
                    } else {
                        "This saves the final scorecard to Series & Career leaderboards immediately."
                    },
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndConfirm = false
                        if (isFirst) onStartSecondInnings() else onFinishMatch()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isFirst) ChampionshipGold else PitchEmerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text(if (isFirst) "Start 2nd Innings" else "Finish Match")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndConfirm = false }) { Text("Keep Scoring") }
            }
        )
    }
}

@Composable
private fun ActiveSlotCard(
    role: String,
    player: Player?,
    stat: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBg.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(role, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatar(player, size = 28.dp, borderColor = accent, borderWidth = 1.dp)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = player?.name ?: "Pick",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(stat, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun ScoreKeyButton(
    main: String,
    sub: String,
    bg: Color,
    fg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessHigh),
        label = "key_bounce"
    )

    Surface(
        color = bg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, border),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = main,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = fg
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.9f),
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SmallScoreKey(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        color = StadiumSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = color)
        }
    }
}

@Composable
private fun BallPill(delivery: DeliveryEvent, onClick: () -> Unit) {
    val (text, bg, fg) = when {
        delivery.wicket != null -> Triple(delivery.wicket.type.shortLabel, EmberCrimson, TextPrimary)
        delivery.extrasType == ExtrasType.WIDE -> Triple("Wd", FloodlightAmber, ObsidianBg)
        delivery.extrasType == ExtrasType.NO_BALL -> Triple("Nb", FloodlightAmber, ObsidianBg)
        delivery.runsOffBat == 0 -> Triple("•", SurfaceElevated, TextPrimary)
        delivery.runsOffBat >= 4 -> Triple("${delivery.runsOffBat}", PitchEmerald, ObsidianBg)
        else -> Triple("${delivery.runsOffBat}", SapphireBlue.copy(0.28f), SapphireBlue)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(text, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = fg)
        }
        Text(
            text = delivery.bowlingStyle.shortCode,
            style = MaterialTheme.typography.labelSmall,
            color = if (delivery.bowlingStyle == BowlingStyle.FAST) EmberCrimson else SapphireBlue,
            fontSize = 9.sp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WicketBottomSheet(
    striker: Player?,
    highlightLeaveOut: Boolean,
    batTeamPlayers: List<Player>,
    onDismiss: () -> Unit,
    onConfirm: (DismissalType, String?) -> Unit
) {
    var selectedType by remember {
        mutableStateOf(if (highlightLeaveOut) DismissalType.LEAVE_OUT else DismissalType.CAUGHT)
    }
    var nextBatterId by remember {
        mutableStateOf(batTeamPlayers.firstOrNull { it.id != striker?.id }?.id)
    }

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "WICKET — ${striker?.name?.uppercase() ?: "BATTER"}",
                style = MaterialTheme.typography.headlineMedium,
                color = EmberCrimson
            )
            Text("Choose exact indoor dismissal type:", style = MaterialTheme.typography.bodySmall, color = TextMuted)

            val types = listOf(
                DismissalType.CAUGHT,
                DismissalType.RUN_OUT,
                DismissalType.EDGED_OUT,
                DismissalType.OUT_OF_PLAY,
                DismissalType.LEAVE_OUT,
                DismissalType.BOWLED,
                DismissalType.LBW,
                DismissalType.RETIRED
            )
            types.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { t ->
                        val isSel = selectedType == t
                        val special = highlightLeaveOut && t == DismissalType.LEAVE_OUT
                        Surface(
                            color = when {
                                isSel -> EmberCrimson
                                special -> EmberCrimson.copy(0.18f)
                                else -> SurfaceElevated
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isSel || special) EmberCrimson else HairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedType = t }
                                .testTag("dismissal_${t.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(t.label, style = MaterialTheme.typography.labelLarge, color = if (isSel) ObsidianBg else TextPrimary)
                                Text(t.subtitle, style = MaterialTheme.typography.labelSmall, color = if (isSel) ObsidianBg.copy(0.8f) else TextMuted, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (batTeamPlayers.size > 1) {
                Text("Next Batter:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    batTeamPlayers.forEach { p ->
                        FilterChip(
                            selected = nextBatterId == p.id,
                            onClick = { nextBatterId = p.id },
                            label = { Text(p.name) }
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirm(selectedType, nextBatterId) },
                colors = ButtonDefaults.buttonColors(containerColor = EmberCrimson, contentColor = TextPrimary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_wicket_button")
            ) {
                Icon(Icons.Filled.CheckCircle, null)
                Spacer(Modifier.width(8.dp))
                Text("CONFIRM ${selectedType.label.uppercase()}", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditDeliverySheet(
    delivery: DeliveryEvent,
    onDismiss: () -> Unit,
    onSave: (DeliveryEvent) -> Unit
) {
    var runs by remember { mutableIntStateOf(delivery.runsOffBat) }
    var style by remember { mutableStateOf(delivery.bowlingStyle) }
    var extras by remember { mutableStateOf(delivery.extrasType) }
    var legal by remember { mutableStateOf(delivery.countsAsLegalBall) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Edit, null, tint = ChampionshipGold)
                Spacer(Modifier.width(8.dp))
                Text("EDIT BALL ${delivery.overNumber}.${delivery.ballInOver}", style = MaterialTheme.typography.headlineMedium, color = ChampionshipGold)
            }
            Text("Bowling Style:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BowlingStyle.entries.forEach { bs ->
                    FilterChip(
                        selected = style == bs,
                        onClick = { style = bs },
                        label = { Text(bs.label) }
                    )
                }
            }
            Text("Runs Off Bat:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 1, 2, 3, 4, 6).forEach { r ->
                    FilterChip(
                        selected = runs == r,
                        onClick = { runs = r },
                        label = { Text(if (r == 0) "•" else "$r") }
                    )
                }
            }
            Text("Extras:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(ExtrasType.NONE, ExtrasType.WIDE, ExtrasType.NO_BALL).forEach { ex ->
                    FilterChip(
                        selected = extras == ex,
                        onClick = { extras = ex },
                        label = { Text(ex.label) }
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Counts as Legal Ball", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                Switch(checked = legal, onCheckedChange = { legal = it })
            }
            Button(
                onClick = {
                    val exRuns = when (extras) {
                        ExtrasType.WIDE, ExtrasType.NO_BALL -> 1
                        else -> 0
                    }
                    onSave(
                        delivery.copy(
                            runsOffBat = runs,
                            bowlingStyle = style,
                            extrasType = extras,
                            extrasRuns = exRuns,
                            countsAsLegalBall = legal
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = PitchEmerald, contentColor = ObsidianBg),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("SAVE DELIVERY EDIT", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickPlayerSheet(
    title: String,
    players: List<Player>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = StadiumSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = ChampionshipGold)
            players.forEach { p ->
                val sel = p.id == selectedId
                Surface(
                    color = if (sel) ChampionshipGold.copy(0.16f) else SurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (sel) ChampionshipGold else HairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(p.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerAvatar(p, size = 36.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(p.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text(p.primaryBowling.label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
        }
    }
}
