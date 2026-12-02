package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = AcademicAmber,
    onSecondary = OnAcademicAmber,
    secondaryContainer = AcademicAmberContainer,
    onSecondaryContainer = OnAcademicAmberContainer,
    tertiary = SlateIndigo,
    onTertiary = OnSlateIndigo,
    tertiaryContainer = SlateIndigoContainer,
    onTertiaryContainer = OnSlateIndigoContainer,
    background = IvoryBackground,
    onBackground = OnIvoryBackground,
    surface = PaperSurface,
    onSurface = OnIvoryBackground,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = Color(0xFF47544D),
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceContainer,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineMuted,
    outlineVariant = HairlineBorder,
    error = StatusAbsentRed,
    onError = Color.White,
    errorContainer = StatusAbsentBg
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = EmeraldPrimaryContainer,
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF422006),
    secondaryContainer = Color(0xFF5C3A06),
    onSecondaryContainer = AcademicAmberContainer,
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0A2647),
    tertiaryContainer = Color(0xFF173A6B),
    onTertiaryContainer = SlateIndigoContainer,
    background = DarkBackground,
    onBackground = Color(0xFFE6F0EB),
    surface = DarkSurface,
    onSurface = Color(0xFFE6F0EB),
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = Color(0xFFAEBEB5),
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = Color(0xFF7B8E85),
    outlineVariant = Color(0xFF243B32),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF6B1026)
)

val SchoolShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SchoolManageTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SchoolTypography,
        shapes = SchoolShapes,
        content = content
    )
}
