package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppTheme
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily

@Composable
fun BrandWordmark(modifier: Modifier = Modifier, lightOnDark: Boolean = false) {
    val slateColor = if (lightOnDark) Color.White else MaterialTheme.colorScheme.primary
    val terraColor = MaterialTheme.colorScheme.secondary
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (lightOnDark) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Architecture,
                contentDescription = "Qurilish Smeta logo",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = slateColor, fontWeight = FontWeight.Bold)) { append("Qurilish ") }
                withStyle(SpanStyle(color = terraColor, fontWeight = FontWeight.Bold)) { append("Smeta") }
            },
            fontFamily = DisplayFontFamily,
            fontSize = 18.sp,
            letterSpacing = (-0.4).sp
        )
    }
}

@Composable
fun CheckBadge(text: String = "[CHECK]", modifier: Modifier = Modifier) {
    val sem = AppTheme.semantic
    Surface(
        modifier = modifier,
        color = sem.checkBg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, sem.checkBorder.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.WarningAmber,
                contentDescription = "Unverified price",
                tint = sem.checkFg,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = text,
                color = sem.checkFg,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun VerifyBadge(text: String = "[VERIFY]", modifier: Modifier = Modifier) {
    val sem = AppTheme.semantic
    Surface(
        modifier = modifier,
        color = sem.verifyBg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, sem.verifyBorder.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = "Needs verification",
                tint = sem.verifyFg,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = text,
                color = sem.verifyFg,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun NormNeededBadge(text: String = "[NORM NEEDED]", modifier: Modifier = Modifier) {
    val sem = AppTheme.semantic
    Surface(
        modifier = modifier,
        color = sem.dangerBg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, sem.dangerBorder.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.ErrorOutline,
                contentDescription = "Missing construction norm",
                tint = sem.dangerFg,
                modifier = Modifier.size(11.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = text,
                color = sem.dangerFg,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun VerifiedStatusBadge(verified: Boolean, label: String, modifier: Modifier = Modifier) {
    val sem = AppTheme.semantic
    val bg = if (verified) sem.verifiedBg else sem.checkBg
    val fg = if (verified) sem.verifiedFg else sem.checkFg
    val border = if (verified) sem.verifiedBorder else sem.checkBorder
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, border.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (verified) Icons.Filled.CheckCircle else Icons.Filled.HourglassTop,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(label, color = fg, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun DemoTag(text: String = "Demo", modifier: Modifier = Modifier) {
    val sem = AppTheme.semantic
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(sem.demoBg)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = sem.demoFg,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp
        )
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            androidx.compose.foundation.layout.Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        trailing?.invoke()
    }
}
