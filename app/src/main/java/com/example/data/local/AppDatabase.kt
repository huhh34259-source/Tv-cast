package com.example.data.local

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
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tv_profiles")
data class TvProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val tvModelHint: String,
    val resolutionName: String,
    val fpsValue: Int,
    val bitrateMbps: Int,
    val orientationName: String,
    val lowLatencyMode: Boolean,
    val gameMode: Boolean,
    val audioToTv: Boolean,
    val batterySaver: Boolean,
    val autoReconnect: Boolean,
    val lastUsedMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "mirror_schedules")
data class MirrorScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int,
    val daysSummary: String,
    val profileId: Long?,
    val autoStopAfterDuration: Boolean,
    val isEnabled: Boolean = true,
    val createdMillis: Long = System.currentTimeMillis()
)

@Dao
interface TvProfileDao {
    @Query("SELECT * FROM tv_profiles ORDER BY lastUsedMillis DESC")
    fun observeProfiles(): Flow<List<TvProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: TvProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: TvProfileEntity)

    @Query("DELETE FROM tv_profiles WHERE id = :id")
    suspend fun deleteProfileById(id: Long)

    @Query("UPDATE tv_profiles SET lastUsedMillis = :timestamp WHERE id = :id")
    suspend fun touchProfile(id: Long, timestamp: Long = System.currentTimeMillis())
}

@Dao
interface MirrorScheduleDao {
    @Query("SELECT * FROM mirror_schedules ORDER BY hour ASC, minute ASC")
    fun observeSchedules(): Flow<List<MirrorScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: MirrorScheduleEntity): Long

    @Update
    suspend fun updateSchedule(schedule: MirrorScheduleEntity)

    @Query("UPDATE mirror_schedules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setScheduleEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM mirror_schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: Long)
}

@Database(
    entities = [TvProfileEntity::class, MirrorScheduleEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tvProfileDao(): TvProfileDao
    abstract fun mirrorScheduleDao(): MirrorScheduleDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "usb_cast_tv_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
