package com.statswrap.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.statswrap.data.LogEntry
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * GitHub-style contribution heatmap that shows how many log entries the
 * user made each day for the last [weeks] weeks. The cell color scales from
 * a muted surface tone (no logs) through light/medium shades up to a
 * fully saturated accent once the day has 3 or more entries.
 *
 * Renders entirely on a single [Canvas] for performance — never instantiates
 * one Composable per cell.
 */
@Composable
fun StreakHeatmap(
    entries: List<LogEntry>,
    modifier: Modifier = Modifier,
    weeks: Int = DEFAULT_WEEKS,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    // Aggregate entries by start-of-day (local time) so multiple logs the
    // same day collapse to a single bucket.
    val dailyCounts: Map<Long, Int> = remember(entries) {
        entries.groupingBy { startOfDay(it.timestamp) }.eachCount()
    }

    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val lightColor = accent.copy(alpha = 0.25f)
    val mediumColor = accent.copy(alpha = 0.55f)
    val fullColor = accent
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)

    val rows = 7
    val columns = weeks

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HEATMAP_HEIGHT)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HEATMAP_HEIGHT)
            ) {
                drawHeatmap(
                    dailyCounts = dailyCounts,
                    empty = emptyColor,
                    light = lightColor,
                    medium = mediumColor,
                    full = fullColor,
                    grid = gridColor,
                    rows = rows,
                    columns = columns
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        HeatmapLegend(
            empty = emptyColor,
            light = lightColor,
            medium = mediumColor,
            full = fullColor
        )
    }
}

@Composable
private fun HeatmapLegend(
    empty: Color,
    light: Color,
    medium: Color,
    full: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = "Less",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        LegendCell(empty)
        Spacer(modifier = Modifier.width(3.dp))
        LegendCell(light)
        Spacer(modifier = Modifier.width(3.dp))
        LegendCell(medium)
        Spacer(modifier = Modifier.width(3.dp))
        LegendCell(full)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "More",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LegendCell(color: Color) {
    Surface(
        modifier = Modifier.size(12.dp),
        color = color,
        shape = RoundedCornerShape(3.dp)
    ) {}
}

private val HEATMAP_HEIGHT = 110.dp
private const val DEFAULT_WEEKS = 12

/**
 * Draws the 7-row × N-week grid. We walk from the oldest day on the left
 * to today on the right, filling each cell with an intensity that maps
 * to the daily entry count.
 */
private fun DrawScope.drawHeatmap(
    dailyCounts: Map<Long, Int>,
    empty: Color,
    light: Color,
    medium: Color,
    full: Color,
    grid: Color,
    rows: Int,
    columns: Int
) {
    if (size.width <= 0f || size.height <= 0f) return

    val gap = 2f
    val totalGapX = gap * (columns - 1)
    val totalGapY = gap * (rows - 1)
    val cellW = (size.width - totalGapX) / columns
    val cellH = (size.height - totalGapY) / rows
    val side = minOf(cellW, cellH)

    val today = startOfDay(System.currentTimeMillis())
    val cal = Calendar.getInstance().apply { timeInMillis = today }
    // Calendar.SUNDAY == 1 ... SATURDAY == 7. We want row 0 == Sunday.
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY

    // Total days we need to fill the grid, including the trailing empty
    // cells in the right-most column (after today).
    val totalDays = columns * 7
    // The index of today within the grid.
    val todayIndex = (columns - 1) * 7 + dayOfWeek

    val startCal = Calendar.getInstance().apply {
        timeInMillis = today
        add(Calendar.DAY_OF_YEAR, -((columns - 1) * 7 + dayOfWeek))
    }

    val oneDayMs = TimeUnit.DAYS.toMillis(1)

    for (col in 0 until columns) {
        for (row in 0 until rows) {
            val dayIndex = col * 7 + row
            val dayMs = startCal.timeInMillis + dayIndex * oneDayMs

            val x = col * (side + gap)
            val y = row * (side + gap)

            val count = dailyCounts[dayMs] ?: 0
            val isEmpty = count <= 0

            // For "future" days in the right-most column (after today),
            // draw nothing — leave the cell transparent so the card
            // background shows through. The grid keeps a thin border
            // to suggest the calendar shape.
            val isFuture = dayIndex > todayIndex

            val color = when {
                isFuture -> empty.copy(alpha = 0.35f)
                isEmpty -> empty
                count == 1 -> light
                count == 2 -> medium
                else -> full
            }

            drawRoundedCell(
                topLeft = Offset(x, y),
                side = side,
                color = color,
                border = if (isEmpty || isFuture) grid else Color.Transparent
            )
        }
    }
}

private fun DrawScope.drawRoundedCell(
    topLeft: Offset,
    side: Float,
    color: Color,
    border: Color
) {
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = Size(side, side),
        cornerRadius = CornerRadius(side * 0.25f, side * 0.25f)
    )
    if (border != Color.Transparent) {
        drawRoundRect(
            color = border,
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = CornerRadius(side * 0.25f, side * 0.25f),
            style = Stroke(width = 1f)
        )
    }
}

private fun startOfDay(timestamp: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = timestamp
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
