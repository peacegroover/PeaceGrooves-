package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val PeaceLightColorScheme = lightColorScheme(
    primary = PrimaryOcean,
    onPrimary = OnPrimaryOcean,
    primaryContainer = PrimaryOceanContainer,
    onPrimaryContainer = DeepSlateInk,
    secondary = SecondaryLavender,
    onSecondary = OnPrimaryOcean,
    secondaryContainer = SecondaryLavenderContainer,
    onSecondaryContainer = DeepSlateInk,
    tertiary = TertiaryTeal,
    onTertiary = OnPrimaryOcean,
    tertiaryContainer = TertiaryTealContainer,
    onTertiaryContainer = DeepSlateInk,
    background = PastelSkyBlue,
    onBackground = DeepSlateInk,
    surface = SheetBackground,
    onSurface = DeepSlateInk,
    surfaceVariant = SheetSurfaceVariant,
    onSurfaceVariant = MutedSlateInk,
    outline = MutedSlateInk.copy(alpha = 0.35f),
)

@Composable
fun PeaceBubblesTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PeaceLightColorScheme,
        typography = PeaceTypography,
        content = content,
    )
}
