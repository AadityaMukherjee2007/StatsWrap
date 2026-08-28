package com.statswrap.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statswrap.data.Category
import com.statswrap.data.DataPoint
import com.statswrap.data.LogEntry
import com.statswrap.data.Period
import com.statswrap.ui.components.CategoryBarChart
import com.statswrap.ui.components.StreakHeatmap
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ── Entry point ───────────────────────────────────────────────────────────────

@Composable
fun InsightsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val application = context.applicationContext as android.app.Application
    val vm: InsightsViewModel = viewModel(
        factory = InsightsViewModel.factory(application)
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    InsightsContent(
        state = state,
        onPeriodSelected = vm::selectPeriod,
        modifier = modifier
    )
}

// ── Pure-UI layer (testable without a ViewModel) ──────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InsightsContent(
    state: com.statswrap.data.InsightsUiState,
    onPeriodSelected: (Period) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {

        // Period selector
        PeriodSelector(
            selected = state.selectedPeriod,
            onSelect = onPeriodSelected,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.error != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Something went wrong: ${state.error}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }

            state.trendsByCategory.isEmpty() -> {
                EmptyState(modifier = Modifier.fillMaxSize())
            }

            else -> {
                // Flat list of every log in the period so we can render the
                // heatmap and the best/worst day card without an extra Flow.
                val allEntries: List<LogEntry> = state.trendsByCategory
                    .values
                    .flatten()
                    .map { LogEntry(categoryId = "", value = it.value, timestamp = it.timestamp) }

                LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Category totals bar chart — top of the page.
                    if (state.categoryTotals.isNotEmpty()) {
                        item(key = "category_totals") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    CategoryBarChart(
                                        totals = state.categoryTotals,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Streak heatmap — last 12 weeks of activity.
                    if (allEntries.isNotEmpty()) {
                        item(key = "streak_heatmap") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Activity",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )
                                    StreakHeatmap(
                                        entries = allEntries,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Best / worst day card.
                    if (state.bestWorstDay.hasData) {
                        item(key = "best_worst_day") {
                            BestWorstDayCard(
                                bestDay = state.bestWorstDay.bestDay,
                                bestValue = state.bestWorstDay.bestValue,
                                worstDay = state.bestWorstDay.worstDay,
                                worstValue = state.bestWorstDay.worstValue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }

                    // One card per category that has data
                    items(
                        items = state.trendsByCategory.entries.toList(),
                        key = { (categoryId, _) -> categoryId }
                    ) { (categoryId, points) ->
                        CategoryTrendCard(
                            categoryId = categoryId,
                            points = points,
                            category = state.categoryById[categoryId],
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }

                    // Insight chips section
                    if (state.insights.isNotEmpty()) {
                        item(key = "insights_header") {
                            Text(
                                text = "Insights",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 16.dp, top = 8.dp)
                            )
                        }
                        items(
                            items = state.insights,
                            key = { insight -> insight }
                        ) { insight ->
                            InsightCard(
                                text = insight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Period selector ───────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodSelector(
    selected: Period,
    onSelect: (Period) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Period.Last7Days  to "7 days",
        Period.Last30Days to "30 days",
        Period.AllTime    to "All time"
    )

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (period, label) ->
            FilterChip(
                selected = selected == period,
                onClick = { onSelect(period) },
                label = { Text(label) }
            )
        }
    }
}

// ── Category trend card ───────────────────────────────────────────────────────

@Composable
private fun CategoryTrendCard(
    categoryId: String,
    points: List<DataPoint>,
    category: Category?,
    modifier: Modifier = Modifier
) {
    // Resolve category metadata (falls back gracefully for custom categories)
    val categoryName = category?.name ?: categoryId.replaceFirstChar { it.uppercase() }
    val categoryUnit = category?.unit ?: ""
    val categoryColor = category?.color?.let { Color(it) }
        ?: MaterialTheme.colorScheme.primary

    // Compute average and % change vs first half of the visible window
    val avg = if (points.isNotEmpty()) points.map { it.value }.average() else 0.0
    val (pctChange, hasPctChange) = computeInWindowChange(points)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // Header row: colour dot + name + unit
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color = categoryColor, shape = CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (categoryUnit.isNotEmpty()) {
                    Text(
                        text = categoryUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Line chart
            if (points.size >= 2) {
                val textMeasurer = rememberTextMeasurer()
                val axisColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                val labelStyle = TextStyle(
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    drawLineChart(
                        points = points,
                        lineColor = categoryColor,
                        axisColor = axisColor,
                        textMeasurer = textMeasurer,
                        labelStyle = labelStyle
                    )
                }
            } else {
                // Single point — just show a value label
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (points.isNotEmpty()) formatValue(points.first().value) else "—",
                        style = MaterialTheme.typography.headlineSmall,
                        color = categoryColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stats row: average + % change
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Average",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formatValue(avg)} ${categoryUnit}".trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasPctChange) {
                    val isPositive = pctChange >= 0
                    val changeColor = if (isPositive)
                        Color(0xFF4CAF50) else Color(0xFFF44336)
                    val prefix = if (isPositive) "+" else ""

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = changeColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "$prefix${formatValue(pctChange)}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = changeColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── Canvas line chart ─────────────────────────────────────────────────────────

private fun DrawScope.drawLineChart(
    points: List<DataPoint>,
    lineColor: Color,
    axisColor: Color,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle
) {
    if (points.size < 2) return

    val paddingLeft   = 48f  // space for Y-axis labels
    val paddingRight  = 8f
    val paddingTop    = 8f
    val paddingBottom = 28f  // space for X-axis labels

    val chartWidth  = size.width  - paddingLeft - paddingRight
    val chartHeight = size.height - paddingTop  - paddingBottom

    val minVal = points.minOf { it.value }
    val maxVal = points.maxOf { it.value }
    val valRange = if (maxVal - minVal < 1e-9) 1.0 else maxVal - minVal

    val minTs = points.minOf { it.timestamp }.toDouble()
    val maxTs = points.maxOf { it.timestamp }.toDouble()
    val tsRange = if (maxTs - minTs < 1.0) 1.0 else maxTs - minTs

    // Helper: data → canvas coords
    fun xOf(ts: Long): Float =
        (paddingLeft + ((ts - minTs) / tsRange * chartWidth)).toFloat()

    fun yOf(value: Double): Float =
        (paddingTop + (1.0 - (value - minVal) / valRange) * chartHeight).toFloat()

    // Draw axes

    // Y-axis
    drawLine(
        color = axisColor,
        start = Offset(paddingLeft, paddingTop),
        end   = Offset(paddingLeft, paddingTop + chartHeight),
        strokeWidth = 1f
    )
    // X-axis
    drawLine(
        color = axisColor,
        start = Offset(paddingLeft, paddingTop + chartHeight),
        end   = Offset(paddingLeft + chartWidth, paddingTop + chartHeight),
        strokeWidth = 1f
    )

    // Y-axis labels: min and max
    val maxLabel = textMeasurer.measure(formatValue(maxVal), labelStyle)
    val minLabel = textMeasurer.measure(formatValue(minVal), labelStyle)

    drawText(
        textLayoutResult = maxLabel,
        topLeft = Offset(
            x = paddingLeft - maxLabel.size.width - 4f,
            y = paddingTop
        )
    )
    drawText(
        textLayoutResult = minLabel,
        topLeft = Offset(
            x = paddingLeft - minLabel.size.width - 4f,
            y = paddingTop + chartHeight - minLabel.size.height
        )
    )

    // X-axis labels: first and last timestamp
    val dateFmt = SimpleDateFormat("d MMM", Locale.getDefault())
    val firstLabel = textMeasurer.measure(dateFmt.format(Date(points.first().timestamp)), labelStyle)
    val lastLabel  = textMeasurer.measure(dateFmt.format(Date(points.last().timestamp)),  labelStyle)

    drawText(
        textLayoutResult = firstLabel,
        topLeft = Offset(
            x = paddingLeft,
            y = paddingTop + chartHeight + 4f
        )
    )
    drawText(
        textLayoutResult = lastLabel,
        topLeft = Offset(
            x = paddingLeft + chartWidth - lastLabel.size.width,
            y = paddingTop + chartHeight + 4f
        )
    )

    // Draw the fill under the line as a semi-transparent area
    val fillPath = Path().apply {
        moveTo(xOf(points.first().timestamp), yOf(points.first().value))
        for (i in 1 until points.size) {
            lineTo(xOf(points[i].timestamp), yOf(points[i].value))
        }
        lineTo(xOf(points.last().timestamp), paddingTop + chartHeight)
        lineTo(paddingLeft, paddingTop + chartHeight)
        close()
    }
    drawPath(
        path = fillPath,
        color = lineColor.copy(alpha = 0.10f)
    )

    // Draw the polyline
    val linePath = Path().apply {
        moveTo(xOf(points.first().timestamp), yOf(points.first().value))
        for (i in 1 until points.size) {
            lineTo(xOf(points[i].timestamp), yOf(points[i].value))
        }
    }
    drawPath(
        path = linePath,
        color = lineColor,
        style = Stroke(
            width = 2.5f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )

    // Draw data point dots
    for (pt in points) {
        drawCircle(
            color = lineColor,
            radius = 4f,
            center = Offset(xOf(pt.timestamp), yOf(pt.value))
        )
        drawCircle(
            color = Color.White,
            radius = 2f,
            center = Offset(xOf(pt.timestamp), yOf(pt.value))
        )
    }
}

// ── Best/worst day card ───────────────────────────────────────────────────────

@Composable
private fun BestWorstDayCard(
    bestDay: Long?,
    bestValue: Double,
    worstDay: Long?,
    worstValue: Double,
    modifier: Modifier = Modifier
) {
    if (bestDay == null || worstDay == null) return

    val dayFmt = SimpleDateFormat("EEE MMM d", Locale.getDefault())
    val bestColor = Color(0xFF4CAF50)
    val worstColor = Color(0xFF9E9E9E)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Best & worst days",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DaySummary(
                    label = "Best",
                    date = dayFmt.format(Date(bestDay)),
                    value = numFmt.format(bestValue),
                    color = bestColor,
                    modifier = Modifier.weight(1f)
                )
                DaySummary(
                    label = "Worst",
                    date = dayFmt.format(Date(worstDay)),
                    value = numFmt.format(worstValue),
                    color = worstColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DaySummary(
    label: String,
    date: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.10f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = date,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ── Insight card ──────────────────────────────────────────────────────────────

@Composable
private fun InsightCard(
    text: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 1.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "No data yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Log some stats and come back here to see your trends and insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

// ── Utility ───────────────────────────────────────────────────────────────────

private val numFmt = DecimalFormat("#,##0.##")

private fun formatValue(value: Double): String = numFmt.format(value)

/**
 * Splits [points] into two equal halves and computes the percentage change
 * from the first-half average to the second-half average.
 * Returns (pctChange, true) when meaningful; (0.0, false) when not.
 */
private fun computeInWindowChange(points: List<DataPoint>): Pair<Double, Boolean> {
    if (points.size < 4) return 0.0 to false
    val mid   = points.size / 2
    val first = points.subList(0, mid).map { it.value }.average()
    val second = points.subList(mid, points.size).map { it.value }.average()
    if (first < 1e-9) return 0.0 to false
    val pct = ((second - first) / first) * 100.0
    return pct to true
}
