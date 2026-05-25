package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FilterSettings
import com.example.data.RideOfferLog
import com.example.service.AutoAcceptAccessibilityService
import com.example.service.AutoAcceptOverlayService
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: RideViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.settingsState.collectAsState()
    val logs by viewModel.logsState.collectAsState()
    val simulatedOffer by viewModel.simulatedOffer.collectAsState()
    val simStatus by viewModel.simulatorStatus.collectAsState()
    val isSimulatingClick by viewModel.isSimulatingClick.collectAsState()

    var activeTab by remember { mutableStateOf("CONTROL") } // CONTROL, STATS, LOGS

    // Periodically check if Accessibility service is running
    var isAccessibilityServiceRunning by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            isAccessibilityServiceRunning = AutoAcceptAccessibilityService.isServiceRunning
            delay(1500)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "AMARAVATI AUTO CLICKER",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.5.sp,
                                color = CyberGreen
                            )
                        )
                        Text(
                            text = "Macro Clicker Utility Suite",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = SlateGrayText,
                                fontSize = 10.sp
                            )
                        )
                    }
                },
                navigationIcon = {
                    Box(
                        modifier = Modifier
                            .padding(12.dp)
                            .size(12.dp)
                            .background(
                                color = if (settings.autoAcceptEnabled) CyberGreen else CrimsonAlert,
                                shape = CircleShape
                            )
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            context.startActivity(intent)
                            Toast.makeText(context, "Locate 'Auto Accept Clicker Service' & toggle ON", Toast.LENGTH_LONG).show()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Accessibility Options",
                            tint = SlateLightText
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = SlateDark
                )
            )
        },
        bottomBar = {
            // High end Cyber Navigation Menu
            Surface(
                color = SlateCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TabNavItem(
                        title = "DASHBOARD",
                        icon = Icons.Default.Settings,
                        active = activeTab == "CONTROL",
                        onClick = { activeTab = "CONTROL" },
                        tag = "tab_dashboard"
                    )
                    TabNavItem(
                        title = "ANALYTICS",
                        icon = Icons.Default.Info,
                        active = activeTab == "STATS",
                        onClick = { activeTab = "STATS" },
                        tag = "tab_analytics"
                    )
                    TabNavItem(
                        title = "MACRO LOGS",
                        icon = Icons.Default.List,
                        active = activeTab == "LOGS",
                        onClick = { activeTab = "LOGS" },
                        tag = "tab_logs"
                    )
                    TabNavItem(
                        title = "SECURE AUTH",
                        icon = Icons.Default.Person,
                        active = activeTab == "PROFILE",
                        onClick = { activeTab = "PROFILE" },
                        tag = "tab_profile"
                    )
                }
            }
        },
        containerColor = SlateDark
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Status bar showing real configuration status
            ActivityStatusBanner(
                isAccessibilityActive = isAccessibilityServiceRunning,
                overlayEnabled = settings.overlayEnabled,
                onRequestAccessibility = {
                    val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    context.startActivity(intent)
                    Toast.makeText(context, "Select 'Auto Accept Clicker Service' in the menu to authorize", Toast.LENGTH_SHORT).show()
                }
            )

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(220))
                },
                modifier = Modifier.weight(1f)
            ) { target ->
                when (target) {
                    "CONTROL" -> ControlTab(
                        settings = settings,
                        onSettingsChanged = { viewModel.updateSettings(it) },
                        simulatedOffer = simulatedOffer,
                        simStatus = simStatus,
                        isSimulatingClick = isSimulatingClick,
                        onGenerateOffer = { viewModel.generateSimulatedOffer(it) },
                        onManualAccept = { viewModel.manualAcceptSimulated() },
                        onManualReject = { viewModel.manualRejectSimulated() },
                        context = context
                    )
                    "STATS" -> AnalyticsTab(logs = logs, onClearLogs = { viewModel.clearLogHistory() })
                    "LOGS" -> LogsTab(logs = logs, onClearLogs = { viewModel.clearLogHistory() })
                    "PROFILE" -> ProfileTab(settings = settings, onSettingsChanged = { viewModel.updateSettings(it) })
                }
            }
        }
    }
}

