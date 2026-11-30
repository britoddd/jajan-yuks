package com.amdg.jajanyuks.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val JajanColors = lightColorScheme(
    primary = SambalOrange,
    onPrimary = Color.White,
    primaryContainer = OrangeContainer,
    onPrimaryContainer = OnOrangeContainer,
    secondary = DaunGreen,
    onSecondary = Color.White,
    secondaryContainer = GreenContainer,
    onSecondaryContainer = DaunGreen,
    tertiary = KunyitYellow,
    onTertiary = Ink,
    tertiaryContainer = YellowContainer,
    onTertiaryContainer = OnYellowContainer,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperAlt,
    onSurfaceVariant = InkMuted,
    outline = Line,
    outlineVariant = LineSoft,
    error = ChiliRed,
    onError = Color.White,
    errorContainer = RedContainer,
    onErrorContainer = ChiliRed,
)

// Colors that Material 3 does not have a role for: vendor status and map.
@Immutable
data class JajanExtraColors(
    val open: Color = DaunGreen,
    val openContainer: Color = GreenContainer,
    val closed: Color = ChiliRed,
    val closedContainer: Color = RedContainer,
    val moving: Color = OnYellowContainer,
    val movingContainer: Color = YellowContainer,
    val pin: Color = PinOrange,
    val pinMoving: Color = KunyitYellow,
    val mapGround: Color = MapGround,
    val mapBlock: Color = MapBlock,
    val mapPark: Color = MapPark,
    val userLocation: Color = UserLocation,
)

// CompositionLocal lets any screen read `JajanTheme.extra` without passing colors down as parameters.
private val LocalJajanExtraColors = staticCompositionLocalOf { JajanExtraColors() }

object JajanTheme {
    val extra: JajanExtraColors
        @Composable @ReadOnlyComposable
        get() = LocalJajanExtraColors.current
}

// Brand colors on purpose: no Android 12+ dynamic color.
// Only a light scheme is designed. The app stays light in dark mode until a dark scheme exists.
@Composable
fun JajanYuksTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalJajanExtraColors provides JajanExtraColors()) {
        MaterialTheme(
            colorScheme = JajanColors,
            typography = JajanType,
            shapes = JajanShapes,
            content = content,
        )
    }
}
