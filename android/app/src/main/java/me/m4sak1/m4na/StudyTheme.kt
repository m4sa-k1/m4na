package me.m4sak1.m4na

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val LineSeedJp = FontFamily(
    Font(R.font.lineseedjp_regular, FontWeight.Normal),
    Font(R.font.lineseedjp_regular, FontWeight.Medium),
    Font(R.font.lineseedjp_bold, FontWeight.SemiBold),
    Font(R.font.lineseedjp_bold, FontWeight.Bold),
    Font(R.font.lineseedjp_extrabold, FontWeight.ExtraBold)
)

private val BaseTypography = Typography()
val M4naTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = LineSeedJp),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = LineSeedJp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = LineSeedJp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = LineSeedJp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = LineSeedJp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = LineSeedJp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = LineSeedJp),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = LineSeedJp),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = LineSeedJp),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = LineSeedJp),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = LineSeedJp),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = LineSeedJp),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = LineSeedJp),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = LineSeedJp),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = LineSeedJp)
)

object M4naMotion {
    fun <T> expressiveSpatial() = spring<T>(
        dampingRatio = 0.74f,
        stiffness = 400f
    )

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.80f,
        stiffness = 420f
    )

    fun <T> snappySpring() = spring<T>(
        dampingRatio = 0.88f,
        stiffness = 520f
    )

    fun <T> effectsTween(durationMs: Int = 180) = tween<T>(durationMillis = durationMs)
}

private data class AccentTokens(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
)

private fun accentTokens(accent: StudyAccent): AccentTokens = when (accent) {
    StudyAccent.Mono -> AccentTokens(
        Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF111113), Color(0xFFFFFFFF),
        Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFFFFFFFF), Color(0xFF000000)
    )
    StudyAccent.Lavender -> AccentTokens(
        Color(0xFF6750A4), Color(0xFFFFFFFF), Color(0xFFECE5FF), Color(0xFF21005D),
        Color(0xFFD0BCFF), Color(0xFF291254), Color(0xFF3A2768), Color(0xFFECE5FF)
    )
    StudyAccent.Rose -> AccentTokens(
        Color(0xFFD81B60), Color(0xFFFFFFFF), Color(0xFFFFE2EC), Color(0xFF4A001C),
        Color(0xFFFF80AB), Color(0xFF4A001C), Color(0xFF631935), Color(0xFFFFD9E6)
    )
    StudyAccent.Ocean -> AccentTokens(
        Color(0xFF1A73E8), Color(0xFFFFFFFF), Color(0xFFDCEAFF), Color(0xFF00204D),
        Color(0xFF82B1FF), Color(0xFF002352), Color(0xFF173A6B), Color(0xFFDCEAFF)
    )
    StudyAccent.Amber -> AccentTokens(
        Color(0xFFD97706), Color(0xFFFFFFFF), Color(0xFFFFEDD5), Color(0xFF431D00),
        Color(0xFFFFB74D), Color(0xFF3B1C00), Color(0xFF5C3605), Color(0xFFFFE4C4)
    )
    StudyAccent.NeonLime -> AccentTokens(
        Color(0xFFAAFF00), Color(0xFF000000), Color(0xFFEBFFBD), Color(0xFF1E2E00),
        Color(0xFFB8FF14), Color(0xFF000000), Color(0xFF2A3D00), Color(0xFFC8FF4D)
    )
    StudyAccent.NeonCyan -> AccentTokens(
        Color(0xFF00E5FF), Color(0xFF000000), Color(0xFFCBF9FF), Color(0xFF002D36),
        Color(0xFF18FFFF), Color(0xFF000000), Color(0xFF003944), Color(0xFF76FFFF)
    )
    StudyAccent.NeonPink -> AccentTokens(
        Color(0xFFFF1F8F), Color(0xFFFFFFFF), Color(0xFFFFD6EA), Color(0xFF4A0024),
        Color(0xFFFF3DA0), Color(0xFF000000), Color(0xFF4D0A2B), Color(0xFFFF8BC6)
    )
    StudyAccent.NeonYellow -> AccentTokens(
        Color(0xFFFFEA00), Color(0xFF000000), Color(0xFFFFF9B8), Color(0xFF332D00),
        Color(0xFFFFEE24), Color(0xFF000000), Color(0xFF3D3600), Color(0xFFFFF46B)
    )
    StudyAccent.NeonOrange -> AccentTokens(
        Color(0xFFFF5E00), Color(0xFF000000), Color(0xFFFFDFCC), Color(0xFF3B1300),
        Color(0xFFFF6D1F), Color(0xFF000000), Color(0xFF4A1C00), Color(0xFFFF9C66)
    )
}

fun studyColorScheme(accent: StudyAccent, dark: Boolean, charcoal: Boolean = false): ColorScheme {
    val t = accentTokens(accent)
    return when {
        charcoal -> darkColorScheme(
            primary = t.darkPrimary,
            onPrimary = t.darkOnPrimary,
            primaryContainer = t.darkContainer,
            onPrimaryContainer = t.darkOnContainer,
            secondaryContainer = Color(0xFF2B2B33),
            onSecondaryContainer = Color(0xFFF5F5F7),
            background = Color(0xFF141418),
            surface = Color(0xFF1E1E24),
            surfaceContainer = Color(0xFF27272F),
            surfaceContainerHigh = Color(0xFF31313B),
            onSurface = Color(0xFFF5F5F7),
            onSurfaceVariant = Color(0xFF9E9EA8),
            error = Color(0xFFFF8A80)
        )
        dark -> darkColorScheme(
            primary = t.darkPrimary,
            onPrimary = t.darkOnPrimary,
            primaryContainer = t.darkContainer,
            onPrimaryContainer = t.darkOnContainer,
            secondaryContainer = Color(0xFF232328),
            onSecondaryContainer = Color(0xFFF5F5F7),
            background = Color(0xFF000000),
            surface = Color(0xFF141416),
            surfaceContainer = Color(0xFF1E1E22),
            surfaceContainerHigh = Color(0xFF28282E),
            onSurface = Color(0xFFF5F5F7),
            onSurfaceVariant = Color(0xFF8E8E96),
            error = Color(0xFFFF8A80)
        )
        else -> lightColorScheme(
            primary = t.lightPrimary,
            onPrimary = t.lightOnPrimary,
            primaryContainer = t.lightContainer,
            onPrimaryContainer = t.lightOnContainer,
            secondaryContainer = Color(0xFFE7E7EC),
            onSecondaryContainer = Color(0xFF111113),
            background = Color(0xFFFFFFFF),
            surface = Color(0xFFF4F4F6),
            surfaceContainer = Color(0xFFECECEF),
            surfaceContainerHigh = Color(0xFFE3E3E8),
            onSurface = Color(0xFF111113),
            onSurfaceVariant = Color(0xFF6B6B73),
            error = Color(0xFFDC2626)
        )
    }
}

@Composable
fun M4naTheme(
    accent: StudyAccent,
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val charcoal = themeMode == ThemeMode.Charcoal
    val dark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Charcoal -> true
    }
    MaterialTheme(
        colorScheme = studyColorScheme(accent, dark, charcoal),
        typography = M4naTypography,
        content = content
    )
}
