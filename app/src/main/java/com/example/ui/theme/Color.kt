package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Brand Palette — Modern Indian Bahi-Khata & Digital Seva
val DeepTeal = Color(0xFF0F3D3E)
val DeepTealDark = Color(0xFF092829)
val DeepTealLight = Color(0xFF1A5C5E)
val TealContainer = Color(0xFFD2ECEA)
val OnTealContainer = Color(0xFF062627)

val SaffronAmber = Color(0xFFD97706)
val WarmGold = Color(0xFFF59E0B)
val MarigoldContainer = Color(0xFFFEF3C7)
val OnMarigoldContainer = Color(0xFF451A03)

val IndigoSlate = Color(0xFF1D4ED8)
val IndigoContainer = Color(0xFFDBEAFE)
val OnIndigoContainer = Color(0xFF1E3A8A)

// Warm Paper Ledger Neutrals (Light)
val WarmIvoryBackground = Color(0xFFF7F5F0)
val WarmSurface = Color(0xFFF7F5F0)
val CrispCardSurface = Color(0xFFFFFFFF)
val AlabasterSurfaceLow = Color(0xFFF1EDE5)
val AlabasterSurface = Color(0xFFEAE4D9)
val AlabasterSurfaceHigh = Color(0xFFE2DBCE)
val InkCharcoal = Color(0xFF172121)
val MutedSlate = Color(0xFF526060)
val HairlineOutline = Color(0xFFD6CFC2)
val SoftOutlineVariant = Color(0xFFE7E1D6)

// Dark Mode Ledger Neutrals
val DarkLedgerBg = Color(0xFF0C1414)
val DarkLedgerSurface = Color(0xFF121E1E)
val DarkCardSurface = Color(0xFF182828)
val DarkCardHigh = Color(0xFF203333)
val DarkInkText = Color(0xFFF1F5F4)
val DarkMutedText = Color(0xFFA2B5B5)
val DarkOutline = Color(0xFF2B4242)

// Semantic Accounting Colors
val IncomeEmeraldLight = Color(0xFF047857)
val IncomeContainerLight = Color(0xFFD1FAE5)
val ExpenseRoseLight = Color(0xFFBE123C)
val ExpenseContainerLight = Color(0xFFFFE4E6)
val PendingAmberLight = Color(0xFFB45309)
val PendingContainerLight = Color(0xFFFEF3C7)
val UpiBlueLight = Color(0xFF1D4ED8)
val UpiContainerLight = Color(0xFFDBEAFE)
val WalletTealLight = Color(0xFF0F766E)
val WalletContainerLight = Color(0xFFCCFBF1)

val IncomeEmeraldDark = Color(0xFF34D399)
val IncomeContainerDark = Color(0xFF064E3B)
val ExpenseRoseDark = Color(0xFFFB7185)
val ExpenseContainerDark = Color(0xFF4C0519)
val PendingAmberDark = Color(0xFFFBBF24)
val PendingContainerDark = Color(0xFF451A03)
val UpiBlueDark = Color(0xFF60A5FA)
val UpiContainerDark = Color(0xFF1E3A8A)
val WalletTealDark = Color(0xFF2DD4BF)
val WalletContainerDark = Color(0xFF134E4A)

@Immutable
data class LedgerColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val upi: Color,
    val upiContainer: Color,
    val wallet: Color,
    val walletContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
)

val LightLedgerColors = LedgerColors(
    income = IncomeEmeraldLight,
    incomeContainer = IncomeContainerLight,
    expense = ExpenseRoseLight,
    expenseContainer = ExpenseContainerLight,
    pending = PendingAmberLight,
    pendingContainer = PendingContainerLight,
    upi = UpiBlueLight,
    upiContainer = UpiContainerLight,
    wallet = WalletTealLight,
    walletContainer = WalletContainerLight,
    heroStart = DeepTeal,
    heroEnd = DeepTealDark,
    heroAccent = WarmGold,
)

val DarkLedgerColors = LedgerColors(
    income = IncomeEmeraldDark,
    incomeContainer = IncomeContainerDark,
    expense = ExpenseRoseDark,
    expenseContainer = ExpenseContainerDark,
    pending = PendingAmberDark,
    pendingContainer = PendingContainerDark,
    upi = UpiBlueDark,
    upiContainer = UpiContainerDark,
    wallet = WalletTealDark,
    walletContainer = WalletContainerDark,
    heroStart = Color(0xFF103637),
    heroEnd = Color(0xFF081F20),
    heroAccent = WarmGold,
)

val LocalLedgerColors = staticCompositionLocalOf { LightLedgerColors }
