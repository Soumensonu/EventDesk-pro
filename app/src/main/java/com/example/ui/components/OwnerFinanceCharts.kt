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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatInrCompact
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class MonthlyChartBucket(
    val key: String,
    val label: String,
    /** Cash collected (from INCOME ledger entries or fallbackTotalCollected). */
    val revenue: Long,
    /** Operating/vendor expenses (from EXPENSE ledger entries or fallbackTotalExpense). */
    val expense: Long,
    /** Optional booked contract value when showing season fallback. */
    val booked: Long = 0L
)

fun buildLast6MonthsBuckets(
    ledgerEntries: List<LedgerEntryEntity>,
    fallbackTotalRevenue: Long,
    fallbackTotalExpense: Long,
    fallbackTotalCollected: Long? = null
): List<MonthlyChartBucket> {
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFmt = SimpleDateFormat("MMM", Locale.US)
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -5)

    val collectedMap = mutableMapOf<String, Long>()
    val expMap = mutableMapOf<String, Long>()
    ledgerEntries.forEach { entry ->
        if (entry.approvalStatus != "REJECTED") {
            val k = keyFmt.format(entry.timestamp)
            when (entry.direction) {
                "INCOME" -> collectedMap[k] = (collectedMap[k] ?: 0L) + entry.amount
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
            revenue = collectedMap[key] ?: 0L,
            expense = expMap[key] ?: 0L
        )
    }

    // If ledger has zero entries in the rolling 6-month window, plot season totals in the latest bar so the chart stays meaningful.
    val hasAnyActivity = buckets.any { it.revenue > 0L || it.expense > 0L }
    val collectedFallback = fallbackTotalCollected ?: fallbackTotalRevenue
    return if (!hasAnyActivity && (collectedFallback > 0L || fallbackTotalExpense > 0L || fallbackTotalRevenue > 0L)) {
        buckets.mapIndexed { idx, b ->
            if (idx == 5) {
                b.copy(
                    revenue = collectedFallback,
                    expense = fallbackTotalExpense,
                    booked = if (fallbackTotalCollected != null) fallbackTotalRevenue else 0L
                )
            } else {
                b
            }
        }
    } else {
        buckets
    }
}

/**
 * Owner-only compact Monthly Collected vs. Expense Bar Chart using zero-dependency Compose Canvas.
 * Strictly returns nothing if !isOwner. Masks all rupee labels under Privacy Eye.
 */