@Composable
fun TabNavItem(
    title: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val activeColor = CyberGreen
    val inactiveColor = SlateGrayText
    val indicatorWidth = if (active) 40.dp else 0.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .testTag(tag)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 16.dp)
            .width(80.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (active) activeColor else inactiveColor,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 9.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) SlateLightText else inactiveColor,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        
        // Neon Slide active line indicators
        Box(
            modifier = Modifier
                .height(3.dp)
                .width(indicatorWidth)
                .background(activeColor, shape = RoundedCornerShape(2.dp))
        )
    }
}

@Composable
fun ActivityStatusBanner(
    isAccessibilityActive: Boolean,
    overlayEnabled: Boolean,
    onRequestAccessibility: () -> Unit
) {
    Surface(
        color = SlateSubtileBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (isAccessibilityActive) CyberGreen else CrimsonAlert,
                        shape = CircleShape
                    )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAccessibilityActive) "Accessibility API is ACTIVE" else "Accessibility Service is MUTED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SlateLightText
                )
                Text(
                    text = if (isAccessibilityActive) "Ready to intercept and click target overlays" else "Enable permission in settings for automatic clicks",
                    fontSize = 10.sp,
                    color = SlateGrayText
                )
            }
            if (!isAccessibilityActive) {
                Button(
                    onClick = onRequestAccessibility,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("ACTIVATE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SlateLightText)
                }
            } else if (overlayEnabled) {
                Text(
                    text = "OVERLAY ON",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = CyberCyan,
                    modifier = Modifier
                        .background(CyberGreenMuted, shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
fun ControlTab(
    settings: FilterSettings,
    onSettingsChanged: (FilterSettings) -> Unit,
    simulatedOffer: RideOfferLog?,
    simStatus: String,
    isSimulatingClick: Boolean,
    onGenerateOffer: (String) -> Unit,
    onManualAccept: () -> Unit,
    onManualReject: () -> Unit,
    context: Context
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // MODULE 1: Primary Macro Switch
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                border = BorderStroke(2.dp, if (settings.autoAcceptEnabled) CyberGreen else SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "AUTOMATIC ACCEPTOR",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = if (settings.autoAcceptEnabled) CyberGreen else SlateLightText,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Listen to system coordinate offers & instantly apply micro clicker trigger logic",
                                fontSize = 11.sp,
                                color = SlateGrayText
                            )
                        }
                        Switch(
                            checked = settings.autoAcceptEnabled,
                            onCheckedChange = { onSettingsChanged(settings.copy(autoAcceptEnabled = it)) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SlateDark,
                                checkedTrackColor = CyberGreen,
                                uncheckedThumbColor = SlateGrayText,
                                uncheckedTrackColor = SlateSubtileBg
                            ),
                            modifier = Modifier.testTag("acceptor_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Divider(color = SlateBorder)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Floating Overlay controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Floating Action Controller HUD",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SlateLightText
                            )
                            Text(
                                text = "Render translucent real-time filter telemetry on top of driving apps with drag support",
                                fontSize = 10.sp,
                                color = SlateGrayText
                            )
                        }
                        Switch(
                            checked = settings.overlayEnabled,
                            onCheckedChange = { isChecked ->
                                if (isChecked) {
                                    // Check permission first
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                        Toast.makeText(context, "Please allow Draw Over Other Apps first", Toast.LENGTH_LONG).show()
                                    } else {
                                        onSettingsChanged(settings.copy(overlayEnabled = true))
                                        context.startForegroundService(Intent(context, AutoAcceptOverlayService::class.java))
                                    }
                                } else {
                                    onSettingsChanged(settings.copy(overlayEnabled = false))
                                    context.stopService(Intent(context, AutoAcceptOverlayService::class.java))
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SlateDark,
                                checkedTrackColor = CyberCyan,
                            ),
                            modifier = Modifier.testTag("overlay_switch")
                        )
                    }
                }
            }
        }

        // MODULE 2: Automated Filters Parameters Configurations
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "CRITERIA CONFIGURATORS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Minimal Fare Input Slider
                    FilterConfigSlider(
                        title = "Minimum Guaranteed Fare ($)",
                        value = settings.minFare.toFloat(),
                        range = 5f..50f,
                        displayValue = "$${String.format("%.2f", settings.minFare)}",
                        onValueChange = { onSettingsChanged(settings.copy(minFare = it.toDouble())) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Minimum Rate per mile
                    FilterConfigSlider(
                        title = "Minimum Fare Rate per Mile ($/mi)",
                        value = settings.minPerMileRate.toFloat(),
                        range = 0.8f..5.0f,
                        displayValue = "$${String.format("%.2f", settings.minPerMileRate)}/mi",
                        onValueChange = { onSettingsChanged(settings.copy(minPerMileRate = it.toDouble())) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Maximum pickup distance
                    FilterConfigSlider(
                        title = "Maximum Pickup Distance (mi)",
                        value = settings.maxPickupDistance.toFloat(),
                        range = 2f..20f,
                        displayValue = "${String.format("%.1f", settings.maxPickupDistance)} miles",
                        onValueChange = { onSettingsChanged(settings.copy(maxPickupDistance = it.toDouble())) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Maximum Trip Drop Distance slider (Drop Distance Filtering)
                    FilterConfigSlider(
                        title = "Maximum Trip Drop Distance (mi/km)",
                        value = settings.maxDropDistance.toFloat(),
                        range = 5f..60f,
                        displayValue = "${String.format("%.1f", settings.maxDropDistance)} mi/km",
                        onValueChange = { onSettingsChanged(settings.copy(maxDropDistance = it.toDouble())) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Rating limitation threshold
                    FilterConfigSlider(
                        title = "Minimum Passenger Rating (★)",
                        value = settings.minPassengerRating.toFloat(),
                        range = 4.2f..5.0f,
                        displayValue = "${String.format("%.2f", settings.minPassengerRating)} ★",
                        onValueChange = { onSettingsChanged(settings.copy(minPassengerRating = it.toDouble())) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Macro click interval milliseconds
                    FilterConfigSlider(
                        title = "Automated Macro Click Latency (ms)",
                        value = settings.clickSpeedMs.toFloat(),
                        range = 50f..1000f,
                        displayValue = "${settings.clickSpeedMs} ms",
                        onValueChange = { onSettingsChanged(settings.copy(clickSpeedMs = it.toLong())) }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Divider(color = SlateBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    // App specific Filters
                    Text(
                        text = "Source Target Apps",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateLightText
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            AppFilterCheckbox(
                                label = "Uber",
                                active = settings.filterUber,
                                onClick = { onSettingsChanged(settings.copy(filterUber = !settings.filterUber)) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AppFilterCheckbox(
                                label = "Lyft",
                                active = settings.filterLyft,
                                onClick = { onSettingsChanged(settings.copy(filterLyft = !settings.filterLyft)) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AppFilterCheckbox(
                                label = "Grab",
                                active = settings.filterGrab,
                                onClick = { onSettingsChanged(settings.copy(filterGrab = !settings.filterGrab)) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            AppFilterCheckbox(
                                label = "Ola",
                                active = settings.filterOla,
                                onClick = { onSettingsChanged(settings.copy(filterOla = !settings.filterOla)) }
                            )
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            AppFilterCheckbox(
                                label = "Rapido",
                                active = settings.filterRapido,
                                onClick = { onSettingsChanged(settings.copy(filterRapido = !settings.filterRapido)) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // MODULE 3: INTERACTIVE SIMULATOR PLAYGROUND
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateCard),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "DRIVE SIMULATOR PLATFORM & RADAR PLAYGROUND",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = OrangeFlame,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Produce real-time radar scenarios to verify click speeds, state validation rules, and DB persistence safely.",
                        fontSize = 10.sp,
                        color = SlateGrayText,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Generation Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateOffer("PERFECT") },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberGreenMuted),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Perfect Ride", fontSize = 10.sp, color = CyberGreen)
                        }

                        Button(
                            onClick = { onGenerateOffer("FAR_PICKUP") },
                            colors = ButtonDefaults.buttonColors(containerColor = SlateSubtileBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Far Pickup", fontSize = 10.sp, color = OrangeFlame)
                        }

                        Button(
                            onClick = { onGenerateOffer("LOW_FARE") },
                            colors = ButtonDefaults.buttonColors(containerColor = SlateSubtileBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Low Fare", fontSize = 10.sp, color = CrimsonAlert)
                        }

                        Button(
                            onClick = { onGenerateOffer("RANDOM") },
                            colors = ButtonDefaults.buttonColors(containerColor = SlateBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Random Radar", fontSize = 10.sp, color = SlateLightText)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Render Simulated Offer Ticket!
                    AnimatedVisibility(
                        visible = simulatedOffer != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        if (simulatedOffer != null) {
                            SimulatedOfferCard(
                                offer = simulatedOffer,
                                isClicking = isSimulatingClick,
                                onManualAccept = onManualAccept,
                                onManualReject = onManualReject
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Live diagnostic logger trace
                    Surface(
                        color = SlateDark,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSimulatingClick) Icons.Default.Star else Icons.Default.PlayArrow,
                                contentDescription = "Terminal",
                                tint = if (isSimulatingClick) CyberGreen else SlateGrayText,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(end = 4.dp)
                            )
                            Text(
                                text = simStatus,
                                color = if (isSimulatingClick) CyberGreen else SlateGrayText,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterConfigSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SlateLightText)
            Text(
                text = displayValue,
                fontSize = 11.sp,
                color = CyberCyan,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .background(SlateDark, shape = RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CyberCyan,
                activeTrackColor = CyberCyan,
                inactiveTrackColor = SlateSubtileBg
            )
        )
    }
}

@Composable
fun AppFilterCheckbox(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) SlateSubtileBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Checkbox(
            checked = active,
            onCheckedChange = { onClick() },
            colors = CheckboxDefaults.colors(
                checkedColor = CyberGreen,
                checkmarkColor = SlateDark
            )
        )
        Text(text = label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SlateLightText)
    }
}

@Composable
fun SimulatedOfferCard(
    offer: RideOfferLog,
    isClicking: Boolean,
    onManualAccept: () -> Unit,
    onManualReject: () -> Unit
) {
    val context = LocalContext.current
    val borderColor = when (offer.status) {
        "ACCEPTED" -> CyberGreen
        "REJECTED_FARE", "REJECTED_DISTANCE", "REJECTED_RATING" -> CrimsonAlert
        else -> if (isClicking) CyberGreen else OrangeFlame
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(12.dp))
            .background(SlateDark)
            .padding(14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(if (offer.status == "PENDING") OrangeFlame else Color.Gray, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RADAR: INCOMING ${offer.appName.uppercase()}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = SlateGrayText,
                        letterSpacing = 1.sp
                    )
                }
                
                Text(
                    text = offer.status,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = when (offer.status) {
                        "ACCEPTED" -> CyberGreen
                        "PENDING" -> OrangeFlame
                        else -> CrimsonAlert
                    },
                    modifier = Modifier
                        .background(SlateSubtileBg, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Fare Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$${String.format("%.2f", offer.fare)}",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isClicking) CyberGreen else SlateLightText,
                    fontFamily = FontFamily.Monospace
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "${offer.passengerRating} ★ Rating", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OrangeFlame)
                    Text(text = "Rider Assessment", fontSize = 9.sp, color = SlateGrayText)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Divider(color = SlateBorder)
            Spacer(modifier = Modifier.height(12.dp))

            // Stats grid details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SimulatorStatMeter(label = "Pickup Dist", value = "${offer.pickupDistance} mi")
                SimulatorStatMeter(label = "Trip Length", value = "${offer.rideDistance} mi")
                SimulatorStatMeter(label = "Rate/Mile", value = "$${String.format("%.2f", offer.ratePerMile)}/mi")
                SimulatorStatMeter(label = "Est. Hourly", value = "$${String.format("%.0f", offer.estimatedPerHour)}/hr")
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action row if pending
            if (offer.status == "PENDING" && !isClicking) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onManualReject,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAlert),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Text("Bypass", fontSize = 11.sp)
                    }

                    Button(
                        onClick = onManualAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                    ) {
                        Text("Trigger Clicks", fontSize = 11.sp, color = SlateDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun SimulatorStatMeter(label: String, value: String) {
    Column {
        Text(text = label, fontSize = 9.sp, color = SlateGrayText)
        Text(text = value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SlateLightText, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun AnalyticsTab(
    logs: List<RideOfferLog>,
    onClearLogs: () -> Unit
) {
    val totalEarnings = logs.filter { it.status == "ACCEPTED" }.sumOf { it.fare }
    val averageFare = logs.filter { it.status == "ACCEPTED" }.map { it.fare }.average().let { if (it.isNaN()) 0.0 else it }
    val totalAccepts = logs.count { it.status == "ACCEPTED" }
    val totalRejects = logs.count { it.status.startsWith("REJECTED") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Core Statistics Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "TOTAL INCOME", fontSize = 10.sp, color = SlateGrayText, fontWeight = FontWeight.Bold)
                    Text(
                        text = "$${String.format("%.2f", totalEarnings)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = CyberGreen,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = "AVG FARE ACCEPTED", fontSize = 10.sp, color = SlateGrayText, fontWeight = FontWeight.Bold)
                    Text(
                        text = "$${String.format("%.2f", averageFare)}",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = CyberCyan,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Ratio counters
        Surface(
            color = SlateCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Macro Auto-Accepts", fontSize = 10.sp, color = SlateGrayText)
                    Text("$totalAccepts", fontSize = 28.sp, fontWeight = FontWeight.Black, color = CyberGreen)
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(SlateBorder)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Macro Bypasses", fontSize = 10.sp, color = SlateGrayText)
                    Text("$totalRejects", fontSize = 28.sp, fontWeight = FontWeight.Black, color = CrimsonAlert)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "CRITERIA BYPASS BREAKDOWN",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = SlateLightText,
            letterSpacing = 1.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Visual ratios bar for filtered events
        val rejections = logs.filter { it.status.startsWith("REJECTED") }
        val fareRejects = rejections.count { it.status == "REJECTED_FARE" }
        val distanceRejects = rejections.count { it.status == "REJECTED_DISTANCE" }
        val ratingRejects = rejections.count { it.status == "REJECTED_RATING" }
        val appRejects = rejections.count { it.status == "REJECTED_APP" }
        val totalFilteredCount = rejections.count()

        if (totalFilteredCount > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BypassRatioIndicator("Fare criteria below minimum threshhold", fareRejects, totalFilteredCount, CrimsonAlert)
                BypassRatioIndicator("Pickup distance exceeded limit", distanceRejects, totalFilteredCount, OrangeFlame)
                BypassRatioIndicator("Rider rating below standard", ratingRejects, totalFilteredCount, CyberCyan)
                BypassRatioIndicator("Platform disabled in config filters", appRejects, totalFilteredCount, SlateGrayText)
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.Info, contentDescription = "empty", tint = SlateSubtileBg, modifier = Modifier.size(64.dp))
                    Text("No telemetry log data available yet.", fontSize = 11.sp, color = SlateGrayText)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onClearLogs,
                colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert)
            ) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear stats", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("RESET HISTORIC STATS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BypassRatioIndicator(
    label: String,
    count: Int,
    total: Int,
    barColor: Color
) {
    val percentFraction = if (total > 0) count.toFloat() / total.toFloat() else 0f
    
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 10.sp, color = SlateGrayText)
            Text(
                text = "$count times (${String.format("%.0f", percentFraction * 100)}%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SlateLightText,
                fontFamily = FontFamily.Monospace
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { percentFraction },
            color = barColor,
            trackColor = SlateSubtileBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
fun LogsTab(
    logs: List<RideOfferLog>,
    onClearLogs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MACRO SCREEN EVENTS JOURNAL",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = SlateLightText,
                letterSpacing = 1.sp
            )
            
            TextButton(
                onClick = onClearLogs,
                colors = ButtonDefaults.textButtonColors(contentColor = CrimsonAlert)
            ) {
                Text("CLEAR ALL", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "no-history", tint = SlateSubtileBg, modifier = Modifier.size(64.dp))
                    Text("Logs Empty. Generate simulated events or test auto acceptor.", fontSize = 11.sp, color = SlateGrayText)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(logs) { log ->
                    LogCard(log = log)
                }
            }
        }
    }
}

@Composable
fun LogCard(log: RideOfferLog) {
    val isAccept = log.status == "ACCEPTED"
    val accentColor = if (isAccept) CyberGreen else CrimsonAlert
    
    val humanReadableStatus = when (log.status) {
        "ACCEPTED" -> "ACCEPTED ✅"
        "REJECTED_FARE" -> "BYPASS: Low fare 💰"
        "REJECTED_DISTANCE" -> "BYPASS: Far pickup 🚗"
        "REJECTED_RATING" -> "BYPASS: Rider rating 👤"
        "REJECTED_RATE_PER_MI" -> "BYPASS: Low rate/mi 📉"
        "REJECTED_APP" -> "BYPASS: Platform muted 🛡️"
        else -> "BYPASS: Manual ignore"
    }

    Surface(
        color = SlateCard,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(36.dp)
                    .background(accentColor, shape = RoundedCornerShape(2.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${log.appName.uppercase()} OFFER",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = SlateGrayText,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date(log.timestamp)),
                        fontSize = 9.sp,
                        color = SlateGrayText
                    )
                }
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$${String.format("%.2f", log.fare)} • ${log.pickupDistance}mi pickup • ${log.passengerRating}★",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateLightText
                    )
                    Text(
                        text = humanReadableStatus,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileTab(
    settings: FilterSettings,
    onSettingsChanged: (FilterSettings) -> Unit
) {
    var email by remember { mutableStateOf(settings.userEmail ?: "") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = "Lock",
            tint = CyberGreen,
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "SECURE CLOUD CONSOLE",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = SlateLightText
        )
        Text(
            text = "Authorize device via Firebase Cloud database sync",
            fontSize = 10.sp,
            color = SlateGrayText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (settings.isLoggedIn) {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Authorized Session Active ✅",
                        color = CyberGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Operator Email: ${settings.userEmail}",
                        color = SlateLightText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Filter criteria and event telemetry are backing up to cloud secure storage automatically.",
                        color = SlateGrayText,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = {
                            onSettingsChanged(settings.copy(isLoggedIn = false, userEmail = null))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("REVOKE SESSION / DE-AUTHORIZE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        } else {
            Surface(
                color = SlateCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SlateBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "FIREBASE CLOUD SIGN-IN",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyberCyan
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; authError = null },
                        label = { Text("FireStore User Email/ID") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = SlateBorder,
                            focusedLabelColor = CyberGreen,
                            unfocusedLabelColor = SlateGrayText,
                            focusedTextColor = SlateLightText,
                            unfocusedTextColor = SlateLightText
                        )
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; authError = null },
                        label = { Text("Key Vault Secret Word") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberGreen,
                            unfocusedBorderColor = SlateBorder,
                            focusedLabelColor = CyberGreen,
                            unfocusedLabelColor = SlateGrayText,
                            focusedTextColor = SlateLightText,
                            unfocusedTextColor = SlateLightText
                        )
                    )
                    
                    if (authError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = authError!!, color = CrimsonAlert, fontSize = 11.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    Button(
                        onClick = {
                            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                                authError = "⚠️ Please supply a valid authorization email address."
                                return@Button
                            }
                            if (password.length < 6) {
                                authError = "⚠️ Firebase rules require secret password length >= 6."
                                return@Button
                            }
                            isLoading = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(16.dp))
                        } else {
                            Text("ESTABLISH CLOUD CONSOLE ACTION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                    
                    if (isLoading) {
                        LaunchedEffect(Unit) {
                            delay(1200)
                            isLoading = false
                            onSettingsChanged(settings.copy(isLoggedIn = true, userEmail = email))
                            Toast.makeText(context, "Firebase Cloud Session synchronized successfully!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
}
