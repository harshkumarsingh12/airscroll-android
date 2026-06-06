package com.example.auto_scroll.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auto_scroll.di.airScrollViewModelFactory
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.Sensitivity
import com.example.auto_scroll.presentation.components.AirCard
import com.example.auto_scroll.presentation.components.SectionHeader
import com.example.auto_scroll.presentation.components.gestureColor
import com.example.auto_scroll.ui.theme.AirAmber
import com.example.auto_scroll.ui.theme.AirCyan
import com.example.auto_scroll.ui.theme.AirOnAccent
import com.example.auto_scroll.ui.theme.AirPink
import com.example.auto_scroll.ui.theme.AirViolet

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = airScrollViewModelFactory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Black) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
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
            //Gesture toggles
            SectionHeader("Gestures", color = AirViolet)
            AirCard {
                GestureToggle("Swipe Up → Next reel", gestureColor(GestureType.SWIPE_UP), settings.swipeUpEnabled) {
                    viewModel.setGestureEnabled(GestureType.SWIPE_UP, it)
                }
                GestureToggle("Victory ✌️ → Previous reel", gestureColor(GestureType.VICTORY), settings.victoryEnabled) {
                    viewModel.setGestureEnabled(GestureType.VICTORY, it)
                }
                GestureToggle("Thumbs Up → Like (double-tap)", gestureColor(GestureType.THUMBS_UP), settings.thumbsUpEnabled) {
                    viewModel.setGestureEnabled(GestureType.THUMBS_UP, it)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Detection never pauses on its own. Pause it yourself from the overlay " +
                        "bubble or the notification. To resume hands-free, make a fist then " +
                        "open your hand (clench & release).",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            }

            //Sensitivity
            SectionHeader("Sensitivity", color = AirCyan)
            AirCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Sensitivity.entries.forEach { level ->
                        FilterChip(
                            selected = settings.sensitivity == level,
                            onClick = { viewModel.setSensitivity(level) },
                            label = { Text(level.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AirCyan,
                                selectedLabelColor = AirOnAccent,
                            ),
                        )
                    }
                }
                if (settings.sensitivity == Sensitivity.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Custom uses the values last tuned in Calibration.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                    )
                }
            }

            //Cooldown
            SectionHeader("Cooldown", color = AirAmber)
            AirCard {
                val options = listOf(300L, 500L, 600L, 1000L, 1500L)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    options.forEach { ms ->
                        FilterChip(
                            selected = settings.cooldownMs == ms,
                            onClick = { viewModel.setCooldown(ms) },
                            label = { Text(formatCooldown(ms)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AirAmber,
                                selectedLabelColor = AirOnAccent,
                            ),
                        )
                    }
                }
            }

            //Like behaviour
            SectionHeader("Like", color = AirPink)
            AirCard {
                Text(
                    "Thumbs Up double-taps the centre of the screen to like the current reel. " +
                        "No coordinates to configure.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GestureToggle(label: String, accent: Color, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(accent))
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AirOnAccent,
                checkedTrackColor = accent,
            ),
        )
    }
}

private fun formatCooldown(ms: Long): String =
    if (ms % 1000L == 0L) "${ms / 1000} sec" else "${ms / 1000.0} sec"
