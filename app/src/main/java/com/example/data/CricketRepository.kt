package com.example.data

import com.example.model.BattingHand
import com.example.model.BowlingStyle
import com.example.model.DefaultPresets
import com.example.model.DeliveryEvent
import com.example.model.DismissalType
import com.example.model.ExtrasType
import com.example.model.JsonCodec
import com.example.model.MatchRecord
import com.example.model.MatchStatus
import com.example.model.Player
import com.example.model.SeriesDefinition
import com.example.model.WicketInfo
import com.example.model.WinnerSide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class CricketRepository(private val db: IndoorCricketDatabase) {

    val players: Flow<List<Player>> = db.playerDao().observeAll().map { list -> list.map { it.toModel() } }
    val series: Flow<List<SeriesDefinition>> = db.seriesDao().observeAll().map { list -> list.map { it.toModel() } }
    val matches: Flow<List<MatchRecord>> = db.matchDao().observeAll().map { list -> list.map { it.toModel() } }
    val deliveries: Flow<List<DeliveryEvent>> = db.deliveryDao().observeAll().map { list -> list.map { it.toModel() } }

    suspend fun ensureBuiltInSeries() {
        val existingIds = db.seriesDao().getAll().map { it.id }.toSet()
        val missing = DefaultPresets.builtInSeries().filter { it.id !in existingIds }
        if (missing.isNotEmpty()) {
            db.seriesDao().upsertAll(missing.map { SeriesEntity.fromModel(it) })
        }
    }

    suspend fun savePlayer(player: Player) {
        db.playerDao().upsert(PlayerEntity.fromModel(player))
    }

    suspend fun savePlayers(players: List<Player>) {
        db.playerDao().upsertAll(players.map { PlayerEntity.fromModel(it) })
        // Attach newly created players to built-in series if none assigned yet
        val allSeries = db.seriesDao().getAll().map { it.toModel() }
        val newIds = players.map { it.id }
        val updatedSeries = allSeries.filter { it.isBuiltIn }.map { s ->
            s.copy(playerIds = (s.playerIds + newIds).distinct())
        }
        if (updatedSeries.isNotEmpty()) {
            db.seriesDao().upsertAll(updatedSeries.map { SeriesEntity.fromModel(it) })
        }
    }

    suspend fun deletePlayer(playerId: String) {
        db.playerDao().deleteById(playerId)
        val allSeries = db.seriesDao().getAll().map { it.toModel() }
        val updated = allSeries.map { it.copy(playerIds = it.playerIds.filterNot { id -> id == playerId }) }
        db.seriesDao().upsertAll(updated.map { SeriesEntity.fromModel(it) })
    }

    suspend fun saveSeries(series: SeriesDefinition) {
        db.seriesDao().upsert(SeriesEntity.fromModel(series))
    }

    suspend fun deleteSeries(seriesId: String) {
        db.seriesDao().deleteById(seriesId)
    }

    suspend fun saveMatch(match: MatchRecord) {
        db.matchDao().upsert(MatchEntity.fromModel(match))
    }

    suspend fun deleteMatch(matchId: String) {
        db.deliveryDao().deleteForMatch(matchId)
        db.matchDao().deleteById(matchId)
    }

    suspend fun saveDelivery(delivery: DeliveryEvent) {
        db.deliveryDao().upsert(DeliveryEntity.fromModel(delivery))
    }

    suspend fun deleteDelivery(deliveryId: String) {
        db.deliveryDao().deleteById(deliveryId)
    }

    suspend fun clearAllAndReseedSeries() {
        db.deliveryDao().clearAll()
        db.matchDao().clearAll()
        db.playerDao().clearAll()
        db.seriesDao().clearAll()
        db.seriesDao().upsertAll(DefaultPresets.builtInSeries().map { SeriesEntity.fromModel(it) })
    }

    suspend fun loadDemoSquadAndMatches() {
        val now = System.currentTimeMillis()
        val p1 = Player(
            id = "demo_ayush",
            name = "Ayush",
            nickname = "Captain",
            avatarColorHex = "#F5C451",
            primaryBowling = BowlingStyle.FAST,
            battingHand = BattingHand.RIGHTY,
            createdAt = now - 50000
        )
        val p2 = Player(
            id = "demo_pankaj",
            name = "Pankaj",
            nickname = "Flash",
            avatarColorHex = "#27D17F",
            primaryBowling = BowlingStyle.SPIN,
            battingHand = BattingHand.RIGHTY,
            createdAt = now - 40000
        )
        val p3 = Player(
            id = "demo_siddharth",
            name = "Siddharth",
            nickname = "Sid",
            avatarColorHex = "#FF5468",
            primaryBowling = BowlingStyle.FAST,
            battingHand = BattingHand.RIGHTY,
            createdAt = now - 30000
        )
        val p4 = Player(
            id = "demo_kabir",
            name = "Kabir",
            nickname = "Twist",
            avatarColorHex = "#4DA3FF",
            primaryBowling = BowlingStyle.SPIN,
            battingHand = BattingHand.RIGHTY,
            createdAt = now - 20000
        )
        val demoPlayers = listOf(p1, p2, p3, p4)
        val demoIds = demoPlayers.map { it.id }

        ensureBuiltInSeries()
        db.playerDao().upsertAll(demoPlayers.map { PlayerEntity.fromModel(it) })

        val existingSeries = db.seriesDao().getAll().map { it.toModel() }
        val updatedSeries = existingSeries.map { s ->
            if (s.isBuiltIn) s.copy(playerIds = (s.playerIds + demoIds).distinct()) else s
        }
        db.seriesDao().upsertAll(updatedSeries.map { SeriesEntity.fromModel(it) })

        val builtIn = DefaultPresets.builtInSeries(demoIds).associateBy { it.id }

        // Sample Match 1: Legends of Legends (Ayush & Pankaj vs Siddharth & Kabir)
        val m1Id = "demo_match_legends_1"
        val m1 = MatchRecord(
            id = m1Id,
            seriesId = DefaultPresets.SERIES_LEGENDS_ID,
            title = "Ayush vs Siddharth",
            teamAPlayerIds = listOf(p1.id, p2.id),
            teamBPlayerIds = listOf(p3.id, p4.id),
            rulesSnapshot = builtIn.getValue(DefaultPresets.SERIES_LEGENDS_ID).rules,
            battingFirstSide = "A",
            tossWinnerSide = "A",
            status = MatchStatus.COMPLETED,
            currentInningsIndex = 1,
            winnerSide = WinnerSide.A,
            summaryText = "Ayush & Pankaj won by 4 runs",
            createdAt = now - 172_800_000L,
            completedAt = now - 171_000_000L
        )
        val m1Deliveries = buildSampleDeliveries(
            matchId = m1Id,
            baseTime = now - 172_800_000L,
            inn0Script = listOf(
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(0),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(0, ExtrasType.WIDE, 1, false),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p1.id, p3.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p1.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p1.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p1.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(0, wicket = DismissalType.CAUGHT),
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(2)
            ),
            inn1Script = listOf(
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(0),
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(0, wicket = DismissalType.EDGED_OUT),
                Triple(p4.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p4.id, p1.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(0),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(0, wicket = DismissalType.BOWLED)
            )
        )

        // Sample Match 2: Crick Baseballs (Leave Out + Bahaar Shot!)
        val m2Id = "demo_match_baseballs_1"
        val m2 = MatchRecord(
            id = m2Id,
            seriesId = DefaultPresets.SERIES_BASEBALLS_ID,
            title = "Pankaj vs Kabir",
            teamAPlayerIds = listOf(p2.id, p3.id),
            teamBPlayerIds = listOf(p4.id, p1.id),
            rulesSnapshot = builtIn.getValue(DefaultPresets.SERIES_BASEBALLS_ID).rules,
            battingFirstSide = "A",
            tossWinnerSide = "B",
            status = MatchStatus.COMPLETED,
            currentInningsIndex = 1,
            winnerSide = WinnerSide.B,
            summaryText = "Kabir & Ayush won by 2 runs",
            createdAt = now - 86_400_000L,
            completedAt = now - 84_600_000L
        )
        val m2Deliveries = buildSampleDeliveries(
            matchId = m2Id,
            baseTime = now - 86_400_000L,
            inn0Script = listOf(
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(0, ExtrasType.WIDE, 1, true),
                Triple(p2.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(0, wicket = DismissalType.LEAVE_OUT),
                Triple(p3.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p3.id, p4.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p3.id, p1.id, BowlingStyle.FAST) to DeliverySpec(0, wicket = DismissalType.OUT_OF_PLAY)
            ),
            inn1Script = listOf(
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p4.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p4.id, p3.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p4.id, p3.id, BowlingStyle.FAST) to DeliverySpec(2)
            )
        )

        // Sample Match 3: Singles Champion (Solo Duel)
        val m3Id = "demo_match_singles_1"
        val m3 = MatchRecord(
            id = m3Id,
            seriesId = DefaultPresets.SERIES_SINGLES_ID,
            title = "Ayush vs Pankaj (Solo)",
            teamAPlayerIds = listOf(p1.id),
            teamBPlayerIds = listOf(p2.id),
            rulesSnapshot = builtIn.getValue(DefaultPresets.SERIES_SINGLES_ID).rules,
            battingFirstSide = "A",
            tossWinnerSide = "A",
            status = MatchStatus.COMPLETED,
            currentInningsIndex = 1,
            winnerSide = WinnerSide.A,
            summaryText = "Ayush won by 3 runs",
            createdAt = now - 21_600_000L,
            completedAt = now - 19_800_000L
        )
        val m3Deliveries = buildSampleDeliveries(
            matchId = m3Id,
            baseTime = now - 21_600_000L,
            inn0Script = listOf(
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(0),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p1.id, p2.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p1.id, p2.id, BowlingStyle.FAST) to DeliverySpec(0, wicket = DismissalType.LBW)
            ),
            inn1Script = listOf(
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(2),
                Triple(p2.id, p1.id, BowlingStyle.FAST) to DeliverySpec(1),
                Triple(p2.id, p1.id, BowlingStyle.SPIN) to DeliverySpec(2),
                Triple(p2.id, p1.id, BowlingStyle.SPIN) to DeliverySpec(1),
                Triple(p2.id, p1.id, BowlingStyle.SPIN) to DeliverySpec(0, wicket = DismissalType.RUN_OUT)
            )
        )

        db.matchDao().upsertAll(listOf(m1, m2, m3).map { MatchEntity.fromModel(it) })
        db.deliveryDao().upsertAll((m1Deliveries + m2Deliveries + m3Deliveries).map { DeliveryEntity.fromModel(it) })
    }

    private data class DeliverySpec(
        val runs: Int,
        val extra: ExtrasType = ExtrasType.NONE,
        val extraRuns: Int = 0,
        val legal: Boolean = true,
        val wicket: DismissalType? = null
    )

    private fun buildSampleDeliveries(
        matchId: String,
        baseTime: Long,
        inn0Script: List<Pair<Triple<String, String, BowlingStyle>, DeliverySpec>>,
        inn1Script: List<Pair<Triple<String, String, BowlingStyle>, DeliverySpec>>
    ): List<DeliveryEvent> {
        val result = mutableListOf<DeliveryEvent>()
        var seq = 1
        listOf(0 to inn0Script, 1 to inn1Script).forEach { (inn, script) ->
            var legalCount = 0
            script.forEachIndexed { idx, (who, spec) ->
                val over = legalCount / 6
                val ballInOver = (legalCount % 6) + 1
                result.add(
                    DeliveryEvent(
                        id = "${matchId}_${seq}",
                        matchId = matchId,
                        sequenceNumber = seq,
                        inningsIndex = inn,
                        overNumber = over,
                        ballInOver = ballInOver,
                        strikerId = who.first,
                        nonStrikerId = "",
                        bowlerId = who.second,
                        bowlingStyle = who.third,
                        battingHand = BattingHand.RIGHTY,
                        runsOffBat = spec.runs,
                        extrasType = spec.extra,
                        extrasRuns = spec.extraRuns,
                        countsAsLegalBall = spec.legal,
                        strikeSwappedAfter = false,
                        wicket = spec.wicket?.let { WicketInfo(who.first, it) },
                        timestamp = baseTime + seq * 15_000L
                    )
                )
                if (spec.legal) legalCount++
                seq++
            }
        }
        return result
    }

    suspend fun exportJsonBackup(): String {
        val players = db.playerDao().getAll()
        val series = db.seriesDao().getAll()
        val matches = db.matchDao().getAll()
        val deliveries = db.deliveryDao().getAll()

        val root = JSONObject().apply {
            put("schemaVersion", 1)
            put("exportedAt", System.currentTimeMillis())
            put("players", JSONArray().apply {
                players.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("nickname", p.nickname)
                        put("photoPath", p.photoPath ?: JSONObject.NULL)
                        put("avatarColorHex", p.avatarColorHex)
                        put("primaryBowling", p.primaryBowling)
                        put("battingHand", p.battingHand)
                        put("manualTierOverride", p.manualTierOverride ?: JSONObject.NULL)
                        put("createdAt", p.createdAt)
                    })
                }
            })
            put("series", JSONArray().apply {
                series.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("code", s.code)
                        put("description", s.description)
                        put("isBuiltIn", s.isBuiltIn)
                        put("modeTag", s.modeTag)
                        put("playerIdsJson", s.playerIdsJson)
                        put("rulesJson", s.rulesJson)
                        put("trophyJson", s.trophyJson)
                        put("createdAt", s.createdAt)
                    })
                }
            })
            put("matches", JSONArray().apply {
                matches.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("seriesId", m.seriesId)
                        put("title", m.title)
                        put("teamAPlayerIdsJson", m.teamAPlayerIdsJson)
                        put("teamBPlayerIdsJson", m.teamBPlayerIdsJson)
                        put("rulesSnapshotJson", m.rulesSnapshotJson)
                        put("battingFirstSide", m.battingFirstSide)
                        put("tossWinnerSide", m.tossWinnerSide)
                        put("status", m.status)
                        put("currentInningsIndex", m.currentInningsIndex)
                        put("currentStrikerId", m.currentStrikerId)
                        put("currentNonStrikerId", m.currentNonStrikerId)
                        put("currentBowlerId", m.currentBowlerId)
                        put("selectedBowlingStyle", m.selectedBowlingStyle)
                        put("winnerSide", m.winnerSide ?: JSONObject.NULL)
                        put("summaryText", m.summaryText)
                        put("createdAt", m.createdAt)
                        put("completedAt", m.completedAt ?: JSONObject.NULL)
                    })
                }
            })
            put("deliveries", JSONArray().apply {
                deliveries.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("matchId", d.matchId)
                        put("sequenceNumber", d.sequenceNumber)
                        put("inningsIndex", d.inningsIndex)
                        put("overNumber", d.overNumber)
                        put("ballInOver", d.ballInOver)
                        put("strikerId", d.strikerId)
                        put("nonStrikerId", d.nonStrikerId)
                        put("bowlerId", d.bowlerId)
                        put("bowlingStyle", d.bowlingStyle)
                        put("battingHand", d.battingHand)
                        put("runsOffBat", d.runsOffBat)
                        put("extrasType", d.extrasType)
                        put("extrasRuns", d.extrasRuns)
                        put("countsAsLegalBall", d.countsAsLegalBall)
                        put("strikeSwappedAfter", d.strikeSwappedAfter)
                        put("wicketDismissedId", d.wicketDismissedId ?: JSONObject.NULL)
                        put("wicketType", d.wicketType ?: JSONObject.NULL)
                        put("wicketFielderId", d.wicketFielderId ?: JSONObject.NULL)
                        put("timestamp", d.timestamp)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importJsonBackup(jsonString: String): Result<String> = runCatching {
        val root = JSONObject(jsonString)
        val playersArr = root.optJSONArray("players") ?: JSONArray()
        val seriesArr = root.optJSONArray("series") ?: JSONArray()
        val matchesArr = root.optJSONArray("matches") ?: JSONArray()
        val deliveriesArr = root.optJSONArray("deliveries") ?: JSONArray()

        val players = (0 until playersArr.length()).map { i ->
            val o = playersArr.getJSONObject(i)
            PlayerEntity(
                id = o.optString("id", UUID.randomUUID().toString()),
                name = o.optString("name", "Player"),
                nickname = o.optString("nickname", ""),
                photoPath = if (o.isNull("photoPath")) null else o.optString("photoPath"),
                avatarColorHex = o.optString("avatarColorHex", "#F5C451"),
                primaryBowling = o.optString("primaryBowling", "FAST"),
                battingHand = o.optString("battingHand", "RIGHTY"),
                manualTierOverride = if (o.isNull("manualTierOverride")) null else o.optString("manualTierOverride"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val series = (0 until seriesArr.length()).map { i ->
            val o = seriesArr.getJSONObject(i)
            SeriesEntity(
                id = o.optString("id", UUID.randomUUID().toString()),
                name = o.optString("name", "Series"),
                code = o.optString("code", "SR"),
                description = o.optString("description", ""),
                isBuiltIn = o.optBoolean("isBuiltIn", false),
                modeTag = o.optString("modeTag", "CUSTOM"),
                playerIdsJson = o.optString("playerIdsJson", "[]"),
                rulesJson = o.optString("rulesJson", JsonCodec.encodeRules(DefaultPresets.builtInSeries().first().rules)),
                trophyJson = o.optString("trophyJson", JsonCodec.encodeTrophy(DefaultPresets.builtInSeries().first().trophy)),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val matches = (0 until matchesArr.length()).map { i ->
            val o = matchesArr.getJSONObject(i)
            MatchEntity(
                id = o.optString("id", UUID.randomUUID().toString()),
                seriesId = o.optString("seriesId", DefaultPresets.SERIES_LEGENDS_ID),
                title = o.optString("title", "Match"),
                teamAPlayerIdsJson = o.optString("teamAPlayerIdsJson", "[]"),
                teamBPlayerIdsJson = o.optString("teamBPlayerIdsJson", "[]"),
                rulesSnapshotJson = o.optString("rulesSnapshotJson", JsonCodec.encodeRules(DefaultPresets.builtInSeries().first().rules)),
                battingFirstSide = o.optString("battingFirstSide", "A"),
                tossWinnerSide = o.optString("tossWinnerSide", "A"),
                status = o.optString("status", "COMPLETED"),
                currentInningsIndex = o.optInt("currentInningsIndex", 0),
                currentStrikerId = o.optString("currentStrikerId", ""),
                currentNonStrikerId = o.optString("currentNonStrikerId", ""),
                currentBowlerId = o.optString("currentBowlerId", ""),
                selectedBowlingStyle = o.optString("selectedBowlingStyle", "FAST"),
                winnerSide = if (o.isNull("winnerSide")) null else o.optString("winnerSide"),
                summaryText = o.optString("summaryText", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
            )
        }
        val deliveries = (0 until deliveriesArr.length()).map { i ->
            val o = deliveriesArr.getJSONObject(i)
            DeliveryEntity(
                id = o.optString("id", UUID.randomUUID().toString()),
                matchId = o.optString("matchId"),
                sequenceNumber = o.optInt("sequenceNumber", i + 1),
                inningsIndex = o.optInt("inningsIndex", 0),
                overNumber = o.optInt("overNumber", 0),
                ballInOver = o.optInt("ballInOver", 1),
                strikerId = o.optString("strikerId"),
                nonStrikerId = o.optString("nonStrikerId"),
                bowlerId = o.optString("bowlerId"),
                bowlingStyle = o.optString("bowlingStyle", "FAST"),
                battingHand = o.optString("battingHand", "RIGHTY"),
                runsOffBat = o.optInt("runsOffBat", 0),
                extrasType = o.optString("extrasType", "NONE"),
                extrasRuns = o.optInt("extrasRuns", 0),
                countsAsLegalBall = o.optBoolean("countsAsLegalBall", true),
                strikeSwappedAfter = o.optBoolean("strikeSwappedAfter", false),
                wicketDismissedId = if (o.isNull("wicketDismissedId")) null else o.optString("wicketDismissedId"),
                wicketType = if (o.isNull("wicketType")) null else o.optString("wicketType"),
                wicketFielderId = if (o.isNull("wicketFielderId")) null else o.optString("wicketFielderId"),
                timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        }

        if (series.isNotEmpty()) db.seriesDao().upsertAll(series)
        if (players.isNotEmpty()) db.playerDao().upsertAll(players)
        if (matches.isNotEmpty()) db.matchDao().upsertAll(matches)
        if (deliveries.isNotEmpty()) db.deliveryDao().upsertAll(deliveries)
        ensureBuiltInSeries()

        "Imported ${players.size} players, ${series.size} series, ${matches.size} matches."
    }
}