@Composable
fun MonthlyRevenueExpenseChartCard(
    isOwner: Boolean,
    privacyMasked: Boolean,
    buckets: List<MonthlyChartBucket>,
    modifier: Modifier = Modifier,
    totalBooked: Long? = null
) {
    if (!isOwner) return
    val tokens = EventDeskTokens.current
    val activeBuckets = remember(buckets) {
        buckets.filter { it.revenue > 0L || it.expense > 0L || it.booked > 0L }
    }
    val showingActiveOnly = activeBuckets.size in 1..3
    val displayBuckets = remember(buckets, activeBuckets, showingActiveOnly) {
        if (showingActiveOnly) activeBuckets else buckets
    }

    var selectedIdx by remember(displayBuckets) {
        mutableIntStateOf((displayBuckets.size - 1).coerceAtLeast(0))
    }
    val safeSelectedIdx = selectedIdx.coerceIn(0, (displayBuckets.size - 1).coerceAtLeast(0))
    val selected = displayBuckets.getOrNull(safeSelectedIdx)
    val maxVal = remember(displayBuckets) {
        displayBuckets.maxOfOrNull { maxOf(it.revenue, it.expense) }?.coerceAtLeast(1L) ?: 1L
    }
    val effectiveBooked = totalBooked ?: displayBuckets.sumOf { it.booked }.takeIf { it > 0L }

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("revenue_expense_bar_chart_card"),
        cornerRadius = 20.dp,
        strong = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Collected vs. Expense",
                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                Text(
                    text = if (showingActiveOnly) {
                        "Showing active months • Tap bar for details"
                    } else {
                        "Last 6 months • Tap bar for details"
                    },
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
            if (effectiveBooked != null && effectiveBooked > 0L) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.chipFill
                ) {
                    Text(
                        text = if (privacyMasked) "Booked ₹•••" else "Booked ${formatInrCompact(effectiveBooked, false)}",
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = tokens.goldText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Legend
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot("Collected", StatusEmerald)
            LegendDot("Expense", StatusCrimson)
        }

        Spacer(Modifier.height(8.dp))

        // Compact Canvas Bar Chart (centered & balanced when only 1-3 active months exist)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp),
            horizontalArrangement = if (showingActiveOnly) {
                Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.SpaceEvenly
            },
            verticalAlignment = Alignment.Bottom
        ) {
            displayBuckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == safeSelectedIdx
                val revRatio = (bucket.revenue.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val expRatio = (bucket.expense.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val itemModifier = if (showingActiveOnly) {
                    Modifier.widthIn(min = 68.dp, max = 104.dp)
                } else {
                    Modifier.weight(1f)
                }
                Column(
                    modifier = itemModifier
                        .minimumInteractiveComponentSize()
                        .clickable { selectedIdx = idx },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .padding(horizontal = 6.dp)
                    ) {
                        val maxBarPx = 22.dp.toPx()
                        val rawBarW = size.width * 0.34f
                        val barW = rawBarW.coerceIn(6f, maxBarPx)
                        val gap = (barW * 0.25f).coerceAtLeast(4f)
                        val startX = (size.width - (barW * 2 + gap)) / 2f
                        val baseline = size.height

                        // Subtle selection highlight track
                        drawRoundRect(
                            color = if (isSelected) tokens.goldAccent.copy(alpha = 0.12f) else Color.Transparent,
                            topLeft = Offset(0f, 0f),
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(10f, 10f)
                        )

                        // Baseline hairline
                        drawLine(
                            color = tokens.subtleBorder,
                            start = Offset(0f, baseline - 1f),
                            end = Offset(size.width, baseline - 1f),
                            strokeWidth = 1.dp.toPx()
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
                    Spacer(Modifier.height(3.dp))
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
            Spacer(Modifier.height(8.dp))
            val net = selected.revenue - selected.expense
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.chipFill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selected.label} Totals",
                        style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.goldText
                    )
                    Text(
                        text = if (privacyMasked) {
                            "Coll ₹•••  •  Exp ₹•••"
                        } else {
                            "Coll ${formatInrCompact(selected.revenue, false)}  •  Exp ${formatInrCompact(selected.expense, false)}"
                        },
                        style = EventDeskTypography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (net >= 0L) StatusEmerald else StatusCrimson
                    )
                }
            }
        }
    }
}

/**
 * Owner-only Collection Mix Donut (Collected vs. Pending Dues = 100% of Total Booked)
 * paired with a separate Profitability Summary bar breakdown (Expense/Cost vs. Net Profit).
 * Avoids double-counting profit inside the collection donut.
 * Strictly returns nothing if !isOwner. Masks all rupee values under Privacy Eye.
 */
