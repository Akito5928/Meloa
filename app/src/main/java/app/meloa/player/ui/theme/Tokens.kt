package app.meloa.player.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design tokens. Screens must reference these instead of scattering raw values. */
object MeloaColors {
    val Background = Color(0xFF05050F)
    val Surface = Color(0xFF0D0D1F)
    val SurfaceVariant = Color(0xFF16162E)
    val Outline = Color(0xFF3A3A5C)

    val Purple = Color(0xFFB36BFF)
    val Blue = Color(0xFF4F7BFF)
    val Cyan = Color(0xFF22E3F5)

    val OnBackground = Color(0xFFF5F5FA)
    val OnSurfaceMuted = Color(0xFFA9A9C4)
    val Error = Color(0xFFFF6B7A)

    /** Brand gradient: purple to cyan. */
    val BrandGradient = Brush.horizontalGradient(listOf(Purple, Blue, Cyan))
}

object MeloaSpacing {
    val XS = 4.dp
    val S = 8.dp
    val M = 16.dp
    val L = 24.dp
    val XL = 32.dp
    val MinTouchTarget = 48.dp
}

object MeloaRadius {
    val S = 8.dp
    val M = 16.dp
    val L = 24.dp
}
