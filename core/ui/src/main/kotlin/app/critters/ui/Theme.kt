package app.critters.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Flavor palette. Classic is pink, Life is mint. */
data class KawaiiPalette(
    val background: Color,
    val accent: Color,
    val accentSoft: Color,
    val card: Color,
    val ink: Color,
    val inkSoft: Color,
    val night: Color,
)

object Palettes {
    val Classic = KawaiiPalette(
        background = Color(0xFFFFF3F6),
        accent = Color(0xFFFF8FB1),
        accentSoft = Color(0xFFFFD6E3),
        card = Color(0xFFFFFFFF),
        ink = Color(0xFF4A2B38),
        inkSoft = Color(0xFF8A6676),
        night = Color(0xFF3B2A4D),
    )
    val Life = KawaiiPalette(
        background = Color(0xFFF1FBF7),
        accent = Color(0xFF4CC597),
        accentSoft = Color(0xFFCFF1E3),
        card = Color(0xFFFFFFFF),
        ink = Color(0xFF1F4A3B),
        inkSoft = Color(0xFF5E8B7B),
        night = Color(0xFF22394F),
    )
}

val LocalPalette = staticCompositionLocalOf { Palettes.Classic }

@Composable
private fun fredoka(): FontFamily = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(
            R.font.fredoka,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w)),
        )
    },
)

@Composable
fun KawaiiTheme(palette: KawaiiPalette, content: @Composable () -> Unit) {
    val family = fredoka()
    val base = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    val typography = Typography(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f().copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
        titleMedium = base.titleMedium.f().copy(fontWeight = FontWeight.Medium),
        titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f().copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
    val scheme = lightColorScheme(
        primary = palette.accent,
        onPrimary = Color.White,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.ink,
        secondaryContainer = palette.accentSoft,
        onSecondaryContainer = palette.ink,
        background = palette.background,
        onBackground = palette.ink,
        surface = palette.background,
        onSurface = palette.ink,
        surfaceVariant = palette.accentSoft,
        onSurfaceVariant = palette.inkSoft,
        surfaceContainer = palette.card,
    )
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Kawaii is a pastel light theme on purpose; this just documents that dark mode is not themed. */
@Suppress("unused")
@Composable
fun isDarkSystem() = isSystemInDarkTheme()
