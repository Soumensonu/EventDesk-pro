package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.database.finance.LedgerEntryEntity
import com.example.ui.theme.EventDeskTokens
import com.example.ui.theme.EventDeskTypography
import com.example.ui.theme.GlassCard
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCrimson
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.formatInrCompact
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthlyChartBucket(
    val key: String,
    val label: String,
    val revenue: Long,
    val expense: Long
)

fun buildLast6MonthsBuckets(
    ledgerEntries: List<LedgerEntryEntity>,
    fallbackTotalRevenue: Long,
    fallbackTotalExpense: Long
): List<MonthlyChartBucket> {
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFmt = SimpleDateFormat("MMM", Locale.US)
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -5)

    val revMap = mutableMapOf<String, Long>()
    val expMap = mutableMapOf<String, Long>()
    ledgerEntries.forEach { entry ->
        if (entry.approvalStatus != "REJECTED") {
            val k = keyFmt.format(entry.timestamp)
            when (entry.direction) {
                "INCOME" -> revMap[k] = (revMap[k] ?: 0L) + entry.amount
                "EXPENSE" -> expMap[k] = (expMap[k] ?: 0L) + entry.amount
            }
        }
    }

    val buckets = (0..5).map { idx ->
        val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, idx) }
        val key = keyFmt.format(c.time)
        MonthlyChartBucket(
            key = key,
            label = labelFmt.format(c.time),
            revenue = revMap[key] ?: 0L,
            expense = expMap[key] ?: 0L
        )
    }

    // If ledger has zero entries in the rolling 6-month window, plot current totals in the latest bar so the chart stays meaningful.
    return if (buckets.all { it.revenue == 0L && it.expense == 0L } && (fallbackTotalRevenue > 0L || fallbackTotalExpense > 0L)) {
        buckets.mapIndexed { idx, b ->
            if (idx == 5) b.copy(revenue = fallbackTotalRevenue, expense = fallbackTotalExpense)
            else b
        }
    } else {
        buckets
    }
}

/**
 * Owner-only Monthly Revenue vs. Expense Bar Chart using zero-dependency Compose Canvas.
 * Strictly returns nothing if !isOwner. Masks all rupee labels under Privacy Eye.
 */
@Composable
fun MonthlyRevenueExpenseChartCard(
    isOwner: Boolean,
    privacyMasked: Boolean,
    buckets: List<MonthlyChartBucket>,
    modifier: Modifier = Modifier
) {
    if (!isOwner) return
    val tokens = EventDeskTokens.current
    var selectedIdx by remember(buckets) { mutableIntStateOf((buckets.size - 1).coerceAtLeast(0)) }
    val selected = buckets.getOrNull(selectedIdx)
    val maxVal = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.revenue, it.expense) }?.coerceAtLeast(1L) ?: 1L
    }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("revenue_expense_bar_chart_card"),
        cornerRadius = 20.dp,
        strong = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Revenue vs. Expense (6 Months)", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
                Text("Tap a month bar to inspect totals", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            }
        }

        Spacer(Modifier.height(10.dp))

        // Legend
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("Revenue", StatusEmerald)
            LegendDot("Expense", StatusCrimson)
        }

        Spacer(Modifier.height(12.dp))

        // Canvas Bar Chart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == selectedIdx
                val revRatio = (bucket.revenue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val expRatio = (bucket.expense.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable { selectedIdx = idx },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        val barW = (size.width * 0.34f).coerceAtLeast(6f)
                        val gap = size.width * 0.08f
                        val startX = (size.width - (barW * 2 + gap)) / 2f
                        val baseline = size.height

                        // Track background
                        drawRoundRect(
                            color = if (isSelected) tokens.goldAccent.copy(alpha = 0.14f) else Color.Transparent,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )

                        val revH = (size.height * 0.88f * revRatio).coerceAtLeast(if (bucket.revenue > 0L) 6f else 2f)
                        drawRoundRect(
                            color = StatusEmerald.copy(alpha = if (isSelected) 1f else 0.72f),
                            topLeft = Offset(startX, baseline - revH),
                            size = Size(barW, revH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )

                        val expH = (size.height * 0.88f * expRatio).coerceAtLeast(if (bucket.expense > 0L) 6f else 2f)
                        drawRoundRect(
                            color = StatusCrimson.copy(alpha = if (isSelected) 1f else 0.72f),
                            topLeft = Offset(startX + barW + gap, baseline - expH),
                            size = Size(barW, expH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bucket.label,
                        style = EventDeskTypography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isSelected) tokens.goldText else tokens.textMuted
                    )
                }
            }
        }

        if (selected != null) {
            Spacer(Modifier.height(10.dp))
            val net = selected.revenue - selected.expense
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.chipFill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.label} Summary",
                        style = EventDeskTypography.labelLarge,
                        color = tokens.goldText
                    )
                    Text(
                        text = if (privacyMasked) "Rev ₹•••  •  Exp ₹•••" else "Rev ${formatInrCompact(selected.revenue, false)}  •  Exp ${formatInrCompact(selected.expense, false)}",
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (net >= 0L) StatusEmerald else StatusCrimson
                    )
                }
            }
        }
    }
}

