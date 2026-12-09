package com.rimtzg.seniorlauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SeniorColors {
    val PureBlack = Color(0xFF000000)
    val CardDark = Color(0xFF141414)
    val HighContrastWhite = Color(0xFFFFFFFF)
    val HighContrastYellow = Color(0xFFFFD600)

    val CallGreen = Color(0xFF1B8A3D)
    val FavoritesBlue = Color(0xFF1565C0)
    val WhatsAppTeal = Color(0xFF0E7C61)
    val CameraPurple = Color(0xFF6A1B9A)
    val TorchAmber = Color(0xFFE65100)
    val TorchActiveAmber = Color(0xFFFFB300)
    val SosRed = Color(0xFFC62828)
    val WarningRed = Color(0xFFD50000)
}

private val SeniorDarkColorScheme = darkColorScheme(
    primary = SeniorColors.HighContrastYellow,
    onPrimary = SeniorColors.PureBlack,
    background = SeniorColors.PureBlack,
    onBackground = SeniorColors.HighContrastWhite,
    surface = SeniorColors.CardDark,
    onSurface = SeniorColors.HighContrastWhite,
    error = SeniorColors.SosRed,
    onError = SeniorColors.HighContrastWhite
)

@Composable
fun SeniorLauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SeniorDarkColorScheme,
        content = content
    )
}
