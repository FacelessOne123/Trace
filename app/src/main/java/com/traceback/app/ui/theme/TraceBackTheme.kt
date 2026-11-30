package com.traceback.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape

private val LightColors = lightColorScheme(
    primary = Color(0xFF35644B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7EBDD),
    onPrimaryContainer = Color(0xFF173B27),
    secondary = Color(0xFF59665C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE5DA),
    onSecondaryContainer = Color(0xFF172219),
    tertiary = Color(0xFF85601B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDEA6),
    onTertiaryContainer = Color(0xFF291900),
    background = Color(0xFFF8F9F5),
    onBackground = Color(0xFF191D19),
    surface = Color(0xFFF8F9F5),
    onSurface = Color(0xFF191D19),
    surfaceVariant = Color(0xFFE6EBE4),
    onSurfaceVariant = Color(0xFF424941),
    outline = Color(0xFF727970),
    error = Color(0xFFBA1A1A)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA4D0B2),
    onPrimary = Color(0xFF0D3821),
    primaryContainer = Color(0xFF214E35),
    onPrimaryContainer = Color(0xFFC0EBD0),
    secondary = Color(0xFFC1CDBF),
    onSecondary = Color(0xFF2B342C),
    secondaryContainer = Color(0xFF414A41),
    onSecondaryContainer = Color(0xFFDDE5DA),
    tertiary = Color(0xFFE8C078),
    onTertiary = Color(0xFF442C00),
    tertiaryContainer = Color(0xFF624600),
    onTertiaryContainer = Color(0xFFFFDEA6),
    background = Color(0xFF111510),
    onBackground = Color(0xFFE1E4DE),
    surface = Color(0xFF111510),
    onSurface = Color(0xFFE1E4DE),
    surfaceVariant = Color(0xFF414941),
    onSurfaceVariant = Color(0xFFC1C9BF),
    outline = Color(0xFF8B9389),
    error = Color(0xFFFFB4AB)
)

private val TraceBackTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold)
)

private val TraceBackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun TraceBackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = TraceBackTypography,
        shapes = TraceBackShapes,
        content = content
    )
}
