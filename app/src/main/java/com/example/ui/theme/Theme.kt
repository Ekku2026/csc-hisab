package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = OnTealContainer,
    secondary = SaffronAmber,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = OnMarigoldContainer,
    tertiary = IndigoSlate,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = OnIndigoContainer,
    background = WarmIvoryBackground,
    onBackground = InkCharcoal,
    surface = WarmSurface,
    onSurface = InkCharcoal,
    surfaceVariant = AlabasterSurface,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = CrispCardSurface,
    surfaceContainerLow = AlabasterSurfaceLow,
    surfaceContainer = AlabasterSurface,
    surfaceContainerHigh = AlabasterSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = SoftOutlineVariant,
    error = ExpenseRoseLight,
    onError = Color.White,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = Color(0xFF4C0519),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = DeepTeal,
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = WarmGold,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = MarigoldContainer,
    tertiary = UpiBlueDark,
    onTertiary = Color(0xFF0F172A),
    tertiaryContainer = UpiContainerDark,
    onTertiaryContainer = IndigoContainer,
    background = DarkLedgerBg,
    onBackground = DarkInkText,
    surface = DarkLedgerSurface,
    onSurface = DarkInkText,
    surfaceVariant = DarkCardHigh,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = DarkLedgerBg,
    surfaceContainerLow = DarkLedgerSurface,
    surfaceContainer = DarkCardSurface,
    surfaceContainerHigh = DarkCardHigh,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1E3030),
    error = ExpenseRoseDark,
    onError = Color(0xFF4C0519),
    errorContainer = ExpenseContainerDark,
    onErrorContainer = Color(0xFFFFE4E6),
)

private val LedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CscHisabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val ledgerColors = if (darkTheme) DarkLedgerColors else LightLedgerColors

    CompositionLocalProvider(LocalLedgerColors provides ledgerColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LedgerShapes,
            content = content,
        )
    }
}
