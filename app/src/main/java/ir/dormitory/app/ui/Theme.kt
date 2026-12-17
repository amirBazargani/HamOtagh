package ir.dormitory.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import ir.dormitory.app.R

val Pine = Color(0xFF006454)
val Ink = Color(0xFF143731)
val Quiet = Color(0xFF49655F)
val Mint = Color(0xFFDDF4E9)
val Sand = Color(0xFFFFEDCC)
val Wash = Color(0xFFF5F8F5)
val Line = Color(0xFFD7E5DE)
val Berry = Color(0xFFA42B3E)
val Rose = Color(0xFFFFE6E9)
val Ochre = Color(0xFF754600)

private val vazir = FontFamily(Font(R.font.vazir_regular), Font(R.font.vazir_bold, FontWeight.Bold))
private fun style(size: Int, height: Int, bold: Boolean = false) = TextStyle(
    fontFamily = vazir, fontSize = size.sp, lineHeight = height.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
)
private val type = Typography(
    headlineLarge = style(30, 44, true), headlineMedium = style(25, 38, true),
    headlineSmall = style(21, 33, true), titleLarge = style(19, 30, true),
    titleMedium = style(17, 27, true), titleSmall = style(15, 24, true),
    bodyLarge = style(16, 26), bodyMedium = style(14, 23), bodySmall = style(13, 21),
    labelLarge = style(16, 25, true), labelMedium = style(14, 23, true), labelSmall = style(12, 20, true),
)

@Composable
fun DormTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            typography = type,
            colorScheme = lightColorScheme(
                primary = Pine, onPrimary = Color.White, onBackground = Ink, background = Wash,
                surface = Color.White, onSurface = Ink, primaryContainer = Mint, onPrimaryContainer = Ink,
                surfaceContainerHigh = Color.White, error = Berry, outline = Quiet,
                outlineVariant = Line, onSurfaceVariant = Quiet,
            ),
            content = content,
        )
    }
}
