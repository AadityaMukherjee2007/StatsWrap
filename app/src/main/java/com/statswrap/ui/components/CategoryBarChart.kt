package com.statswrap.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.statswrap.data.Category
import java.text.DecimalFormat

private val numFmt = DecimalFormat("#,##0.##")

/**
 * Horizontal bar chart showing the total value per category for the
 * selected period. The caller is expected to pre-limit to the top N
 * categories; this component just renders whatever it is given.
 *
 * The chart is drawn on a single [Canvas] — labels are emitted via
 * [drawText] so we don't pay the cost of one Composable per row.
 */
@Composable
fun CategoryBarChart(
    totals: List<Pair<Category, Double>>,
    modifier: Modifier = Modifier
) {
    if (totals.isEmpty()) return

    val maxValue = totals.maxOf { it.second }.coerceAtLeast(1e-9)
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    val textMeasurer = rememberTextMeasurer()
    val nameStyle = TextStyle(
        fontSize = 13.sp,
        color = onSurface,
        fontWeight = FontWeight.Medium
    )
    val valueStyle = TextStyle(
        fontSize = 12.sp,
        color = onSurfaceVariant,
        fontWeight = FontWeight.SemiBold
    )
    val unitStyle = TextStyle(
        fontSize = 10.sp,
        color = onSurfaceVariant
    )

    val rowHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { ROW_HEIGHT.toPx() }
    val barHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { BAR_HEIGHT.toPx() }
    val rowHeightDp = ROW_HEIGHT

    Column(modifier = modifier) {
        // Header
        Text(
            text = "Category totals",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(rowHeightDp * totals.size)
        ) {
            val labelColumnWidth = 96f   // px reserved for the name column
            val valueColumnWidth = 80f   // px reserved for the trailing value + unit
            val barLeft = labelColumnWidth
            val barRight = size.width - valueColumnWidth
            val barAreaWidth = (barRight - barLeft).coerceAtLeast(1f)
            val cornerR = barHeightPx / 2f

            for (i in totals.indices) {
                val (category, value) = totals[i]
                val rowTop = i * rowHeightPx
                val barTop = rowTop + (rowHeightPx - barHeightPx) / 2f

                // Category name (left)
                val nameText = textMeasurer.measure(
                    text = category.name,
                    style = nameStyle,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = (labelColumnWidth - 8f).toInt())
                )
                drawText(
                    textLayoutResult = nameText,
                    topLeft = Offset(
                        x = 0f,
                        y = rowTop + (rowHeightPx - nameText.size.height) / 2f
                    )
                )

                // Track (background bar)
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(barLeft, barTop),
                    size = Size(barAreaWidth, barHeightPx),
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )

                // Filled bar — use the category's own color, blended
                // with a soft alpha so the chart stays legible on any
                // surface.
                val fraction = (value / maxValue).coerceIn(0.0, 1.0)
                if (fraction > 0.0) {
                    val categoryColor = Color(category.color)
                    drawRoundRect(
                        color = categoryColor.copy(alpha = 0.85f),
                        topLeft = Offset(barLeft, barTop),
                        size = Size((barAreaWidth * fraction).toFloat(), barHeightPx),
                        cornerRadius = CornerRadius(cornerR, cornerR)
                    )
                }

                // Value label (right)
                val valueText = textMeasurer.measure(
                    text = numFmt.format(value),
                    style = valueStyle
                )
                val valueRightX = size.width

                // Unit (small, just left of the value).
                if (category.unit.isNotEmpty()) {
                    val unitText = textMeasurer.measure(
                        text = category.unit,
                        style = unitStyle
                    )
                    drawText(
                        textLayoutResult = unitText,
                        topLeft = Offset(
                            x = valueRightX - valueText.size.width - unitText.size.width - 4f,
                            y = rowTop + (rowHeightPx - unitText.size.height) / 2f
                        )
                    )
                }

                drawText(
                    textLayoutResult = valueText,
                    topLeft = Offset(
                        x = valueRightX - valueText.size.width,
                        y = rowTop + (rowHeightPx - valueText.size.height) / 2f
                    )
                )
            }
        }
    }
}

private val ROW_HEIGHT = 36.dp
private val BAR_HEIGHT = 14.dp
