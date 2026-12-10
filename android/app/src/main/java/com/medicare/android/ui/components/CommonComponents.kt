package com.medicare.android.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.medicare.android.R
import com.medicare.android.data.repository.MedicareRepository
import com.medicare.android.ui.theme.MediCareThemeTokens
import com.medicare.android.ui.theme.SemanticBadgeColors
import com.medicare.android.ui.theme.tabularNums
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MediCareCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MediCareThemeTokens.colors.cardBorder,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    animateSize: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardModifier = if (animateSize) modifier.animateContentSize() else modifier
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 1.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 0.5.dp,
        ) {
            Column(
                modifier = Modifier.padding(contentPadding),
                content = content,
            )
        }
    }
}

@Composable
fun localizedStatusLabel(status: String): String {
    return when (status.uppercase(Locale.ROOT)) {
        "PENDING" -> stringResource(R.string.status_pending)
        "CONFIRMED" -> stringResource(R.string.status_confirmed)
        "APPROVED" -> stringResource(R.string.status_approved)
        "COMPLETED" -> stringResource(R.string.status_completed)
        "ACTIVE" -> stringResource(R.string.status_active)
        "INACTIVE" -> stringResource(R.string.status_inactive)
        "CHRONIC" -> stringResource(R.string.status_chronic)
        "MANAGED" -> stringResource(R.string.status_managed)
        "RESOLVED" -> stringResource(R.string.status_resolved)
        "REJECTED" -> stringResource(R.string.status_rejected)
        "CANCELLED" -> stringResource(R.string.status_cancelled)
        "NO_SHOW" -> stringResource(R.string.status_no_show)
        "MILD" -> stringResource(R.string.status_mild)
        "MODERATE" -> stringResource(R.string.status_moderate)
        "SEVERE" -> stringResource(R.string.status_severe)
        "PATIENT" -> stringResource(R.string.role_patient)
        "DOCTOR" -> stringResource(R.string.role_doctor)
        "ADMIN" -> stringResource(R.string.role_admin)
        else -> status
    }
}

@Composable
fun semanticColorsForStatus(status: String): SemanticBadgeColors {
    val ext = MediCareThemeTokens.colors
    return when (status.uppercase(Locale.ROOT)) {
        "PENDING", "MODERATE" -> ext.amber
        "CONFIRMED", "MANAGED" -> ext.teal
        "APPROVED", "COMPLETED", "ACTIVE" -> ext.emerald
        "CHRONIC" -> ext.sky
        "REJECTED", "CANCELLED", "SEVERE" -> ext.rose
        else -> ext.slate
    }
}

@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
) {
    val palette = semanticColorsForStatus(status)
    val label = localizedStatusLabel(status)
    Surface(
        modifier = modifier,
        color = palette.container,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.dot),
                )
            }
            Text(
                text = label,
                color = palette.content,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun StatusChip(status: String) {
    StatusBadge(status = status)
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SecondaryOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
) {
    val fg = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val border = if (isDestructive) {
        MediCareThemeTokens.colors.rose.border
    } else {
        MaterialTheme.colorScheme.outline
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = fg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ErrorBanner(message: String?) {
    val palette = MediCareThemeTokens.colors.rose
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Surface(
            color = palette.container,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message.orEmpty(),
                    color = palette.content,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun SuccessBanner(message: String?) {
    val palette = MediCareThemeTokens.colors.emerald
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Surface(
            color = palette.container,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message.orEmpty(),
                    color = palette.content,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun WarningBanner(
    title: String?,
    message: String?,
    isSevere: Boolean = false,
) {
    val palette = if (isSevere) MediCareThemeTokens.colors.rose else MediCareThemeTokens.colors.amber
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Surface(
            color = palette.container,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = palette.content,
                    modifier = Modifier.size(20.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (!title.isNullOrBlank()) {
                        Text(
                            text = title,
                            color = palette.content,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = message.orEmpty(),
                        color = palette.content,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MediCareThemeTokens.colors.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MediCareThemeTokens.colors.teal.container)
                    .border(1.dp, MediCareThemeTokens.colors.teal.border, CircleShape),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(2.dp))
                SecondaryOutlinedButton(
                    text = actionLabel,
                    onClick = onAction,
                )
            }
        }
    }
}

@Composable
fun ShimmerListPlaceholder(
    count: Int = 3,
    cardHeight: Dp = 88.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translate by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerOffset",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 300f, 0f),
        end = Offset(translate, 200f),
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .clip(MaterialTheme.shapes.medium)
                    .background(brush)
                    .border(1.dp, MediCareThemeTokens.colors.cardBorder, MaterialTheme.shapes.medium),
            )
        }
    }
}

@Composable
fun <T> LoadingCrossfade(
    loading: Boolean,
    skeletonCount: Int = 3,
    skeletonHeight: Dp = 88.dp,
    content: @Composable () -> Unit,
) {
    Crossfade(
        targetState = loading,
        animationSpec = tween(durationMillis = 220),
        label = "loadingCrossfade",
    ) { isLoading ->
        if (isLoading) {
            ShimmerListPlaceholder(count = skeletonCount, cardHeight = skeletonHeight)
        } else {
            content()
        }
    }
}

fun extractInitials(fullName: String?): String {
    if (fullName.isNullOrBlank()) return ""
    val cleaned = fullName
        .replace(Regex("^(Dr\\.|Doctor|د\\.|دكتور|دكتورة)\\s+", RegexOption.IGNORE_CASE), "")
        .trim()
    val parts = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return ""
    val first = parts.first().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
    val second = if (parts.size > 1) parts.last().firstOrNull()?.uppercaseChar()?.toString().orEmpty() else ""
    return (first + second).trim()
}

@Composable
fun AvatarInitials(
    name: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val teal = MediCareThemeTokens.colors.teal
    val initials = remember(name) { extractInitials(name) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(teal.container, MaterialTheme.colorScheme.primaryContainer),
                )
            )
            .border(1.dp, teal.border, CircleShape),
    ) {
        if (initials.isNotEmpty()) {
            Text(
                text = initials,
                color = teal.content,
                style = if (size >= 54.dp) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.labelLarge
                },
                fontWeight = FontWeight.Bold,
            )
        } else {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = teal.content,
                modifier = Modifier.size(size * 0.52f),
            )
        }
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
    name: String = "",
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
            contentDescription = name.ifBlank { null },
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, MediCareThemeTokens.colors.cardBorder, CircleShape),
        )
    } else {
        AvatarInitials(name = name, size = size)
    }
}

