package edu.final_year.webmmobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PosColorScheme = lightColorScheme(
    primary = BrandGreen,
    onPrimary = Color.White,
    primaryContainer = MintSelectedBg,
    onPrimaryContainer = BrandGreenDark,
    secondary = BrandRed,
    onSecondary = Color.White,
    secondaryContainer = ErrorBg,
    onSecondaryContainer = BrandRedDark,
    background = MintSurface,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = MintChip,
    onSurfaceVariant = MutedInk,
    outline = LineMedium,
    outlineVariant = LineSoft,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorBg,
    onErrorContainer = ErrorRedDark
)

@Composable
fun Webm_mobileTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PosColorScheme,
        typography = Typography,
        content = content
    )
}
