package com.heatpumper.deutschapp.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/* Farben und Schrift wie in der NewsApp (Design "Magazin"), ohne Dynamic Color. */
private val Light = lightColorScheme(
    primary = Color(0xFF1F5FD1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCE6F8),
    onPrimaryContainer = Color(0xFF0D2E6B),
    inversePrimary = Color(0xFF8DB8FF),
    secondary = Color(0xFF5B3FA0),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E0F5),
    onSecondaryContainer = Color(0xFF2B1A57),
    tertiary = Color(0xFF8A4B00),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBEBD3),
    onTertiaryContainer = Color(0xFF4A2800),
    background = Color(0xFFEEF1F5),
    onBackground = Color(0xFF15202E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF15202E),
    surfaceVariant = Color(0xFFE3E8EF),
    onSurfaceVariant = Color(0xFF5A6779),
    surfaceTint = Color(0xFF1F5FD1),
    inverseSurface = Color(0xFF15202E),
    inverseOnSurface = Color(0xFFE9EEF5),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    outline = Color(0xFF8792A2),
    outlineVariant = Color(0xFFE6EAF0),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDDE2E9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F9FB),
    surfaceContainer = Color(0xFFF2F4F7),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFFFFFFF),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8DB8FF),
    onPrimary = Color(0xFF0F141B),
    primaryContainer = Color(0xFF1E3A6B),
    onPrimaryContainer = Color(0xFFDCE6F8),
    inversePrimary = Color(0xFF1F5FD1),
    secondary = Color(0xFFC3B0F7),
    onSecondary = Color(0xFF0F141B),
    secondaryContainer = Color(0xFF2A2340),
    onSecondaryContainer = Color(0xFFE6E0F5),
    tertiary = Color(0xFFF2B35A),
    onTertiary = Color(0xFF1A1206),
    tertiaryContainer = Color(0xFF3A2A14),
    onTertiaryContainer = Color(0xFFFBEBD3),
    background = Color(0xFF0F141B),
    onBackground = Color(0xFFE9EEF5),
    surface = Color(0xFF1A2230),
    onSurface = Color(0xFFE9EEF5),
    surfaceVariant = Color(0xFF242E3F),
    onSurfaceVariant = Color(0xFFA3AFBF),
    surfaceTint = Color(0xFF8DB8FF),
    inverseSurface = Color(0xFFE9EEF5),
    inverseOnSurface = Color(0xFF15202E),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    outline = Color(0xFF6B7789),
    outlineVariant = Color(0xFF2A3445),
    surfaceBright = Color(0xFF2A3445),
    surfaceDim = Color(0xFF0F141B),
    surfaceContainerLowest = Color(0xFF0B1016),
    surfaceContainerLow = Color(0xFF151C27),
    surfaceContainer = Color(0xFF1A2230),
    surfaceContainerHigh = Color(0xFF1E2736),
    surfaceContainerHighest = Color(0xFF222C3B),
)

/** Kräftigere Überschriften als der Material-Standard, Fließtext unverändert. */
private val AppTypography = Typography().let { t ->
    t.copy(
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
        titleMedium = t.titleMedium.copy(fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
        titleSmall = t.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold),
        bodyMedium = t.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
    )
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content,
    )
}
