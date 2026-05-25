package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RideRepository(private val rideDao: RideDao) {

    // Expose flow of settings, fallback to a default if db record is missing
    val settingsFlow: Flow<FilterSettings> = rideDao.getSettingsFlow().map { settings ->
        settings ?: FilterSettings()
    }

    suspend fun getSettings(): FilterSettings {
        return rideDao.getSettings() ?: FilterSettings()
    }

    suspend fun saveSettings(settings: FilterSettings) {
        rideDao.saveSettings(settings)
    }

    val allLogsFlow: Flow<List<RideOfferLog>> = rideDao.getAllLogsFlow()

    suspend fun insertLog(log: RideOfferLog) {
        rideDao.insertLog(log)
    }

    suspend fun clearLogs() {
        rideDao.clearLogs()
    }
}
