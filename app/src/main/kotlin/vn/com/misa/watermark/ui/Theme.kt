package vn.com.misa.watermark.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Màu thương hiệu, giống bản iOS. Dải màu lấy từ băng watermark MISA: xanh lá → xanh dương. */
object Brand {
    val Accent = Color(0xFF245FDF)
    val Green = Color(0xFF0B9F6E)
    val Teal = Color(0xFF1E7FD6)
    val Warning = Color(0xFFDC6803)
    val gradient = Brush.horizontalGradient(listOf(Green, Teal, Accent))
    val diagonal = Brush.linearGradient(listOf(Green, Teal, Accent), Offset.Zero, Offset.Infinite)
}

object Layout {
    val readableWidth = 900.dp
    val actionWidth = 560.dp
    val screenPadding = 16.dp
}

/** Màu đổi theo sáng/tối mà bảng màu Material không có. */
@Immutable
data class Palette(
    val background: List<Color>,
    /** Bốn vệt màu loang: trên trái, giữa phải, dưới trái, dưới phải. */
    val blobs: List<Color>,
    val card: Color,
    val cardBorder: List<Color>,
    val tile: Color,
    val hairline: Color,
    val bar: Color,
    val accentText: Color,
)

private val LightPalette = Palette(
    background = listOf(Color(0xFFF7F9FF), Color(0xFFEDF2FD)),
    blobs = listOf(Color(0xFFC3D5FF), Color(0xFFC9F1E2), Color(0xFFE6DEFF), Color(0xFFD6E9FF)),
    card = Color.White.copy(alpha = 0.62f),
    cardBorder = listOf(Color.White, Color.White.copy(alpha = 0.35f), Color(0xFFB9C8EA).copy(alpha = 0.55f)),
    tile = Color.White.copy(alpha = 0.72f),
    hairline = Color(0xFF8C8C8C).copy(alpha = 0.20f),
    bar = Color(0xFFF7F9FF).copy(alpha = 0.72f),
    accentText = Brand.Accent,
)
private val DarkPalette = Palette(
    background = listOf(Color(0xFF0B1222), Color(0xFF101A30)),
    blobs = listOf(
        Color(0xFF2453D6).copy(alpha = 0.45f), Color(0xFF0B9F6E).copy(alpha = 0.30f),
        Color(0xFF6B4FD8).copy(alpha = 0.30f), Color(0xFF1E7FD6).copy(alpha = 0.25f),
    ),
    card = Color.White.copy(alpha = 0.08f),
    cardBorder = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.14f)),
    tile = Color.White.copy(alpha = 0.07f),
    hairline = Color.White.copy(alpha = 0.14f),
    bar = Color(0xFF0B1222).copy(alpha = 0.72f),
    accentText = Color(0xFF9DBBFF),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

private val LightColors = lightColorScheme(
    primary = Brand.Accent, onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF), onPrimaryContainer = Color(0xFF12337F),
    secondaryContainer = Color(0xFFDCE7FF), onSecondaryContainer = Color(0xFF12337F),
    background = Color(0xFFF7F9FF), onBackground = Color(0xFF101828),
    surface = Color(0xFFF7F9FF), onSurface = Color(0xFF101828), onSurfaceVariant = Color(0xFF55607A),
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFE3E9F6),
    outline = Color(0xFF8B96AD), outlineVariant = Color(0xFFCED6E6), error = Color(0xFFC4291C),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DBBFF), onPrimary = Color(0xFF0B2358),
    primaryContainer = Color(0xFF24407F), onPrimaryContainer = Color(0xFFDCE7FF),
    secondaryContainer = Color(0xFF24407F), onSecondaryContainer = Color(0xFFDCE7FF),
    background = Color(0xFF0B1222), onBackground = Color(0xFFEDF1FA),
    surface = Color(0xFF0B1222), onSurface = Color(0xFFEDF1FA), onSurfaceVariant = Color(0xFFAAB5CC),
    surfaceContainer = Color(0xFF18233C), surfaceContainerHigh = Color(0xFF1D2A47), surfaceContainerHighest = Color(0xFF2A3859),
    outline = Color(0xFF7C89A5), outlineVariant = Color(0xFF38456A), error = Color(0xFFFF9B8F),
)

@Composable
fun MisaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    CompositionLocalProvider(LocalPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}
