package com.medira.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medira.app.domain.safety.SafetyAssessment
import com.medira.app.ui.theme.MediraCyan
import com.medira.app.ui.theme.MediraDanger
import com.medira.app.ui.theme.MediraNavy
import com.medira.app.ui.theme.MediraTurquoise

@Composable
fun MediraLogoMark(size: Dp = 44.dp, lightOnDark: Boolean = false) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val grad = Brush.linearGradient(
            colors = if (lightOnDark) {
                listOf(MediraCyan, MediraTurquoise)
            } else {
                listOf(MediraNavy, Color(0xFF0E4A6F), MediraCyan)
            },
            start = Offset.Zero,
            end = Offset(w, h)
        )
        drawRoundRect(
            brush = grad,
            cornerRadius = CornerRadius(w * 0.25f, w * 0.25f)
        )
        // Subtle clinical cross
        val crossColor = Color.White.copy(alpha = 0.22f)
        drawLine(
            color = crossColor,
            start = Offset(w * 0.5f, h * 0.24f),
            end = Offset(w * 0.5f, h * 0.76f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = crossColor,
            start = Offset(w * 0.24f, h * 0.5f),
            end = Offset(w * 0.76f, h * 0.5f),
            strokeWidth = w * 0.065f,
            cap = StrokeCap.Round
        )
        // Intelligent pulse waveform
        val path = Path().apply {
            moveTo(w * 0.20f, h * 0.53f)
            lineTo(w * 0.35f, h * 0.53f)
            lineTo(w * 0.43f, h * 0.35f)
            lineTo(w * 0.54f, h * 0.67f)
            lineTo(w * 0.62f, h * 0.47f)
            lineTo(w * 0.79f, h * 0.47f)
        }
        drawPath(
            path = path,
            color = MediraCyan,
            style = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = path,
            color = Color.White,
            style = Stroke(width = w * 0.04f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(
            color = MediraTurquoise,
            radius = w * 0.055f,
            center = Offset(w * 0.79f, h * 0.47f)
        )
    }
}

@Composable
fun EmergencySafetyBanner(safety: SafetyAssessment, language: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MediraDanger.copy(alpha = 0.1f)),
        border = BorderStroke(1.dp, MediraDanger.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MediraDanger)
                Text(
                    text = if (language == "fr") "Signes d'Alerte Vitale Détectés" else "Emergency Warning Signs Detected",
                    style = MaterialTheme.typography.titleMedium,
                    color = MediraDanger,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(text = safety.actionMessage, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = safety.emergencyNumbersSummary,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MediraDanger
            )
        }
    }
}

@Composable
fun AnimatedAudioWaveform(active: Boolean, level: Float) {
    val transition = rememberInfiniteTransition(label = "wave")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val multipliers = listOf(0.45f, 0.8f, 0.55f, 1.0f, 0.7f, 0.9f, 0.5f, 0.85f, 0.45f)
    Row(
        modifier = Modifier.height(64.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        multipliers.forEachIndexed { idx, base ->
            val factor = if (active) {
                ((base * 0.6f) + (level * 0.4f) * (if (idx % 2 == 0) pulse else 1.25f - pulse)).coerceIn(0.25f, 1f)
            } else {
                base * 0.35f
            }
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height((56 * factor).dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) MediraCyan else MediraCyan.copy(alpha = 0.35f))
            )
        }
    }
}

@Composable
fun MediraActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MediraCyan)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            )
        }
    }
}
