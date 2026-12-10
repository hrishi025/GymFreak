package com.gymfreak.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fitness.gymfreak.app.R

/** "Feel Strong" palette: warm cream paper, deep maroon ink and bright sticker pops. Identical in light and dark mode. */
object Pop {
    val Maroon = Color(0xFF4A0D10)
    val MaroonMuted = Color(0xFF7A5556)
    val Cream = Color(0xFFFAF3E8)
    val Paper = Color(0xFFFFFDF9)
    val Stage = Color(0xFFEFE5D8)
    val Sand = Color(0xFFE8DCCB)
    val BorderWarm = Color(0xFFEADFD0)
    val Lime = Color(0xFFC2E55B)
    val Pink = Color(0xFFFFA6CC)
    val Tangerine = Color(0xFFFFA84B)
    val Teal = Color(0xFF1C6758)
    val Lavender = Color(0xFF968AC9)
    val Red = Color(0xFFD9483B)
    val Espresso = Color(0xFF1B1012)
}

/**
 * Design tokens kept under their historical names so every screen picks up the new palette.
 * Orange roles follow the user's accent; grays are warm maroon / cream tones.
 */
object Tokens {
    val Orange: Color @Composable @ReadOnlyComposable get() = Brand.Ember
    val Orange30: Color @Composable @ReadOnlyComposable get() = LocalAccent.current.light
    val Orange10: Color @Composable @ReadOnlyComposable get() = LocalAccent.current.container
    val Blue = Pop.Lavender
    val Blue10 = Color(0xFFE6E2F4)
    val Red = Pop.Red
    val Red10 = Color(0xFFFBE1DC)
    val Green = Pop.Teal
    val Amber = Pop.Tangerine
    val Gray100 = Pop.Maroon
    val Gray90 = Color(0xFF26181A)
    val Gray85 = Color(0xFF322124)
    val Gray80 = Color(0xFF5B2E30)
    val Gray60 = Pop.MaroonMuted
    val Gray30 = Color(0xFFC9B6A6)
    val Gray20 = Pop.Sand
    val Gray15 = Pop.BorderWarm
    val Gray10 = Pop.Cream
}

/** Theme-dependent neutrals. */
@Immutable
data class Palette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val card: Color,
    val cardStrong: Color,
    val text: Color,
    val textDim: Color,
    val stroke: Color,
)

private val LightPalette = Palette(false, Pop.Cream, Pop.Cream, Pop.Paper, Pop.Cream, Pop.Maroon, Pop.MaroonMuted, Pop.BorderWarm)
private val DarkPalette = Palette(true, Pop.Espresso, Pop.Espresso, Tokens.Gray90, Tokens.Gray85, Pop.Cream, Tokens.Gray30, Color(0xFF3E2A2C))

val LocalPalette = staticCompositionLocalOf { LightPalette }

/**
 * User-selectable accent used for primary actions, highlights and progress.
 * [main]/[onMain] are used in light mode, [darkMain]/[onDarkMain] in dark mode.
 */
enum class AccentColor(
    val label: String,
    val main: Color,
    val onMain: Color,
    val darkMain: Color,
    val onDarkMain: Color,
    val light: Color,
    val container: Color,
    val darkContainer: Color,
) {
    MAROON("Maroon", Pop.Maroon, Pop.Cream, Pop.Lime, Pop.Maroon, Pop.Pink, Color(0xFFF5E1DC), Color(0xFF3A1A1C)),
    TEAL("Teal", Pop.Teal, Pop.Cream, Color(0xFF5FB8A3), Pop.Espresso, Color(0xFF8FD1C1), Color(0xFFD6ECE6), Color(0xFF123F36)),
    LIME("Lime", Pop.Lime, Pop.Maroon, Pop.Lime, Pop.Maroon, Color(0xFFDDF09F), Color(0xFFEFF7D3), Color(0xFF3A4519)),
    PINK("Pink", Pop.Pink, Pop.Maroon, Pop.Pink, Pop.Maroon, Color(0xFFFFCFE3), Color(0xFFFFE6F0), Color(0xFF4A2433)),
    TANGERINE("Tangerine", Pop.Tangerine, Pop.Maroon, Pop.Tangerine, Pop.Maroon, Color(0xFFFFCB92), Color(0xFFFFEBD5), Color(0xFF4A2E12)),
    LAVENDER("Lavender", Pop.Lavender, Color.White, Color(0xFFB3A9DE), Pop.Espresso, Color(0xFFC9C2E6), Color(0xFFE9E6F5), Color(0xFF2E2846)),
}

val LocalAccent = staticCompositionLocalOf { AccentColor.MAROON }

/**
 * Semantic colours used by the UI. Primary accents follow the selected accent; status colours keep
 * their meaning, while neutrals follow light / dark mode.
 */
object Brand {
    /** Primary action colour (maroon in light mode, lime in dark mode by default). */
    val Ember: Color @Composable @ReadOnlyComposable get() = LocalAccent.current.let { if (LocalPalette.current.isDark) it.darkMain else it.main }
    /** Content colour on top of [Ember]. */
    val OnEmber: Color @Composable @ReadOnlyComposable get() = LocalAccent.current.let { if (LocalPalette.current.isDark) it.onDarkMain else it.onMain }
    val Flame: Color @Composable @ReadOnlyComposable get() = LocalAccent.current.light
    val Magenta = Pop.Pink
    val Violet = Pop.Lavender
    val Electric = Pop.Lavender
    val Mint = Pop.Teal
    val Aqua = Pop.Lavender
    val Sun = Pop.Tangerine
    val Lime = Pop.Lime

