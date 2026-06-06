package com.example.auto_scroll.presentation.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SwipeUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auto_scroll.di.airScrollViewModelFactory
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.presentation.components.AirCard
import com.example.auto_scroll.presentation.components.MetricTile
import com.example.auto_scroll.presentation.components.SectionHeader
import com.example.auto_scroll.presentation.components.gestureColor
import com.example.auto_scroll.ui.theme.AirCyan
import com.example.auto_scroll.ui.theme.AirOrange
import com.example.auto_scroll.ui.theme.AirPink
import com.example.auto_scroll.ui.theme.AirViolet
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    viewModel: AnalyticsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(factory = airScrollViewModelFactory),
) {
    val analytics by viewModel.analytics.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Analytics", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Black) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::clearAll) { Icon(Icons.Default.DeleteSweep, "Clear", tint = AirPink) }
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
            SectionHeader("Overview", color = AirViolet)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile("Gestures", analytics.totalGestures.toString(), AirViolet, Modifier.weight(1f), Icons.Default.TouchApp)
                MetricTile("Scrolls", analytics.totalScrolls.toString(), AirCyan, Modifier.weight(1f), Icons.Default.SwipeUp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile("Likes", analytics.totalLikes.toString(), AirPink, Modifier.weight(1f), Icons.Default.Favorite)
                MetricTile("Session Time", formatDuration(analytics.totalSessionDurationMs), AirOrange, Modifier.weight(1f), Icons.Default.Timer)
            }

            SectionHeader("By Gesture", color = AirCyan)
            AirCard {
                val maxCount = (analytics.perGestureCounts.values.maxOrNull() ?: 1L).coerceAtLeast(1L)
                val types = listOf(
                    GestureType.SWIPE_UP, GestureType.VICTORY,
                    GestureType.THUMBS_UP, GestureType.OPEN_PALM, GestureType.CLOSED_FIST,
                )
                types.forEach { type ->
                    GestureBar(type.displayName, analytics.perGestureCounts[type] ?: 0L, maxCount, gestureColor(type))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GestureBar(label: String, count: Long, maxCount: Long, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.padding(vertical = 7.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(count.toString(), color = color, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(color),
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(ms)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms) % 60
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return when {
        hours > 0 -> "${hours}h ${minutes}m"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}
