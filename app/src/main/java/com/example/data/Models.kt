package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong

enum class EntryType(val label: String, val shortLabel: String) {
    SERVICE_INCOME("Service Income (Jama)", "Service"),
    EXPENSE("Shop Kharch (Expense)", "Kharch"),
    WALLET_TOPUP("CSC Wallet Top-up", "Wallet"),
    UDHAAR_RECOVERY("Baki / Udhaar Jama", "Recovery");

    companion object {
        fun fromRaw(raw: String?): EntryType =
            entries.firstOrNull { it.name == raw } ?: SERVICE_INCOME
    }
}

enum class PaymentMode(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK("Bank"),
    UDHAAR("Baki");

    companion object {
        fun fromRaw(raw: String?): PaymentMode =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

object CscServicePresets {
    val serviceCategories: List<String> = listOf(
        "PAN Card",
        "Aadhaar Print",
        "Caste / Income Cert",
        "Ayushman Card",
        "PM-KISAN",
        "Electricity Bill",
        "AEPS / Banking",
        "Print / Photocopy",
        "Online Form",
        "Ration Card",
        "Ticket / Passport",
        "Other Service",
    )

    val expenseCategories: List<String> = listOf(
        "Paper & Toner",
        "Electricity / Net",
        "Shop Rent",
        "Tea & Staff",
        "Printer Repair",
        "Other Expense",
    )

    val walletCategories: List<String> = listOf(
        "Digital Seva Wallet",
        "AEPS / Bank Portal",
        "Bill Pay Wallet",
    )

    val recoveryCategories: List<String> = listOf(
        "Old Baki Received",
        "Monthly Khata Jama",
    )

    fun categoriesFor(type: EntryType): List<String> = when (type) {
        EntryType.SERVICE_INCOME -> serviceCategories
        EntryType.EXPENSE -> expenseCategories
        EntryType.WALLET_TOPUP -> walletCategories
        EntryType.UDHAAR_RECOVERY -> recoveryCategories
    }
}

@Keep
@IgnoreExtraProperties
data class CenterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val centerName: String = "",
    val operatorName: String = "",
    val cscId: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class HisabEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val entryType: String = EntryType.SERVICE_INCOME.name,
    val serviceCategory: String = "",
    val amount: Double = 0.0,
    val portalCost: Double = 0.0,
    val receivedAmount: Double = 0.0,
    val paymentMode: String = PaymentMode.CASH.name,
    val settled: Boolean = true,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val referenceNo: String? = null,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val type: EntryType get() = EntryType.fromRaw(entryType)
    val mode: PaymentMode get() = PaymentMode.fromRaw(paymentMode)

    val pendingAmount: Double
        get() = if (type == EntryType.SERVICE_INCOME && !settled) {
            max(0.0, amount - receivedAmount)
        } else {
            0.0
        }

    val serviceNetProfit: Double
        get() = when (type) {
            EntryType.SERVICE_INCOME -> amount - portalCost
            EntryType.EXPENSE -> -amount
            EntryType.WALLET_TOPUP -> 0.0
            EntryType.UDHAAR_RECOVERY -> 0.0
        }
}

@Keep
@IgnoreExtraProperties
data class DailyClosing(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val openingCash: Double = 0.0,
    val openingWallet: Double = 0.0,
    val closed: Boolean = false,
    val closingNote: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class DailySummary(
    val dateKey: String,
    val serviceCount: Int,
    val grossBilled: Double,
    val totalReceived: Double,
    val portalDeductions: Double,
    val totalExpenses: Double,
    val walletTopups: Double,
    val udhaarRecovered: Double,
    val newPendingBaki: Double,
    val netProfit: Double,
    val cashIn: Double,
    val cashOut: Double,
    val upiAndBankIn: Double,
    val upiAndBankOut: Double,
    val openingCash: Double,
    val openingWallet: Double,
    val estimatedClosingCash: Double,
    val estimatedClosingWallet: Double,
    val closed: Boolean,
    val closingNote: String?,
)

data class CategoryBreakdown(
    val category: String,
    val count: Int,
    val grossAmount: Double,
    val netProfit: Double,
)

data class DayTrendPoint(
    val dateKey: String,
    val shortLabel: String,
    val grossBilled: Double,
    val netProfit: Double,
    val expenses: Double,
)

object HisabCalculator {
    fun computeDailySummary(
        dateKey: String,
        dayEntries: List<HisabEntry>,
        closing: DailyClosing?,
    ): DailySummary {
        var serviceCount = 0
        var grossBilled = 0.0
        var totalReceived = 0.0
        var portalDeductions = 0.0
        var totalExpenses = 0.0
        var walletTopups = 0.0
        var udhaarRecovered = 0.0
        var newPendingBaki = 0.0
        var cashIn = 0.0
        var cashOut = 0.0
        var upiAndBankIn = 0.0
        var upiAndBankOut = 0.0

        for (entry in dayEntries) {
            when (entry.type) {
                EntryType.SERVICE_INCOME -> {
                    serviceCount += 1
                    grossBilled += entry.amount
                    totalReceived += entry.receivedAmount
                    portalDeductions += entry.portalCost
                    newPendingBaki += entry.pendingAmount
                    when (entry.mode) {
                        PaymentMode.CASH -> cashIn += entry.receivedAmount
                        PaymentMode.UPI, PaymentMode.BANK -> upiAndBankIn += entry.receivedAmount
                        PaymentMode.UDHAAR -> {
                            // Partial cash paid on an udhaar entry still increases cashIn
                            if (entry.receivedAmount > 0.0) {
                                cashIn += entry.receivedAmount
                            }
                        }
                    }
                }
                EntryType.EXPENSE -> {
                    totalExpenses += entry.amount
                    when (entry.mode) {
                        PaymentMode.CASH -> cashOut += entry.amount
                        PaymentMode.UPI, PaymentMode.BANK -> upiAndBankOut += entry.amount
                        PaymentMode.UDHAAR -> Unit
                    }
                }
                EntryType.WALLET_TOPUP -> {
                    walletTopups += entry.amount
                    when (entry.mode) {
                        PaymentMode.CASH -> cashOut += entry.amount
                        PaymentMode.UPI, PaymentMode.BANK -> upiAndBankOut += entry.amount
                        PaymentMode.UDHAAR -> Unit
                    }
                }
                EntryType.UDHAAR_RECOVERY -> {
                    udhaarRecovered += entry.amount
                    totalReceived += entry.amount
                    when (entry.mode) {
                        PaymentMode.CASH -> cashIn += entry.amount
                        PaymentMode.UPI, PaymentMode.BANK -> upiAndBankIn += entry.amount
                        PaymentMode.UDHAAR -> Unit
                    }
                }
            }
        }

        val openingCash = closing?.openingCash ?: 0.0
        val openingWallet = closing?.openingWallet ?: 0.0
        val netProfit = (grossBilled - portalDeductions) - totalExpenses
        val estimatedClosingCash = openingCash + cashIn - cashOut
        val estimatedClosingWallet = openingWallet + walletTopups - portalDeductions

        return DailySummary(
            dateKey = dateKey,
            serviceCount = serviceCount,
            grossBilled = grossBilled,
            totalReceived = totalReceived,
            portalDeductions = portalDeductions,
            totalExpenses = totalExpenses,
            walletTopups = walletTopups,
            udhaarRecovered = udhaarRecovered,
            newPendingBaki = newPendingBaki,
            netProfit = netProfit,
            cashIn = cashIn,
            cashOut = cashOut,
            upiAndBankIn = upiAndBankIn,
            upiAndBankOut = upiAndBankOut,
            openingCash = openingCash,
            openingWallet = openingWallet,
            estimatedClosingCash = estimatedClosingCash,
            estimatedClosingWallet = estimatedClosingWallet,
            closed = closing?.closed ?: false,
            closingNote = closing?.closingNote,
        )
    }

    fun computeServiceBreakdown(entries: List<HisabEntry>): List<CategoryBreakdown> {
        return entries
            .filter { it.type == EntryType.SERVICE_INCOME }
            .groupBy { it.serviceCategory.ifBlank { "Other Service" } }
            .map { (cat, list) ->
                CategoryBreakdown(
                    category = cat,
                    count = list.size,
                    grossAmount = list.sumOf { it.amount },
                    netProfit = list.sumOf { it.amount - it.portalCost },
                )
            }
            .sortedByDescending { it.grossAmount }
    }

    fun computeLast7DaysTrend(
        anchorDateKey: String,
        allEntries: List<HisabEntry>,
    ): List<DayTrendPoint> {
        val grouped = allEntries.groupBy { it.dateKey }
        return (-6..0).map { offset ->
            val key = DateUtils.shiftDateKey(anchorDateKey, offset)
            val list = grouped[key].orEmpty()
            val summary = computeDailySummary(key, list, null)
            DayTrendPoint(
                dateKey = key,
                shortLabel = DateUtils.formatShortWeekday(key),
                grossBilled = summary.grossBilled,
                netProfit = summary.netProfit,
                expenses = summary.totalExpenses,
            )
        }
    }

    fun buildShareableDailyReport(
        centerName: String,
        summary: DailySummary,
        dayEntries: List<HisabEntry>,
    ): String {
        val header = centerName.ifBlank { "CSC Center" }
        val dateText = DateUtils.formatDisplayDate(summary.dateKey)
        val status = if (summary.closed) "Closed" else "Open"
        return buildString {
            appendLine("$header — Daily Hisab ($dateText)")
            appendLine("Status: $status | Services: ${summary.serviceCount}")
            appendLine("------------------------------")
            appendLine("Gross Collection: ${CurrencyFormatter.formatInr(summary.grossBilled)}")
            appendLine("Portal/Wallet Fee: ${CurrencyFormatter.formatInr(summary.portalDeductions)}")
            appendLine("Shop Kharch: ${CurrencyFormatter.formatInr(summary.totalExpenses)}")
            appendLine("Net Kamai (Profit): ${CurrencyFormatter.formatInr(summary.netProfit)}")
            appendLine("------------------------------")
            appendLine("Cash In: ${CurrencyFormatter.formatInr(summary.cashIn)} | Cash Out: ${CurrencyFormatter.formatInr(summary.cashOut)}")
            appendLine("UPI/Bank In: ${CurrencyFormatter.formatInr(summary.upiAndBankIn)}")
            appendLine("Aaj Baki (Pending): ${CurrencyFormatter.formatInr(summary.newPendingBaki)}")
            appendLine("Est. Closing Cash: ${CurrencyFormatter.formatInr(summary.estimatedClosingCash)}")
            appendLine("Est. Closing Wallet: ${CurrencyFormatter.formatInr(summary.estimatedClosingWallet)}")
            if (dayEntries.isNotEmpty()) {
                appendLine("------------------------------")
                appendLine("Entries (${dayEntries.size}):")
                dayEntries.take(15).forEachIndexed { idx, e ->
                    val who = e.customerName?.takeIf { it.isNotBlank() }?.let { " - $it" }.orEmpty()
                    appendLine("${idx + 1}. ${e.serviceCategory}$who: ${CurrencyFormatter.formatInr(e.amount)} (${e.mode.label})")
                }
            }
        }
    }
}

object CurrencyFormatter {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(amount: Double, showSign: Boolean = false): String {
        val isNegative = amount < -0.005
        val absValue = kotlin.math.abs(amount)
        val isWhole = kotlin.math.abs(absValue - absValue.roundToLong().toDouble()) < 0.005
        val nf = NumberFormat.getNumberInstance(indianLocale).apply {
            minimumFractionDigits = if (isWhole) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(absValue)
        val prefix = when {
            isNegative -> "-₹"
            showSign && absValue > 0.005 -> "+₹"
            else -> "₹"
        }
        return "$prefix$formatted"
    }
}

object DateUtils {
    private const val KEY_PATTERN = "yyyy-MM-dd"

    private fun keyFormat(): SimpleDateFormat =
        SimpleDateFormat(KEY_PATTERN, Locale.US).apply { isLenient = false }

    fun todayDateKey(): String = keyFormat().format(Date())

    fun dateKeyFromMillis(millis: Long): String = keyFormat().format(Date(millis))

    fun millisFromDateKey(dateKey: String): Long {
        return try {
            keyFormat().parse(dateKey)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millisFromDateKey(dateKey)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return keyFormat().format(cal.time)
    }

    fun formatDisplayDate(dateKey: String): String {
        val today = todayDateKey()
        val yesterday = shiftDateKey(today, -1)
        return try {
            val date = keyFormat().parse(dateKey) ?: return dateKey
            val formatted = SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
            when (dateKey) {
                today -> "Today, $formatted"
                yesterday -> "Yesterday, $formatted"
                else -> SimpleDateFormat("EEE, dd MMM", Locale.US).format(date)
            }
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatShortWeekday(dateKey: String): String {
        return try {
            val date = keyFormat().parse(dateKey) ?: return dateKey.takeLast(2)
            SimpleDateFormat("EEE", Locale.US).format(date)
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun formatTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        return SimpleDateFormat("hh:mm a", Locale.US).format(date)
    }

    fun isValidDateKey(key: String): Boolean {
        return key.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))
    }
}
