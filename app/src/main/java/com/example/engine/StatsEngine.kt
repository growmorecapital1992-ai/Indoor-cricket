package com.example.engine

import com.example.model.AggregatedPlayerStats
import com.example.model.BattingStats
import com.example.model.BowlingSplitStats
import com.example.model.BowlingStats
import com.example.model.BowlingStyle
import com.example.model.DeliveryEvent
import com.example.model.ExtrasType
import com.example.model.HeadToHeadStats
import com.example.model.MatchRecord
import com.example.model.MatchStatus
import com.example.model.MilestoneConfig
import com.example.model.MvpEntry
import com.example.model.PlayerMatchPerformance
import com.example.model.SeriesDefinition
import com.example.model.TrophyPatch
import com.example.model.WinnerSide
import kotlin.math.max

object StatsEngine {

    data class InningsSummary(
        val inningsIndex: Int,
        val runs: Int,
        val wickets: Int,
        val legalBalls: Int,
        val wides: Int,
        val noBalls: Int,
        val extrasTotal: Int,
        val deliveries: List<DeliveryEvent>
    ) {
        val oversText: String get() = "${legalBalls / 6}.${legalBalls % 6}"
        val runRate: Double get() = if (legalBalls > 0) (runs * 6.0) / legalBalls else 0.0
        val runRateText: String get() = String.format(java.util.Locale.US, "%.2f", runRate)
    }

    data class BatterInningsLine(
        val playerId: String,
        val runs: Int,
        val balls: Int,
        val dots: Int,
        val singles: Int,
        val twos: Int,
        val fours: Int,
        val sixes: Int,
        val isOut: Boolean,
        val dismissalText: String?
    ) {
        val strikeRate: Double get() = if (balls > 0) (runs * 100.0) / balls else 0.0
    }

    data class BowlerInningsLine(
        val playerId: String,
        val balls: Int,
        val runsConceded: Int,
        val wickets: Int,
        val wides: Int,
        val dots: Int,
        val fastBalls: Int,
        val fastRuns: Int,
        val fastWickets: Int,
        val spinBalls: Int,
        val spinRuns: Int,
        val spinWickets: Int
    ) {
        val oversText: String get() = "${balls / 6}.${balls % 6}"
        val economy: Double get() = if (balls > 0) (runsConceded * 6.0) / balls else 0.0
    }

    fun summarizeInnings(deliveries: List<DeliveryEvent>, inningsIndex: Int): InningsSummary {
        val list = deliveries.filter { it.inningsIndex == inningsIndex }.sortedBy { it.sequenceNumber }
        var runs = 0
        var wickets = 0
        var legalBalls = 0
        var wides = 0
        var noBalls = 0
        var extrasTotal = 0
        list.forEach { d ->
            runs += d.totalRuns
            extrasTotal += d.extrasRuns
            if (d.countsAsLegalBall) legalBalls++
            if (d.wicket != null) wickets++
            if (d.extrasType == ExtrasType.WIDE) wides++
            if (d.extrasType == ExtrasType.NO_BALL) noBalls++
        }
        return InningsSummary(inningsIndex, runs, wickets, legalBalls, wides, noBalls, extrasTotal, list)
    }

