package com.example.auto_scroll.presentation.home

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auto_scroll.di.airScrollViewModelFactory
import com.example.auto_scroll.domain.model.DetectionStatus
import com.example.auto_scroll.presentation.components.AirCard
import com.example.auto_scroll.presentation.components.MetricTile
import com.example.auto_scroll.presentation.components.SectionHeader
import com.example.auto_scroll.presentation.components.StatusRow
import com.example.auto_scroll.presentation.components.WarningPill
import com.example.auto_scroll.ui.theme.AirAmber
import com.example.auto_scroll.ui.theme.AirBlue
import com.example.auto_scroll.ui.theme.AirCyan
import com.example.auto_scroll.ui.theme.AirGreen
import com.example.auto_scroll.ui.theme.AirOnAccent
import com.example.auto_scroll.ui.theme.AirOrange
import com.example.auto_scroll.ui.theme.AirPink
import com.example.auto_scroll.ui.theme.AirRed
import com.example.auto_scroll.ui.theme.AirViolet
import com.example.auto_scroll.util.PermissionUtils
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberMultiplePermissionsState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    onOpenCalibration: () -> Unit,
    onOpenAnalytics: () -> Unit,
    viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = airScrollViewModelFactory),
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val runtimePermissions = buildList {
        add(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }
    val permissionState = rememberMultiplePermissionsState(runtimePermissions)
    val cameraGranted = permissionState.permissions
        .firstOrNull { it.permission == Manifest.permission.CAMERA }?.status?.isGranted ?: false

    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text("AirScroll", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Black)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    IconButton(onClick = onOpenAnalytics) { Icon(Icons.Default.BarChart, "Analytics", tint = AirCyan) }
                    IconButton(onClick = onOpenCalibration) { Icon(Icons.Default.CenterFocusStrong, "Calibration", tint = AirOrange) }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Settings", tint = AirViolet) }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            val det = state.detection

            //Hero status card (solid colour by state)
            val (heroColor, heroTitle) = when (det.status) {
                DetectionStatus.RUNNING -> AirGreen to "Detecting"
                DetectionStatus.PAUSED -> AirAmber to "Paused"
                DetectionStatus.STOPPED -> AirViolet to "Ready"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroColor)
                    .padding(20.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(AirOnAccent.copy(alpha = 0.85f)))
                        Text(heroTitle, color = AirOnAccent, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (det.isActive) {
                            val hand = if (det.handPresent) det.currentGesture.displayName else "No hand"
                            "$hand · ${det.fps} fps · ${(det.confidence * 100).toInt()}%"
                        } else {
                            "Put your phone on a stand and press Start."
                        },
                        color = AirOnAccent.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            det.cameraError?.let { err ->
                Spacer(Modifier.height(10.dp))
                WarningPill(err)
                TextButton(onClick = viewModel::clearError) { Text("Dismiss", color = AirAmber) }
            }

            Spacer(Modifier.height(14.dp))

            // Controls
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { if (!cameraGranted) permissionState.launchMultiplePermissionRequest() else viewModel.startDetection() },
                    enabled = !det.isActive,
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AirGreen, contentColor = AirOnAccent),
                ) {
                    Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.size(6.dp)); Text("Start", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = viewModel::stopDetection,
                    enabled = det.isActive,
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AirRed, contentColor = AirOnAccent),
                ) {
                    Icon(Icons.Default.Stop, null); Spacer(Modifier.size(6.dp)); Text("Stop", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = viewModel::toggleOverlay,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AirBlue, contentColor = AirOnAccent),
            ) {
                Icon(Icons.Default.Layers, null); Spacer(Modifier.size(6.dp))
                Text(if (state.overlayShown) "Hide Overlay" else "Show Overlay", fontWeight = FontWeight.Bold)
            }

            //Setup
            SectionHeader("Setup", color = AirViolet)
            AirCard {
                StatusRow(
                    icon = Icons.Default.Accessibility,
                    label = "Accessibility Service",
                    value = if (state.permissions.accessibilityEnabled) "Enabled" else "Tap to enable",
                    granted = state.permissions.accessibilityEnabled,
                    accent = AirViolet,
                    modifier = Modifier.clickable { PermissionUtils.openAccessibilitySettings(context) },
                )
                StatusRow(
                    icon = Icons.Default.CameraAlt,
                    label = "Camera Permission",
                    value = if (cameraGranted) "Granted" else "Tap to grant",
                    granted = cameraGranted,
                    accent = AirGreen,
                    modifier = Modifier.clickable { permissionState.launchMultiplePermissionRequest() },
                )
                StatusRow(
                    icon = Icons.Default.Layers,
                    label = "Display Over Apps",
                    value = if (state.permissions.overlayGranted) "Granted" else "Tap to grant",
                    granted = state.permissions.overlayGranted,
                    accent = AirBlue,
                    modifier = Modifier.clickable { PermissionUtils.openOverlaySettings(context) },
                )
                if (state.permissions.batteryOptimized) {
                    StatusRow(
                        icon = Icons.Default.BatteryAlert,
                        label = "Battery Optimization",
                        value = "May kill detection — tap to disable",
                        granted = false,
                        accent = AirOrange,
                        modifier = Modifier.clickable { PermissionUtils.openBatteryOptimizationSettings(context) },
                    )
                }
            }

            //Stats
            SectionHeader("Your Stats", color = AirCyan)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile("Gestures", state.analytics.totalGestures.toString(), AirViolet, Modifier.weight(1f), Icons.Default.TouchApp)
                MetricTile("Scrolls", state.analytics.totalScrolls.toString(), AirCyan, Modifier.weight(1f), Icons.Default.SwipeUp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile("Likes", state.analytics.totalLikes.toString(), AirPink, Modifier.weight(1f), Icons.Default.Favorite)
                MetricTile("Sessions", state.analytics.sessionCount.toString(), AirOrange, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onOpenAnalytics, modifier = Modifier.fillMaxWidth()) {
                Text("View all analytics", color = AirCyan, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(20.dp))
            Text(
                text = "coded by harsh",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
                fontStyle = FontStyle.Italic,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(24.dp))
        }
    }
}
