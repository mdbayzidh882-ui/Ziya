package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.core.privacy.NeonAccentTheme

private fun createDarkScheme(accentTheme: NeonAccentTheme) = when (accentTheme) {
    NeonAccentTheme.PURPLE -> darkColorScheme(
        primary = ZiyaPalette.NeonPurple,
        onPrimary = Color.White,
        primaryContainer = Color(0xFF281B54),
        onPrimaryContainer = Color(0xFFE9D5FF),
        secondary = ZiyaPalette.NeonCyan,
        onSecondary = ZiyaPalette.NavyVoid,
        secondaryContainer = ZiyaPalette.NavyElevated,
        onSecondaryContainer = ZiyaPalette.NeonCyan,
        tertiary = ZiyaPalette.ElectricBlue,
        onTertiary = Color.White,
        background = ZiyaPalette.NavyVoid,
        onBackground = ZiyaPalette.TextPrimary,
        surface = ZiyaPalette.NavySurface,
        onSurface = ZiyaPalette.TextPrimary,
        surfaceVariant = ZiyaPalette.NavyElevated,
        onSurfaceVariant = ZiyaPalette.TextSecondary,
        outline = ZiyaPalette.GlassBorder,
        error = ZiyaPalette.AlertCoral,
        onError = Color.White
    )

    NeonAccentTheme.BLUE -> darkColorScheme(
        primary = ZiyaPalette.ElectricBlue,
        onPrimary = Color.White,
        primaryContainer = ZiyaPalette.NavyElevated,
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = ZiyaPalette.NeonCyan,
        onSecondary = ZiyaPalette.NavyVoid,
        secondaryContainer = Color(0xFF152A4A),
        onSecondaryContainer = ZiyaPalette.NeonCyan,
        tertiary = ZiyaPalette.NeonPurple,
        onTertiary = Color.White,
        background = ZiyaPalette.NavyVoid,
        onBackground = ZiyaPalette.TextPrimary,
        surface = ZiyaPalette.NavySurface,
        onSurface = ZiyaPalette.TextPrimary,
        surfaceVariant = ZiyaPalette.NavyElevated,
        onSurfaceVariant = ZiyaPalette.TextSecondary,
        outline = ZiyaPalette.GlassBorder,
        error = ZiyaPalette.AlertCoral,
        onError = Color.White
    )

    NeonAccentTheme.CYAN -> darkColorScheme(
        primary = ZiyaPalette.NeonCyan,
        onPrimary = ZiyaPalette.NavyVoid,
        primaryContainer = ZiyaPalette.NavyElevated,
        onPrimaryContainer = ZiyaPalette.NeonCyan,
        secondary = ZiyaPalette.NeonPurple,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF281B54),
        onSecondaryContainer = Color(0xFFE9D5FF),
        tertiary = ZiyaPalette.ElectricBlue,
        onTertiary = Color.White,
        background = ZiyaPalette.NavyVoid,
        onBackground = ZiyaPalette.TextPrimary,
        surface = ZiyaPalette.NavySurface,
        onSurface = ZiyaPalette.TextPrimary,
        surfaceVariant = ZiyaPalette.NavyElevated,
        onSurfaceVariant = ZiyaPalette.TextSecondary,
        outline = ZiyaPalette.GlassBorder,
        error = ZiyaPalette.AlertCoral,
        onError = Color.White
    )
}

@Composable
fun ZiyaAiTheme(
    isBengali: Boolean = false,
    accentTheme: NeonAccentTheme = NeonAccentTheme.CYAN,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = createDarkScheme(accentTheme),
        typography = ziyaTypography(isBengali = isBengali),
        content = content
    )
}
