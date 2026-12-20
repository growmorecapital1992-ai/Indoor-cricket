package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.BattingHand
import com.example.model.BowlingStyle
import com.example.model.CardTier
import com.example.model.DeliveryEvent
import com.example.model.DismissalType
import com.example.model.ExtrasType
import com.example.model.JsonCodec
import com.example.model.MatchRecord
import com.example.model.MatchStatus
import com.example.model.Player
import com.example.model.SeriesDefinition
import com.example.model.SeriesModeTag
import com.example.model.WicketInfo
import com.example.model.WinnerSide
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "players")
data class PlayerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val nickname: String,
    val photoPath: String?,
    val avatarColorHex: String,
    val primaryBowling: String,
    val battingHand: String,
    val manualTierOverride: String?,
    val createdAt: Long
) {
    fun toModel(): Player = Player(
        id = id,
        name = name,
        nickname = nickname,
        photoPath = photoPath,
        avatarColorHex = avatarColorHex,
        primaryBowling = runCatching { BowlingStyle.valueOf(primaryBowling) }.getOrDefault(BowlingStyle.FAST),
        battingHand = runCatching { BattingHand.valueOf(battingHand) }.getOrDefault(BattingHand.RIGHTY),
        manualTierOverride = manualTierOverride?.let { runCatching { CardTier.valueOf(it) }.getOrNull() },
        createdAt = createdAt
    )

    companion object {
        fun fromModel(p: Player): PlayerEntity = PlayerEntity(
            id = p.id,
            name = p.name,
            nickname = p.nickname,
            photoPath = p.photoPath,
            avatarColorHex = p.avatarColorHex,
            primaryBowling = p.primaryBowling.name,
            battingHand = p.battingHand.name,
            manualTierOverride = p.manualTierOverride?.name,
            createdAt = p.createdAt
        )
    }
}

@Entity(tableName = "series")
data class SeriesEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String,
    val description: String,
    val isBuiltIn: Boolean,
    val modeTag: String,
    val playerIdsJson: String,
    val rulesJson: String,
    val trophyJson: String,
    val createdAt: Long
) {
    fun toModel(): SeriesDefinition = SeriesDefinition(
        id = id,
        name = name,
        code = code,
        description = description,
        isBuiltIn = isBuiltIn,
        modeTag = runCatching { SeriesModeTag.valueOf(modeTag) }.getOrDefault(SeriesModeTag.CUSTOM),
        playerIds = JsonCodec.decodeStringList(playerIdsJson),
        rules = JsonCodec.decodeRules(rulesJson),
        trophy = JsonCodec.decodeTrophy(trophyJson),
        createdAt = createdAt
    )

    companion object {
        fun fromModel(s: SeriesDefinition): SeriesEntity = SeriesEntity(
            id = s.id,
            name = s.name,
            code = s.code,
            description = s.description,
            isBuiltIn = s.isBuiltIn,
            modeTag = s.modeTag.name,
            playerIdsJson = JsonCodec.encodeStringList(s.playerIds),
            rulesJson = JsonCodec.encodeRules(s.rules),
            trophyJson = JsonCodec.encodeTrophy(s.trophy),
            createdAt = s.createdAt
        )
    }
}

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey val id: String,
    val seriesId: String,
    val title: String,
    val teamAPlayerIdsJson: String,
    val teamBPlayerIdsJson: String,
    val rulesSnapshotJson: String,
    val battingFirstSide: String,
    val tossWinnerSide: String,
    val status: String,
    val currentInningsIndex: Int,
    val currentStrikerId: String,
    val currentNonStrikerId: String,
    val currentBowlerId: String,
    val selectedBowlingStyle: String,
    val winnerSide: String?,
    val summaryText: String,
    val createdAt: Long,
    val completedAt: Long?
) {
    fun toModel(): MatchRecord = MatchRecord(
        id = id,
        seriesId = seriesId,
        title = title,
        teamAPlayerIds = JsonCodec.decodeStringList(teamAPlayerIdsJson),
        teamBPlayerIds = JsonCodec.decodeStringList(teamBPlayerIdsJson),
        rulesSnapshot = JsonCodec.decodeRules(rulesSnapshotJson),
        battingFirstSide = battingFirstSide,
        tossWinnerSide = tossWinnerSide,
        status = runCatching { MatchStatus.valueOf(status) }.getOrDefault(MatchStatus.IN_PROGRESS),
        currentInningsIndex = currentInningsIndex,
        currentStrikerId = currentStrikerId,
        currentNonStrikerId = currentNonStrikerId,
        currentBowlerId = currentBowlerId,
        selectedBowlingStyle = runCatching { BowlingStyle.valueOf(selectedBowlingStyle) }.getOrDefault(BowlingStyle.FAST),
        winnerSide = winnerSide?.let { runCatching { WinnerSide.valueOf(it) }.getOrNull() },
        summaryText = summaryText,
        createdAt = createdAt,
        completedAt = completedAt
    )

    companion object {
        fun fromModel(m: MatchRecord): MatchEntity = MatchEntity(
            id = m.id,
            seriesId = m.seriesId,
            title = m.title,
            teamAPlayerIdsJson = JsonCodec.encodeStringList(m.teamAPlayerIds),
            teamBPlayerIdsJson = JsonCodec.encodeStringList(m.teamBPlayerIds),
            rulesSnapshotJson = JsonCodec.encodeRules(m.rulesSnapshot),
            battingFirstSide = m.battingFirstSide,
            tossWinnerSide = m.tossWinnerSide,
            status = m.status.name,
            currentInningsIndex = m.currentInningsIndex,
            currentStrikerId = m.currentStrikerId,
            currentNonStrikerId = m.currentNonStrikerId,
            currentBowlerId = m.currentBowlerId,
            selectedBowlingStyle = m.selectedBowlingStyle.name,
            winnerSide = m.winnerSide?.name,
            summaryText = m.summaryText,
            createdAt = m.createdAt,
            completedAt = m.completedAt
        )
    }
}

