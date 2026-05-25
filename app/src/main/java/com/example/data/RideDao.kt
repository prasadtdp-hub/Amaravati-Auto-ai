package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RideDao {
    @Query("SELECT * FROM filter_settings WHERE id = 1")
    fun getSettingsFlow(): Flow<FilterSettings?>

    @Query("SELECT * FROM filter_settings WHERE id = 1")
    suspend fun getSettings(): FilterSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: FilterSettings)

    @Query("SELECT * FROM ride_offer_logs ORDER BY timestamp DESC")
    fun getAllLogsFlow(): Flow<List<RideOfferLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RideOfferLog)

    @Query("DELETE FROM ride_offer_logs")
    suspend fun clearLogs()
}
