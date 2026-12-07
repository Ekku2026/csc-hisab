package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CurrencyFormatter
import com.example.data.DailySummary
import com.example.data.DateUtils
import com.example.data.EntryType
import com.example.data.HisabEntry
import com.example.data.PaymentMode
import com.example.ui.theme.LedgerNumberHeroStyle
import com.example.ui.theme.LedgerNumberMediumStyle
import com.example.ui.theme.LedgerNumberRowStyle
import com.example.ui.theme.LocalLedgerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyHisabTab(
    data: HisabDashboardData,
    onShiftDate: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onGoToday: () -> Unit,
    onFilterChange: (EntryFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onQuickAdd: (EntryType) -> Unit,
    onEditEntry: (HisabEntry) -> Unit,
    onSettleEntry: (HisabEntry) -> Unit,
    onOpenClosingTally: () -> Unit,
    onShareReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val initialMillis = remember(data.selectedDateKey) {
            DateUtils.millisFromDateKey(data.selectedDateKey)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(DateUtils.dateKeyFromMillis(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "date_ribbon") {
                DateNavigationBar(
                    dateKey = data.selectedDateKey,
                    onPrev = { onShiftDate(-1) },
                    onNext = { onShiftDate(1) },
                    onPickDate = { showDatePicker = true },
                    onGoToday = onGoToday,
                    onShareReport = onShareReport,
                )
            }

            item(key = "hero_summary") {
                DailyHeroSummaryCard(
                    summary = data.daySummary,
                    centerName = data.profile?.centerName,
                    onOpenTally = onOpenClosingTally,
                )
            }

            item(key = "cashbox_strip") {
                CashboxQuickStrip(
                    summary = data.daySummary,
                    onOpenTally = onOpenClosingTally,
                )
            }

            item(key = "quick_actions") {
                QuickEntryActionRow(onQuickAdd = onQuickAdd)
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = data.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingIcon = {
                            if (data.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_entries_input"),
                    )

                    FilterChipsBar(
                        activeFilter = data.activeFilter,
                        totalCount = data.dayEntries.size,
                        onFilterChange = onFilterChange,
                    )
                }
            }

            if (data.filteredDayEntries.isEmpty()) {
                item(key = "empty_day") {
                    EmptyDayCard(
                        hasSearchOrFilter = data.searchQuery.isNotBlank() || data.activeFilter != EntryFilter.ALL,
                        onClearFilters = {
                            onSearchChange("")
                            onFilterChange(EntryFilter.ALL)
                        },
                        onAddService = { onQuickAdd(EntryType.SERVICE_INCOME) },
                    )
                }
            } else {
                item(key = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Entries (${data.filteredDayEntries.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Tap to edit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                items(
                    items = data.filteredDayEntries,
                    key = { it.id.ifBlank { "${it.dateKey}_${it.serviceCategory}_${it.amount}_${it.hashCode()}" } },
                ) { entry ->
                    HisabEntryRowCard(
                        entry = entry,
                        onClick = { onEditEntry(entry) },
                        onSettleClick = { onSettleEntry(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DateNavigationBar(
    dateKey: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
    onGoToday: () -> Unit,
    onShareReport: () -> Unit,
) {
    val isToday = dateKey == DateUtils.todayDateKey()
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrev,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("prev_day_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_day),
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onPickDate)
                    .padding(vertical = 8.dp, horizontal = 8.dp)
                    .testTag("date_picker_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarToday,
                    contentDescription = stringResource(R.string.cd_select_date),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = DateUtils.formatDisplayDate(dateKey),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!isToday) {
                TextButton(
                    onClick = onGoToday,
                    modifier = Modifier.testTag("jump_today_button"),
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("next_day_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_day),
                )
            }

            IconButton(
                onClick = onShareReport,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("share_daily_report_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.cd_share_report),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun DailyHeroSummaryCard(
    summary: DailySummary,
    centerName: String?,
    onOpenTally: () -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_hero_summary_card"),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(ledgerColors.heroStart, ledgerColors.heroEnd)
                    )
                )
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = centerName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.app_name),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.net_profit_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = ledgerColors.heroAccent,
                        )
                    }

                    Surface(
                        color = if (summary.closed) {
                            ledgerColors.heroAccent.copy(alpha = 0.22f)
                        } else {
                            Color.White.copy(alpha = 0.14f)
                        },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenTally)
                            .testTag("day_tally_status_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (summary.closed) Icons.Filled.CheckCircle else Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = if (summary.closed) ledgerColors.heroAccent else Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (summary.closed) {
                                    stringResource(R.string.day_closed_badge)
                                } else {
                                    stringResource(R.string.day_open_badge)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = CurrencyFormatter.formatInr(summary.netProfit, showSign = summary.netProfit > 0),
                        style = LedgerNumberHeroStyle,
                        color = Color.White,
                    )
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(
                            text = "${summary.serviceCount} Services",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    HeroMetricColumn(
                        label = stringResource(R.string.gross_collection_label),
                        value = CurrencyFormatter.formatInr(summary.grossBilled),
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricColumn(
                        label = stringResource(R.string.portal_cost_label),
                        value = CurrencyFormatter.formatInr(summary.portalDeductions),
                        valueColor = ledgerColors.heroAccent,
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricColumn(
                        label = stringResource(R.string.expenses_label),
                        value = CurrencyFormatter.formatInr(summary.totalExpenses),
                        valueColor = Color(0xFFFDA4AF),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LedgerNumberRowStyle,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CashboxQuickStrip(
    summary: DailySummary,
    onOpenTally: () -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TallyMiniCard(
            icon = Icons.Filled.Payments,
            iconTint = ledgerColors.income,
            iconBg = ledgerColors.incomeContainer,
            label = stringResource(R.string.cash_in_hand_label),
            value = CurrencyFormatter.formatInr(summary.estimatedClosingCash),
            subLabel = "Open ${CurrencyFormatter.formatInr(summary.openingCash)}",
            onClick = onOpenTally,
            modifier = Modifier
                .weight(1f)
                .testTag("cash_galla_card"),
        )
        TallyMiniCard(
            icon = Icons.Filled.QrCode2,
            iconTint = ledgerColors.upi,
            iconBg = ledgerColors.upiContainer,
            label = stringResource(R.string.upi_bank_label),
            value = CurrencyFormatter.formatInr(summary.upiAndBankIn),
            subLabel = if (summary.newPendingBaki > 0) "Baki ${CurrencyFormatter.formatInr(summary.newPendingBaki)}" else "Online In",
            onClick = onOpenTally,
            modifier = Modifier
                .weight(1f)
                .testTag("upi_bank_card"),
        )
        TallyMiniCard(
            icon = Icons.Filled.AccountBalanceWallet,
            iconTint = ledgerColors.wallet,
            iconBg = ledgerColors.walletContainer,
            label = stringResource(R.string.wallet_est_label),
            value = CurrencyFormatter.formatInr(summary.estimatedClosingWallet),
            subLabel = "Open ${CurrencyFormatter.formatInr(summary.openingWallet)}",
            onClick = onOpenTally,
            modifier = Modifier
                .weight(1f)
                .testTag("csc_wallet_card"),
        )
    }
}

@Composable
private fun TallyMiniCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    label: String,
    value: String,
    subLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = LedgerNumberRowStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickEntryActionRow(
    onQuickAdd: (EntryType) -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickActionButton(
            icon = Icons.Filled.Add,
            label = "+ Service",
            containerColor = ledgerColors.incomeContainer,
            contentColor = ledgerColors.income,
            onClick = { onQuickAdd(EntryType.SERVICE_INCOME) },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_service_button"),
        )
        QuickActionButton(
            icon = Icons.Filled.RemoveCircleOutline,
            label = "- Kharch",
            containerColor = ledgerColors.expenseContainer,
            contentColor = ledgerColors.expense,
            onClick = { onQuickAdd(EntryType.EXPENSE) },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_expense_button"),
        )
        QuickActionButton(
            icon = Icons.Filled.AccountBalanceWallet,
            label = "Wallet +",
            containerColor = ledgerColors.walletContainer,
            contentColor = ledgerColors.wallet,
            onClick = { onQuickAdd(EntryType.WALLET_TOPUP) },
            modifier = Modifier
                .weight(1f)
                .testTag("quick_add_wallet_button"),
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.small,
        modifier = modifier
            .height(48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FilterChipsBar(
    activeFilter: EntryFilter,
    totalCount: Int,
    onFilterChange: (EntryFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val options = listOf(
            EntryFilter.ALL to "${stringResource(R.string.filter_all)} ($totalCount)",
            EntryFilter.SERVICE_INCOME to stringResource(R.string.filter_income),
            EntryFilter.EXPENSE to stringResource(R.string.filter_expense),
            EntryFilter.WALLET_TOPUP to stringResource(R.string.filter_wallet),
            EntryFilter.BAKI_ONLY to stringResource(R.string.filter_udhaar),
        )
        options.forEach { (filter, label) ->
            FilterChip(
                selected = activeFilter == filter,
                onClick = { onFilterChange(filter) },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun HisabEntryRowCard(
    entry: HisabEntry,
    onClick: () -> Unit,
    onSettleClick: () -> Unit,
) {
    val ledgerColors = LocalLedgerColors.current

    val accentColor = when (entry.type) {
        EntryType.SERVICE_INCOME -> if (entry.pendingAmount > 0) ledgerColors.pending else ledgerColors.income
        EntryType.EXPENSE -> ledgerColors.expense
        EntryType.WALLET_TOPUP -> ledgerColors.wallet
        EntryType.UDHAAR_RECOVERY -> ledgerColors.upi
    }
    val badgeBg = when (entry.type) {
        EntryType.SERVICE_INCOME -> if (entry.pendingAmount > 0) ledgerColors.pendingContainer else ledgerColors.incomeContainer
        EntryType.EXPENSE -> ledgerColors.expenseContainer
        EntryType.WALLET_TOPUP -> ledgerColors.walletContainer
        EntryType.UDHAAR_RECOVERY -> ledgerColors.upiContainer
    }
    val icon = when (entry.type) {
        EntryType.SERVICE_INCOME -> Icons.Filled.ReceiptLong
        EntryType.EXPENSE -> Icons.Filled.RemoveCircleOutline
        EntryType.WALLET_TOPUP -> Icons.Filled.AccountBalanceWallet
        EntryType.UDHAAR_RECOVERY -> Icons.Filled.TrendingUp
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("entry_card_${entry.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = entry.serviceCategory.ifBlank { entry.type.shortLabel },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val metaParts = buildList {
                    entry.customerName?.takeIf { it.isNotBlank() }?.let { add(it) }
                    entry.referenceNo?.takeIf { it.isNotBlank() }?.let { add("#$it") }
                    add(DateUtils.formatTime(entry.createdAt))
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModePill(mode = entry.mode)
                    if (entry.type == EntryType.SERVICE_INCOME && entry.portalCost > 0.0) {
                        Text(
                            text = "Fee ${CurrencyFormatter.formatInr(entry.portalCost)} • Profit ${CurrencyFormatter.formatInr(entry.serviceNetProfit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (!entry.notes.isNullOrBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val signedAmount = when (entry.type) {
                    EntryType.EXPENSE -> "-${CurrencyFormatter.formatInr(entry.amount)}"
                    EntryType.SERVICE_INCOME, EntryType.UDHAAR_RECOVERY -> "+${CurrencyFormatter.formatInr(entry.amount)}"
                    EntryType.WALLET_TOPUP -> CurrencyFormatter.formatInr(entry.amount)
                }
                Text(
                    text = signedAmount,
                    style = LedgerNumberMediumStyle,
                    color = accentColor,
                )

                if (entry.pendingAmount > 0.0) {
                    Surface(
                        color = ledgerColors.pendingContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSettleClick)
                            .testTag("settle_inline_${entry.id}"),
                    ) {
                        Text(
                            text = "Baki ${CurrencyFormatter.formatInr(entry.pendingAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ledgerColors.pending,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModePill(mode: PaymentMode) {
    val ledgerColors = LocalLedgerColors.current
    val (bg, fg) = when (mode) {
        PaymentMode.CASH -> ledgerColors.incomeContainer to ledgerColors.income
        PaymentMode.UPI -> ledgerColors.upiContainer to ledgerColors.upi
        PaymentMode.BANK -> ledgerColors.walletContainer to ledgerColors.wallet
        PaymentMode.UDHAAR -> ledgerColors.pendingContainer to ledgerColors.pending
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun EmptyDayCard(
    hasSearchOrFilter: Boolean,
    onClearFilters: () -> Unit,
    onAddService: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasSearchOrFilter) Icons.Filled.Tune else Icons.Filled.CurrencyRupee,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = if (hasSearchOrFilter) "Koi matching entry nahi mili" else stringResource(R.string.empty_day_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (hasSearchOrFilter) {
                    "Filter ya search clear karke saari entries dekhein."
                } else {
                    stringResource(R.string.empty_day_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = if (hasSearchOrFilter) onClearFilters else onAddService,
            ) {
                Text(
                    text = if (hasSearchOrFilter) "Reset Filters" else "+ Pehli Entry Jodein",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
