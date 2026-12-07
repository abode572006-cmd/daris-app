package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val labelAr: String) {
    WARM_PAPER("ورق دافئ"),
    DAYLIGHT("نهاري"),
    NIGHT("ليلي")
}

@Immutable
data class MirqatExtendedColors(
    val sidebarBackground: Color,
    val sidebarSurface: Color,
    val sidebarOnBackground: Color,
    val sidebarMuted: Color,
    val sidebarActiveIndicator: Color,
    val goldAccent: Color,
    val goldContainer: Color,
    val paperCard: Color,
    val paperElevated: Color,
    val paperBorder: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val readingInk: Color
)

val WarmPaperColorScheme = lightColorScheme(
    primary = Color(0xFF245447),
    onPrimary = Color(0xFFFFFBF2),
    primaryContainer = Color(0xFFD6E8E1),
    onPrimaryContainer = Color(0xFF103329),
    secondary = Color(0xFFA67C2E),
    onSecondary = Color(0xFFFFFBF2),
    secondaryContainer = Color(0xFFF3E4C2),
    onSecondaryContainer = Color(0xFF47330B),
    tertiary = Color(0xFF7D4E38),
    onTertiary = Color(0xFFFFFBF2),
    tertiaryContainer = Color(0xFFF3DFD3),
    onTertiaryContainer = Color(0xFF3E2214),
    background = Color(0xFFF4EDE0),
    onBackground = Color(0xFF1E1A15),
    surface = Color(0xFFFFFBF2),
    onSurface = Color(0xFF1E1A15),
    surfaceVariant = Color(0xFFEAE0CB),
    onSurfaceVariant = Color(0xFF5A5143),
    outline = Color(0xFFD5C8AE),
    outlineVariant = Color(0xFFE5DAC3),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

val WarmPaperExtended = MirqatExtendedColors(
    sidebarBackground = Color(0xFF18211E),
    sidebarSurface = Color(0xFF232F2B),
    sidebarOnBackground = Color(0xFFF5EFE2),
    sidebarMuted = Color(0xFF9AA7A1),
    sidebarActiveIndicator = Color(0xFFCFA24A),
    goldAccent = Color(0xFFA67C2E),
    goldContainer = Color(0xFFF4E7CA),
    paperCard = Color(0xFFFFFCF5),
    paperElevated = Color(0xFFF9F3E6),
    paperBorder = Color(0xFFDFD3BA),
    success = Color(0xFF256D4B),
    successContainer = Color(0xFFD9EFE3),
    warning = Color(0xFFB36B1E),
    warningContainer = Color(0xFFFAEAD4),
    readingInk = Color(0xFF241E17)
)

val DaylightColorScheme = lightColorScheme(
    primary = Color(0xFF1E5649),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3EAE3),
    onPrimaryContainer = Color(0xFF0C3128),
    secondary = Color(0xFF966E23),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF6E8CB),
    onSecondaryContainer = Color(0xFF3D2A07),
    tertiary = Color(0xFF5B4D42),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDE6E0),
    onTertiaryContainer = Color(0xFF29211B),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF14191D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF14191D),
    surfaceVariant = Color(0xFFEAF0F5),
    onSurfaceVariant = Color(0xFF4A5563),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

val DaylightExtended = MirqatExtendedColors(
    sidebarBackground = Color(0xFF1A2226),
    sidebarSurface = Color(0xFF253036),
    sidebarOnBackground = Color(0xFFF1F5F9),
    sidebarMuted = Color(0xFF94A3B8),
    sidebarActiveIndicator = Color(0xFFD6A84E),
    goldAccent = Color(0xFF966E23),
    goldContainer = Color(0xFFF7EBD1),
    paperCard = Color(0xFFFFFFFF),
    paperElevated = Color(0xFFF8FAFC),
    paperBorder = Color(0xFFE2E8F0),
    success = Color(0xFF1B7449),
    successContainer = Color(0xFFD6F3E3),
    warning = Color(0xFFB46917),
    warningContainer = Color(0xFFFEF0DB),
    readingInk = Color(0xFF182026)
)

val NightColorScheme = darkColorScheme(
    primary = Color(0xFF74B89E),
    onPrimary = Color(0xFF0E2920),
    primaryContainer = Color(0xFF20483B),
    onPrimaryContainer = Color(0xFFCBECE0),
    secondary = Color(0xFFDFB459),
    onSecondary = Color(0xFF2D2005),
    secondaryContainer = Color(0xFF473714),
    onSecondaryContainer = Color(0xFFF8E5B8),
    tertiary = Color(0xFFD19376),
    onTertiary = Color(0xFF331B10),
    tertiaryContainer = Color(0xFF4F2F21),
    onTertiaryContainer = Color(0xFFF7DCD0),
    background = Color(0xFF131716),
    onBackground = Color(0xFFEDE6D6),
    surface = Color(0xFF1C2220),
    onSurface = Color(0xFFEDE6D6),
    surfaceVariant = Color(0xFF272F2C),
    onSurfaceVariant = Color(0xFFB8B0A0),
    outline = Color(0xFF3A4541),
    outlineVariant = Color(0xFF2D3633),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

val NightExtended = MirqatExtendedColors(
    sidebarBackground = Color(0xFF0D1110),
    sidebarSurface = Color(0xFF181F1D),
    sidebarOnBackground = Color(0xFFEDE6D6),
    sidebarMuted = Color(0xFF8B9791),
    sidebarActiveIndicator = Color(0xFFDFB459),
    goldAccent = Color(0xFFDFB459),
    goldContainer = Color(0xFF3B2F14),
    paperCard = Color(0xFF1E2523),
    paperElevated = Color(0xFF242C29),
    paperBorder = Color(0xFF343F3B),
    success = Color(0xFF6BC295),
    successContainer = Color(0xFF1B3B2B),
    warning = Color(0xFFE3A656),
    warningContainer = Color(0xFF3E2D16),
    readingInk = Color(0xFFEBE3D3)
)

val LocalMirqatColors = staticCompositionLocalOf { WarmPaperExtended }
