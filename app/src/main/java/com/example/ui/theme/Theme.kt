package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.AppThemePreset
import com.example.model.ThemeMode

private fun buildLightScheme(preset: AppThemePreset): ColorScheme = when (preset) {
    AppThemePreset.EMERALD -> lightColorScheme(
        primary = EmeraldLightPrimary,
        onPrimary = EmeraldLightOnPrimary,
        primaryContainer = EmeraldLightPrimaryContainer,
        onPrimaryContainer = EmeraldLightOnPrimaryContainer,
        secondary = TealLightSecondary,
        onSecondary = TealLightOnSecondary,
        secondaryContainer = TealLightSecondaryContainer,
        onSecondaryContainer = TealLightOnSecondaryContainer,
        tertiary = AmberLightTertiary,
        onTertiary = AmberLightOnTertiary,
        tertiaryContainer = AmberLightTertiaryContainer,
        onTertiaryContainer = AmberLightOnTertiaryContainer,
        background = MintLightBackground,
        onBackground = MintLightOnBackground,
        surface = MintLightSurface,
        onSurface = MintLightOnSurface,
        surfaceVariant = MintLightSurfaceVariant,
        onSurfaceVariant = MintLightOnSurfaceVariant,
        outline = MintLightOutline,
        outlineVariant = MintLightOutline.copy(alpha = 0.6f),
        error = ExpenseRose
    )
    AppThemePreset.OCEAN -> lightColorScheme(
        primary = Color(0xFF2563EB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1E3A8A),
        secondary = Color(0xFF0284C7),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0F2FE),
        onSecondaryContainer = Color(0xFF0C4A6E),
        tertiary = Color(0xFF0D9488),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF134E4A),
        background = NeutralLightBackground,
        onBackground = NeutralLightOnText,
        surface = NeutralLightSurface,
        onSurface = NeutralLightOnText,
        surfaceVariant = NeutralLightSurfaceVariant,
        onSurfaceVariant = NeutralLightOnMuted,
        outline = NeutralLightOutline,
        outlineVariant = NeutralLightOutline.copy(alpha = 0.6f),
        error = ExpenseRose
    )
    AppThemePreset.CORAL -> lightColorScheme(
        primary = Color(0xFFE11D48),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E6),
        onPrimaryContainer = Color(0xFF881337),
        secondary = Color(0xFFF97316),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = Color(0xFF0D9488),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFCCFBF1),
        onTertiaryContainer = Color(0xFF134E4A),
        background = Color(0xFFFFF8F7),
        onBackground = Color(0xFF1F1215),
        surface = Color.White,
        onSurface = Color(0xFF1F1215),
        surfaceVariant = Color(0xFFFBECEE),
        onSurfaceVariant = Color(0xFF6B4D54),
        outline = Color(0xFFE6C8CE),
        outlineVariant = Color(0xFFE6C8CE).copy(alpha = 0.6f),
        error = Color(0xFFDC2626)
    )
    AppThemePreset.LAVENDER -> lightColorScheme(
        primary = Color(0xFF7C3AED),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFEDE9FE),
        onPrimaryContainer = Color(0xFF4C1D95),
        secondary = Color(0xFFDB2777),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFCE7F3),
        onSecondaryContainer = Color(0xFF831843),
        tertiary = Color(0xFF0284C7),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE0F2FE),
        onTertiaryContainer = Color(0xFF0C4A6E),
        background = Color(0xFFFAF8FF),
        onBackground = Color(0xFF1B1528),
        surface = Color.White,
        onSurface = Color(0xFF1B1528),
        surfaceVariant = Color(0xFFF1ECFC),
        onSurfaceVariant = Color(0xFF5D5275),
        outline = Color(0xFFD9CEEE),
        outlineVariant = Color(0xFFD9CEEE).copy(alpha = 0.6f),
        error = ExpenseRose
    )
    AppThemePreset.AMBER -> lightColorScheme(
        primary = Color(0xFFD97706),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFB45309),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFEDD5),
        onSecondaryContainer = Color(0xFF7C2D12),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFFFFBF2),
        onBackground = Color(0xFF231A0A),
        surface = Color.White,
        onSurface = Color(0xFF231A0A),
        surfaceVariant = Color(0xFFF7EFE0),
        onSurfaceVariant = Color(0xFF6B5B3E),
        outline = Color(0xFFE5D7BA),
        outlineVariant = Color(0xFFE5D7BA).copy(alpha = 0.6f),
        error = ExpenseRose
    )
    AppThemePreset.SLATE -> lightColorScheme(
        primary = Color(0xFF334155),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF1F5F9),
        onSecondaryContainer = Color(0xFF1E293B),
        tertiary = Color(0xFF059669),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFD1FAE5),
        onTertiaryContainer = Color(0xFF064E3B),
        background = Color(0xFFF8FAFC),
        onBackground = NeutralLightOnText,
        surface = Color.White,
        onSurface = NeutralLightOnText,
        surfaceVariant = Color(0xFFE2E8F0),
        onSurfaceVariant = NeutralLightOnMuted,
        outline = NeutralLightOutline,
        outlineVariant = NeutralLightOutline.copy(alpha = 0.6f),
        error = ExpenseRose
    )
}

