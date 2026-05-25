package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.example.data.AppDatabase
import com.example.data.FilterSettings
import com.example.data.RideOfferLog
import kotlinx.coroutines.*

class AutoAcceptAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var lastOfferProcessedTime = 0L
    private val debounceIntervalMs = 4000L // Don't spam same offer

    companion object {
        var isServiceRunning = false
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
        Log.d("AutoAcceptService", "Accessibility Service Connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        // We only parse window changes or content updates
        val eventType = event.eventType
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || 
            eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            
            // Check if service should be active from DB
            serviceScope.launch {
                val db = AppDatabase.getDatabase(this@AutoAcceptAccessibilityService)
                val settings = db.rideDao().getSettings() ?: FilterSettings()
                
                if (!settings.autoAcceptEnabled) return@launch

                val rootNode = rootInActiveWindow ?: return@launch
                parseAndEvaluateWindow(rootNode, settings)
            }
        }
    }

    private suspend fun parseAndEvaluateWindow(rootNode: AccessibilityNodeInfo, settings: FilterSettings) {
        val now = System.currentTimeMillis()
        if (now - lastOfferProcessedTime < debounceIntervalMs) return

        val textNodes = mutableListOf<String>()
        val clickableNodes = mutableListOf<AccessibilityNodeInfo>()
        
        traverseNodeHierarchy(rootNode, textNodes, clickableNodes)

        // Try to identify ride metrics from standard layouts
        // e.g. "$18.52", "4.8", "5.1 mi"
        var foundFare: Double? = null
        var foundRating: Double? = null
        var foundDistance: Double? = null
        var appName = "Detected App"

        val packageName = rootNode.packageName?.toString() ?: ""
        if (packageName.contains("uber", ignoreCase = true)) {
            appName = "Uber"
        } else if (packageName.contains("lyft", ignoreCase = true)) {
            appName = "Lyft"
        } else if (packageName.contains("grab", ignoreCase = true)) {
            appName = "Grab"
        } else if (packageName.contains("ola", ignoreCase = true)) {
            appName = "Ola"
        } else if (packageName.contains("rapido", ignoreCase = true)) {
            appName = "Rapido"
        }

        val isAppEnabled = when (appName) {
            "Uber" -> settings.filterUber
            "Lyft" -> settings.filterLyft
            "Grab" -> settings.filterGrab
            "Ola" -> settings.filterOla
            "Rapido" -> settings.filterRapido
            else -> true
        }

        if (!isAppEnabled) {
            return
        }

        var foundDropDistance: Double? = null

        for (text in textNodes) {
            val trimmed = text.trim()
            
            // 1. Get Fare (Supports $, ₹, and Rs)
            val cleanTrimmed = trimmed.replace("₹", "").replace("Rs.", "").replace("Rs", "").replace(",", "").trim()
            if (trimmed.startsWith("$") || trimmed.startsWith("₹") || trimmed.lowercase().startsWith("rs")) {
                val fareVal = cleanTrimmed.replace("$", "").toDoubleOrNull()
                if (fareVal != null && foundFare == null) {
                    foundFare = fareVal
                }
            } else if (trimmed.contains("$") || trimmed.contains("₹") || trimmed.lowercase().contains("rs")) {
                val match = Regex("""[\$₹]|(?:rs\.?\s*)([0-9]+(\.[0-9]+)?)""", RegexOption.IGNORE_CASE).find(trimmed)
                var extracted: Double? = null
                if (match != null) {
                    extracted = match.groupValues.getOrNull(1)?.toDoubleOrNull()
                }
                if (extracted == null) {
                    val fallbackMatch = Regex("""([0-9]+(\.[0-9]+)?)""").find(cleanTrimmed)
                    extracted = fallbackMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()
                }
                if (extracted != null && foundFare == null) {
                    foundFare = extracted
                }
            }

            // 2. Get Rating (usually looks like '4.8' or 'Rating: 4.8')
            val ratingMatch = Regex("""\b([3-5]\.[0-9])\b""").find(trimmed)
            if (ratingMatch != null && foundRating == null) {
                val ratingVal = ratingMatch.groupValues[1].toDoubleOrNull()
                if (ratingVal != null && ratingVal in 3.0..5.0) {
                    foundRating = ratingVal
                }
            }

            // 3. Get Distances (multi-distance parsing: first is pickup distance, second is ride/drop distance)
            val distanceMatches = Regex("""\b([0-9]+(\.[0-9]+)?)\s*(mi|miles|km|kms|kilometers)\b""", RegexOption.IGNORE_CASE).findAll(trimmed)
            for (match in distanceMatches) {
                val distVal = match.groupValues[1].toDoubleOrNull()
                if (distVal != null) {
                    if (foundDistance == null) {
                        foundDistance = distVal
                    } else if (foundDropDistance == null && distVal != foundDistance) {
                        foundDropDistance = distVal
                    }
                }
            }
        }

        // If we found at least a Fare offer, let's process it
        if (foundFare != null) {
            val targetRating = foundRating ?: 4.8 // Default helper if not readable
            val targetDistance = foundDistance ?: 3.0 // Default helper if not readable
            val targetDrop = foundDropDistance ?: 8.0 // Default helper if not readable
            
            val meetsFare = foundFare >= settings.minFare
            val meetsRating = targetRating >= settings.minPassengerRating
            val meetsDistance = targetDistance <= settings.maxPickupDistance
            val meetsDrop = targetDrop <= settings.maxDropDistance

            val checkPass = meetsFare && meetsRating && meetsDistance && meetsDrop
            val status = if (checkPass) "ACCEPTED" else {
                if (!meetsFare) "REJECTED_FARE"
                else if (!meetsDistance) "REJECTED_DISTANCE"
                else if (!meetsDrop) "REJECTED_DROP"
                else "REJECTED_RATING"
            }

            if (checkPass) {
                // Find potential action buttons to click: e.g. nodes containing "Accept"
                val acceptNode = clickableNodes.firstOrNull { node ->
                    node.text?.toString()?.uppercase()?.contains("ACCEPT") == true ||
                    node.contentDescription?.toString()?.uppercase()?.contains("ACCEPT") == true ||
                    node.text?.toString()?.uppercase()?.contains("GO") == true ||
                    node.text?.toString()?.uppercase()?.contains("CONFIRM") == true
                }

                if (acceptNode != null) {
                    lastOfferProcessedTime = now
                    
                    // Delay click slightly depending on clickSpeedMs customization
                    delay(settings.clickSpeedMs)
                    
                    // Multi-Accept mode: Click node or perform gesture
                    val clicked = acceptNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    if (!clicked) {
                        // Perform direct coordinates-based screen gesture
                        val bounds = Rect()
                        acceptNode.getBoundsInScreen(bounds)
                        performTapGesture(bounds.centerX().toFloat(), bounds.centerY().toFloat())
                    }

                    // Save log
                    saveLogAndNotify(foundFare, targetDistance, targetDrop, targetRating, appName, "ACCEPTED")
                }
            } else {
                // Not meeting criteria. Log rejection so users see stats on what macro clicker filtered out
                lastOfferProcessedTime = now
                saveLogAndNotify(foundFare, targetDistance, targetDrop, targetRating, appName, status)
            }
        }
    }

    private fun performTapGesture(x: Float, y: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val path = Path()
            path.moveTo(x, y)
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
                .build()
            
            dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    Log.d("AutoAcceptService", "Gesture performed perfectly at ($x, $y)")
                }
            }, null)
        }
    }

    private fun saveLogAndNotify(fare: Double, pickup: Double, ride: Double, rating: Double, app: String, status: String) {
        serviceScope.launch {
            val db = AppDatabase.getDatabase(this@AutoAcceptAccessibilityService)
            val log = RideOfferLog(
                fare = fare,
                pickupDistance = pickup,
                rideDistance = ride,
                passengerRating = rating,
                appName = app,
                status = status
            )
            db.rideDao().insertLog(log)
            
            withContext(Dispatchers.Main) {
                if (status == "ACCEPTED") {
                    Toast.makeText(this@AutoAcceptAccessibilityService, "🎯 Auto Accepted Ride: $$fare on $app!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@AutoAcceptAccessibilityService, "🛡️ Ignored Offer: $$fare ($status)", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun traverseNodeHierarchy(node: AccessibilityNodeInfo?, textList: MutableList<String>, clickList: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        
        if (node.text != null && node.text.toString().isNotEmpty()) {
            textList.add(node.text.toString())
        } else if (node.contentDescription != null && node.contentDescription.toString().isNotEmpty()) {
            textList.add(node.contentDescription.toString())
        }

        if (node.isClickable) {
            clickList.add(node)
        }

        for (i in 0 until node.childCount) {
            traverseNodeHierarchy(node.getChild(i), textList, clickList)
        }
    }

    override fun onInterrupt() {
        Log.e("AutoAcceptService", "Accessibility Service Interrupted")
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isServiceRunning = false
        Log.d("AutoAcceptService", "Accessibility Service Unbound")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
    }
}