    val Night: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.background
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val Text: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.text
    val TextDim: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.textDim
    val Glass: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.card
    val GlassStrong: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.cardStrong
    val Stroke: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.stroke
    val glassStroke: Brush @Composable @ReadOnlyComposable get() = SolidColor(LocalPalette.current.stroke)

    val ember: Brush @Composable @ReadOnlyComposable get() = SolidColor(Ember)
    val aurora: Brush @Composable @ReadOnlyComposable get() = SolidColor(Ember)
    val violet: Brush = SolidColor(Pop.Lavender)
    val mint: Brush = SolidColor(Pop.Teal)
    val sunrise: Brush = SolidColor(Pop.Tangerine)
    val lime: Brush = SolidColor(Pop.Lime)
    val pink: Brush = SolidColor(Pop.Pink)
    /** Deep maroon hero surface (XP card, live workout bars). */
    val hero: Brush = SolidColor(Pop.Maroon)
}

/** Success colour used for completed sets / days. */
val Success = Pop.Teal

private fun lightScheme(a: AccentColor) = lightColorScheme(
    primary = a.main, onPrimary = a.onMain, primaryContainer = a.container, onPrimaryContainer = Pop.Maroon,
    secondary = Pop.Teal, onSecondary = Pop.Cream, secondaryContainer = Color(0xFFD6ECE6), onSecondaryContainer = Pop.Teal,
    tertiary = Pop.Lime, onTertiary = Pop.Maroon,
    error = Pop.Red, errorContainer = Tokens.Red10,
    background = Pop.Cream, onBackground = Pop.Maroon,
    surface = Pop.Cream, onSurface = Pop.Maroon, surfaceVariant = Pop.Paper, onSurfaceVariant = Pop.MaroonMuted,
    surfaceContainerLowest = Pop.Paper, surfaceContainerLow = Pop.Paper, surfaceContainer = Pop.Cream,
    surfaceContainerHigh = Pop.Paper, surfaceContainerHighest = Pop.Stage,
    outline = Tokens.Gray30, outlineVariant = Pop.BorderWarm,
)

private fun darkScheme(a: AccentColor) = darkColorScheme(
    primary = a.darkMain, onPrimary = a.onDarkMain, primaryContainer = a.darkContainer, onPrimaryContainer = Pop.Cream,
    secondary = Color(0xFF5FB8A3), onSecondary = Pop.Espresso, secondaryContainer = Color(0xFF123F36), onSecondaryContainer = Pop.Cream,
    tertiary = Pop.Lime, onTertiary = Pop.Maroon,
    error = Color(0xFFFF8A7A),
    background = Pop.Espresso, onBackground = Pop.Cream,
    surface = Pop.Espresso, onSurface = Pop.Cream, surfaceVariant = Tokens.Gray90, onSurfaceVariant = Tokens.Gray30,
    surfaceContainerLowest = Pop.Espresso, surfaceContainerLow = Tokens.Gray90, surfaceContainer = Tokens.Gray90,
    surfaceContainerHigh = Tokens.Gray85, surfaceContainerHighest = Color(0xFF3E2A2C),
    outline = Pop.MaroonMuted, outlineVariant = Color(0xFF3E2A2C),
)

@OptIn(ExperimentalTextApi::class)
private fun workSans(weight: Int) = Font(R.font.work_sans, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val WorkSans = FontFamily(workSans(400), workSans(500), workSans(600), workSans(700), workSans(800))

private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private fun google(name: String, weight: FontWeight) =
    androidx.compose.ui.text.googlefonts.Font(GoogleFont(name), fontProvider, weight)

/** Condensed display face for titles, numbers and sticker pills; falls back to bundled Work Sans offline. */
val BarlowCondensed = FontFamily(
    google("Barlow Condensed", FontWeight.Bold),
    google("Barlow Condensed", FontWeight.ExtraBold),
    workSans(700), workSans(800),
)

/** Body / UI face; falls back to bundled Work Sans offline. */
val PlusJakartaSans = FontFamily(
    google("Plus Jakarta Sans", FontWeight.Medium),
    google("Plus Jakarta Sans", FontWeight.SemiBold),
    google("Plus Jakarta Sans", FontWeight.Bold),
    google("Plus Jakarta Sans", FontWeight.ExtraBold),
    workSans(400), workSans(500), workSans(600), workSans(700), workSans(800),
)

private fun display(size: Int, line: Int, weight: Int = 800, spacing: Double = 0.1) =
    TextStyle(fontFamily = BarlowCondensed, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

private fun body(size: Int, weight: Int, line: Int, spacing: Double = 0.0) =
    TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp)

/** Feel Strong type scale: Barlow Condensed ExtraBold for display / headlines, Plus Jakarta Sans for UI text. */
private val AppTypography = Typography(
    displayLarge = display(72, 62, spacing = -0.5),
    displayMedium = display(52, 50),
    displaySmall = display(40, 40),
    headlineLarge = display(36, 38),
    headlineMedium = display(32, 34),
    headlineSmall = display(28, 30),
    titleLarge = display(24, 26),
    titleMedium = body(16, 700, 22),
    titleSmall = body(14, 700, 20),
    bodyLarge = body(16, 500, 25),
    bodyMedium = body(14, 500, 21),
    bodySmall = body(12, 500, 17),
    labelLarge = body(14, 700, 20),
    labelMedium = body(12, 700, 16),
    labelSmall = body(11, 800, 14, 0.3),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun GymFreakTheme(mode: ThemeMode = ThemeMode.SYSTEM, accent: AccentColor = AccentColor.MAROON, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) DarkPalette else LightPalette
    val scheme = remember(dark, accent) { if (dark) darkScheme(accent) else lightScheme(accent) }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes) {
        CompositionLocalProvider(LocalPalette provides palette, LocalAccent provides accent, LocalContentColor provides palette.text, content = content)
    }
}
