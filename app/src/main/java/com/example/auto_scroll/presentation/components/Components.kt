package com.example.auto_scroll.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.ui.theme.AirAmber
import com.example.auto_scroll.ui.theme.AirBlue
import com.example.auto_scroll.ui.theme.AirGreen
import com.example.auto_scroll.ui.theme.AirOnAccent
import com.example.auto_scroll.ui.theme.AirPink
import com.example.auto_scroll.ui.theme.AirPurple
import com.example.auto_scroll.ui.theme.AirRed

// A solid, distinct colour for each gesture — used consistently across the app.
fun gestureColor(type: GestureType): Color = when (type) {
    GestureType.SWIPE_UP -> AirGreen
    GestureType.VICTORY -> AirBlue
    GestureType.THUMBS_UP -> AirPink
    GestureType.OPEN_PALM -> AirAmber
    GestureType.CLOSED_FIST -> AirPurple
    GestureType.NONE -> AirRed
}

// Dark card with a soft outline.
@Composable
fun AirCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(18.dp)) { content() }
    }
}

@Composable
fun SectionHeader(title: String, color: Color = MaterialTheme.colorScheme.primary, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Text(
            text = title.uppercase(),
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            letterSpacing = 1.2.sp,
        )
    }
}

// A solid, brightly-coloured tile showing a big value and a label.
@Composable
fun MetricTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(color)
            .padding(16.dp),
    ) {
        Column {
            if (icon != null) {
                Icon(icon, null, tint = AirOnAccent.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(8.dp))
            }
            Text(value, color = AirOnAccent, fontWeight = FontWeight.Black, fontSize = 30.sp)
            Text(label, color = AirOnAccent.copy(alpha = 0.8f), fontWeight = FontWeight.Medium, fontSize = 13.sp)
        }
    }
}

// Status row: a coloured circular icon chip + label/value + a state dot.
@Composable
fun StatusRow(
    icon: ImageVector,
    label: String,
    value: String,
    granted: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        StatusDot(active = granted)
    }
}

@Composable
fun StatusDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(if (active) AirGreen else MaterialTheme.colorScheme.error),
    )
}

@Composable
fun WarningPill(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(AirAmber.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(AirAmber))
        Text(text, color = AirAmber, fontSize = 13.sp)
    }
}
