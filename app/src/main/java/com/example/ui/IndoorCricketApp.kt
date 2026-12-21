package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.MatchRecord
import com.example.ui.career.CareerLedgerScreen
import com.example.ui.components.StadiumTopBar
import com.example.ui.match.LiveScorerScreen
import com.example.ui.match.MatchSetupScreen
import com.example.ui.match.PostMatchSummarySheet
import com.example.ui.onboarding.PlayerCountWizard
import com.example.ui.roster.AddPlayerSheet
import com.example.ui.roster.CardsHubScreen
import com.example.ui.series.CreateSeriesSheet
import com.example.ui.series.SeriesHubScreen
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmberCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PitchEmerald
import com.example.ui.theme.StadiumSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun IndoorCricketApp(viewModel: CricketViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddPlayerSheet by remember { mutableStateOf(false) }
    var showCreateSeriesSheet by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var preselectedSeriesForSetup by remember { mutableStateOf<String?>(null) }
    var summaryMatch by remember { mutableStateOf<MatchRecord?>(null) }

    // JSON Backup Export & Import via Android Storage Access Framework
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                }.onSuccess {
                    viewModel.showMessage("Backup exported successfully.")
                }.onFailure {
                    viewModel.showMessage("Failed to save backup file.")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()?.let { json ->
                    viewModel.importBackupJson(json)
                } ?: viewModel.showMessage("Could not read selected file.")
            }
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    LaunchedEffect(state.milestoneBanner) {
        if (state.milestoneBanner != null) {
            delay(3600)
            viewModel.clearMilestoneBanner()
        }
    }

    LaunchedEffect(state.lastCompletedMatchId) {
        val id = state.lastCompletedMatchId ?: return@LaunchedEffect
        val match = state.matches.firstOrNull { it.id == id }
        if (match != null) {
            summaryMatch = match
            viewModel.clearLastCompletedMatch()
        }
    }

    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = ChampionshipGold)
        }
        return
    }

    if (state.shouldShowOnboarding) {
        PlayerCountWizard(
            canDismiss = state.players.isNotEmpty(),
            onCreatePlayers = { drafts -> viewModel.createPlayersBatch(drafts) },
            onLoadDemoSquad = { viewModel.loadDemoSquad() },
            onDismiss = { viewModel.closeOnboarding() },
            compressUri = { uri -> viewModel.compressUri(uri) },
            compressFile = { file -> viewModel.compressFile(file) }
        )
        return
    }

    // Back from secondary tabs returns to Match tab
    if (state.currentTab != AppTab.MATCH) {
        BackHandler { viewModel.selectTab(AppTab.MATCH) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                val (title, subtitle) = when (state.currentTab) {
                    AppTab.MATCH -> "Indoor Cricket" to "${state.players.size} players • ${state.series.size} series"
                    AppTab.LIVE -> "Live Scorer" to (state.activeMatch?.title ?: "Ready to score")
                    AppTab.CARDS -> "Cards Hub" to "Tap any card to flip Fast/Spin"
                    AppTab.SERIES -> "Series & Cups" to "Legends • Baseballs • Singles"
                    AppTab.CAREER -> "Career Ledger" to "Overall & series-specific stats"
                }
                StadiumTopBar(
                    title = title,
                    subtitle = subtitle,
                    isMuted = state.isSoundMuted,
                    onAddPlayer = { showAddPlayerSheet = true },
                    onAddSeries = { showCreateSeriesSheet = true },
                    onToggleMute = { viewModel.toggleMute() },
                    onOpenWizard = { viewModel.openOnboarding() },
                    onLoadDemo = { viewModel.loadDemoSquad() },
                    onExportJson = { exportLauncher.launch("indoor_cricket_backup.json") },
                    onImportJson = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    onResetAll = { showResetConfirm = true }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = StadiumSurface, tonalElevation = 0.dp) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = ChampionshipGold,
                                    indicatorColor = ChampionshipGold,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = StadiumSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.weight(1f))
                        AppTab.entries.forEach { tab ->
                            val selected = state.currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ObsidianBg,
                                    selectedTextColor = ChampionshipGold,
                                    indicatorColor = ChampionshipGold,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                    ) {
                        Crossfade(
                            targetState = state.currentTab,
                            animationSpec = tween(durationMillis = 190),
                            label = "tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                AppTab.MATCH -> MatchSetupScreen(
                                    state = state,
                                    preselectedSeriesId = preselectedSeriesForSetup,
                                    onStartMatch = { s, title, a, b, toss, bat1, ov, sb, wBall, leaveOut ->
                                        preselectedSeriesForSetup = null
                                        viewModel.startMatch(s, title, a, b, toss, bat1, ov, sb, wBall, leaveOut)
                                    },
                                    onResumeMatch = { viewModel.resumeMatch(it) },
                                    onAddPlayer = { showAddPlayerSheet = true },
                                    onOpenWizard = { viewModel.openOnboarding() },
                                    onLoadDemo = { viewModel.loadDemoSquad() }
                                )

                                AppTab.LIVE -> LiveScorerScreen(
                                    state = state,
                                    onGoToSetup = { viewModel.selectTab(AppTab.MATCH) },
                                    onRecordBall = { r, ex, exR, legal, wk -> viewModel.recordBall(r, ex, exR, legal, wk) },
                                    onUpdateDelivery = { viewModel.updateDelivery(it) },
                                    onUndo = { viewModel.undoLastBall() },
                                    onSetBowlingStyle = { viewModel.setBowlingStyle(it) },
                                    onSetWidePending = { viewModel.setWidePending(it) },
                                    onSetBallCounted = { viewModel.setBallCountedToggle(it) },
                                    onSwapStrike = { viewModel.swapStrike() },
                                    onChangeBatter = { viewModel.changeBatter(it) },
                                    onChangeBowler = { viewModel.changeBowler(it) },
                                    onStartSecondInnings = { viewModel.startSecondInnings() },
                                    onFinishMatch = { viewModel.finishMatch() }
                                )

                                AppTab.CARDS -> CardsHubScreen(
                                    state = state,
                                    onOpenWizard = { viewModel.openOnboarding() },
                                    onLoadDemo = { viewModel.loadDemoSquad() },
                                    onUpdatePhotoUri = { p, uri -> viewModel.updatePlayerPhotoFromUri(p, uri) },
                                    onUpdatePhotoFile = { p, f -> viewModel.updatePlayerPhotoFromFile(p, f) },
                                    onUpdateTier = { p, tier -> viewModel.updatePlayerTierOverride(p, tier) },
                                    onDeletePlayer = { viewModel.deletePlayer(it) },
                                    onShareCard = { p, st, label -> viewModel.sharePlayerCard(p, st, label) }
                                )

                                AppTab.SERIES -> SeriesHubScreen(
                                    state = state,
                                    onCreateSeriesClick = { showCreateSeriesSheet = true },
                                    onTogglePlayerInSeries = { s, pid -> viewModel.togglePlayerInSeries(s, pid) },
                                    onDeleteSeries = { viewModel.deleteSeries(it) },
                                    onPlaySeries = { s ->
                                        preselectedSeriesForSetup = s.id
                                        viewModel.selectTab(AppTab.MATCH)
                                    }
                                )

                                AppTab.CAREER -> CareerLedgerScreen(
                                    state = state,
                                    onOpenMatchSummary = { summaryMatch = it },
                                    onShareMatchPoster = { viewModel.shareMatchPoster(it) },
                                    onDeleteMatch = { viewModel.deleteMatch(it) },
                                    onLoadDemo = { viewModel.loadDemoSquad() }
                                )
                            }
                        }

                        // Milestone Celebration Toast Overlay
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.milestoneBanner != null,
                            enter = slideInVertically { -it } + fadeIn(),
                            exit = slideOutVertically { -it } + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                color = ChampionshipGold,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, PitchEmerald),
                                shadowElevation = 10.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, null, tint = ObsidianBg)
                                    Text(
                                        text = state.milestoneBanner.orEmpty(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ObsidianBg
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPlayerSheet) {
        AddPlayerSheet(
            onDismiss = { showAddPlayerSheet = false },
            onSave = { viewModel.addOrUpdatePlayer(it) },
            compressUri = { uri -> viewModel.compressUri(uri) },
            compressFile = { file -> viewModel.compressFile(file) }
        )
    }

    if (showCreateSeriesSheet) {
        CreateSeriesSheet(
            state = state,
            onDismiss = { showCreateSeriesSheet = false },
            onCreate = { name, code, desc, pids, ov, sb, wBall, leaveOut, ms, var_, tTitle ->
                viewModel.createCustomSeries(name, code, desc, pids, ov, sb, wBall, leaveOut, ms, var_, tTitle)
            }
        )
    }

    summaryMatch?.let { m ->
        PostMatchSummarySheet(
            match = m,
            state = state,
            onSharePoster = { viewModel.shareMatchPoster(m) },
            onDismiss = { summaryMatch = null }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = StadiumSurface,
            title = { Text("Reset All Data?", color = EmberCrimson) },
            text = { Text("This clears all players, matches, and custom series. The 3 built-in series will be recreated cleanly.", color = TextPrimary) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        viewModel.resetAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmberCrimson, contentColor = TextPrimary)
                ) {
                    Text("Reset Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector = when (tab) {
    AppTab.MATCH -> if (selected) Icons.Filled.SportsCricket else Icons.Outlined.SportsCricket
    AppTab.LIVE -> if (selected) Icons.Filled.PlayCircle else Icons.Outlined.PlayCircle
    AppTab.CARDS -> if (selected) Icons.Filled.People else Icons.Outlined.People
    AppTab.SERIES -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
    AppTab.CAREER -> if (selected) Icons.Filled.Leaderboard else Icons.Outlined.Leaderboard
}
