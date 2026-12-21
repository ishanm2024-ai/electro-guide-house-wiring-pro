package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorMixSurface = androidx.compose.ui.graphics.Color(0xFF283652)

private val ElectroDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlueBright,
    secondary = ElectricCyan,
    onSecondary = ObsidianBlack,
    secondaryContainer = ObsidianSurfaceHighest,
    onSecondaryContainer = CrispWhite,
    tertiary = SafetyGreen,
    onTertiary = ObsidianBlack,
    tertiaryContainer = SafetyGreenContainer,
    onTertiaryContainer = SafetyGreen,
    error = DangerRed,
    onError = PureWhite,
    errorContainer = DangerRedContainer,
    onErrorContainer = DangerRed,
    background = ObsidianBlack,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkGreyMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ColorMixSurface,
    outline = DarkGreyBorder,
    outlineVariant = DarkGreyBorder.copy(alpha = 0.55f),
)

private val ElectroLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = PureWhite,
    primaryContainer = ElectricBlueLightContainer,
    onPrimaryContainer = ElectricBlueDark,
    secondary = ElectricBlueDark,
    onSecondary = PureWhite,
    secondaryContainer = LightSurfaceHigh,
    onSecondaryContainer = LightInk,
    tertiary = androidx.compose.ui.graphics.Color(0xFF008E3B),
    onTertiary = PureWhite,
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFFD6F5E3),
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF004D20),
    error = androidx.compose.ui.graphics.Color(0xFFD32F2F),
    onError = PureWhite,
    errorContainer = androidx.compose.ui.graphics.Color(0xFFFFDAD6),
    onErrorContainer = androidx.compose.ui.graphics.Color(0xFF690005),
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightCanvas,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFFDDE5F2),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFFD2DCEB),
    outline = LightOutline,
    outlineVariant = LightOutline.copy(alpha = 0.7f),
)

val ElectroShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun ElectroGuideTheme(
    darkTheme: Boolean = true,
    useSinhala: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ElectroDarkColorScheme else ElectroLightColorScheme
    val typography = buildElectroTypography(useSinhala = useSinhala)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = ElectroShapes,
        content = content,
    )
}