    fun batterLinesForInnings(deliveries: List<DeliveryEvent>, inningsIndex: Int): List<BatterInningsLine> {
        val list = deliveries.filter { it.inningsIndex == inningsIndex }.sortedBy { it.sequenceNumber }
        val order = mutableListOf<String>()
        val runsMap = mutableMapOf<String, Int>()
        val ballsMap = mutableMapOf<String, Int>()
        val dotsMap = mutableMapOf<String, Int>()
        val singlesMap = mutableMapOf<String, Int>()
        val twosMap = mutableMapOf<String, Int>()
        val foursMap = mutableMapOf<String, Int>()
        val sixesMap = mutableMapOf<String, Int>()
        val outMap = mutableMapOf<String, String>()

        list.forEach { d ->
            if (d.strikerId.isNotBlank() && d.strikerId !in order) order.add(d.strikerId)
            val sid = d.strikerId
            runsMap[sid] = (runsMap[sid] ?: 0) + d.runsOffBat
            if (d.countsAsLegalBall || d.extrasType == ExtrasType.NONE || d.extrasType == ExtrasType.NO_BALL) {
                if (d.extrasType != ExtrasType.WIDE) {
                    ballsMap[sid] = (ballsMap[sid] ?: 0) + 1
                }
            }
            if (d.extrasType == ExtrasType.NONE) {
                when (d.runsOffBat) {
                    0 -> dotsMap[sid] = (dotsMap[sid] ?: 0) + 1
                    1 -> singlesMap[sid] = (singlesMap[sid] ?: 0) + 1
                    2 -> twosMap[sid] = (twosMap[sid] ?: 0) + 1
                    4 -> foursMap[sid] = (foursMap[sid] ?: 0) + 1
                    6 -> sixesMap[sid] = (sixesMap[sid] ?: 0) + 1
                }
            }
            d.wicket?.let { w ->
                if (w.dismissedPlayerId !in order) order.add(w.dismissedPlayerId)
                outMap[w.dismissedPlayerId] = w.type.label
            }
        }

        return order.map { pid ->
            BatterInningsLine(
                playerId = pid,
                runs = runsMap[pid] ?: 0,
                balls = ballsMap[pid] ?: 0,
                dots = dotsMap[pid] ?: 0,
                singles = singlesMap[pid] ?: 0,
                twos = twosMap[pid] ?: 0,
                fours = foursMap[pid] ?: 0,
                sixes = sixesMap[pid] ?: 0,
                isOut = outMap.containsKey(pid),
                dismissalText = outMap[pid]
            )
        }
    }

    fun bowlerLinesForInnings(deliveries: List<DeliveryEvent>, inningsIndex: Int): List<BowlerInningsLine> {
        val list = deliveries.filter { it.inningsIndex == inningsIndex }.sortedBy { it.sequenceNumber }
        val order = mutableListOf<String>()
        data class MutableBowler(
            var balls: Int = 0,
            var runs: Int = 0,
            var wickets: Int = 0,
            var wides: Int = 0,
            var dots: Int = 0,
            var fastBalls: Int = 0,
            var fastRuns: Int = 0,
            var fastWickets: Int = 0,
            var spinBalls: Int = 0,
            var spinRuns: Int = 0,
            var spinWickets: Int = 0
        )
        val map = mutableMapOf<String, MutableBowler>()
        list.forEach { d ->
            if (d.bowlerId.isBlank()) return@forEach
            if (d.bowlerId !in order) order.add(d.bowlerId)
            val b = map.getOrPut(d.bowlerId) { MutableBowler() }
            if (d.countsAsLegalBall) b.balls++
            b.runs += d.runsChargedToBowler
            if (d.extrasType == ExtrasType.WIDE) b.wides++
            if (d.extrasType == ExtrasType.NONE && d.runsOffBat == 0 && d.wicket == null) b.dots++
            val creditedWicket = d.wicket?.type?.creditsBowler == true
            if (creditedWicket) b.wickets++

            if (d.bowlingStyle == BowlingStyle.FAST) {
                if (d.countsAsLegalBall) b.fastBalls++
                b.fastRuns += d.runsChargedToBowler
                if (creditedWicket) b.fastWickets++
            } else {
                if (d.countsAsLegalBall) b.spinBalls++
                b.spinRuns += d.runsChargedToBowler
                if (creditedWicket) b.spinWickets++
            }
        }
        return order.map { pid ->
            val b = map[pid]!!
            BowlerInningsLine(
                playerId = pid,
                balls = b.balls,
                runsConceded = b.runs,
                wickets = b.wickets,
                wides = b.wides,
                dots = b.dots,
                fastBalls = b.fastBalls,
                fastRuns = b.fastRuns,
                fastWickets = b.fastWickets,
                spinBalls = b.spinBalls,
                spinRuns = b.spinRuns,
                spinWickets = b.spinWickets
            )
        }
    }

