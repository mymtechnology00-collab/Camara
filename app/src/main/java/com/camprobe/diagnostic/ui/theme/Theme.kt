package com.camprobe.diagnostic.ui.theme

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

val Teal = Color(0xFF0F8F83)
val TealBright = Color(0xFF16C7B4)
val DeepNavy = Color(0xFF0B1F2A)
val DeepTeal = Color(0xFF0B5C6B)
val Amber = Color(0xFFB26A00)

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F8378),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F4EE),
    onPrimaryContainer = Color(0xFF003732),
    secondary = Color(0xFF3D6370),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC1E8F5),
    onSecondaryContainer = Color(0xFF001F27),
    tertiary = Color(0xFF7A5900),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDF9E),
    onTertiaryContainer = Color(0xFF271900),
    background = Color(0xFFF6FAF9),
    onBackground = Color(0xFF102A33),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF102A33),
    surfaceVariant = Color(0xFFE3EFEC),
    onSurfaceVariant = Color(0xFF40595F),
    outline = Color(0xFF70888C),
    outlineVariant = Color(0xFFC3D6D3),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF58D8C9),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF0B544D),
    onPrimaryContainer = Color(0xFFA6F4EB),
    secondary = Color(0xFFA5CCD9),
    onSecondary = Color(0xFF06313C),
    secondaryContainer = Color(0xFF244A55),
    onSecondaryContainer = Color(0xFFC1E8F5),
    tertiary = Color(0xFFEBC248),
    onTertiary = Color(0xFF3F2E00),
    tertiaryContainer = Color(0xFF5B4300),
    onTertiaryContainer = Color(0xFFFFDF9E),
    background = Color(0xFF0B1619),
    onBackground = Color(0xFFD6E8E6),
    surface = Color(0xFF101F23),
    onSurface = Color(0xFFD6E8E6),
    surfaceVariant = Color(0xFF1A2C31),
    onSurfaceVariant = Color(0xFFB4C9C7),
    outline = Color(0xFF7E9799),
    outlineVariant = Color(0xFF3C5155),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val CamProbeTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun CamProbeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = CamProbeTypography,
        content = content
    )
}
