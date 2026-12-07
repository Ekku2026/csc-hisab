package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CscServicePresets
import com.example.data.CurrencyFormatter
import com.example.data.DailySummary
import com.example.data.DateUtils
import com.example.data.EntryType
import com.example.data.HisabEntry
import com.example.data.PaymentMode
import com.example.ui.theme.LedgerNumberRowStyle
import com.example.ui.theme.LocalLedgerColors
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryEditorSheet(
    dateKey: String,
    initialType: EntryType,
    existingEntry: HisabEntry?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        dateKey: String,
        entryType: EntryType,
        serviceCategory: String,
        amount: Double,
        portalCost: Double,
        receivedAmount: Double,
        paymentMode: PaymentMode,
        customerName: String?,
        customerPhone: String?,
        referenceNo: String?,
        notes: String?,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ledgerColors = LocalLedgerColors.current

    var entryType by remember { mutableStateOf(existingEntry?.type ?: initialType) }
    val presets = remember(entryType) { CscServicePresets.categoriesFor(entryType) }

    var serviceCategory by remember {
        mutableStateOf(
            existingEntry?.serviceCategory?.takeIf { it.isNotBlank() }
                ?: CscServicePresets.categoriesFor(existingEntry?.type ?: initialType).first()
        )
    }
    var amountText by remember {
        mutableStateOf(existingEntry?.amount?.let { formatEditableNumber(it) } ?: "")
    }
    var portalCostText by remember {
        mutableStateOf(
            existingEntry?.portalCost?.takeIf { it > 0.0 }?.let { formatEditableNumber(it) } ?: ""
        )
    }
    var paymentMode by remember { mutableStateOf(existingEntry?.mode ?: PaymentMode.CASH) }
    var receivedText by remember {
        mutableStateOf(
            existingEntry?.receivedAmount?.let { formatEditableNumber(it) } ?: ""
        )
    }
    var customReceivedEdited by remember {
        mutableStateOf(existingEntry != null && existingEntry.pendingAmount > 0.0)
    }
    var customerName by remember { mutableStateOf(existingEntry?.customerName ?: "") }
    var customerPhone by remember { mutableStateOf(existingEntry?.customerPhone ?: "") }
    var referenceNo by remember { mutableStateOf(existingEntry?.referenceNo ?: "") }
    var notes by remember { mutableStateOf(existingEntry?.notes ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val parsedPortalCost = if (entryType == EntryType.SERVICE_INCOME) (portalCostText.toDoubleOrNull() ?: 0.0) else 0.0
    val effectiveReceived = when {
        entryType != EntryType.SERVICE_INCOME -> parsedAmount
        customReceivedEdited -> (receivedText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, parsedAmount)
        paymentMode == PaymentMode.UDHAAR -> 0.0
        else -> parsedAmount
    }
    val liveProfit = parsedAmount - parsedPortalCost
    val liveBaki = if (entryType == EntryType.SERVICE_INCOME) max(0.0, parsedAmount - effectiveReceived) else 0.0

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Entry Delete Karein?") },
            text = { Text("Yeh hisab entry hamesha ke liye delete ho jayegi.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (existingEntry == null) stringResource(R.string.add_entry) else stringResource(R.string.edit_entry),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = DateUtils.formatDisplayDate(existingEntry?.dateKey ?: dateKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (existingEntry != null && onDelete != null) {
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("delete_entry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.cd_delete_entry),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_dialog),
                        )
                    }
                }
            }

            // Entry Type Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EntryType.entries.forEach { type ->
                    FilterChip(
                        selected = entryType == type,
                        onClick = {
                            entryType = type
                            val nextPresets = CscServicePresets.categoriesFor(type)
                            if (serviceCategory !in nextPresets) {
                                serviceCategory = nextPresets.first()
                            }
                            if (type != EntryType.SERVICE_INCOME && paymentMode == PaymentMode.UDHAAR) {
                                paymentMode = PaymentMode.CASH
                            }
                            validationError = null
                        },
                        label = { Text(type.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.testTag("entry_type_${type.name.lowercase()}"),
                    )
                }
            }

            // Category Quick Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Service / Category Chunein",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = serviceCategory == preset,
                            onClick = {
                                serviceCategory = preset
                                validationError = null
                            },
                            label = { Text(preset, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
                OutlinedTextField(
                    value = serviceCategory,
                    onValueChange = {
                        if (it.length <= 50) {
                            serviceCategory = it
                            validationError = null
                        }
                    },
                    label = { Text("Category Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_category_input"),
                )
            }

            // Amount & Portal Cost Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        if (isValidDecimalInput(input)) {
                            amountText = input
                            validationError = null
                        }
                    },
                    label = {
                        Text(
                            when (entryType) {
                                EntryType.SERVICE_INCOME -> "Customer Bill (₹)"
                                EntryType.EXPENSE -> "Kharch Amount (₹)"
                                EntryType.WALLET_TOPUP -> "Top-up Amount (₹)"
                                EntryType.UDHAAR_RECOVERY -> "Jama Amount (₹)"
                            }
                        )
                    },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_amount_input"),
                )

                if (entryType == EntryType.SERVICE_INCOME) {
                    OutlinedTextField(
                        value = portalCostText,
                        onValueChange = { input ->
                            if (isValidDecimalInput(input)) {
                                portalCostText = input
                                validationError = null
                            }
                        },
                        label = { Text("CSC Portal Fee (₹)") },
                        prefix = { Text("₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("entry_portal_cost_input"),
                    )
                }
            }

            // Live Profit & Baki Preview Pill (for Service Income)
            if (entryType == EntryType.SERVICE_INCOME && parsedAmount > 0.0) {
                Surface(
                    color = ledgerColors.incomeContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Net Kamai: ${CurrencyFormatter.formatInr(liveProfit)}",
                            style = LedgerNumberRowStyle,
                            color = ledgerColors.income,
                        )
                        if (liveBaki > 0.0) {
                            Text(
                                text = "Baki: ${CurrencyFormatter.formatInr(liveBaki)}",
                                style = LedgerNumberRowStyle,
                                color = ledgerColors.pending,
                            )
                        } else {
                            Text(
                                text = "Full Paid",
                                style = MaterialTheme.typography.labelMedium,
                                color = ledgerColors.income,
                            )
                        }
                    }
                }
            }

            // Payment Mode Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Payment Mode",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val allowedModes = if (entryType == EntryType.SERVICE_INCOME) {
                    PaymentMode.entries
                } else {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allowedModes.forEach { mode ->
                        FilterChip(
                            selected = paymentMode == mode,
                            onClick = {
                                paymentMode = mode
                                if (mode == PaymentMode.UDHAAR) {
                                    customReceivedEdited = true
                                    receivedText = "0"
                                } else if (!customReceivedEdited) {
                                    receivedText = amountText
                                }
                            },
                            label = { Text(mode.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("payment_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            // Partial / Received Amount input for Service Income
            if (entryType == EntryType.SERVICE_INCOME) {
                OutlinedTextField(
                    value = if (customReceivedEdited) receivedText else amountText,
                    onValueChange = { input ->
                        if (isValidDecimalInput(input)) {
                            customReceivedEdited = true
                            receivedText = input
                            validationError = null
                        }
                    },
                    label = { Text("Abhi Kitna Mila (Received ₹)") },
                    supportingText = {
                        Text("Kam daalne par baki amount automatically Udhaar tab mein chala jayega.")
                    },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("entry_received_input"),
                )
            }

            HorizontalDivider()

            // Customer & Receipt Optional Info
            Text(
                text = "Customer & Receipt Details (Optional)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { if (it.length <= 80) customerName = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_customer_name_input"),
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { if (it.length <= 20) customerPhone = it },
                    label = { Text("Mobile No.") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("entry_customer_phone_input"),
                )
            }

            OutlinedTextField(
                value = referenceNo,
                onValueChange = { if (it.length <= 60) referenceNo = it },
                label = { Text("Application / Receipt No. (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_reference_input"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 300) notes = it },
                label = { Text("Notes / Remark (Optional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_notes_input"),
            )

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (serviceCategory.isBlank()) {
                        validationError = "Kripya category chunein ya likhein"
                        return@Button
                    }
                    if (amt == null || amt <= 0.0 || amt > 10_000_000.0) {
                        validationError = "Kripya sahi amount (₹1 se ₹1,00,00,000) dalein"
                        return@Button
                    }
                    val portalFee = if (entryType == EntryType.SERVICE_INCOME) {
                        portalCostText.toDoubleOrNull() ?: 0.0
                    } else {
                        0.0
                    }
                    if (portalFee < 0.0 || portalFee > 10_000_000.0) {
                        validationError = "Portal fee valid nahi hai"
                        return@Button
                    }
                    val received = if (entryType == EntryType.SERVICE_INCOME) {
                        if (customReceivedEdited) {
                            receivedText.toDoubleOrNull() ?: 0.0
                        } else if (paymentMode == PaymentMode.UDHAAR) {
                            0.0
                        } else {
                            amt
                        }
                    } else {
                        amt
                    }
                    if (received < 0.0 || received > amt) {
                        validationError = "Received amount total bill se zyada nahi ho sakta"
                        return@Button
                    }

                    onSave(
                        existingEntry?.dateKey ?: dateKey,
                        entryType,
                        serviceCategory,
                        amt,
                        portalFee,
                        received,
                        paymentMode,
                        customerName,
                        customerPhone,
                        referenceNo,
                        notes,
                    )
                },
                enabled = !isSaving,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_entry_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = if (existingEntry == null) {
                            stringResource(R.string.action_save)
                        } else {
                            stringResource(R.string.action_update)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun OpeningClosingTallyDialog(
    summary: DailySummary,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (openingCash: Double, openingWallet: Double, closed: Boolean, note: String?) -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current
    var openingCashText by remember {
        mutableStateOf(if (summary.openingCash > 0) formatEditableNumber(summary.openingCash) else "")
    }
    var openingWalletText by remember {
        mutableStateOf(if (summary.openingWallet > 0) formatEditableNumber(summary.openingWallet) else "")
    }
    var closed by remember { mutableStateOf(summary.closed) }
    var closingNote by remember { mutableStateOf(summary.closingNote ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val openCash = openingCashText.toDoubleOrNull() ?: 0.0
    val openWallet = openingWalletText.toDoubleOrNull() ?: 0.0
    val estCloseCash = openCash + summary.cashIn - summary.cashOut
    val estCloseWallet = openWallet + summary.walletTopups - summary.portalDeductions

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Opening & Closing Tally")
                Text(
                    text = DateUtils.formatDisplayDate(summary.dateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = openingCashText,
                    onValueChange = { if (isValidDecimalInput(it)) openingCashText = it },
                    label = { Text("Subah Opening Cash (Galla ₹)") },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("opening_cash_input"),
                )

                OutlinedTextField(
                    value = openingWalletText,
                    onValueChange = { if (isValidDecimalInput(it)) openingWalletText = it },
                    label = { Text("Subah Opening CSC Wallet (₹)") },
                    prefix = { Text("₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("opening_wallet_input"),
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TallySummaryLine("Cash In (+)", CurrencyFormatter.formatInr(summary.cashIn), ledgerColors.income)
                        TallySummaryLine("Cash Out (-)", CurrencyFormatter.formatInr(summary.cashOut), ledgerColors.expense)
                        TallySummaryLine("Est. Closing Cash", CurrencyFormatter.formatInr(estCloseCash), MaterialTheme.colorScheme.onSurface, bold = true)
                        HorizontalDivider()
                        TallySummaryLine("Wallet Top-ups (+)", CurrencyFormatter.formatInr(summary.walletTopups), ledgerColors.wallet)
                        TallySummaryLine("Portal Fees (-)", CurrencyFormatter.formatInr(summary.portalDeductions), ledgerColors.pending)
                        TallySummaryLine("Est. Closing Wallet", CurrencyFormatter.formatInr(estCloseWallet), MaterialTheme.colorScheme.onSurface, bold = true)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aaj ka Hisab Closed / Verified",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = "Raat ko galla milane ke baad ON karein",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = closed,
                        onCheckedChange = { closed = it },
                        modifier = Modifier.testTag("day_closed_switch"),
                    )
                }

                OutlinedTextField(
                    value = closingNote,
                    onValueChange = { if (it.length <= 300) closingNote = it },
                    label = { Text("Closing Note (Optional)") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val oc = openingCashText.ifBlank { "0" }.toDoubleOrNull()
                    val ow = openingWalletText.ifBlank { "0" }.toDoubleOrNull()
                    if (oc == null || oc < 0.0 || ow == null || ow < 0.0) {
                        errorMsg = "Kripya valid opening balance dalein"
                        return@Button
                    }
                    onSave(oc, ow, closed, closingNote)
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_tally_button"),
            ) {
                Text("Save Tally")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun TallySummaryLine(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = LedgerNumberRowStyle,
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@Composable
fun SettleBakiDialog(
    entry: HisabEntry,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (paymentMode: PaymentMode, note: String?) -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current
    var mode by remember { mutableStateOf(PaymentMode.CASH) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Baki / Udhaar Jama Karein") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = ledgerColors.pendingContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = entry.customerName?.takeIf { it.isNotBlank() } ?: entry.serviceCategory,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Pending Baki: ${CurrencyFormatter.formatInr(entry.pendingAmount)}",
                            style = LedgerNumberRowStyle,
                            color = ledgerColors.pending,
                        )
                    }
                }

                Text(
                    text = "Payment kis mode mein mila?",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(PaymentMode.CASH, PaymentMode.UPI, PaymentMode.BANK).forEach { opt ->
                        FilterChip(
                            selected = mode == opt,
                            onClick = { mode = opt },
                            label = { Text(opt.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 120) note = it },
                    label = { Text("Remark (Optional)") },
                    placeholder = { Text("e.g., Paid via PhonePe") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(mode, note) },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ledgerColors.income,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("confirm_settle_baki_button"),
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Mark Paid")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private fun isValidDecimalInput(input: String): Boolean {
    if (input.isEmpty()) return true
    if (input.length > 12) return false
    return input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))
}

private fun formatEditableNumber(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
