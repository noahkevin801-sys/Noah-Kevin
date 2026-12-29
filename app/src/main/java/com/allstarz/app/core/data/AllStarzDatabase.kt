package com.allstarz.app.core.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "game_save")
data class GameSaveEntity(
    @PrimaryKey val slotId: String = "primary",
    val playerId: String,
    val saveVersion: Int,
    val payloadJson: String,
    val updatedAt: Long
)

@Entity(tableName = "finance_entries")
data class FinanceEntryEntity(
    @PrimaryKey val id: String,
    val week: Int,
    val dayOffset: Int,
    val label: String,
    val category: String,
    val amount: Long
)

@Entity(tableName = "industry_events")
data class IndustryEventEntity(
    @PrimaryKey val id: String,
    val type: String,
    val origin: String,
    val dayOffset: Int,
    val week: Int,
    val timestampMs: Long,
    val dedupeKey: String?,
    val summary: String,
    val status: String
)

@Entity(tableName = "drama_history")
data class DramaHistoryEntity(
    @PrimaryKey val eventId: String,
    val type: String,
    val title: String,
    val hashtag: String,
    val severity: Int,
    val outcome: String,
    val summary: String,
    val dayStart: Int,
    val dayEnd: Int,
    val peakBuzz: Int,
    val resolvedAt: Long
)

@Entity(tableName = "online_players_cache")
data class OnlinePlayerCacheEntity(
    @PrimaryKey val playerId: String,
    val stageName: String,
    val genre: String,
    val avatarUrl: String,
    val fans: Long,
    val monthlyListeners: Long,
    val totalStreams: Long,
    val fame: Int,
    val reputation: Int,
    val updatedAt: Long
)

@Dao
interface GameSaveDao {
    @Query("SELECT * FROM game_save WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlot(slotId: String = "primary"): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(entity: GameSaveEntity)

    @Query("DELETE FROM game_save WHERE slotId = :slotId")
    suspend fun deleteSlot(slotId: String = "primary")
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_entries ORDER BY dayOffset DESC, rowid DESC LIMIT 120")
    fun observeRecent(): Flow<List<FinanceEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<FinanceEntryEntity>)

    @Query("DELETE FROM finance_entries")
    suspend fun clearAll()
}

@Dao
interface IndustryEventDao {
    @Query("SELECT * FROM industry_events ORDER BY timestampMs DESC LIMIT 250")
    fun observeRecent(): Flow<List<IndustryEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(events: List<IndustryEventEntity>)

    @Query("DELETE FROM industry_events")
    suspend fun clearAll()
}

@Dao
interface DramaHistoryDao {
    @Query("SELECT * FROM drama_history ORDER BY resolvedAt DESC LIMIT 40")
    fun observeAll(): Flow<List<DramaHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(records: List<DramaHistoryEntity>)

    @Query("DELETE FROM drama_history")
    suspend fun clearAll()
}

@Dao
interface OnlinePlayerCacheDao {
    @Query("SELECT * FROM online_players_cache ORDER BY monthlyListeners DESC LIMIT 200")
    fun observeAll(): Flow<List<OnlinePlayerCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(players: List<OnlinePlayerCacheEntity>)

    @Query("SELECT COUNT(*) FROM online_players_cache")
    suspend fun count(): Int
}

@Database(
    entities = [
        GameSaveEntity::class,
        FinanceEntryEntity::class,
        IndustryEventEntity::class,
        DramaHistoryEntity::class,
        OnlinePlayerCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AllStarzDatabase : RoomDatabase() {
    abstract fun gameSaveDao(): GameSaveDao
    abstract fun financeDao(): FinanceDao
    abstract fun industryEventDao(): IndustryEventDao
    abstract fun dramaHistoryDao(): DramaHistoryDao
    abstract fun onlinePlayerCacheDao(): OnlinePlayerCacheDao

    companion object {
        @Volatile
        private var INSTANCE: AllStarzDatabase? = null

        fun getInstance(context: Context): AllStarzDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AllStarzDatabase::class.java,
                    "all_starz_native.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
