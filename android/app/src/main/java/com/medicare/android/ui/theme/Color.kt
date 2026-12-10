package com.medicare.android.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Brand Clinical Teal
val Teal50 = Color(0xFFF0FDFA)
val Teal100 = Color(0xFFCCFBF1)
val Teal200 = Color(0xFF99F6E4)
val Teal300 = Color(0xFF5EEAD4)
val Teal400 = Color(0xFF2DD4BF)
val Teal500 = Color(0xFF14B8A6)
val Teal600 = Color(0xFF0D9488)
val Teal700 = Color(0xFF0F766E)
val Teal800 = Color(0xFF115E59)
val Teal900 = Color(0xFF134E4A)
val Teal950 = Color(0xFF042F2E)

// Crisp Clinical Slate Neutrals
val Slate50 = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate300 = Color(0xFFCBD5E1)
val Slate400 = Color(0xFF94A3B8)
val Slate500 = Color(0xFF64748B)
val Slate600 = Color(0xFF475569)
val Slate700 = Color(0xFF334155)
val Slate800 = Color(0xFF1E293B)
val Slate900 = Color(0xFF0F172A)
val Slate950 = Color(0xFF020617)

@Immutable
data class SemanticBadgeColors(
    val container: Color,
    val content: Color,
    val border: Color,
    val dot: Color,
)

@Immutable
data class MediCareExtendedColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val subtleSurface: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val heroOnSurface: Color,
    val heroSubtleText: Color,
    val emerald: SemanticBadgeColors,
    val teal: SemanticBadgeColors,
    val amber: SemanticBadgeColors,
    val rose: SemanticBadgeColors,
    val sky: SemanticBadgeColors,
    val slate: SemanticBadgeColors,
    val starGold: Color,
)

val LightExtendedColors = MediCareExtendedColors(
    isDark = false,
    cardBorder = Slate200,
    subtleSurface = Teal50,
    heroGradientStart = Teal700,
    heroGradientEnd = Teal900,
    heroOnSurface = Color.White,
    heroSubtleText = Teal100,
    emerald = SemanticBadgeColors(
        container = Color(0xFFECFDF5),
        content = Color(0xFF065F46),
        border = Color(0xFFA7F3D0),
        dot = Color(0xFF10B981),
    ),
    teal = SemanticBadgeColors(
        container = Teal50,
        content = Teal800,
        border = Teal200,
        dot = Teal600,
    ),
    amber = SemanticBadgeColors(
        container = Color(0xFFFFFBEB),
        content = Color(0xFF92400E),
        border = Color(0xFFFDE68A),
        dot = Color(0xFFF59E0B),
    ),
    rose = SemanticBadgeColors(
        container = Color(0xFFFFF1F2),
        content = Color(0xFF9F1239),
        border = Color(0xFFFECDD3),
        dot = Color(0xFFE11D48),
    ),
    sky = SemanticBadgeColors(
        container = Color(0xFFF0F9FF),
        content = Color(0xFF075985),
        border = Color(0xFFBAE6FD),
        dot = Color(0xFF0284C7),
    ),
    slate = SemanticBadgeColors(
        container = Slate100,
        content = Slate700,
        border = Slate200,
        dot = Slate500,
    ),
    starGold = Color(0xFFD97706),
)

val DarkExtendedColors = MediCareExtendedColors(
    isDark = true,
    cardBorder = Slate800,
    subtleSurface = Color(0xFF072827),
    heroGradientStart = Color(0xFF115E59),
    heroGradientEnd = Color(0xFF042F2E),
    heroOnSurface = Slate50,
    heroSubtleText = Teal200,
    emerald = SemanticBadgeColors(
        container = Color(0xFF052E24),
        content = Color(0xFFA7F3D0),
        border = Color(0xFF065F46),
        dot = Color(0xFF34D399),
    ),
    teal = SemanticBadgeColors(
        container = Teal950,
        content = Teal200,
        border = Teal800,
        dot = Teal400,
    ),
    amber = SemanticBadgeColors(
        container = Color(0xFF3B1904),
        content = Color(0xFFFDE68A),
        border = Color(0xFF92400E),
        dot = Color(0xFFFBBF24),
    ),
    rose = SemanticBadgeColors(
        container = Color(0xFF3F0818),
        content = Color(0xFFFECDD3),
        border = Color(0xFF9F1239),
        dot = Color(0xFFFB7185),
    ),
    sky = SemanticBadgeColors(
        container = Color(0xFF082F49),
        content = Color(0xFFBAE6FD),
        border = Color(0xFF075985),
        dot = Color(0xFF38BDF8),
    ),
    slate = SemanticBadgeColors(
        container = Slate800,
        content = Slate300,
        border = Slate700,
        dot = Slate400,
    ),
    starGold = Color(0xFFFBBF24),
)

val LocalMediCareColors = staticCompositionLocalOf { LightExtendedColors }

val MediCareLightColorScheme = lightColorScheme(
    primary = Teal700,
    onPrimary = Color.White,
    primaryContainer = Teal100,
    onPrimaryContainer = Teal950,
    secondary = Slate700,
    onSecondary = Color.White,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate900,
    tertiary = Teal600,
    onTertiary = Color.White,
    tertiaryContainer = Teal50,
    onTertiaryContainer = Teal900,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate200,
    surfaceContainerHighest = Slate200,
    outline = Slate300,
    outlineVariant = Slate200,
    error = Color(0xFFBE123C),
    onError = Color.White,
    errorContainer = Color(0xFFFFF1F2),
    onErrorContainer = Color(0xFF881337),
)

val MediCareDarkColorScheme = darkColorScheme(
    primary = Teal400,
    onPrimary = Teal950,
    primaryContainer = Teal800,
    onPrimaryContainer = Teal100,
    secondary = Slate300,
    onSecondary = Slate900,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    tertiary = Teal300,
    onTertiary = Teal950,
    tertiaryContainer = Teal900,
    onTertiaryContainer = Teal100,
    background = Slate950,
    onBackground = Slate50,
    surface = Slate900,
    onSurface = Slate50,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate900,
    surfaceContainer = Slate900,
    surfaceContainerHigh = Slate800,
    surfaceContainerHighest = Slate800,
    outline = Slate700,
    outlineVariant = Slate800,
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF3F0818),
    onErrorContainer = Color(0xFFFECDD3),
)
