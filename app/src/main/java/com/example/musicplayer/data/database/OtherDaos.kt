package com.example.musicplayer.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentlyPlayedDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RecentlyPlayedEntity)

    @Query("SELECT * FROM recently_played ORDER BY playedAt DESC LIMIT :limit")
    fun getRecent(limit: Int): Flow<List<RecentlyPlayedEntity>>

    @Query("DELETE FROM recently_played WHERE trackId = :trackId")
    suspend fun remove(trackId: String)

    @Query("DELETE FROM recently_played")
    suspend fun clear()
}

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: FavoriteEntity)

    @Query("SELECT * FROM favorites ORDER BY addedAt DESC")
    fun getAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE trackId = :trackId")
    fun isFavorite(trackId: String): Flow<FavoriteEntity?>

    @Delete
    suspend fun delete(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE trackId = :trackId")
    suspend fun removeByTrackId(trackId: String)
}

@Dao
interface EqualizerPresetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<EqualizerPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: EqualizerPresetEntity)

    @Update
    suspend fun update(preset: EqualizerPresetEntity)

    @Delete
    suspend fun delete(preset: EqualizerPresetEntity)

    @Query("SELECT * FROM equalizer_presets ORDER BY isSystem DESC, name ASC")
    fun getAll(): Flow<List<EqualizerPresetEntity>>

    @Query("SELECT * FROM equalizer_presets WHERE id = :id")
    fun getById(id: String): Flow<EqualizerPresetEntity?>

    @Query("SELECT * FROM equalizer_presets WHERE isSystem = 1")
    fun getSystemPresets(): Flow<List<EqualizerPresetEntity>>
}

@Dao
interface SleepTimerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SleepTimerEntity)

    @Query("SELECT * FROM sleep_timers WHERE id = :id")
    fun getById(id: String): Flow<SleepTimerEntity?>

    @Query("SELECT * FROM sleep_timers WHERE isActive = 1")
    fun getActive(): Flow<SleepTimerEntity?>

    @Update
    suspend fun update(entity: SleepTimerEntity)

    @Delete
    suspend fun delete(entity: SleepTimerEntity)
}

@Dao
interface AppSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AppSettingsEntity)

    @Query("SELECT * FROM app_settings WHERE key = :key")
    fun get(key: String): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings")
    fun getAll(): Flow<List<AppSettingsEntity>>

    @Update
    suspend fun update(entity: AppSettingsEntity)

    @Delete
    suspend fun delete(entity: AppSettingsEntity)

    @Query("DELETE FROM app_settings WHERE key = :key")
    suspend fun remove(key: String)
}
