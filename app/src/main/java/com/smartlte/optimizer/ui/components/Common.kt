package com.smartlte.optimizer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartlte.optimizer.domain.analyzer.SignalLevel

fun levelColor(l: SignalLevel): Color = when (l) {
    SignalLevel.EXCELLENT -> Color(0xFF2E7D32)
    SignalLevel.GOOD -> Color(0xFF689F38)
    SignalLevel.FAIR -> Color(0xFFEF9A00)
    SignalLevel.POOR -> Color(0xFFC62828)
    SignalLevel.UNKNOWN -> Color(0xFF757575)
}

fun levelColorOrNull(l: SignalLevel): Color? = if (l == SignalLevel.UNKNOWN) null else levelColor(l)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surface,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One label/value line. A null value shows "Unknown" (we never invent data). */
@Composable
fun InfoRow(label: String, value: String?, hint: String? = null, valueColor: Color? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (hint != null) Hint(hint)
        }
        Spacer(Modifier.width(12.dp))
        Text(
            value ?: "Unknown",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = valueColor
                ?: if (value == null) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Collapsed by default so non-technical users are not overwhelmed. */
@Composable
fun Expandable(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    AppCard {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (subtitle != null) Hint(subtitle)
            }
            Text(if (open) "▲" else "▼", color = MaterialTheme.colorScheme.primary)
        }
        if (open) content()
    }
}

@Composable
fun SignalBars(level: SignalLevel, modifier: Modifier = Modifier.size(width = 72.dp, height = 56.dp)) {
    val active = when (level) {
        SignalLevel.EXCELLENT -> 4
        SignalLevel.GOOD -> 3
        SignalLevel.FAIR -> 2
        SignalLevel.POOR -> 1
        SignalLevel.UNKNOWN -> 0
    }
    val on = levelColor(level)
    val off = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val gap = size.width * 0.08f
        val barW = (size.width - gap * 3f) / 4f
        for (i in 0 until 4) {
            val h = size.height * (0.3f + 0.7f * (i + 1).toFloat() / 4f)
            drawRoundRect(
                color = if (i < active) on else off,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 4f)
            )
        }
    }
}
