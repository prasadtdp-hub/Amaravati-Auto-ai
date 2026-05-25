package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.Log
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.data.AppDatabase
import com.example.data.FilterSettings
import kotlinx.coroutines.*

class AutoAcceptOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var overlayLayout: LinearLayout? = null
    private var statusTextView: TextView? = null
    private var toggleButton: Button? = null
    private var returnButton: Button? = null
    
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var activeSettings = FilterSettings()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        
        // Setup notification channel for foreground service (Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = "auto_accept_overlay"
            val channelName = "Ride Acceptor Overlay"
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
            
            val notification = Notification.Builder(this, channelId)
                .setContentTitle("Amaravati Auto Clicker")
                .setContentText("Overlay active and monitoring")
                .setSmallIcon(android.R.drawable.presence_online)
                .build()
            startForeground(101, notification)
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        setupOverlayView()
        observeSettings()
    }

    private fun setupOverlayView() {
        val ctx = this
        
        // 1. Create Layout with code to ensure zero XML compilation issues
        overlayLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 20, 24, 20)
            
            // Slate Dark Theme Backplate
            val drawable = GradientDrawable().apply {
                setColor(Color.parseColor("#171A21"))
                cornerRadius = 32f
                setStroke(4, Color.parseColor("#00E676")) // Electric Green Ring
            }
            background = drawable
        }

        // 2. Title / Header
        val titleText = TextView(ctx).apply {
            text = "⚡ RIDE ACCEPTOR"
            setTextColor(Color.parseColor("#00E676"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 10)
        }
        overlayLayout?.addView(titleText)

        // 3. Status Display
        statusTextView = TextView(ctx).apply {
            text = "Active rules:\nFare: $10+ | Rate: $1.50/mi\nStatus: SCANNING..."
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }
        overlayLayout?.addView(statusTextView)

        // 4. Horizontal control buttons
        val btnLayout = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        toggleButton = Button(ctx).apply {
            text = "PAUSE"
            setTextColor(Color.BLACK)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            
            val btnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#00E676"))
                cornerRadius = 16f
            }
            background = btnBg
            
            setOnClickListener {
                toggleAutoAccept()
            }
        }
        btnLayout.addView(toggleButton)

        // Spacer
        val spacer = View(ctx).apply {
            minimumWidth = 14
        }
        btnLayout.addView(spacer)

        returnButton = Button(ctx).apply {
            text = "STOP"
            setTextColor(Color.WHITE)
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            
            val btnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#E53935")) // Red Stop
                cornerRadius = 16f
            }
            background = btnBg
            
            setOnClickListener {
                stopSelf()
            }
        }
        btnLayout.addView(returnButton)
        overlayLayout?.addView(btnLayout)

        // 5. Layout parameters for Floating Overlay (WindowManager math)
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        // Add Draggable gesture support!
        overlayLayout?.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                if (event == null) return false
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        try {
                            windowManager?.updateViewLayout(overlayLayout, params)
                        } catch (e: Exception) {
                            Log.e("OverlayService", "Update view layout error", e)
                        }
                        return true
                    }
                }
                return false
            }
        })

        // Add to Screen with robust catch for security/permission errors on devices that restrict overlay
        try {
            windowManager?.addView(overlayLayout, params)
        } catch (e: Exception) {
            Log.e("OverlayService", "Could not manifest overlay view on screen", e)
            stopSelf()
        }
    }

    private fun observeSettings() {
        serviceScope.launch {
            val db = AppDatabase.getDatabase(this@AutoAcceptOverlayService)
            db.rideDao().getSettingsFlow().collect { settings ->
                if (settings != null) {
                    activeSettings = settings
                    withContext(Dispatchers.Main) {
                        statusTextView?.text = String.format(
                            "Active rules:\nFare: $%.2f+ | Rate: $%.2f/mi\nStatus: %s",
                            settings.minFare,
                            settings.minPerMileRate,
                            if (settings.autoAcceptEnabled) "RUNNING - SCANNING..." else "MUTED / PAUSED"
                        )
                        
                        if (settings.autoAcceptEnabled) {
                            toggleButton?.text = "PAUSE"
                            toggleButton?.setTextColor(Color.BLACK)
                            (toggleButton?.background as? GradientDrawable)?.setColor(Color.parseColor("#00E676"))
                        } else {
                            toggleButton?.text = "RESUME"
                            toggleButton?.setTextColor(Color.WHITE)
                            (toggleButton?.background as? GradientDrawable)?.setColor(Color.parseColor("#1DE9B6"))
                        }
                    }
                }
            }
        }
    }

    private fun toggleAutoAccept() {
        serviceScope.launch {
            val db = AppDatabase.getDatabase(this@AutoAcceptOverlayService)
            val newSettings = activeSettings.copy(autoAcceptEnabled = !activeSettings.autoAcceptEnabled)
            db.rideDao().saveSettings(newSettings)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        if (overlayLayout != null) {
            try {
                windowManager?.removeView(overlayLayout)
            } catch (e: Exception) {
                Log.e("OverlayService", "Error removing overlay", e)
            }
        }
    }
}
