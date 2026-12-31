package org.fossify.math.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.fossify.commons.compose.system_ui_controller.rememberSystemUiController
import org.fossify.commons.compose.theme.AppThemeSurface
import org.fossify.commons.compose.theme.LocalTheme
import org.fossify.commons.compose.theme.SimpleTheme
import org.fossify.commons.compose.theme.model.Theme
import org.fossify.commons.extensions.adjustForContrast

internal val ColorScheme.resultColor: Color
    get() = Color(primary.toArgb().adjustForContrast(surfaceContainer.toArgb()))

@Composable
fun CalculatorAppThemeSurface(content: @Composable () -> Unit) {
    AppThemeSurface {
        CalculatorSystemBars()
        MaterialTheme(colorScheme = SimpleTheme.colorScheme.calculatorColors(), content = content)
    }
}

@Composable
private fun ColorScheme.calculatorColors(): ColorScheme {
    if (LocalTheme.current is Theme.SystemDefaultMaterialYou) return this
    return copy(
        background = surface,
        onBackground = onSurface,
        surfaceContainer = onSurface.copy(alpha = 0.05f).compositeOver(surface),
        surfaceContainerHigh = onSurface.copy(alpha = 0.09f).compositeOver(surface),
        onSurfaceVariant = onSurface.copy(alpha = 0.8f).compositeOver(surface),
        primaryContainer = primary,
        onPrimaryContainer = onPrimary,
        secondaryContainer = onSurface.copy(alpha = 0.17f).compositeOver(surface),
        onSecondaryContainer = onSurface,
        tertiaryContainer = primary.copy(alpha = 0.32f).compositeOver(surface),
        onTertiaryContainer = onSurface,
    )
}

@Composable
private fun CalculatorSystemBars() {
    val controller = rememberSystemUiController()
    val darkIcons = SimpleTheme.colorScheme.surface.luminance() > DARK_ICON_LUMINANCE_THRESHOLD
    DisposableEffect(controller, darkIcons) {
        controller.setSystemBarsColor(Color.Transparent, darkIcons)
        onDispose { }
    }
}

private const val DARK_ICON_LUMINANCE_THRESHOLD = 0.5f