private fun buildDarkScheme(preset: AppThemePreset): ColorScheme = when (preset) {
    AppThemePreset.EMERALD -> darkColorScheme(
        primary = EmeraldDarkPrimary,
        onPrimary = EmeraldDarkOnPrimary,
        primaryContainer = EmeraldDarkPrimaryContainer,
        onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
        secondary = TealDarkSecondary,
        onSecondary = TealDarkOnSecondary,
        secondaryContainer = TealDarkSecondaryContainer,
        onSecondaryContainer = TealDarkOnSecondaryContainer,
        tertiary = AmberDarkTertiary,
        onTertiary = AmberDarkOnTertiary,
        tertiaryContainer = AmberDarkTertiaryContainer,
        onTertiaryContainer = AmberDarkOnTertiaryContainer,
        background = ObsidianDarkBackground,
        onBackground = ObsidianDarkOnBackground,
        surface = ObsidianDarkSurface,
        onSurface = ObsidianDarkOnSurface,
        surfaceVariant = ObsidianDarkSurfaceVariant,
        onSurfaceVariant = ObsidianDarkOnSurfaceVariant,
        outline = ObsidianDarkOutline,
        outlineVariant = ObsidianDarkOutline.copy(alpha = 0.6f),
        error = ExpenseRoseDark
    )
    AppThemePreset.OCEAN -> darkColorScheme(
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF0B254D),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF082F49),
        secondaryContainer = Color(0xFF0C4A6E),
        onSecondaryContainer = Color(0xFFE0F2FE),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF115E59),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = NeutralDarkBackground,
        onBackground = NeutralDarkOnText,
        surface = NeutralDarkSurface,
        onSurface = NeutralDarkOnText,
        surfaceVariant = NeutralDarkSurfaceVariant,
        onSurfaceVariant = NeutralDarkOnMuted,
        outline = NeutralDarkOutline,
        outlineVariant = NeutralDarkOutline.copy(alpha = 0.6f),
        error = ExpenseRoseDark
    )
    AppThemePreset.CORAL -> darkColorScheme(
        primary = Color(0xFFFB7185),
        onPrimary = Color(0xFF4C0519),
        primaryContainer = Color(0xFF881337),
        onPrimaryContainer = Color(0xFFFFE4E6),
        secondary = Color(0xFFFB923C),
        onSecondary = Color(0xFF431407),
        secondaryContainer = Color(0xFF7C2D12),
        onSecondaryContainer = Color(0xFFFFEDD5),
        tertiary = Color(0xFF2DD4BF),
        onTertiary = Color(0xFF042F2E),
        tertiaryContainer = Color(0xFF115E59),
        onTertiaryContainer = Color(0xFFCCFBF1),
        background = Color(0xFF140B0E),
        onBackground = Color(0xFFFFF1F2),
        surface = Color(0xFF1F1317),
        onSurface = Color(0xFFFFF1F2),
        surfaceVariant = Color(0xFF2D1C22),
        onSurfaceVariant = Color(0xFFC9A6B0),
        outline = Color(0xFF472C35),
        outlineVariant = Color(0xFF472C35).copy(alpha = 0.6f),
        error = Color(0xFFFCA5A5)
    )
    AppThemePreset.LAVENDER -> darkColorScheme(
        primary = Color(0xFFA78BFA),
        onPrimary = Color(0xFF2E1065),
        primaryContainer = Color(0xFF4C1D95),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFFF472B6),
        onSecondary = Color(0xFF500724),
        secondaryContainer = Color(0xFF831843),
        onSecondaryContainer = Color(0xFFFCE7F3),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF082F49),
        tertiaryContainer = Color(0xFF0C4A6E),
        onTertiaryContainer = Color(0xFFE0F2FE),
        background = Color(0xFF0F0B18),
        onBackground = Color(0xFFF5F3FF),
        surface = Color(0xFF181326),
        onSurface = Color(0xFFF5F3FF),
        surfaceVariant = Color(0xFF251E38),
        onSurfaceVariant = Color(0xFFB7ACD4),
        outline = Color(0xFF3B3057),
        outlineVariant = Color(0xFF3B3057).copy(alpha = 0.6f),
        error = ExpenseRoseDark
    )
    AppThemePreset.AMBER -> darkColorScheme(
        primary = Color(0xFFFBBF24),
        onPrimary = Color(0xFF451A03),
        primaryContainer = Color(0xFF78350F),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFFB923C),
        onSecondary = Color(0xFF431407),
        secondaryContainer = Color(0xFF7C2D12),
        onSecondaryContainer = Color(0xFFFFEDD5),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF065F46),
        onTertiaryContainer = Color(0xFFD1FAE5),
        background = Color(0xFF120E08),
        onBackground = Color(0xFFFFFBEB),
        surface = Color(0xFF1E170E),
        onSurface = Color(0xFFFFFBEB),
        surfaceVariant = Color(0xFF2D2315),
        onSurfaceVariant = Color(0xFFC8B99B),
        outline = Color(0xFF453722),
        outlineVariant = Color(0xFF453722).copy(alpha = 0.6f),
        error = ExpenseRoseDark
    )
    AppThemePreset.SLATE -> darkColorScheme(
        primary = Color(0xFF94A3B8),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF1F5F9),
        secondary = Color(0xFFCBD5E1),
        onSecondary = Color(0xFF0F172A),
        secondaryContainer = Color(0xFF1E293B),
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = Color(0xFF34D399),
        onTertiary = Color(0xFF022C22),
        tertiaryContainer = Color(0xFF065F46),
        onTertiaryContainer = Color(0xFFD1FAE5),
        background = Color(0xFF111315),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF1B1F23),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF262B30),
        onSurfaceVariant = Color(0xFF9CA3AF),
        outline = Color(0xFF374151),
        outlineVariant = Color(0xFF374151).copy(alpha = 0.6f),
        error = ExpenseRoseDark
    )
}

val SakuKuShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SakuKuTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themePreset: AppThemePreset = AppThemePreset.EMERALD,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (isDark) buildDarkScheme(themePreset) else buildLightScheme(themePreset)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SakuKuTypography,
        shapes = SakuKuShapes,
        content = content
    )
}
