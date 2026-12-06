package app.meloa.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val MeloaColorScheme = darkColorScheme(
    primary = MeloaColors.Purple,
    onPrimary = MeloaColors.Background,
    secondary = MeloaColors.Cyan,
    onSecondary = MeloaColors.Background,
    tertiary = MeloaColors.Blue,
    background = MeloaColors.Background,
    onBackground = MeloaColors.OnBackground,
    surface = MeloaColors.Surface,
    onSurface = MeloaColors.OnBackground,
    surfaceVariant = MeloaColors.SurfaceVariant,
    onSurfaceVariant = MeloaColors.OnSurfaceMuted,
    outline = MeloaColors.Outline,
    error = MeloaColors.Error,
)

private val MeloaTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

private val MeloaShapes = Shapes(
    small = RoundedCornerShape(MeloaRadius.S),
    medium = RoundedCornerShape(MeloaRadius.M),
    large = RoundedCornerShape(MeloaRadius.L),
)

/** Meloa is dark-only; there is intentionally no light variant. */
@Composable
fun MeloaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MeloaColorScheme,
        typography = MeloaTypography,
        shapes = MeloaShapes,
        content = content,
    )
}
