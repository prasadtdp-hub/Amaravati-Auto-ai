package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.FilterSettings
import com.example.data.RideOfferLog
import com.example.data.RideRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RideViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RideRepository
    
    val settingsState: StateFlow<FilterSettings>
    val logsState: StateFlow<List<RideOfferLog>>

    // Simulator-specific states
    private val _simulatedOffer = MutableStateFlow<RideOfferLog?>(null)
    val simulatedOffer: StateFlow<RideOfferLog?> = _simulatedOffer.asStateFlow()

    private val _simulatorStatus = MutableStateFlow("Playground ready. Generate a mock offer!")
    val simulatorStatus: StateFlow<String> = _simulatorStatus.asStateFlow()

    private val _isSimulatingClick = MutableStateFlow(false)
    val isSimulatingClick: StateFlow<Boolean> = _isSimulatingClick.asStateFlow()

    private var simulationJob: Job? = null

    init {
        val db = AppDatabase.getDatabase(application)
        repository = RideRepository(db.rideDao())
        
        settingsState = repository.settingsFlow
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = FilterSettings()
            )

        logsState = repository.allLogsFlow
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    fun updateSettings(updated: FilterSettings) {
        viewModelScope.launch {
            repository.saveSettings(updated)
        }
    }

    fun clearLogHistory() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun insertLog(log: RideOfferLog) {
        viewModelScope.launch {
            repository.insertLog(log)
        }
    }

    // Interactive simulator mechanics
    fun generateSimulatedOffer(type: String) {
        simulationJob?.cancel()
        _isSimulatingClick.value = false
        
        val app = listOf("Uber", "Lyft", "Grab", "Ola", "Rapido").random()
        val offer = when (type) {
            "PERFECT" -> RideOfferLog(
                fare = 22.50,
                pickupDistance = 1.8,
                rideDistance = 8.5,
                passengerRating = 4.9,
                appName = app,
                status = "PENDING",
                durationMinutes = 22
            )
            "LOW_FARE" -> RideOfferLog(
                fare = 4.25,
                pickupDistance = 3.5,
                rideDistance = 6.0,
                passengerRating = 4.3,
                appName = app,
                status = "PENDING",
                durationMinutes = 15
            )
            "FAR_PICKUP" -> RideOfferLog(
                fare = 15.00,
                pickupDistance = 11.2,
                rideDistance = 12.0,
                passengerRating = 4.8,
                appName = app,
                status = "PENDING",
                durationMinutes = 25
            )
            "LOW_RATING" -> RideOfferLog(
                fare = 18.20,
                pickupDistance = 2.0,
                rideDistance = 10.0,
                passengerRating = 3.9,
                appName = app,
                status = "PENDING",
                durationMinutes = 30
            )
            else -> { // Random
                val randomFare = (5..35).random() + (0..99).random() / 100.0
                val randomPickup = (1..15).random() + (0..9).random() / 10.0
                val randomRideDir = (2..20).random() + (0..9).random() / 10.0
                val randomRating = (35..50).random() / 10.0
                val apps = listOf("Uber", "Lyft", "Grab", "Ola", "Rapido")
                RideOfferLog(
                    fare = randomFare,
                    pickupDistance = randomPickup,
                    rideDistance = randomRideDir,
                    passengerRating = randomRating,
                    appName = apps.random(),
                    status = "PENDING",
                    durationMinutes = (10..45).random()
                )
            }
        }

        _simulatedOffer.value = offer
        _simulatorStatus.value = "📥 Incoming $app ride request received..."

        // If auto acceptor is ON, schedule an evaluation and trigger macro click!
        val currentSettings = settingsState.value
        if (currentSettings.autoAcceptEnabled) {
            evaluateOfferAutomated(offer, currentSettings)
        } else {
            _simulatorStatus.value = "Offer waiting... (Turn ON 'Auto Accept Service' to enable direct clicker trigger)."
        }
    }

    private fun evaluateOfferAutomated(offer: RideOfferLog, settings: FilterSettings) {
        simulationJob = viewModelScope.launch {
            delay(1000) // Brief moment to simulate network scan latency
            _simulatorStatus.value = "🔍 Scanning screen metrics. Applying thresholds..."
            delay(800)

            val meetsFare = offer.fare >= settings.minFare
            val meetsRating = offer.passengerRating >= settings.minPassengerRating
            val meetsPickup = offer.pickupDistance <= settings.maxPickupDistance
            val meetsMileRate = offer.ratePerMile >= settings.minPerMileRate
            val meetsDrop = offer.rideDistance <= settings.maxDropDistance

            val isAppFiltered = when (offer.appName) {
                "Uber" -> settings.filterUber
                "Lyft" -> settings.filterLyft
                "Grab" -> settings.filterGrab
                "Ola" -> settings.filterOla
                "Rapido" -> settings.filterRapido
                else -> true
            }

            if (!isAppFiltered) {
                _simulatorStatus.value = "🛡️ Muted. App (${offer.appName}) is toggled OFF in settings."
                _simulatedOffer.value = offer.copy(status = "REJECTED_APP")
                repository.insertLog(offer.copy(status = "REJECTED_APP"))
                return@launch
            }

            val decision = meetsFare && meetsRating && meetsPickup && meetsMileRate && meetsDrop
            
            if (decision) {
                _simulatorStatus.value = "🎯 ACCEPT MATCHED! Target buttons located. Triggering MACRO CLICK..."
                _isSimulatingClick.value = true
                
                // Simulate clicker interval speed
                delay(settings.clickSpeedMs)
                
                _isSimulatingClick.value = false
                _simulatedOffer.value = offer.copy(status = "ACCEPTED")
                _simulatorStatus.value = "✅ Ride successfuly Accepted at high speed (${settings.clickSpeedMs}ms)!"
                
                // Save to real database logs
                repository.insertLog(offer.copy(status = "ACCEPTED"))
            } else {
                val failReason = when {
                    !meetsFare -> "Fare too low ($${String.format("%.2f", offer.fare)} < $${String.format("%.2f", settings.minFare)})"
                    !meetsMileRate -> "Fare per mile low ($${String.format("%.2f", offer.ratePerMile)}/mi < $${String.format("%.2f", settings.minPerMileRate)})"
                    !meetsPickup -> "Pickup is too far (${offer.pickupDistance}mi > ${settings.maxPickupDistance}mi)"
                    !meetsDrop -> "Drop distance too long (${offer.rideDistance}mi > ${settings.maxDropDistance}mi)"
                    else -> "Rating too low (${offer.passengerRating}★ < ${settings.minPassengerRating}★)"
                }
                
                _simulatorStatus.value = "❌ FILTERED-OUT: $failReason. Macro Clicker bypassed offer."
                
                val statName = when {
                    !meetsFare -> "REJECTED_FARE"
                    !meetsPickup -> "REJECTED_DISTANCE"
                    !meetsDrop -> "REJECTED_DROP"
                    !meetsRating -> "REJECTED_RATING"
                    else -> "REJECTED_RATE_PER_MI"
                }
                
                _simulatedOffer.value = offer.copy(status = statName)
                repository.insertLog(offer.copy(status = statName))
            }
        }
    }

    fun manualAcceptSimulated() {
        simulationJob?.cancel()
        val offer = _simulatedOffer.value ?: return
        viewModelScope.launch {
            _simulatedOffer.value = offer.copy(status = "ACCEPTED")
            _simulatorStatus.value = "👍 Ride accepted manually."
            repository.insertLog(offer.copy(status = "ACCEPTED"))
        }
    }

    fun manualRejectSimulated() {
        simulationJob?.cancel()
        val offer = _simulatedOffer.value ?: return
        viewModelScope.launch {
            _simulatedOffer.value = offer.copy(status = "REJECTED_MANUAL")
            _simulatorStatus.value = "🗑️ Ride rejected manually."
            repository.insertLog(offer.copy(status = "REJECTED_MANUAL"))
        }
    }
}
