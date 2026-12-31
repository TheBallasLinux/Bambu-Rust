package com.systemforge.cleaner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Палитра SystemForge: чистый чёрный AMOLED, тёмно-серые поверхности, мятный акцент. */
object SfColors {
    val Background = Color(0xFF000000)
    val Surface1 = Color(0xFF0B0D0C)
    val Surface2 = Color(0xFF141816)
    val Surface3 = Color(0xFF1C221F)
    val Border = Color(0xFF232A27)
    val Mint = Color(0xFF66E3A4)
    val MintDim = Color(0xFF3FA678)
    val MintContainer = Color(0xFF123B26)
    val TextPrimary = Color(0xFFE9EFEC)
    val TextSecondary = Color(0xFF9AA9A1)
    val TextTertiary = Color(0xFF6C7A73)
    val Error = Color(0xFFFF6B6B)
    val Warning = Color(0xFFFFC857)
    val Info = Color(0xFF7FB8FF)
    val OnMint = Color(0xFF00210F)
}

private val SystemForgeScheme = darkColorScheme(
    primary = SfColors.Mint,
    onPrimary = SfColors.OnMint,
    primaryContainer = SfColors.MintContainer,
    onPrimaryContainer = Color(0xFFB9F5D3),
    secondary = SfColors.MintDim,
    onSecondary = SfColors.OnMint,
    secondaryContainer = SfColors.Surface2,
    onSecondaryContainer = SfColors.TextPrimary,
    tertiary = SfColors.Info,
    onTertiary = Color(0xFF001B3A),
    background = SfColors.Background,
    onBackground = SfColors.TextPrimary,
    surface = SfColors.Background,
    onSurface = SfColors.TextPrimary,
    surfaceVariant = SfColors.Surface2,
    onSurfaceVariant = SfColors.TextSecondary,
    outline = SfColors.Border,
    outlineVariant = SfColors.Surface3,
    error = SfColors.Error,
    onError = Color(0xFF3A0000),
    errorContainer = Color(0xFF3B1212),
    onErrorContainer = Color(0xFFFFD6D6),
    surfaceContainerLowest = SfColors.Background,
    surfaceContainerLow = SfColors.Surface1,
    surfaceContainer = SfColors.Surface1,
    surfaceContainerHigh = SfColors.Surface2,
    surfaceContainerHighest = SfColors.Surface3,
    scrim = Color(0xCC000000)
)

@Composable
fun SystemForgeTheme(content: @Composable () -> Unit) {
    // Приложение всегда использует тёмную AMOLED-тему, независимо от системной.
    MaterialTheme(
        colorScheme = SystemForgeScheme,
        content = content
    )
}