/**
 * Owner-only Profit Margin Ring comparing Collected vs. Pending Dues vs. Net Profit.
 * Strictly returns nothing if !isOwner. Masks all rupee values under Privacy Eye.
 */
@Composable
fun ProfitMarginRingCard(
    isOwner: Boolean,
    privacyMasked: Boolean,
    collected: Long,
    pendingDues: Long,
    netProfit: Long,
    modifier: Modifier = Modifier
) {
    if (!isOwner) return
    val tokens = EventDeskTokens.current
    val safeCollected = collected.coerceAtLeast(0L)
    val safePending = pendingDues.coerceAtLeast(0L)
    val safeProfit = netProfit.coerceAtLeast(0L)
    val total = (safeCollected + safePending + safeProfit).coerceAtLeast(1L)

    val collectedSweep = 360f * (safeCollected.toFloat() / total.toFloat())
    val pendingSweep = 360f * (safePending.toFloat() / total.toFloat())
    val profitSweep = 360f * (safeProfit.toFloat() / total.toFloat())
    val marginPct = if (collected + pendingDues > 0L) {
        ((netProfit.toFloat() / (collected + pendingDues).toFloat()) * 100f).toInt()
    } else 0

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profit_margin_ring_card"),
        cornerRadius = 20.dp,
        strong = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        Text("Profit Margin & Collection Mix", style = EventDeskTypography.titleLarge, color = tokens.textPrimary)
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
                Canvas(modifier = Modifier.size(100.dp)) {
                    val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Butt)
                    drawArc(
                        color = tokens.chipFill,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    var start = -90f
                    if (collectedSweep > 0f) {
                        drawArc(color = StatusEmerald, startAngle = start, sweepAngle = collectedSweep, useCenter = false, style = stroke)
                        start += collectedSweep
                    }
                    if (pendingSweep > 0f) {
                        drawArc(color = StatusAmber, startAngle = start, sweepAngle = pendingSweep, useCenter = false, style = stroke)
                        start += pendingSweep
                    }
                    if (profitSweep > 0f) {
                        drawArc(color = tokens.goldAccent, startAngle = start, sweepAngle = profitSweep, useCenter = false, style = stroke)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (privacyMasked) "••%" else "$marginPct%",
                        style = EventDeskTypography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (netProfit >= 0L) tokens.goldText else StatusCrimson
                    )
                    Text("Margin", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RingStatRow("Collected", StatusEmerald, if (privacyMasked) "₹•••" else formatInrCompact(collected, false))
                RingStatRow("Pending Dues", StatusAmber, if (privacyMasked) "₹•••" else formatInrCompact(pendingDues, false))
                RingStatRow(
                    "Net Profit",
                    if (netProfit >= 0L) tokens.goldAccent else StatusCrimson,
                    if (privacyMasked) "₹•••" else formatInrCompact(netProfit, false)
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val tokens = EventDeskTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
    }
}

@Composable
private fun RingStatRow(label: String, color: Color, value: String) {
    val tokens = EventDeskTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).background(color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(label, style = EventDeskTypography.labelMedium, color = tokens.textMuted)
        }
        Text(value, style = EventDeskTypography.labelLarge.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
    }
}
