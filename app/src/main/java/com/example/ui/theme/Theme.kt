package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val MirqatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object MirqatTheme {
    val extended: MirqatExtendedColors
        @Composable
        get() = LocalMirqatColors.current
}

@Composable
fun MirqatAppTheme(
    themeMode: AppThemeMode = AppThemeMode.WARM_PAPER,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.WARM_PAPER -> WarmPaperColorScheme
        AppThemeMode.DAYLIGHT -> DaylightColorScheme
        AppThemeMode.NIGHT -> NightColorScheme
    }
    val extended = when (themeMode) {
        AppThemeMode.WARM_PAPER -> WarmPaperExtended
        AppThemeMode.DAYLIGHT -> DaylightExtended
        AppThemeMode.NIGHT -> NightExtended
    }

    CompositionLocalProvider(
        LocalMirqatColors provides extended,
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MirqatTypography,
            shapes = MirqatShapes,
            content = content
        )
    }
}