    fun computeAggregatedStats(
        playerId: String,
        scopeId: String, // "CAREER" or seriesId
        matches: List<MatchRecord>,
        deliveriesByMatch: Map<String, List<DeliveryEvent>>,
        seriesList: List<SeriesDefinition>
    ): AggregatedPlayerStats {
        val scopedMatches = matches.filter { m ->
            m.status == MatchStatus.COMPLETED &&
                (scopeId == "CAREER" || m.seriesId == scopeId) &&
                playerId in m.allPlayerIds
        }

        var innings = 0
        var notOuts = 0
        var runs = 0
        var balls = 0
        var fours = 0
        var sixes = 0
        var singles = 0
        var twos = 0
        var batDots = 0
        var hs = 0
        var hsNotOut = false
        val milestones = mutableMapOf<String, Int>()

        var bowlInnings = 0
        var bowlBalls = 0
        var bowlRuns = 0
        var bowlWickets = 0
        var bowlWides = 0
        var bowlDots = 0
        var bestW = 0
        var bestR = Int.MAX_VALUE

        var fastBalls = 0; var fastRuns = 0; var fastW = 0; var fastWides = 0; var fastDots = 0
        var fastBestW = 0; var fastBestR = Int.MAX_VALUE
        var spinBalls = 0; var spinRuns = 0; var spinW = 0; var spinWides = 0; var spinDots = 0
        var spinBestW = 0; var spinBestR = Int.MAX_VALUE

        var wins = 0; var losses = 0; var ties = 0; var points = 0

        scopedMatches.forEach { m ->
            val inTeamA = playerId in m.teamAPlayerIds
            when (m.winnerSide) {
                WinnerSide.A -> {
                    if (inTeamA) { wins++; points += m.rulesSnapshot.pointsPerWin } else losses++
                }
                WinnerSide.B -> {
                    if (!inTeamA) { wins++; points += m.rulesSnapshot.pointsPerWin } else losses++
                }
                WinnerSide.TIE -> {
                    ties++; points += m.rulesSnapshot.pointsPerTie
                }
                null -> Unit
            }

            val mDeliveries = deliveriesByMatch[m.id].orEmpty()
            for (inn in 0..1) {
                val batLine = batterLinesForInnings(mDeliveries, inn).firstOrNull { it.playerId == playerId }
                if (batLine != null) {
                    innings++
                    if (!batLine.isOut) notOuts++
                    runs += batLine.runs
                    balls += batLine.balls
                    fours += batLine.fours
                    sixes += batLine.sixes
                    singles += batLine.singles
                    twos += batLine.twos
                    batDots += batLine.dots
                    if (batLine.runs > hs || (batLine.runs == hs && !batLine.isOut && !hsNotOut)) {
                        hs = batLine.runs
                        hsNotOut = !batLine.isOut
                    }
                    m.rulesSnapshot.milestones.forEach { ms ->
                        if (batLine.runs >= ms.thresholdRuns) {
                            milestones[ms.id] = (milestones[ms.id] ?: 0) + 1
                        }
                    }
                }

                val bowlLine = bowlerLinesForInnings(mDeliveries, inn).firstOrNull { it.playerId == playerId }
                if (bowlLine != null) {
                    bowlInnings++
                    bowlBalls += bowlLine.balls
                    bowlRuns += bowlLine.runsConceded
                    bowlWickets += bowlLine.wickets
                    bowlWides += bowlLine.wides
                    bowlDots += bowlLine.dots
                    if (isBetterFigures(bowlLine.wickets, bowlLine.runsConceded, bestW, bestR)) {
                        bestW = bowlLine.wickets
                        bestR = bowlLine.runsConceded
                    }
                    if (bowlLine.fastBalls > 0 || bowlLine.fastWickets > 0 || bowlLine.fastRuns > 0) {
                        fastBalls += bowlLine.fastBalls
                        fastRuns += bowlLine.fastRuns
                        fastW += bowlLine.fastWickets
                        if (isBetterFigures(bowlLine.fastWickets, bowlLine.fastRuns, fastBestW, fastBestR)) {
                            fastBestW = bowlLine.fastWickets
                            fastBestR = bowlLine.fastRuns
                        }
                    }
                    if (bowlLine.spinBalls > 0 || bowlLine.spinWickets > 0 || bowlLine.spinRuns > 0) {
                        spinBalls += bowlLine.spinBalls
                        spinRuns += bowlLine.spinRuns
                        spinW += bowlLine.spinWickets
                        if (isBetterFigures(bowlLine.spinWickets, bowlLine.spinRuns, spinBestW, spinBestR)) {
                            spinBestW = bowlLine.spinWickets
                            spinBestR = bowlLine.spinRuns
                        }
                    }
                }
            }

            mDeliveries.filter { it.bowlerId == playerId }.forEach { d ->
                if (d.bowlingStyle == BowlingStyle.FAST) {
                    if (d.extrasType == ExtrasType.WIDE) fastWides++
                    if (d.extrasType == ExtrasType.NONE && d.runsOffBat == 0 && d.wicket == null) fastDots++
                } else {
                    if (d.extrasType == ExtrasType.WIDE) spinWides++
                    if (d.extrasType == ExtrasType.NONE && d.runsOffBat == 0 && d.wicket == null) spinDots++
                }
            }
        }

        // Trophy patches: series where this player is top by points (with >=1 win)
        val patches = if (scopeId == "CAREER") {
            seriesList.mapNotNull { series ->
                val sMatches = matches.filter { it.status == MatchStatus.COMPLETED && it.seriesId == series.id }
                if (sMatches.isEmpty()) return@mapNotNull null
                val winCounts = mutableMapOf<String, Int>()
                sMatches.forEach { m ->
                    val winners = when (m.winnerSide) {
                        WinnerSide.A -> m.teamAPlayerIds
                        WinnerSide.B -> m.teamBPlayerIds
                        else -> emptyList()
                    }
                    winners.forEach { pid -> winCounts[pid] = (winCounts[pid] ?: 0) + 1 }
                }
                val topWins = winCounts.values.maxOrNull() ?: 0
                if (topWins > 0 && winCounts[playerId] == topWins) {
                    TrophyPatch(series.id, series.code, series.trophy.variant, series.trophy.accentHex)
                } else null
            }
        } else emptyList()

        return AggregatedPlayerStats(
            playerId = playerId,
            scopeId = scopeId,
            batting = BattingStats(
                matches = scopedMatches.size,
                innings = innings,
                notOuts = notOuts,
                runs = runs,
                balls = balls,
                fours = fours,
                sixes = sixes,
                singles = singles,
                twos = twos,
                dots = batDots,
                highestScore = hs,
                highestNotOut = hsNotOut,
                milestonesHit = milestones
            ),
            bowling = BowlingStats(
                innings = bowlInnings,
                balls = bowlBalls,
                runsConceded = bowlRuns,
                wickets = bowlWickets,
                wides = bowlWides,
                dots = bowlDots,
                bestWickets = bestW,
                bestRuns = bestR,
                byStyle = mapOf(
                    BowlingStyle.FAST to BowlingSplitStats(fastBalls, fastRuns, fastW, fastWides, fastDots, fastBestW, fastBestR),
                    BowlingStyle.SPIN to BowlingSplitStats(spinBalls, spinRuns, spinW, spinWides, spinDots, spinBestW, spinBestR)
                )
            ),
            wins = wins,
            losses = losses,
            ties = ties,
            points = points,
            trophyPatches = patches
        )
    }

