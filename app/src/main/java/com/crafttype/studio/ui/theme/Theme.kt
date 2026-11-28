package com.crafttype.studio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val StudioDarkColors = darkColorScheme(
    primary = Color(0xFF40C4FF),
    onPrimary = Color(0xFF002635),
    primaryContainer = Color(0xFF004D6B),
    onPrimaryContainer = Color(0xFFC2E8FF),
    secondary = Color(0xFF82B1FF),
    onSecondary = Color(0xFF002551),
    background = Color(0xFF0E1118),
    onBackground = Color(0xFFE6E9F0),
    surface = Color(0xFF151924),
    onSurface = Color(0xFFE6E9F0),
    surfaceVariant = Color(0xFF212838),
    onSurfaceVariant = Color(0xFFB4BED2),
    outline = Color(0xFF394359)
)

private val StudioLightColors = lightColorScheme(
    primary = Color(0xFF00678D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC3E8FF),
    onPrimaryContainer = Color(0xFF001E2D),
    secondary = Color(0xFF3D5AFE),
    onSecondary = Color.White,
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF151924),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF151924),
    surfaceVariant = Color(0xFFE5EAF3),
    onSurfaceVariant = Color(0xFF444D5E),
    outline = Color(0xFFBDC6D6)
)

private val StudioTypography = Typography(
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
    bodyMedium = TextStyle(fontSize = 14.sp),
    bodySmall = TextStyle(fontSize = 12.sp)
)

@Composable
fun CraftTypeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) StudioDarkColors else StudioLightColors,
        typography = StudioTypography,
        content = content
    )
}
