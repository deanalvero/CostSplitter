package com.lowbottgames.costsplitter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E6E20),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBCF0B4),
    onPrimaryContainer = Color(0xFF002204),
    inversePrimary = Color(0xFF82DB7F),
    secondary = Color(0xFF50634D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E9CC),
    onSecondaryContainer = Color(0xFF0F1F0E),
    tertiary = Color(0xFF8B5000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFF8FAF2),
    onBackground = Color(0xFF191C18),
    surface = Color(0xFFF8FAF2),
    onSurface = Color(0xFF191C18),
    surfaceVariant = Color(0xFFDDE5D7),
    onSurfaceVariant = Color(0xFF41493F),
    surfaceTint = Color(0xFF0E6E20),
    inverseSurface = Color(0xFF2E312C),
    inverseOnSurface = Color(0xFFF0F2EA),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF71796E),
    outlineVariant = Color(0xFFC1C9BC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF8FAF2),
    surfaceContainer = Color(0xFFEDEFE7),
    surfaceContainerHigh = Color(0xFFE7E9E1),
    surfaceContainerHighest = Color(0xFFE1E3DC),
    surfaceContainerLow = Color(0xFFF2F4ED),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD9DBD3)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF82DB7F),
    onPrimary = Color(0xFF00390A),
    primaryContainer = Color(0xFF235024),
    onPrimaryContainer = Color(0xFF9DF898),
    inversePrimary = Color(0xFF0E6E20),
    secondary = Color(0xFFB7CCB1),
    onSecondary = Color(0xFF233521),
    secondaryContainer = Color(0xFF394B36),
    onSecondaryContainer = Color(0xFFD3E9CC),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF693C00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF111410),
    onBackground = Color(0xFFE1E3DC),
    surface = Color(0xFF111410),
    onSurface = Color(0xFFE1E3DC),
    surfaceVariant = Color(0xFF41493F),
    onSurfaceVariant = Color(0xFFC1C9BC),
    surfaceTint = Color(0xFF82DB7F),
    inverseSurface = Color(0xFFE1E3DC),
    inverseOnSurface = Color(0xFF2E312C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8B9387),
    outlineVariant = Color(0xFF41493F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF373A35),
    surfaceContainer = Color(0xFF1D201C),
    surfaceContainerHigh = Color(0xFF282B26),
    surfaceContainerHighest = Color(0xFF323631),
    surfaceContainerLow = Color(0xFF191C18),
    surfaceContainerLowest = Color(0xFF0C0F0B),
    surfaceDim = Color(0xFF111410)
)

@Composable
fun CostSplitterTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialExpressiveTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
