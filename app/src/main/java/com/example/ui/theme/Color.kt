package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

object ZiyaPalette {
    val NavyVoid = Color(0xFF050816)
    val NavyDeep = Color(0xFF090F26)
    val NavySurface = Color(0xFF101836)
    val NavyElevated = Color(0xFF162147)
    val GlassSurface = Color(0xB8111B3C)
    val GlassCard = Color(0xCC131F44)
    val GlassBorder = Color(0x4D38BDF8)

    val NeonCyan = Color(0xFF22D3EE)
    val ElectricBlue = Color(0xFF3B82F6)
    val NeonPurple = Color(0xFFA855F7)
    val DeepViolet = Color(0xFF7C3AED)
    val MagentaGlow = Color(0xFFD946EF)

    val EmeraldOnline = Color(0xFF10B981)
    val AmberActive = Color(0xFFF59E0B)
    val AlertCoral = Color(0xFFFB7185)
    val EmergencyRed = Color(0xFFEF4444)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFFA8B8D8)
    val TextMuted = Color(0xFF6E80A8)

    val BackgroundGradient = Brush.verticalGradient(
        colors = listOf(NavyVoid, NavyDeep, Color(0xFF070B1E))
    )

    val NeonAccentGradient = Brush.linearGradient(
        colors = listOf(NeonCyan, ElectricBlue, NeonPurple)
    )

    val GlassBorderGradient = Brush.linearGradient(
        colors = listOf(
            NeonCyan.copy(alpha = 0.55f),
            ElectricBlue.copy(alpha = 0.25f),
            NeonPurple.copy(alpha = 0.55f)
        )
    )

    val HeroAuraGradient = Brush.radialGradient(
        colors = listOf(
            NeonPurple.copy(alpha = 0.30f),
            ElectricBlue.copy(alpha = 0.18f),
            Color.Transparent
        )
    )
}