@Entity(tableName = "deliveries")
data class DeliveryEntity(
    @PrimaryKey val id: String,
    val matchId: String,
    val sequenceNumber: Int,
    val inningsIndex: Int,
    val overNumber: Int,
    val ballInOver: Int,
    val strikerId: String,
    val nonStrikerId: String,
    val bowlerId: String,
    val bowlingStyle: String,
    val battingHand: String,
    val runsOffBat: Int,
    val extrasType: String,
    val extrasRuns: Int,
    val countsAsLegalBall: Boolean,
    val strikeSwappedAfter: Boolean,
    val wicketDismissedId: String?,
    val wicketType: String?,
    val wicketFielderId: String?,
    val timestamp: Long
) {
    fun toModel(): DeliveryEvent = DeliveryEvent(
        id = id,
        matchId = matchId,
        sequenceNumber = sequenceNumber,
        inningsIndex = inningsIndex,
        overNumber = overNumber,
        ballInOver = ballInOver,
        strikerId = strikerId,
        nonStrikerId = nonStrikerId,
        bowlerId = bowlerId,
        bowlingStyle = runCatching { BowlingStyle.valueOf(bowlingStyle) }.getOrDefault(BowlingStyle.FAST),
        battingHand = runCatching { BattingHand.valueOf(battingHand) }.getOrDefault(BattingHand.RIGHTY),
        runsOffBat = runsOffBat,
        extrasType = runCatching { ExtrasType.valueOf(extrasType) }.getOrDefault(ExtrasType.NONE),
        extrasRuns = extrasRuns,
        countsAsLegalBall = countsAsLegalBall,
        strikeSwappedAfter = strikeSwappedAfter,
        wicket = run {
            val wId = wicketDismissedId
            val wType = wicketType
            if (!wId.isNullOrBlank() && !wType.isNullOrBlank()) {
                WicketInfo(
                    dismissedPlayerId = wId,
                    type = runCatching { DismissalType.valueOf(wType) }.getOrDefault(DismissalType.BOWLED),
                    fielderId = wicketFielderId
                )
            } else null
        },
        timestamp = timestamp
    )

    companion object {
        fun fromModel(d: DeliveryEvent): DeliveryEntity = DeliveryEntity(
            id = d.id,
            matchId = d.matchId,
            sequenceNumber = d.sequenceNumber,
            inningsIndex = d.inningsIndex,
            overNumber = d.overNumber,
            ballInOver = d.ballInOver,
            strikerId = d.strikerId,
            nonStrikerId = d.nonStrikerId,
            bowlerId = d.bowlerId,
            bowlingStyle = d.bowlingStyle.name,
            battingHand = d.battingHand.name,
            runsOffBat = d.runsOffBat,
            extrasType = d.extrasType.name,
            extrasRuns = d.extrasRuns,
            countsAsLegalBall = d.countsAsLegalBall,
            strikeSwappedAfter = d.strikeSwappedAfter,
            wicketDismissedId = d.wicket?.dismissedPlayerId,
            wicketType = d.wicket?.type?.name,
            wicketFielderId = d.wicket?.fielderId,
            timestamp = d.timestamp
        )
    }
}

@Dao
interface PlayerDao {
    @Query("SELECT * FROM players ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY createdAt ASC")
    suspend fun getAll(): List<PlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(player: PlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(players: List<PlayerEntity>)

    @Query("DELETE FROM players WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM players")
    suspend fun clearAll()
}

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAll(): Flow<List<SeriesEntity>>

    @Query("SELECT * FROM series ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getAll(): List<SeriesEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(series: SeriesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(series: List<SeriesEntity>)

    @Query("DELETE FROM series WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM series")
    suspend fun clearAll()
}

@Dao
interface MatchDao {
    @Query("SELECT * FROM matches ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches ORDER BY createdAt DESC")
    suspend fun getAll(): List<MatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(match: MatchEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(matches: List<MatchEntity>)

    @Query("DELETE FROM matches WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM matches")
    suspend fun clearAll()
}

@Dao
interface DeliveryDao {
    @Query("SELECT * FROM deliveries ORDER BY matchId ASC, sequenceNumber ASC")
    fun observeAll(): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM deliveries ORDER BY matchId ASC, sequenceNumber ASC")
    suspend fun getAll(): List<DeliveryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(delivery: DeliveryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(deliveries: List<DeliveryEntity>)

    @Query("DELETE FROM deliveries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM deliveries WHERE matchId = :matchId")
    suspend fun deleteForMatch(matchId: String)

    @Query("DELETE FROM deliveries")
    suspend fun clearAll()
}

@Database(
    entities = [PlayerEntity::class, SeriesEntity::class, MatchEntity::class, DeliveryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class IndoorCricketDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun seriesDao(): SeriesDao
    abstract fun matchDao(): MatchDao
    abstract fun deliveryDao(): DeliveryDao

    companion object {
        @Volatile
        private var INSTANCE: IndoorCricketDatabase? = null

        fun getInstance(context: Context): IndoorCricketDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    IndoorCricketDatabase::class.java,
                    "indoor_cricket_v1.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
