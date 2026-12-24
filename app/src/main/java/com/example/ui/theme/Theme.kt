package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val PhysicaDarkColorScheme = darkColorScheme(
    primary = CherenkovCyan,
    onPrimary = OnCherenkovCyan,
    primaryContainer = CherenkovCyanContainer,
    onPrimaryContainer = OnCherenkovCyanContainer,
    secondary = StellarAmber,
    onSecondary = OnStellarAmber,
    secondaryContainer = StellarAmberContainer,
    onSecondaryContainer = OnStellarAmberContainer,
    tertiary = QuantumViolet,
    onTertiary = OnQuantumViolet,
    tertiaryContainer = QuantumVioletContainer,
    onTertiaryContainer = OnQuantumVioletContainer,
    background = SpaceVoid,
    onBackground = StarlightWhite,
    surface = ObservatorySurface,
    onSurface = StarlightWhite,
    surfaceVariant = ObservatorySurfaceHigh,
    onSurfaceVariant = NebulaSilver,
    surfaceContainerLowest = SpaceVoid,
    surfaceContainerLow = ObservatorySurfaceLow,
    surfaceContainer = ObservatorySurface,
    surfaceContainerHigh = ObservatorySurfaceHigh,
    surfaceContainerHighest = ObservatorySurfaceHighest,
    outline = ObservatoryOutline,
    outlineVariant = ObservatoryOutlineSubtle,
    error = SupernovaRose,
    onError = SupernovaRoseContainer,
    errorContainer = SupernovaRoseContainer,
    onErrorContainer = SupernovaRose,
)

val PhysicaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PhysicaTheme(
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = PhysicaDarkColorScheme,
        typography = PhysicaTypography,
        shapes = PhysicaShapes,
        content = content,
    )
}
