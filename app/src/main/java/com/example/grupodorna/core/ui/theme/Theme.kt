package com.example.grupodorna.core.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

internal val LightColorScheme = lightColorScheme(
    primary = DornaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5ECF4),
    onPrimaryContainer = Color(0xFF073747),
    secondary = Color(0xFF4D626D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEAF0),
    onSecondaryContainer = Color(0xFF253E49),
    tertiary = Color(0xFF426653),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD0EBD9),
    onTertiaryContainer = Color(0xFF164B30),
    background = DornaPaper,
    onBackground = DornaInk,
    surface = Color(0xFFFAFCFE),
    onSurface = DornaInk,
    surfaceVariant = Color(0xFFE3EAF0),
    onSurfaceVariant = Color(0xFF46545F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F4F7),
    surfaceContainer = Color(0xFFEBF0F4),
    surfaceContainerHigh = Color(0xFFE5EBF0),
    surfaceContainerHighest = Color(0xFFDFE6EC),
    outline = Color(0xFF6D7C87),
    outlineVariant = Color(0xFFC4CFD8),
    error = Color(0xFFAA302B),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF6F1613),
    inverseSurface = Color(0xFF26333D),
    inverseOnSurface = Color(0xFFEDF2F6),
    inversePrimary = DornaBlueLight
)

internal val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF001B3E),
    primaryContainer = Color(0xFF1E3A5F),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0B1420),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DornaFigmaDarkBg,
    onBackground = Color(0xFFF8FAFC),
    surface = DornaFigmaDarkBg,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = DornaFigmaCardBg,
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Color(0xFF06090E),
    surfaceContainerLow = Color(0xFF0D131C),
    surfaceContainer = DornaFigmaCardBg,
    surfaceContainerHigh = Color(0xFF1A2433),
    surfaceContainerHighest = Color(0xFF1F2B3D),
    outline = Color(0xFF94A3B8),
    outlineVariant = DornaFigmaCardBorder,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFECACA),
    inverseSurface = Color(0xFFF8FAFC),
    inverseOnSurface = Color(0xFF0B0F17),
    inversePrimary = DornaFigmaBlue
)

private val DornaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GrupoDornaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        SideEffect {
            activity?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = DornaShapes,
        content = content
    )
}

/** Forces light (white) status bar icons while a dark-navy hero sits behind statusBarsPadding(). */
@Composable
fun DornaDarkStatusBarEffect() {
    val view = LocalView.current
    val darkTheme = dornaIsDark()
    if (!view.isInEditMode) {
        val activity = view.context as? Activity
        DisposableEffect(view, darkTheme) {
            val window = activity?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = false
            onDispose {
                controller?.isAppearanceLightStatusBars = !darkTheme
            }
        }
    }
}
