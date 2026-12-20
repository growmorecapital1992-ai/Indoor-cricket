package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class BowlingStyle(val label: String, val shortCode: String) {
    FAST("Fast", "F"),
    SPIN("Spin", "S")
}

enum class BattingHand(val label: String) {
    RIGHTY("Righty"),
    LEFTY("Lefty")
}

enum class StrikeBehavior(val label: String, val shortLabel: String, val description: String) {
    NO_ROTATION_INDOOR(
        "Indoor Return",
        "Return",
        "Single stays on strike by default (manual swap anytime)"
    ),
    AUTO_ROTATE_SINGLE(
        "Auto Rotate",
        "Rotate",
        "Odd runs swap striker and non-striker automatically"
    ),
    SOLO_BATTER(
        "Singles Solo",
        "Solo",
        "One batter faces continuous bowling without a partner"
    )
}

enum class DismissalType(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val creditsBowler: Boolean
) {
    BOWLED("Bowled", "B", "Ball hit the stumps", true),
    CAUGHT("Catch Out", "C", "Caught cleanly off the bat", true),
    EDGED_OUT("Edged Out", "EDG", "Edge dismissal off bat", true),
    OUT_OF_PLAY("Bahaar Shot", "OUT", "Hit outside playing area", true),
    LEAVE_OUT("Leave Out", "LO", "Ball left outside play / no contact", true),
    RUN_OUT("Run Out", "RO", "Out short of crease", false),
    LBW("LBW", "LBW", "Leg before wicket", true),
    RETIRED("Retired", "RET", "Voluntary retire / innings end", false)
}

enum class ExtrasType(val label: String, val shortLabel: String) {
    NONE("Bat", ""),
    WIDE("Wide", "Wd"),
    NO_BALL("No Ball", "Nb"),
    BYE("Bye", "B"),
    LEG_BYE("Leg Bye", "Lb")
}

enum class SeriesModeTag(val label: String) {
    LEGENDS_OF_LEGENDS("Legends"),
    CRICK_BASEBALLS("Crick Baseballs"),
    SINGLES_CHAMPION("Singles Solo"),
    CUSTOM("Custom")
}

enum class TrophyVariant(val label: String, val accentHex: String) {
    LEGENDS("Gold Wings", "#F5C451"),
    BASEBALLS("Crimson Seam", "#FF5468"),
    SINGLES("Emerald Spire", "#27D17F"),
    CUSTOM("Sapphire Cup", "#4DA3FF")
}

enum class CardTier(val label: String) {
    BRONZE("Rookie Bronze"),
    SILVER("Club Silver"),
    GOLD("Pro Gold"),
    LEGEND("All-Time Legend")
}

enum class MatchStatus {
    IN_PROGRESS,
    COMPLETED
}

enum class WinnerSide {
    A, B, TIE
}

data class MilestoneConfig(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val shortLabel: String,
    val thresholdRuns: Int,
    val overBasis: Int? = null,
    val badgeColorHex: String = "#F5C451"
)

data class SeriesRules(
    val oversLimit: Int? = 6,
    val allowNoLimitToggle: Boolean = true,
    val defaultStrikeBehavior: StrikeBehavior = StrikeBehavior.NO_ROTATION_INDOOR,
    val widesCountAsBall: Boolean = false,
    val noBallsCountAsBall: Boolean = false,
    val leaveWithoutContactIsOut: Boolean = false,
    val trackBowlingSplit: Boolean = true,
    val defaultBattingHand: BattingHand = BattingHand.RIGHTY,
    val milestones: List<MilestoneConfig> = DefaultPresets.defaultMilestones(),
    val pointsPerWin: Int = 2,
    val pointsPerTie: Int = 1
)

data class TrophyAsset(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val variant: TrophyVariant = TrophyVariant.CUSTOM,
    val accentHex: String = variant.accentHex,
    val createdAt: Long = System.currentTimeMillis()
)

data class SeriesDefinition(
    val id: String,
    val name: String,
    val code: String,
    val description: String,
    val isBuiltIn: Boolean,
    val modeTag: SeriesModeTag,
    val playerIds: List<String>,
    val rules: SeriesRules,
    val trophy: TrophyAsset,
    val createdAt: Long = System.currentTimeMillis()
)

