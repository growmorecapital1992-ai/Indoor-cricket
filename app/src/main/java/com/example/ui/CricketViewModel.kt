package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CricketRepository
import com.example.data.IndoorCricketDatabase
import com.example.engine.StatsEngine
import com.example.model.AggregatedPlayerStats
import com.example.model.BattingHand
import com.example.model.BowlingStyle
import com.example.model.CardTier
import com.example.model.DefaultPresets
import com.example.model.DeliveryEvent
import com.example.model.DismissalType
import com.example.model.ExtrasType
import com.example.model.HeadToHeadStats
import com.example.model.MatchRecord
import com.example.model.MatchStatus
import com.example.model.MilestoneConfig
import com.example.model.Player
import com.example.model.SeriesDefinition
import com.example.model.SeriesModeTag
import com.example.model.SeriesRules
import com.example.model.StrikeBehavior
import com.example.model.TrophyAsset
import com.example.model.TrophyVariant
import com.example.model.WicketInfo
import com.example.model.WinnerSide
import com.example.util.PhotoStorage
import com.example.util.PosterExporter
import com.example.util.SoundEffectsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class AppTab(val label: String) {
    MATCH("Match"),
    LIVE("Live"),
    CARDS("Cards"),
    SERIES("Series"),
    CAREER("Career")
}

data class IndoorCricketUiState(
    val isLoading: Boolean = true,
    val players: List<Player> = emptyList(),
    val series: List<SeriesDefinition> = emptyList(),
    val matches: List<MatchRecord> = emptyList(),
    val deliveries: List<DeliveryEvent> = emptyList(),
    val deliveriesByMatch: Map<String, List<DeliveryEvent>> = emptyMap(),
    val careerStatsByPlayer: Map<String, AggregatedPlayerStats> = emptyMap(),
    val activeMatchId: String? = null,
    val currentTab: AppTab = AppTab.MATCH,
    val isSoundMuted: Boolean = false,
    val widePending: Boolean = false,
    val ballCountedToggle: Boolean = true,
    val milestoneBanner: String? = null,
    val snackbarMessage: String? = null,
    val lastCompletedMatchId: String? = null,
    val showOnboardingOverride: Boolean = false
) {
    val activeMatch: MatchRecord?
        get() = matches.firstOrNull { it.id == activeMatchId && it.status == MatchStatus.IN_PROGRESS }
            ?: matches.firstOrNull { it.status == MatchStatus.IN_PROGRESS }

    val playersById: Map<String, Player>
        get() = players.associateBy { it.id }

    val seriesById: Map<String, SeriesDefinition>
        get() = series.associateBy { it.id }

    val shouldShowOnboarding: Boolean
        get() = !isLoading && (players.isEmpty() || showOnboardingOverride)

    fun statsForScope(scopeId: String): Map<String, AggregatedPlayerStats> {
        if (scopeId == "CAREER") return careerStatsByPlayer
        return players.associate { p ->
            p.id to StatsEngine.computeAggregatedStats(p.id, scopeId, matches, deliveriesByMatch, series)
        }
    }

    fun headToHead(seriesId: String? = null): List<HeadToHeadStats> =
        StatsEngine.computeHeadToHead(matches, deliveriesByMatch, seriesId)
}

class CricketViewModel(application: Application) : AndroidViewModel(application) {
    private val db = IndoorCricketDatabase.getInstance(application)
    private val repo = CricketRepository(db)
    private val sound = SoundEffectsManager(application)

    private val _local = MutableStateFlow(LocalUiPrefs())

    private data class LocalUiPrefs(
        val loaded: Boolean = false,
        val activeMatchId: String? = null,
        val currentTab: AppTab = AppTab.MATCH,
        val isSoundMuted: Boolean = false,
        val widePending: Boolean = false,
        val ballCountedToggle: Boolean = true,
        val milestoneBanner: String? = null,
        val snackbarMessage: String? = null,
        val lastCompletedMatchId: String? = null,
        val showOnboardingOverride: Boolean = false
    )