@Composable
fun ProfitMarginRingCard(
    isOwner: Boolean,
    privacyMasked: Boolean,
    collected: Long,
    pendingDues: Long,
    netProfit: Long,
    modifier: Modifier = Modifier,
    totalBooked: Long? = null,
    totalExpense: Long? = null
) {
    if (!isOwner) return
    val tokens = EventDeskTokens.current
    val safeCollected = collected.coerceAtLeast(0L)
    val safePending = pendingDues.coerceAtLeast(0L)
    val mixSum = safeCollected + safePending
    val effectiveBooked = (totalBooked ?: mixSum).coerceAtLeast(mixSum)
    val mixDenominator = mixSum.coerceAtLeast(1L)

    val collectedSweep = if (mixSum > 0L) 360f * (safeCollected.toFloat() / mixDenominator.toFloat()) else 0f
    val pendingSweep = if (mixSum > 0L) 360f * (safePending.toFloat() / mixDenominator.toFloat()) else 0f
    val collectedPct = if (mixSum > 0L) ((safeCollected.toFloat() / mixDenominator.toFloat()) * 100f).toInt() else 0

    // Separate Profitability breakdown: Expense vs Net Profit against Total Booked Revenue
    val effectiveExpense = (totalExpense ?: (effectiveBooked - netProfit).coerceAtLeast(0L)).coerceAtLeast(0L)
    val profitAbs = kotlin.math.abs(netProfit)
    val barBase = maxOf(effectiveBooked, effectiveExpense + profitAbs, 1L)
    val expenseRatio = (effectiveExpense.toFloat() / barBase.toFloat()).coerceIn(0f, 1f)
    val profitRatio = (profitAbs.toFloat() / barBase.toFloat()).coerceIn(0f, 1f)
    val marginPct = if (effectiveBooked > 0L) {
        ((netProfit.toFloat() / effectiveBooked.toFloat()) * 100f).toInt()
    } else 0
    val profitColor = if (netProfit >= 0L) StatusEmerald else StatusCrimson

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profit_margin_ring_card"),
        cornerRadius = 20.dp,
        strong = true,
        contentPadding = PaddingValues(14.dp)
    ) {
        // Section 1: Collection Mix Donut (Collected + Pending Dues = Total Booked)
        Text(
            text = "Collection Mix",
            style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = tokens.textPrimary
        )
        Text(
            text = "Collected vs. Pending Dues out of Total Booked",
            style = EventDeskTypography.labelSmall,
            color = tokens.textMuted
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(88.dp)) {
                Canvas(modifier = Modifier.size(84.dp)) {
                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Butt)
                    drawArc(
                        color = tokens.chipFill,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    var start = -90f
                    if (collectedSweep > 0f) {
                        drawArc(
                            color = StatusEmerald,
                            startAngle = start,
                            sweepAngle = collectedSweep,
                            useCenter = false,
                            style = stroke
                        )
                        start += collectedSweep
                    }
                    if (pendingSweep > 0f) {
                        drawArc(
                            color = StatusAmber,
                            startAngle = start,
                            sweepAngle = pendingSweep,
                            useCenter = false,
                            style = stroke
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (privacyMasked) "••%" else "$collectedPct%",
                        style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = tokens.goldText
                    )
                    Text("Collected", style = EventDeskTypography.labelSmall, color = tokens.textMuted)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                RingStatRow(
                    "Total Booked",
                    tokens.goldAccent,
                    if (privacyMasked) "₹•••" else formatInrCompact(effectiveBooked, false)
                )
                RingStatRow(
                    "Collected",
                    StatusEmerald,
                    if (privacyMasked) "₹•••" else formatInrCompact(safeCollected, false)
                )
                RingStatRow(
                    "Pending Dues",
                    StatusAmber,
                    if (privacyMasked) "₹•••" else formatInrCompact(safePending, false)
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(thickness = 0.7.dp, color = tokens.subtleBorder)
        Spacer(Modifier.height(10.dp))

        // Section 2: Profitability Summary (Expense/Cost vs Net Profit)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Profitability Summary",
                    style = EventDeskTypography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = tokens.textPrimary
                )
                Text(
                    text = "Cost vs. Net Profit relative to Booked Revenue",
                    style = EventDeskTypography.labelSmall,
                    color = tokens.textMuted
                )
            }
            StatusPill(
                label = if (privacyMasked) "Margin ••%" else "Margin $marginPct%",
                color = profitColor,
                dotVisible = false
            )
        }
        Spacer(Modifier.height(8.dp))
        MetricBarRow(
            label = "Expense / Cost",
            valueText = if (privacyMasked) "₹•••" else formatInrCompact(effectiveExpense, false),
            ratio = expenseRatio,
            color = StatusCrimson
        )
        Spacer(Modifier.height(6.dp))
        MetricBarRow(
            label = if (netProfit >= 0L) "Net Profit" else "Net Loss",
            valueText = if (privacyMasked) "₹•••" else formatInrCompact(netProfit, false),
            ratio = profitRatio,
            color = profitColor
        )
    }
}

@Composable
private fun MetricBarRow(
    label: String,
    valueText: String,
    ratio: Float,
    color: Color
) {
    val tokens = EventDeskTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
            Text(
                valueText,
                style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(tokens.chipFill)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceAtLeast(if (ratio > 0f) 0.03f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val tokens = EventDeskTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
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
            Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(label, style = EventDeskTypography.labelSmall, color = tokens.textMuted)
        }
        Text(value, style = EventDeskTypography.labelMedium.copy(fontWeight = FontWeight.Bold), color = tokens.textPrimary)
    }
}
