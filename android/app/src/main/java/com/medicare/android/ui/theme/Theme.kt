package com.medicare.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.medicare.android.data.local.ThemeMode
import java.util.Locale

@Composable
fun MediCareTheme(
    themeMode: ThemeMode,
    language: String? = null,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val configLocale = LocalConfiguration.current.locales.let {
        if (!it.isEmpty) it[0] else Locale.getDefault()
    }
    val activeLang = language ?: configLocale.language
    val isArabic = activeLang.startsWith("ar", ignoreCase = true)
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val extendedColors = if (dark) DarkExtendedColors else LightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }

    CompositionLocalProvider(
        LocalMediCareColors provides extendedColors,
        LocalLayoutDirection provides layoutDirection,
    ) {
        MaterialTheme(
            colorScheme = if (dark) MediCareDarkColorScheme else MediCareLightColorScheme,
            typography = medicareTypography(isArabic = isArabic),
            shapes = MediCareShapes,
            content = content,
        )
    }
}

object MediCareThemeTokens {
    val colors: MediCareExtendedColors
        @Composable
        get() = LocalMediCareColors.current
}