data class Player(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val nickname: String = "",
    val photoPath: String? = null,
    val avatarColorHex: String = "#F5C451",
    val primaryBowling: BowlingStyle = BowlingStyle.FAST,
    val battingHand: BattingHand = BattingHand.RIGHTY,
    val manualTierOverride: CardTier? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class WicketInfo(
    val dismissedPlayerId: String,
    val type: DismissalType,
    val fielderId: String? = null
)

data class DeliveryEvent(
    val id: String = UUID.randomUUID().toString(),
    val matchId: String,
    val sequenceNumber: Int,
    val inningsIndex: Int,
    val overNumber: Int,
    val ballInOver: Int,
    val strikerId: String,
    val nonStrikerId: String,
    val bowlerId: String,
    val bowlingStyle: BowlingStyle,
    val battingHand: BattingHand,
    val runsOffBat: Int,
    val extrasType: ExtrasType = ExtrasType.NONE,
    val extrasRuns: Int = 0,
    val countsAsLegalBall: Boolean = true,
    val strikeSwappedAfter: Boolean = false,
    val wicket: WicketInfo? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    val totalRuns: Int get() = runsOffBat + extrasRuns
    val runsChargedToBowler: Int
        get() = when (extrasType) {
            ExtrasType.BYE, ExtrasType.LEG_BYE -> 0
            else -> runsOffBat + extrasRuns
        }
}

data class MatchRecord(
    val id: String = UUID.randomUUID().toString(),
    val seriesId: String,
    val title: String,
    val teamAPlayerIds: List<String>,
    val teamBPlayerIds: List<String>,
    val rulesSnapshot: SeriesRules,
    val battingFirstSide: String = "A",
    val tossWinnerSide: String = "A",
    val status: MatchStatus = MatchStatus.IN_PROGRESS,
    val currentInningsIndex: Int = 0,
    val currentStrikerId: String = "",
    val currentNonStrikerId: String = "",
    val currentBowlerId: String = "",
    val selectedBowlingStyle: BowlingStyle = BowlingStyle.FAST,
    val winnerSide: WinnerSide? = null,
    val summaryText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
) {
    val allPlayerIds: List<String> get() = (teamAPlayerIds + teamBPlayerIds).distinct()
    fun battingTeamFor(inningsIndex: Int): List<String> {
        val aBatsFirst = battingFirstSide == "A"
        return if ((inningsIndex == 0) == aBatsFirst) teamAPlayerIds else teamBPlayerIds
    }
    fun bowlingTeamFor(inningsIndex: Int): List<String> {
        val aBatsFirst = battingFirstSide == "A"
        return if ((inningsIndex == 0) == aBatsFirst) teamBPlayerIds else teamAPlayerIds
    }
}

data class BowlingSplitStats(
    val balls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val wides: Int = 0,
    val dots: Int = 0,
    val bestWickets: Int = 0,
    val bestRuns: Int = Int.MAX_VALUE
) {
    val economy: Double
        get() = if (balls > 0) runsConceded.toDouble() / (balls.toDouble() / 6.0) else 0.0
    val oversText: String
        get() = "${balls / 6}.${balls % 6}"
    val bestFiguresText: String
        get() = if (bestWickets > 0 || bestRuns < Int.MAX_VALUE) {
            "$bestWickets/${if (bestRuns == Int.MAX_VALUE) 0 else bestRuns}"
        } else {
            "—"
        }
}

data class BattingStats(
    val matches: Int = 0,
    val innings: Int = 0,
    val notOuts: Int = 0,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val singles: Int = 0,
    val twos: Int = 0,
    val dots: Int = 0,
    val highestScore: Int = 0,
    val highestNotOut: Boolean = false,
    val milestonesHit: Map<String, Int> = emptyMap()
) {
    val dismissals: Int get() = (innings - notOuts).coerceAtLeast(0)
    val averageText: String
        get() = when {
            innings == 0 -> "—"
            dismissals == 0 -> "$runs*"
            else -> String.format(java.util.Locale.US, "%.1f", runs.toDouble() / dismissals.toDouble())
        }
    val strikeRate: Double
        get() = if (balls > 0) (runs.toDouble() / balls.toDouble()) * 100.0 else 0.0
    val strikeRateText: String
        get() = if (balls > 0) String.format(java.util.Locale.US, "%.1f", strikeRate) else "0.0"
    val highestScoreText: String
        get() = if (innings > 0) "$highestScore${if (highestNotOut) "*" else ""}" else "—"
    val totalMilestones: Int
        get() = milestonesHit.values.sum()
}

data class BowlingStats(
    val innings: Int = 0,
    val balls: Int = 0,
    val runsConceded: Int = 0,
    val wickets: Int = 0,
    val wides: Int = 0,
    val dots: Int = 0,
    val bestWickets: Int = 0,
    val bestRuns: Int = Int.MAX_VALUE,
    val byStyle: Map<BowlingStyle, BowlingSplitStats> = mapOf(
        BowlingStyle.FAST to BowlingSplitStats(),
        BowlingStyle.SPIN to BowlingSplitStats()
    )
) {
    val economy: Double
        get() = if (balls > 0) runsConceded.toDouble() / (balls.toDouble() / 6.0) else 0.0
    val economyText: String
        get() = if (balls > 0) String.format(java.util.Locale.US, "%.2f", economy) else "0.00"
    val averageText: String
        get() = if (wickets > 0) String.format(java.util.Locale.US, "%.1f", runsConceded.toDouble() / wickets.toDouble()) else "—"
    val oversText: String
        get() = "${balls / 6}.${balls % 6}"
    val bestFiguresText: String
        get() = if (innings > 0 && (bestWickets > 0 || bestRuns < Int.MAX_VALUE)) {
            "$bestWickets/${if (bestRuns == Int.MAX_VALUE) 0 else bestRuns}"
        } else {
            "—"
        }
}

data class AggregatedPlayerStats(
    val playerId: String,
    val scopeId: String, // "CAREER" or seriesId
    val batting: BattingStats = BattingStats(),
    val bowling: BowlingStats = BowlingStats(),
    val wins: Int = 0,
    val losses: Int = 0,
    val ties: Int = 0,
    val points: Int = 0,
    val trophyPatches: List<TrophyPatch> = emptyList()
) {
    val winPct: Int
        get() = if (batting.matches > 0) ((wins * 100.0) / batting.matches).toInt() else 0

    val autoTier: CardTier
        get() {
            val score = batting.matches * 2 + batting.totalMilestones * 4 + wins * 2 + bowling.wickets
            return when {
                score >= 28 || batting.matches >= 12 -> CardTier.LEGEND
                score >= 16 || batting.matches >= 6 -> CardTier.GOLD
                score >= 6 || batting.matches >= 3 -> CardTier.SILVER
                else -> CardTier.BRONZE
            }
        }
}

data class TrophyPatch(
    val seriesId: String,
    val seriesCode: String,
    val variant: TrophyVariant,
    val accentHex: String
)

data class HeadToHeadStats(
    val batterId: String,
    val bowlerId: String,
    val balls: Int = 0,
    val runs: Int = 0,
    val dismissals: Int = 0,
    val dots: Int = 0,
    val fastRuns: Int = 0,
    val fastBalls: Int = 0,
    val fastDismissals: Int = 0,
    val spinRuns: Int = 0,
    val spinBalls: Int = 0,
    val spinDismissals: Int = 0
) {
    val dotPct: Int get() = if (balls > 0) ((dots * 100.0) / balls).toInt() else 0
    val strikeRate: Double get() = if (balls > 0) (runs * 100.0) / balls else 0.0
}

data class PlayerMatchPerformance(
    val matchId: String,
    val seriesId: String,
    val matchTitle: String,
    val dateMillis: Long,
    val runsScored: Int,
    val ballsFaced: Int,
    val wasOut: Boolean,
    val dismissalLabel: String?,
    val wicketsTaken: Int,
    val runsConceded: Int,
    val ballsBowled: Int,
    val resultLabel: String,
    val mvpPoints: Double
)

data class MvpEntry(
    val playerId: String,
    val points: Double,
    val runs: Int,
    val ballsFaced: Int,
    val wickets: Int,
    val runsConceded: Int,
    val ballsBowled: Int
)

object DefaultPresets {
    const val SERIES_LEGENDS_ID = "series_legends_of_legends"
    const val SERIES_BASEBALLS_ID = "series_crick_baseballs"
    const val SERIES_SINGLES_ID = "series_singles_champion"

    val avatarPalette = listOf(
        "#F5C451", // Gold
        "#27D17F", // Emerald
        "#FF5468", // Crimson
        "#4DA3FF", // Sapphire
        "#FF9F43", // Amber
        "#B084FF", // Violet
        "#2CE5D4"  // Teal
    )

    fun defaultMilestones(): List<MilestoneConfig> = listOf(
        MilestoneConfig(
            id = "ms_3ov_half",
            label = "3-Over Half-Ton",
            shortLabel = "3-Ov 25",
            thresholdRuns = 25,
            overBasis = 3,
            badgeColorHex = "#27D17F"
        ),
        MilestoneConfig(
            id = "ms_6ov_full",
            label = "6-Over Full Ton",
            shortLabel = "6-Ov 50",
            thresholdRuns = 50,
            overBasis = 6,
            badgeColorHex = "#F5C451"
        )
    )

    fun builtInSeries(initialPlayerIds: List<String> = emptyList()): List<SeriesDefinition> = listOf(
        SeriesDefinition(
            id = SERIES_LEGENDS_ID,
            name = "Legends of Legends",
            code = "LOL",
            description = "Flagship indoor showdown with Fast/Spin splits, 3-Over & 6-Over milestones, and flexible overs or No Limit.",
            isBuiltIn = true,
            modeTag = SeriesModeTag.LEGENDS_OF_LEGENDS,
            playerIds = initialPlayerIds,
            rules = SeriesRules(
                oversLimit = 6,
                allowNoLimitToggle = true,
                defaultStrikeBehavior = StrikeBehavior.NO_ROTATION_INDOOR,
                widesCountAsBall = false,
                noBallsCountAsBall = false,
                leaveWithoutContactIsOut = false,
                trackBowlingSplit = true,
                defaultBattingHand = BattingHand.RIGHTY,
                milestones = defaultMilestones()
            ),
            trophy = TrophyAsset(
                id = "trophy_legends",
                title = "Legends Twin-Wing Cup",
                variant = TrophyVariant.LEGENDS,
                accentHex = "#F5C451"
            )
        ),
        SeriesDefinition(
            id = SERIES_BASEBALLS_ID,
            name = "Crick Baseballs",
            code = "CB",
            description = "High-aggression indoor format: leaving a ball outside play without contact is OUT, and wides count as legal balls.",
            isBuiltIn = true,
            modeTag = SeriesModeTag.CRICK_BASEBALLS,
            playerIds = initialPlayerIds,
            rules = SeriesRules(
                oversLimit = 4,
                allowNoLimitToggle = true,
                defaultStrikeBehavior = StrikeBehavior.NO_ROTATION_INDOOR,
                widesCountAsBall = true,
                noBallsCountAsBall = false,
                leaveWithoutContactIsOut = true,
                trackBowlingSplit = true,
                defaultBattingHand = BattingHand.RIGHTY,
                milestones = listOf(
                    MilestoneConfig(
                        id = "ms_cb_20",
                        label = "Slugger 20",
                        shortLabel = "20*",
                        thresholdRuns = 20,
                        overBasis = 2,
                        badgeColorHex = "#FF5468"
                    ),
                    MilestoneConfig(
                        id = "ms_cb_40",
                        label = "Home Run 40",
                        shortLabel = "40*",
                        thresholdRuns = 40,
                        overBasis = 4,
                        badgeColorHex = "#F5C451"
                    )
                )
            ),
            trophy = TrophyAsset(
                id = "trophy_baseballs",
                title = "Crimson Seam Trophy",
                variant = TrophyVariant.BASEBALLS,
                accentHex = "#FF5468"
            )
        ),
        SeriesDefinition(
            id = SERIES_SINGLES_ID,
            name = "Singles Champion",
            code = "SC",
            description = "Solo batter endurance duel built for 2–7 player indoor rotations with No-Limit continuous bowling.",
            isBuiltIn = true,
            modeTag = SeriesModeTag.SINGLES_CHAMPION,
            playerIds = initialPlayerIds,
            rules = SeriesRules(
                oversLimit = null,
                allowNoLimitToggle = true,
                defaultStrikeBehavior = StrikeBehavior.SOLO_BATTER,
                widesCountAsBall = false,
                noBallsCountAsBall = false,
                leaveWithoutContactIsOut = false,
                trackBowlingSplit = true,
                defaultBattingHand = BattingHand.RIGHTY,
                milestones = listOf(
                    MilestoneConfig(
                        id = "ms_sc_15",
                        label = "Solo Streak 15",
                        shortLabel = "15+",
                        thresholdRuns = 15,
                        overBasis = 3,
                        badgeColorHex = "#27D17F"
                    ),
                    MilestoneConfig(
                        id = "ms_sc_30",
                        label = "Iron Solo 30",
                        shortLabel = "30+",
                        thresholdRuns = 30,
                        overBasis = 6,
                        badgeColorHex = "#F5C451"
                    )
                )
            ),
            trophy = TrophyAsset(
                id = "trophy_singles",
                title = "Emerald Striker Spire",
                variant = TrophyVariant.SINGLES,
                accentHex = "#27D17F"
            )
        )
    )
}

object JsonCodec {
    fun encodeStringList(list: List<String>): String = JSONArray(list).toString()

    fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
    }

    fun encodeMilestones(list: List<MilestoneConfig>): JSONArray {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("label", m.label)
                    put("shortLabel", m.shortLabel)
                    put("thresholdRuns", m.thresholdRuns)
                    if (m.overBasis != null) put("overBasis", m.overBasis)
                    put("badgeColorHex", m.badgeColorHex)
                }
            )
        }
        return arr
    }

    fun decodeMilestones(arr: JSONArray?): List<MilestoneConfig> {
        if (arr == null || arr.length() == 0) return DefaultPresets.defaultMilestones()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            MilestoneConfig(
                id = o.optString("id", UUID.randomUUID().toString()),
                label = o.optString("label", "Milestone"),
                shortLabel = o.optString("shortLabel", "MS"),
                thresholdRuns = o.optInt("thresholdRuns", 25),
                overBasis = if (o.has("overBasis") && !o.isNull("overBasis")) o.optInt("overBasis") else null,
                badgeColorHex = o.optString("badgeColorHex", "#F5C451")
            )
        }
    }

    fun encodeRules(rules: SeriesRules): String = JSONObject().apply {
        if (rules.oversLimit != null) put("oversLimit", rules.oversLimit) else put("oversLimit", JSONObject.NULL)
        put("allowNoLimitToggle", rules.allowNoLimitToggle)
        put("defaultStrikeBehavior", rules.defaultStrikeBehavior.name)
        put("widesCountAsBall", rules.widesCountAsBall)
        put("noBallsCountAsBall", rules.noBallsCountAsBall)
        put("leaveWithoutContactIsOut", rules.leaveWithoutContactIsOut)
        put("trackBowlingSplit", rules.trackBowlingSplit)
        put("defaultBattingHand", rules.defaultBattingHand.name)
        put("milestones", encodeMilestones(rules.milestones))
        put("pointsPerWin", rules.pointsPerWin)
        put("pointsPerTie", rules.pointsPerTie)
    }.toString()

    fun decodeRules(raw: String): SeriesRules {
        val o = JSONObject(raw)
        return SeriesRules(
            oversLimit = if (o.has("oversLimit") && !o.isNull("oversLimit")) o.optInt("oversLimit") else null,
            allowNoLimitToggle = o.optBoolean("allowNoLimitToggle", true),
            defaultStrikeBehavior = runCatching {
                StrikeBehavior.valueOf(o.optString("defaultStrikeBehavior"))
            }.getOrDefault(StrikeBehavior.NO_ROTATION_INDOOR),
            widesCountAsBall = o.optBoolean("widesCountAsBall", false),
            noBallsCountAsBall = o.optBoolean("noBallsCountAsBall", false),
            leaveWithoutContactIsOut = o.optBoolean("leaveWithoutContactIsOut", false),
            trackBowlingSplit = o.optBoolean("trackBowlingSplit", true),
            defaultBattingHand = runCatching {
                BattingHand.valueOf(o.optString("defaultBattingHand"))
            }.getOrDefault(BattingHand.RIGHTY),
            milestones = decodeMilestones(o.optJSONArray("milestones")),
            pointsPerWin = o.optInt("pointsPerWin", 2),
            pointsPerTie = o.optInt("pointsPerTie", 1)
        )
    }

    fun encodeTrophy(trophy: TrophyAsset): String = JSONObject().apply {
        put("id", trophy.id)
        put("title", trophy.title)
        put("variant", trophy.variant.name)
        put("accentHex", trophy.accentHex)
        put("createdAt", trophy.createdAt)
    }.toString()

    fun decodeTrophy(raw: String): TrophyAsset {
        val o = JSONObject(raw)
        val variant = runCatching { TrophyVariant.valueOf(o.optString("variant")) }.getOrDefault(TrophyVariant.CUSTOM)
        return TrophyAsset(
            id = o.optString("id", UUID.randomUUID().toString()),
            title = o.optString("title", "Championship Cup"),
            variant = variant,
            accentHex = o.optString("accentHex", variant.accentHex),
            createdAt = o.optLong("createdAt", System.currentTimeMillis())
        )
    }
}