    val uiState: StateFlow<IndoorCricketUiState> = combine(
        repo.players,
        repo.series,
        repo.matches,
        repo.deliveries,
        _local
    ) { players, series, matches, deliveries, local ->
        val byMatch = deliveries.groupBy { it.matchId }
        val careerStats = players.associate { p ->
            p.id to StatsEngine.computeAggregatedStats(p.id, "CAREER", matches, byMatch, series)
        }
        val effectiveActiveId = local.activeMatchId
            ?: matches.firstOrNull { it.status == MatchStatus.IN_PROGRESS }?.id
        IndoorCricketUiState(
            isLoading = !local.loaded,
            players = players,
            series = series,
            matches = matches,
            deliveries = deliveries,
            deliveriesByMatch = byMatch,
            careerStatsByPlayer = careerStats,
            activeMatchId = effectiveActiveId,
            currentTab = local.currentTab,
            isSoundMuted = local.isSoundMuted,
            widePending = local.widePending,
            ballCountedToggle = local.ballCountedToggle,
            milestoneBanner = local.milestoneBanner,
            snackbarMessage = local.snackbarMessage,
            lastCompletedMatchId = local.lastCompletedMatchId,
            showOnboardingOverride = local.showOnboardingOverride
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = IndoorCricketUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureBuiltInSeries()
            _local.value = _local.value.copy(loaded = true)
        }
    }

    override fun onCleared() {
        super.onCleared()
        sound.release()
    }

    fun selectTab(tab: AppTab) {
        _local.value = _local.value.copy(currentTab = tab)
    }

    fun toggleMute() {
        _local.value = _local.value.copy(isSoundMuted = !_local.value.isSoundMuted)
    }

    fun clearSnackbar() {
        _local.value = _local.value.copy(snackbarMessage = null)
    }

    fun clearMilestoneBanner() {
        _local.value = _local.value.copy(milestoneBanner = null)
    }

    fun clearLastCompletedMatch() {
        _local.value = _local.value.copy(lastCompletedMatchId = null)
    }

    fun openOnboarding() {
        _local.value = _local.value.copy(showOnboardingOverride = true)
    }

    fun closeOnboarding() {
        _local.value = _local.value.copy(showOnboardingOverride = false)
    }

    fun showMessage(msg: String) {
        _local.value = _local.value.copy(snackbarMessage = msg)
    }

    // --- Players ---

    fun createPlayersBatch(drafts: List<Player>) {
        viewModelScope.launch {
            if (drafts.isNotEmpty()) {
                repo.savePlayers(drafts)
                _local.value = _local.value.copy(
                    showOnboardingOverride = false,
                    currentTab = AppTab.CARDS,
                    snackbarMessage = "Created ${drafts.size} player cards."
                )
            }
        }
    }

    fun addOrUpdatePlayer(player: Player) {
        viewModelScope.launch {
            val isNew = uiState.value.players.none { it.id == player.id }
            if (isNew) {
                repo.savePlayers(listOf(player))
                showMessage("${player.name}'s card added!")
            } else {
                repo.savePlayer(player)
                showMessage("Updated ${player.name}'s card.")
            }
        }
    }

    fun deletePlayer(playerId: String) {
        viewModelScope.launch {
            repo.deletePlayer(playerId)
            showMessage("Player removed from roster.")
        }
    }

    fun updatePlayerPhotoFromUri(player: Player, uri: Uri) {
        viewModelScope.launch {
            val saved = PhotoStorage.compressAndSaveUri(getApplication(), uri)
            if (saved != null) {
                repo.savePlayer(player.copy(photoPath = saved))
                showMessage("Updated ${player.name}'s photo.")
            } else {
                showMessage("Could not load selected image.")
            }
        }
    }

    fun updatePlayerPhotoFromFile(player: Player, file: File) {
        viewModelScope.launch {
            val saved = PhotoStorage.compressExistingFile(getApplication(), file)
            if (saved != null) {
                repo.savePlayer(player.copy(photoPath = saved))
                showMessage("Updated ${player.name}'s photo.")
            }
        }
    }

    suspend fun compressUri(uri: Uri): String? = PhotoStorage.compressAndSaveUri(getApplication(), uri)
    suspend fun compressFile(file: File): String? = PhotoStorage.compressExistingFile(getApplication(), file)