    private fun isBetterFigures(newW: Int, newR: Int, oldW: Int, oldR: Int): Boolean {
        if (newW > oldW) return true
        if (newW == oldW && newR < oldR) return true
        return false
    }

    fun computeHeadToHead(
        matches: List<MatchRecord>,
        deliveriesByMatch: Map<String, List<DeliveryEvent>>,
        seriesId: String? = null
    ): List<HeadToHeadStats> {
        val map = mutableMapOf<Pair<String, String>, HeadToHeadStats>()
        matches.filter { seriesId == null || it.seriesId == seriesId }.forEach { m ->
            deliveriesByMatch[m.id].orEmpty().forEach { d ->
                if (d.strikerId.isBlank() || d.bowlerId.isBlank()) return@forEach
                val key = d.strikerId to d.bowlerId
                val cur = map[key] ?: HeadToHeadStats(d.strikerId, d.bowlerId)
                val isLegalOrBat = d.extrasType != ExtrasType.WIDE
                val isDot = d.extrasType == ExtrasType.NONE && d.runsOffBat == 0 && d.wicket == null
                val isOut = d.wicket?.dismissedPlayerId == d.strikerId && d.wicket.type.creditsBowler
                val isFast = d.bowlingStyle == BowlingStyle.FAST

                map[key] = cur.copy(
                    balls = cur.balls + if (isLegalOrBat) 1 else 0,
                    runs = cur.runs + d.runsOffBat,
                    dismissals = cur.dismissals + if (isOut) 1 else 0,
                    dots = cur.dots + if (isDot) 1 else 0,
                    fastRuns = cur.fastRuns + if (isFast) d.runsOffBat else 0,
                    fastBalls = cur.fastBalls + if (isFast && isLegalOrBat) 1 else 0,
                    fastDismissals = cur.fastDismissals + if (isFast && isOut) 1 else 0,
                    spinRuns = cur.spinRuns + if (!isFast) d.runsOffBat else 0,
                    spinBalls = cur.spinBalls + if (!isFast && isLegalOrBat) 1 else 0,
                    spinDismissals = cur.spinDismissals + if (!isFast && isOut) 1 else 0
                )
            }
        }
        return map.values.sortedWith(compareByDescending<HeadToHeadStats> { it.balls }.thenByDescending { it.runs })
    }

