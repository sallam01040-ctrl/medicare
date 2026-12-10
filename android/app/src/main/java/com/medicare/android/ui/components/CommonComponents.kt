package com.medicare.android.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medicare.android.data.repository.MedicareRepository
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun StatusChip(status: String) {
    val (bg, fg) = when (status) {
        "PENDING", "MODERATE" -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        "CONFIRMED", "MANAGED" -> Color(0xFFCCFBF1) to Color(0xFF115E59)
        "APPROVED", "COMPLETED", "ACTIVE" -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        "REJECTED", "CANCELLED", "SEVERE" -> Color(0xFFFFE4E6) to Color(0xFF9F1239)
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = status,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun ErrorBanner(message: String?) {
    if (message.isNullOrBlank()) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun AuthenticatedAvatar(
    repository: MedicareRepository,
    userId: String,
    hasPhoto: Boolean,
    isPublicDoctor: Boolean = false,
    refreshKey: Int = 0,
    size: Dp = 44.dp,
) {
    var bitmap by remember(userId, hasPhoto, refreshKey) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(userId, hasPhoto, refreshKey) {
        bitmap = if (hasPhoto) {
            val path = if (isPublicDoctor) "api/v1/doctors/$userId/photo" else "api/v1/users/$userId/photo"
            repository.fetchAuthorizedImage(path)
        } else {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

@Composable
fun StarSelector(rating: Int, onChange: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { star ->
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "$star",
                tint = if (star <= rating) Color(0xFFD97706) else Color(0xFF94A3B8),
                modifier = Modifier
                    .size(32.dp)
                    .clickable { onChange(star) },
            )
        }
    }
}

fun formatInstantDisplay(iso: String?, zoneIdStr: String = "Africa/Cairo"): String {
    if (iso.isNullOrBlank()) return "—"
    return try {
        val instant = Instant.parse(iso)
        val zone = ZoneId.of(zoneIdStr)
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(instant.atZone(zone))
    } catch (_: Exception) {
        iso
    }
}
