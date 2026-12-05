package br.com.esportesnatv.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.data.local.ThemeMode

@Immutable
data class EsportesColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val line: Color,
    val brand: Color,
    val brandStrong: Color,
    val accentLime: Color,
    val onBrand: Color,
    val liveRed: Color,
    val youtubeRed: Color,
    val tvAbertaBlue: Color,
    val tvFechadaAmber: Color,
    val streamingPurple: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val isDark: Boolean
)

val DarkEsportesColors = EsportesColors(
    background = Color(0xFF09090B),
    surface = Color(0xFF18181B),
    surfaceElevated = Color(0xFF27272A),
    line = Color(0xFF2F2F35),
    brand = Color(0xFF00C164),
    brandStrong = Color(0xFF4ADE80),
    accentLime = Color(0xFFA3E635),
    onBrand = Color(0xFF052E16),
    liveRed = Color(0xFFEF4444),
    youtubeRed = Color(0xFFDC2626),
    tvAbertaBlue = Color(0xFF38BDF8),
    tvFechadaAmber = Color(0xFFFBBF24),
    streamingPurple = Color(0xFFA855F7),
    textPrimary = Color(0xFFFAFAFA),
    textMuted = Color(0xFFA1A1AA),
    isDark = true
)

val LightEsportesColors = EsportesColors(
    background = Color(0xFFF4F4F5),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE4E4E7),
    line = Color(0xFFE4E4E7),
    brand = Color(0xFF00A854),
    brandStrong = Color(0xFF15803D),
    accentLime = Color(0xFF16A34A),
    onBrand = Color(0xFFFFFFFF),
    liveRed = Color(0xFFDC2626),
    youtubeRed = Color(0xFFDC2626),
    tvAbertaBlue = Color(0xFF0284C7),
    tvFechadaAmber = Color(0xFFD97706),
    streamingPurple = Color(0xFF7E22CE),
    textPrimary = Color(0xFF09090B),
    textMuted = Color(0xFF71717A),
    isDark = false
)

val LocalEsportesColors = staticCompositionLocalOf { DarkEsportesColors }

private val AppTypography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelMedium = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold)
)

@Composable
fun EsportesNaTvTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val customColors = if (isDark) DarkEsportesColors else LightEsportesColors

    val materialColors = if (isDark) {
        darkColorScheme(
            primary = customColors.brand,
            onPrimary = customColors.onBrand,
            secondary = customColors.accentLime,
            background = customColors.background,
            surface = customColors.surface,
            surfaceVariant = customColors.surfaceElevated,
            onBackground = customColors.textPrimary,
            onSurface = customColors.textPrimary,
            onSurfaceVariant = customColors.textMuted,
            outline = customColors.line,
            error = customColors.liveRed
        )
    } else {
        lightColorScheme(
            primary = customColors.brand,
            onPrimary = customColors.onBrand,
            secondary = customColors.accentLime,
            background = customColors.background,
            surface = customColors.surface,
            surfaceVariant = customColors.surfaceElevated,
            onBackground = customColors.textPrimary,
            onSurface = customColors.textPrimary,
            onSurfaceVariant = customColors.textMuted,
            outline = customColors.line,
            error = customColors.liveRed
        )
    }

    CompositionLocalProvider(LocalEsportesColors provides customColors) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = AppTypography,
            content = content
        )
    }
}