    fun updatePlayerTierOverride(player: Player, tier: CardTier?) {
        viewModelScope.launch {
            repo.savePlayer(player.copy(manualTierOverride = tier))
        }
    }

    // --- Series ---

    fun saveSeries(series: SeriesDefinition) {
        viewModelScope.launch {
            repo.saveSeries(series)
            showMessage("Saved series: ${series.name}")
        }
    }

    fun deleteSeries(seriesId: String) {
        viewModelScope.launch {
            repo.deleteSeries(seriesId)
            showMessage("Series deleted.")
        }
    }

    fun togglePlayerInSeries(series: SeriesDefinition, playerId: String) {
        viewModelScope.launch {
            val next = if (playerId in series.playerIds) {
                series.playerIds - playerId
            } else {
                series.playerIds + playerId
            }
            repo.saveSeries(series.copy(playerIds = next))
        }
    }

    // --- Demo & Reset & Backup ---

    fun loadDemoSquad() {
        viewModelScope.launch {
            repo.loadDemoSquadAndMatches()
            _local.value = _local.value.copy(
                showOnboardingOverride = false,
                currentTab = AppTab.CARDS,
                snackbarMessage = "Loaded 4 offline demo players & 3 series matches!"
            )
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repo.clearAllAndReseedSeries()
            _local.value = LocalUiPrefs(loaded = true, snackbarMessage = "All data cleared.")
        }
    }

