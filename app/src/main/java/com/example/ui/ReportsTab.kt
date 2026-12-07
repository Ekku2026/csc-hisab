package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CategoryBreakdown
import com.example.data.CurrencyFormatter
import com.example.data.DayTrendPoint
import com.example.ui.theme.LedgerNumberHeroStyle
import com.example.ui.theme.LedgerNumberRowStyle
import com.example.ui.theme.LocalLedgerColors
import kotlin.math.max

@Composable
fun ReportsTab(
    data: HisabDashboardData,
    modifier: Modifier = Modifier,
) {
    val ledgerColors = LocalLedgerColors.current
    val maxCategoryGross = data.last30DaysBreakdown.maxOfOrNull { it.grossAmount }?.coerceAtLeast(1.0) ?: 1.0

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "monthly_card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("monthly_report_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(ledgerColors.heroStart, ledgerColors.heroEnd)
                                )
                            )
                            .padding(18.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Month Hisab (${data.selectedDateKey.take(7)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ledgerColors.heroAccent,
                            )
                            Text(
                                text = CurrencyFormatter.formatInr(data.monthNetProfit, showSign = data.monthNetProfit > 0),
                                style = LedgerNumberHeroStyle,
                                color = Color.White,
                            )
                            Text(
                                text = "Net Monthly Kamai (Profit)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                            )

                            HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                MonthStatCol(
                                    label = "Gross Billed",
                                    value = CurrencyFormatter.formatInr(data.monthGrossBilled),
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                )
                                MonthStatCol(
                                    label = "Portal Fee",
                                    value = CurrencyFormatter.formatInr(data.monthPortalCost),
                                    color = ledgerColors.heroAccent,
                                    modifier = Modifier.weight(1f),
                                )
                                MonthStatCol(
                                    label = "Shop Kharch",
                                    value = CurrencyFormatter.formatInr(data.monthExpenses),
                                    color = Color(0xFFFDA4AF),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "seven_day_chart") {
                SevenDayTrendCard(
                    points = data.last7DaysTrend,
                    selectedDateKey = data.selectedDateKey,
                )
            }

            item(key = "service_breakdown_title") {
                Text(
                    text = "Top Services This Month",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (data.last30DaysBreakdown.isEmpty()) {
                item(key = "no_breakdown") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = "Is mahine abhi koi service record nahi hui",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = data.last30DaysBreakdown,
                    key = { it.category },
                ) { item ->
                    ServiceBreakdownRow(
                        item = item,
                        progress = (item.grossAmount / maxCategoryGross).toFloat().coerceIn(0.04f, 1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthStatCol(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = LedgerNumberRowStyle,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SevenDayTrendCard(
    points: List<DayTrendPoint>,
    selectedDateKey: String,
) {
    val ledgerColors = LocalLedgerColors.current
    val grossBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val profitBarColor = ledgerColors.income
    val selectedBarColor = MaterialTheme.colorScheme.secondary
    val baselineColor = MaterialTheme.colorScheme.outlineVariant

    val maxVal = points.maxOfOrNull { max(it.grossBilled, max(it.netProfit, 0.0)) }
        ?.coerceAtLeast(100.0) ?: 100.0

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seven_day_trend_chart"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "7-Day Collection & Profit",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = grossBarColor, label = "Gross")
                    LegendDot(color = profitBarColor, label = "Profit")
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val chartHeight = size.height - 8.dp.toPx()

                // Baseline
                drawLine(
                    color = baselineColor,
                    start = Offset(0f, chartHeight),
                    end = Offset(size.width, chartHeight),
                    strokeWidth = 1.dp.toPx(),
                )

                val barWidth = (slotWidth * 0.34f).coerceAtMost(24.dp.toPx())
                val cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                points.forEachIndexed { index, pt ->
                    val centerX = slotWidth * index + slotWidth / 2f
                    val grossHeight = ((pt.grossBilled / maxVal).toFloat() * (chartHeight - 8.dp.toPx()))
                        .coerceAtLeast(if (pt.grossBilled > 0) 6.dp.toPx() else 2.dp.toPx())
                    val profitHeight = ((pt.netProfit.coerceAtLeast(0.0) / maxVal).toFloat() * (chartHeight - 8.dp.toPx()))
                        .coerceAtLeast(if (pt.netProfit > 0) 6.dp.toPx() else 0f)

                    // Gross background bar
                    drawRoundRect(
                        color = grossBarColor,
                        topLeft = Offset(centerX - barWidth / 2f, chartHeight - grossHeight),
                        size = Size(barWidth, grossHeight),
                        cornerRadius = cornerRadius,
                    )

                    // Net profit foreground bar
                    if (profitHeight > 0f) {
                        val fgColor = if (pt.dateKey == selectedDateKey) selectedBarColor else profitBarColor
                        drawRoundRect(
                            color = fgColor,
                            topLeft = Offset(centerX - barWidth / 2f, chartHeight - profitHeight),
                            size = Size(barWidth, profitHeight),
                            cornerRadius = cornerRadius,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEach { pt ->
                    val isSelected = pt.dateKey == selectedDateKey
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = pt.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (pt.netProfit >= 1000) {
                                "₹${(pt.netProfit / 1000.0).let { "%.1fk".format(it) }}"
                            } else {
                                "₹${pt.netProfit.toInt()}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ServiceBreakdownRow(
    item: CategoryBreakdown,
    progress: Float,
) {
    val ledgerColors = LocalLedgerColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.count} entries • Profit ${CurrencyFormatter.formatInr(item.netProfit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ledgerColors.income,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = CurrencyFormatter.formatInr(item.grossAmount),
                    style = LedgerNumberRowStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )
        }
    }
}