    fun computePlayerMatchHistory(
        playerId: String,
        matches: List<MatchRecord>,
        deliveriesByMatch: Map<String, List<DeliveryEvent>>
    ): List<PlayerMatchPerformance> {
        return matches.filter { it.status == MatchStatus.COMPLETED && playerId in it.allPlayerIds }
            .sortedByDescending { it.completedAt ?: it.createdAt }
            .map { m ->
                val list = deliveriesByMatch[m.id].orEmpty()
                val bat0 = batterLinesForInnings(list, 0).firstOrNull { it.playerId == playerId }
                val bat1 = batterLinesForInnings(list, 1).firstOrNull { it.playerId == playerId }
                val bowl0 = bowlerLinesForInnings(list, 0).firstOrNull { it.playerId == playerId }
                val bowl1 = bowlerLinesForInnings(list, 1).firstOrNull { it.playerId == playerId }

                val r = (bat0?.runs ?: 0) + (bat1?.runs ?: 0)
                val b = (bat0?.balls ?: 0) + (bat1?.balls ?: 0)
                val isOut = (bat0?.isOut == true) || (bat1?.isOut == true)
                val dismissal = bat0?.dismissalText ?: bat1?.dismissalText
                val w = (bowl0?.wickets ?: 0) + (bowl1?.wickets ?: 0)
                val rc = (bowl0?.runsConceded ?: 0) + (bowl1?.runsConceded ?: 0)
                val bb = (bowl0?.balls ?: 0) + (bowl1?.balls ?: 0)

                val inTeamA = playerId in m.teamAPlayerIds
                val res = when (m.winnerSide) {
                    WinnerSide.A -> if (inTeamA) "WIN" else "LOSS"
                    WinnerSide.B -> if (!inTeamA) "WIN" else "LOSS"
                    WinnerSide.TIE -> "TIE"
                    null -> "LIVE"
                }
                val mvp = mvpPointsFor(r, b, w, rc, bb)
                PlayerMatchPerformance(
                    matchId = m.id,
                    seriesId = m.seriesId,
                    matchTitle = m.title,
                    dateMillis = m.completedAt ?: m.createdAt,
                    runsScored = r,
                    ballsFaced = b,
                    wasOut = isOut,
                    dismissalLabel = dismissal,
                    wicketsTaken = w,
                    runsConceded = rc,
                    ballsBowled = bb,
                    resultLabel = res,
                    mvpPoints = mvp
                )
            }
    }