@Composable
fun RatingStars(
    rating: Double,
    reviewCount: Long? = null,
    modifier: Modifier = Modifier,
) {
    val gold = MediCareThemeTokens.colors.starGold
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = gold,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = String.format(Locale.US, "%.1f", rating),
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (reviewCount != null) {
            Text(
                text = "(${stringResource(R.string.reviews_count_fmt, reviewCount.toInt())})",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun StarSelector(rating: Int, onChange: (Int) -> Unit) {
    val gold = MediCareThemeTokens.colors.starGold
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { star ->
            val filled = star <= rating
            IconButton(
                onClick = { onChange(star) },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = if (filled) Icons.Default.Star else Icons.Outlined.StarOutline,
                    contentDescription = "$star",
                    tint = if (filled) gold else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

@Composable
fun localizedDayName(dayOfWeek: Int): String {
    return when (dayOfWeek) {
        1 -> stringResource(R.string.day_1)
        2 -> stringResource(R.string.day_2)
        3 -> stringResource(R.string.day_3)
        4 -> stringResource(R.string.day_4)
        5 -> stringResource(R.string.day_5)
        6 -> stringResource(R.string.day_6)
        7 -> stringResource(R.string.day_7)
        else -> dayOfWeek.toString()
    }
}

data class DateBadgeParts(
    val dayOfMonth: String,
    val monthShort: String,
    val timeText: String,
    val fullDisplay: String,
)

fun extractDateBadgeParts(
    iso: String?,
    zoneIdStr: String = "Africa/Cairo",
    locale: Locale = Locale.getDefault(),
): DateBadgeParts {
    if (iso.isNullOrBlank()) {
        return DateBadgeParts("--", "---", "--:--", "—")
    }
    return try {
        val instant = Instant.parse(iso)
        val zone = runCatching { ZoneId.of(zoneIdStr) }.getOrDefault(ZoneId.of("Africa/Cairo"))
        val zdt = instant.atZone(zone)
        DateBadgeParts(
            dayOfMonth = DateTimeFormatter.ofPattern("dd", Locale.US).format(zdt),
            monthShort = DateTimeFormatter.ofPattern("MMM", locale).format(zdt),
            timeText = DateTimeFormatter.ofPattern("HH:mm", Locale.US).format(zdt),
            fullDisplay = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy · HH:mm", locale).format(zdt),
        )
    } catch (_: Exception) {
        DateBadgeParts("--", "---", "--:--", iso)
    }
}

fun formatLocalDateFriendly(dateStr: String, locale: Locale = Locale.getDefault()): String {
    return try {
        val ld = LocalDate.parse(dateStr)
        DateTimeFormatter.ofPattern("EEE, dd MMM", locale).format(ld)
    } catch (_: Exception) {
        dateStr
    }
}

fun formatFeeAmount(amount: Double): String {
    return if (amount % 1.0 == 0.0) {
        amount.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", amount)
    }
}

fun formatInstantDisplay(iso: String?, zoneIdStr: String = "Africa/Cairo"): String {
    if (iso.isNullOrBlank()) return "—"
    return try {
        val instant = Instant.parse(iso)
        val zone = runCatching { ZoneId.of(zoneIdStr) }.getOrDefault(ZoneId.of("Africa/Cairo"))
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US).format(instant.atZone(zone))
    } catch (_: Exception) {
        iso
    }
}