    suspend fun exportBackupJson(): String = repo.exportJsonBackup()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            repo.importJsonBackup(json)
                .onSuccess { msg -> showMessage(msg) }
                .onFailure { err -> showMessage("Backup import failed: ${err.message}") }
        }
    }

    // --- Match Setup & Live Scoring ---

    fun startMatch(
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
    ) {
        viewModelScope.launch {
            val rules = series.rules.copy(
                oversLimit = oversLimit,
                defaultStrikeBehavior = strikeBehavior,
                widesCountAsBall = widesCountAsBall,
                leaveWithoutContactIsOut = leaveWithoutContactIsOut
            )
            val batTeam = if (battingFirstSide == "A") teamAIds else teamBIds
            val bowlTeam = if (battingFirstSide == "A") teamBIds else teamAIds
            val striker = batTeam.firstOrNull().orEmpty()
            val nonStriker = if (strikeBehavior == StrikeBehavior.SOLO_BATTER) "" else batTeam.getOrNull(1).orEmpty()
            val bowler = bowlTeam.firstOrNull().orEmpty()
            val bowlerStyle = uiState.value.playersById[bowler]?.primaryBowling ?: BowlingStyle.FAST

            val match = MatchRecord(
                seriesId = series.id,
                title = title.trim().ifBlank { "Indoor Match" },
                teamAPlayerIds = teamAIds,
                teamBPlayerIds = teamBIds,
                rulesSnapshot = rules,
                battingFirstSide = battingFirstSide,
                tossWinnerSide = tossWinnerSide,
                status = MatchStatus.IN_PROGRESS,
                currentInningsIndex = 0,
                currentStrikerId = striker,
                currentNonStrikerId = nonStriker,
                currentBowlerId = bowler,
                selectedBowlingStyle = bowlerStyle
            )
            repo.saveMatch(match)
            _local.value = _local.value.copy(
                activeMatchId = match.id,
                currentTab = AppTab.LIVE,
                widePending = false,
                ballCountedToggle = true,
                milestoneBanner = null,
                snackbarMessage = "Match started: ${match.title}"
            )
        }
    }

    fun resumeMatch(matchId: String) {
        _local.value = _local.value.copy(activeMatchId = matchId, currentTab = AppTab.LIVE)
    }

    fun deleteMatch(matchId: String) {
        viewModelScope.launch {
            repo.deleteMatch(matchId)
            if (_local.value.activeMatchId == matchId) {
                _local.value = _local.value.copy(activeMatchId = null)
            }
            showMessage("Match deleted.")
        }
    }

    fun setBowlingStyle(style: BowlingStyle) {
        val match = uiState.value.activeMatch ?: return
        viewModelScope.launch {
            repo.saveMatch(match.copy(selectedBowlingStyle = style))
        }
    }

    fun setWidePending(enabled: Boolean) {
        val match = uiState.value.activeMatch
        val nextCounted = if (enabled && match != null) match.rulesSnapshot.widesCountAsBall else true
        _local.value = _local.value.copy(widePending = enabled, ballCountedToggle = nextCounted)
    }

    fun setBallCountedToggle(counted: Boolean) {
        _local.value = _local.value.copy(ballCountedToggle = counted)
    }

    fun swapStrike() {
        val match = uiState.value.activeMatch ?: return
        if (match.rulesSnapshot.defaultStrikeBehavior == StrikeBehavior.SOLO_BATTER) return
        if (match.currentNonStrikerId.isBlank()) return
        viewModelScope.launch {
            repo.saveMatch(
                match.copy(
                    currentStrikerId = match.currentNonStrikerId,
                    currentNonStrikerId = match.currentStrikerId
                )
            )
        }
    }

    fun changeBatter(newStrikerId: String) {
        val match = uiState.value.activeMatch ?: return
        viewModelScope.launch {
            val nonStriker = if (newStrikerId == match.currentNonStrikerId) match.currentStrikerId else match.currentNonStrikerId
            repo.saveMatch(match.copy(currentStrikerId = newStrikerId, currentNonStrikerId = nonStriker))
        }
    }

    fun changeBowler(newBowlerId: String) {
        val match = uiState.value.activeMatch ?: return
        val style = uiState.value.playersById[newBowlerId]?.primaryBowling ?: match.selectedBowlingStyle
        viewModelScope.launch {
            repo.saveMatch(match.copy(currentBowlerId = newBowlerId, selectedBowlingStyle = style))
        }
    }

    fun recordBall(
        runsOffBat: Int,
        extrasTypeOverride: ExtrasType? = null,
        extrasRunsOverride: Int? = null,
        countsAsLegalOverride: Boolean? = null,
        wicket: WicketInfo? = null
    ) {
        val state = uiState.value
        val match = state.activeMatch ?: return
        if (match.currentStrikerId.isBlank() || match.currentBowlerId.isBlank()) {
            showMessage("Select a batter and bowler first.")
            return
        }

        viewModelScope.launch {
            val allMatchDeliveries = state.deliveriesByMatch[match.id].orEmpty().sortedBy { it.sequenceNumber }
            val innSummary = StatsEngine.summarizeInnings(allMatchDeliveries, match.currentInningsIndex)
            val prevBatterRuns = StatsEngine.batterLinesForInnings(allMatchDeliveries, match.currentInningsIndex)
                .firstOrNull { it.playerId == match.currentStrikerId }?.runs ?: 0

            val isWideActive = extrasTypeOverride == ExtrasType.WIDE || (extrasTypeOverride == null && state.widePending)
            val extrasType = extrasTypeOverride ?: if (isWideActive) ExtrasType.WIDE else ExtrasType.NONE
            val extrasRuns = extrasRunsOverride ?: when (extrasType) {
                ExtrasType.WIDE, ExtrasType.NO_BALL -> 1
                else -> 0
            }
            val legalBall = countsAsLegalOverride ?: when (extrasType) {
                ExtrasType.WIDE -> if (state.widePending) state.ballCountedToggle else match.rulesSnapshot.widesCountAsBall
                ExtrasType.NO_BALL -> match.rulesSnapshot.noBallsCountAsBall
                else -> state.ballCountedToggle
            }

            val seq = (allMatchDeliveries.maxOfOrNull { it.sequenceNumber } ?: 0) + 1
            val overNum = innSummary.legalBalls / 6
            val ballInOver = (innSummary.legalBalls % 6) + 1
            val battingHand = state.playersById[match.currentStrikerId]?.battingHand ?: match.rulesSnapshot.defaultBattingHand

            val autoSwap = match.rulesSnapshot.defaultStrikeBehavior == StrikeBehavior.AUTO_ROTATE_SINGLE &&
                match.currentNonStrikerId.isNotBlank() &&
                wicket == null &&
                runsOffBat % 2 == 1

            val delivery = DeliveryEvent(
                matchId = match.id,
                sequenceNumber = seq,
                inningsIndex = match.currentInningsIndex,
                overNumber = overNum,
                ballInOver = ballInOver,
                strikerId = match.currentStrikerId,
                nonStrikerId = match.currentNonStrikerId,
                bowlerId = match.currentBowlerId,
                bowlingStyle = match.selectedBowlingStyle,
                battingHand = battingHand,
                runsOffBat = runsOffBat,
                extrasType = extrasType,
                extrasRuns = extrasRuns,
                countsAsLegalBall = legalBall,
                strikeSwappedAfter = autoSwap,
                wicket = wicket
            )
            repo.saveDelivery(delivery)

            // Sound & haptic cues
            val muted = state.isSoundMuted
            val newBatterRuns = prevBatterRuns + runsOffBat
            val crossed = StatsEngine.newlyCrossedMilestones(prevBatterRuns, newBatterRuns, match.rulesSnapshot.milestones)
            when {
                wicket != null -> sound.playWicket(muted)
                crossed.isNotEmpty() -> {
                    sound.playMilestone(muted)
                    val pName = state.playersById[match.currentStrikerId]?.name ?: "Batter"
                    _local.value = _local.value.copy(
                        milestoneBanner = "$pName reached ${crossed.last().label} (${crossed.last().thresholdRuns})!"
                    )
                }
                runsOffBat >= 4 -> sound.playBoundary(muted)
                extrasType != ExtrasType.NONE -> sound.playExtra(muted)
                else -> sound.playBatTap(muted)
            }

            // Reset one-shot Wide toggle back to normal ball-counted mode
            _local.value = _local.value.copy(widePending = false, ballCountedToggle = true)

            // Update striker if auto-rotate applied
            val nextStriker = if (autoSwap) match.currentNonStrikerId else match.currentStrikerId
            val nextNonStriker = if (autoSwap) match.currentStrikerId else match.currentNonStrikerId

            // Check end of chase target in 2nd innings
            val updatedTotalRuns = innSummary.runs + delivery.totalRuns
            val targetRuns = if (match.currentInningsIndex == 1) {
                StatsEngine.summarizeInnings(allMatchDeliveries, 0).runs + 1
            } else null

            val updatedDeliveries = allMatchDeliveries + delivery
            if (targetRuns != null && updatedTotalRuns >= targetRuns) {
                finishMatchInternal(match, updatedDeliveries)
                return@launch
            }

            // Check over-limit auto notice
            val newLegalBalls = innSummary.legalBalls + if (legalBall) 1 else 0
            val oversLimit = match.rulesSnapshot.oversLimit
            if (oversLimit != null && newLegalBalls >= oversLimit * 6) {
                if (match.currentInningsIndex == 0) {
                    showMessage("Over limit reached! Tap End Innings to start the chase.")
                } else {
                    finishMatchInternal(match, updatedDeliveries)
                    return@launch
                }
            }

            repo.saveMatch(
                match.copy(
                    currentStrikerId = nextStriker,
                    currentNonStrikerId = nextNonStriker
                )
            )
        }
    }

    fun updateDelivery(updated: DeliveryEvent) {
        viewModelScope.launch {
            repo.saveDelivery(updated)
            showMessage("Delivery updated — all stats recalculated.")
        }
    }

    fun undoLastBall() {
        val state = uiState.value
        val match = state.activeMatch ?: return
        val last = state.deliveriesByMatch[match.id]
            .orEmpty()
            .filter { it.inningsIndex == match.currentInningsIndex }
            .maxByOrNull { it.sequenceNumber } ?: return
        viewModelScope.launch {
            repo.deleteDelivery(last.id)
            if (last.strikeSwappedAfter) {
                repo.saveMatch(
                    match.copy(
                        currentStrikerId = last.strikerId,
                        currentNonStrikerId = last.nonStrikerId
                    )
                )
            }
            showMessage("Undid last delivery.")
        }
    }

    fun startSecondInnings() {
        val match = uiState.value.activeMatch ?: return
        viewModelScope.launch {
            val nextBatTeam = match.battingTeamFor(1)
            val nextBowlTeam = match.bowlingTeamFor(1)
            val isSolo = match.rulesSnapshot.defaultStrikeBehavior == StrikeBehavior.SOLO_BATTER
            val striker = nextBatTeam.firstOrNull().orEmpty()
            val nonStriker = if (isSolo) "" else nextBatTeam.getOrNull(1).orEmpty()
            val bowler = nextBowlTeam.firstOrNull().orEmpty()
            val style = uiState.value.playersById[bowler]?.primaryBowling ?: match.selectedBowlingStyle
            repo.saveMatch(
                match.copy(
                    currentInningsIndex = 1,
                    currentStrikerId = striker,
                    currentNonStrikerId = nonStriker,
                    currentBowlerId = bowler,
                    selectedBowlingStyle = style
                )
            )
            _local.value = _local.value.copy(
                widePending = false,
                ballCountedToggle = true,
                snackbarMessage = "2nd Innings started — chase is ON!"
            )
        }
    }

    fun finishMatch() {
        val state = uiState.value
        val match = state.activeMatch ?: return
        viewModelScope.launch {
            val deliveries = state.deliveriesByMatch[match.id].orEmpty()
            finishMatchInternal(match, deliveries)
        }
    }

    private suspend fun finishMatchInternal(match: MatchRecord, deliveries: List<DeliveryEvent>) {
        val names = uiState.value.players.associate { it.id to it.name }
        val (winner, summary) = StatsEngine.determineWinnerText(match, deliveries, names)
        repo.saveMatch(
            match.copy(
                status = MatchStatus.COMPLETED,
                winnerSide = winner,
                summaryText = summary,
                completedAt = System.currentTimeMillis()
            )
        )
        sound.playMilestone(uiState.value.isSoundMuted)
        _local.value = _local.value.copy(
            activeMatchId = null,
            lastCompletedMatchId = match.id,
            widePending = false,
            ballCountedToggle = true,
            snackbarMessage = summary
        )
    }

    fun shareMatchPoster(match: MatchRecord) {
        viewModelScope.launch {
            val state = uiState.value
            val deliveries = state.deliveriesByMatch[match.id].orEmpty()
            val inn0 = StatsEngine.summarizeInnings(deliveries, 0)
            val inn1 = StatsEngine.summarizeInnings(deliveries, 1)
            val mvp = StatsEngine.computeMvpLeaderboard(match, deliveries).firstOrNull()
            PosterExporter.shareMatchPoster(
                context = getApplication(),
                match = match,
                series = state.seriesById[match.seriesId],
                players = state.playersById,
                inn0 = inn0,
                inn1 = inn1,
                mvp = mvp
            )
        }
    }

    fun sharePlayerCard(player: Player, stats: AggregatedPlayerStats, scopeTitle: String) {
        viewModelScope.launch {
            PosterExporter.sharePlayerCardPoster(
                context = getApplication(),
                player = player,
                stats = stats,
                scopeTitle = scopeTitle
            )
        }
    }

    // Convenience helper to build a blank custom series
    fun createCustomSeries(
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
    ) {
        viewModelScope.launch {
            val cleanCode = code.trim().uppercase().take(4).ifBlank {
                name.trim().take(3).uppercase().ifBlank { "SER" }
            }
            val s = SeriesDefinition(
                id = "series_${UUID.randomUUID()}",
                name = name.trim(),
                code = cleanCode,
                description = description.trim().ifBlank { "Custom indoor cricket series." },
                isBuiltIn = false,
                modeTag = SeriesModeTag.CUSTOM,
                playerIds = playerIds,
                rules = SeriesRules(
                    oversLimit = oversLimit,
                    allowNoLimitToggle = true,
                    defaultStrikeBehavior = strikeBehavior,
                    widesCountAsBall = widesCountAsBall,
                    noBallsCountAsBall = false,
                    leaveWithoutContactIsOut = leaveWithoutContactIsOut,
                    trackBowlingSplit = true,
                    defaultBattingHand = BattingHand.RIGHTY,
                    milestones = milestones.ifEmpty { DefaultPresets.defaultMilestones() }
                ),
                trophy = TrophyAsset(
                    title = trophyTitle.trim().ifBlank { "$name Trophy" },
                    variant = trophyVariant,
                    accentHex = trophyVariant.accentHex
                )
            )
            repo.saveSeries(s)
            showMessage("Created series: ${s.name}")
        }
    }
}