    fun computeMvpLeaderboard(
        match: MatchRecord,
        deliveries: List<DeliveryEvent>
    ): List<MvpEntry> {
        return match.allPlayerIds.map { pid ->
            val bLines = listOfNotNull(
                batterLinesForInnings(deliveries, 0).firstOrNull { it.playerId == pid },
                batterLinesForInnings(deliveries, 1).firstOrNull { it.playerId == pid }
            )
            val wLines = listOfNotNull(
                bowlerLinesForInnings(deliveries, 0).firstOrNull { it.playerId == pid },
                bowlerLinesForInnings(deliveries, 1).firstOrNull { it.playerId == pid }
            )
            val r = bLines.sumOf { it.runs }
            val bf = bLines.sumOf { it.balls }
            val w = wLines.sumOf { it.wickets }
            val rc = wLines.sumOf { it.runsConceded }
            val bb = wLines.sumOf { it.balls }
            MvpEntry(pid, mvpPointsFor(r, bf, w, rc, bb), r, bf, w, rc, bb)
        }.sortedByDescending { it.points }
    }

    private fun mvpPointsFor(runs: Int, ballsFaced: Int, wickets: Int, runsConceded: Int, ballsBowled: Int): Double {
        val srBonus = if (ballsFaced >= 4) ((runs * 100.0 / ballsFaced) - 100.0) * 0.08 else 0.0
        val econBonus = if (ballsBowled >= 6) (6.0 - (runsConceded * 6.0 / ballsBowled)) * 1.5 else 0.0
        return max(0.0, runs * 1.2 + wickets * 14.0 + srBonus + econBonus)
    }

    fun nextMilestoneProximity(
        runs: Int,
        milestones: List<MilestoneConfig>
    ): Pair<MilestoneConfig, Int>? {
        val next = milestones.sortedBy { it.thresholdRuns }.firstOrNull { it.thresholdRuns > runs } ?: return null
        val remaining = next.thresholdRuns - runs
        return if (remaining in 1..12) next to remaining else null
    }

    fun newlyCrossedMilestones(
        prevRuns: Int,
        newRuns: Int,
        milestones: List<MilestoneConfig>
    ): List<MilestoneConfig> = milestones.filter { prevRuns < it.thresholdRuns && newRuns >= it.thresholdRuns }

    fun determineWinnerText(
        match: MatchRecord,
        deliveries: List<DeliveryEvent>,
        playerNames: Map<String, String>
    ): Pair<WinnerSide, String> {
        val inn0 = summarizeInnings(deliveries, 0)
        val inn1 = summarizeInnings(deliveries, 1)
        val teamAFirst = match.battingFirstSide == "A"
        val scoreA = if (teamAFirst) inn0.runs else inn1.runs
        val scoreB = if (teamAFirst) inn1.runs else inn0.runs
        val nameA = match.teamAPlayerIds.joinToString(" & ") { playerNames[it] ?: "Player" }
        val nameB = match.teamBPlayerIds.joinToString(" & ") { playerNames[it] ?: "Player" }

        return when {
            scoreA > scoreB -> WinnerSide.A to "$nameA won by ${scoreA - scoreB} run${if (scoreA - scoreB == 1) "" else "s"}"
            scoreB > scoreA -> WinnerSide.B to "$nameB won by ${scoreB - scoreA} run${if (scoreB - scoreA == 1) "" else "s"}"
            else -> WinnerSide.TIE to "Match tied at $scoreA–$scoreB"
        }
    }
}
