package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.model.HudAccent

@Immutable
data class BankayHudTokens(
    val accent: Color,
    val accentSoft: Color,
    val accentDim: Color,
    val accentGlow: Color,
    val glassPanel: Color,
    val glassElevated: Color,
    val chromeBar: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val statusActive: Color,
    val statusWarning: Color,
    val statusOffline: Color,
    val statusIdle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

private val DefaultHudTokens = BankayHudTokens(
    accent = ArcCyanPrimary,
    accentSoft = ArcCyanSecondary,
    accentDim = ArcCyanContainer,
    accentGlow = ArcCyanPrimary.copy(alpha = 0.24f),
    glassPanel = BankayGlassSurface,
    glassElevated = BankayElevatedSurface.copy(alpha = 0.90f),
    chromeBar = BankayVoidBlack.copy(alpha = 0.88f),
    hairline = BankaySurfaceBorder.copy(alpha = 0.72f),
    hairlineStrong = ArcCyanPrimary.copy(alpha = 0.55f),
    statusActive = BankayStatusActive,
    statusWarning = BankayStatusWarning,
    statusOffline = BankayStatusOffline,
    statusIdle = BankayStatusIdle,
    textPrimary = BankayTextPrimary,
    textSecondary = BankayTextSecondary,
    textMuted = BankayTextMuted
)

val LocalBankayHudTokens = staticCompositionLocalOf { DefaultHudTokens }

object BankayTheme {
    val tokens: BankayHudTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalBankayHudTokens.current
}

private val BankayShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

private fun buildColorScheme(accent: HudAccent): Pair<ColorScheme, BankayHudTokens> {
    val (primary, secondary, container) = when (accent) {
        HudAccent.CYAN_ARC -> Triple(ArcCyanPrimary, ArcCyanSecondary, ArcCyanContainer)
        HudAccent.REACTOR_BLUE -> Triple(ReactorBluePrimary, ReactorBlueSecondary, ReactorBlueContainer)
        HudAccent.TACTICAL_AMBER -> Triple(TacticalAmberPrimary, TacticalAmberSecondary, TacticalAmberContainer)
        HudAccent.CORE_EMERALD -> Triple(CoreEmeraldPrimary, CoreEmeraldSecondary, CoreEmeraldContainer)
    }

    val colorScheme = darkColorScheme(
        primary = primary,
        onPrimary = BankayVoidBlack,
        primaryContainer = container,
        onPrimaryContainer = secondary,
        secondary = secondary,
        onSecondary = BankayVoidBlack,
        secondaryContainer = BankayElevatedSurface,
        onSecondaryContainer = BankayTextPrimary,
        tertiary = BankayStatusWarning,
        onTertiary = BankayVoidBlack,
        background = BankayVoidBlack,
        onBackground = BankayTextPrimary,
        surface = BankayObsidian,
        onSurface = BankayTextPrimary,
        surfaceVariant = BankayDeepSurface,
        onSurfaceVariant = BankayTextSecondary,
        surfaceContainerLowest = BankayVoidBlack,
        surfaceContainerLow = BankayObsidian,
        surfaceContainer = BankayDeepSurface,
        surfaceContainerHigh = BankayElevatedSurface,
        surfaceContainerHighest = BankayElevatedSurface.copy(alpha = 0.96f),
        outline = BankaySurfaceBorder,
        outlineVariant = primary.copy(alpha = 0.30f),
        error = BankayStatusOffline,
        onError = BankayVoidBlack
    )

    val tokens = DefaultHudTokens.copy(
        accent = primary,
        accentSoft = secondary,
        accentDim = container,
        accentGlow = primary.copy(alpha = 0.24f),
        hairlineStrong = primary.copy(alpha = 0.58f)
    )
    return colorScheme to tokens
}

@Composable
fun BankayOsTheme(
    accent: HudAccent = HudAccent.CYAN_ARC,
    content: @Composable () -> Unit
) {
    val (colorScheme, tokens) = buildColorScheme(accent)
    CompositionLocalProvider(LocalBankayHudTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BankayTypography,
            shapes = BankayShapes,
            content = content
        )
    }
}
