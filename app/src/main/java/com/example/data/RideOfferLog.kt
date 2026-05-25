package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ride_offer_logs")
data class RideOfferLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val fare: Double,
    val pickupDistance: Double, // miles to passenger
    val rideDistance: Double, // miles of trip
    val passengerRating: Double,
    val appName: String, // "Uber", "Lyft", "Grab", "Mock"
    val status: String, // "ACCEPTED", "REJECTED_FARE", "REJECTED_DISTANCE", "REJECTED_RATING", "REJECTED_HOURLY"
    val durationMinutes: Int = 15
) {
    val ratePerMile: Double
        get() = if (rideDistance > 0) fare / rideDistance else fare

    val estimatedPerHour: Double
        get() = if (durationMinutes > 0) (fare / durationMinutes) * 60.0 else fare * 4.0
}
