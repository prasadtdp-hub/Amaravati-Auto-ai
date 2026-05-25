package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "filter_settings")
data class FilterSettings(
    @PrimaryKey val id: Int = 1,
    val minFare: Double = 10.0,
    val minPerMileRate: Double = 1.50,
    val minPerHourRate: Double = 25.0,
    val maxPickupDistance: Double = 5.0,
    val minPassengerRating: Double = 4.7,
    val clickSpeedMs: Long = 150L,
    val autoAcceptEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val vibrateOnAccept: Boolean = true,
    val soundOnAccept: Boolean = false,
    val filterUber: Boolean = true,
    val filterLyft: Boolean = true,
    val filterGrab: Boolean = false,
    val filterOla: Boolean = true,
    val filterRapido: Boolean = true,
    val maxDropDistance: Double = 10.0,
    val isLoggedIn: Boolean = false,
    val userEmail: String? = null
)
