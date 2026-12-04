package com.example.grupodorna.ui.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.grupodorna.R
import com.example.grupodorna.core.ui.formatExactDecimal
import java.math.BigDecimal
import java.math.MathContext

/** Controlled visual only. The caller owns authorization, source validation and metric selection. */
data class ReportBarPoint(val label: String, val value: BigDecimal)

/** Exact values stay textual; rounded ratios are used exclusively for drawing. No totals are derived. */
@Composable
fun ReportBarChart(title: String, unitLabel: String, points: List<ReportBarPoint>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Text(unitLabel, style = MaterialTheme.typography.bodyMedium)
        if (points.isEmpty()) {
            Text(stringResource(R.string.report_chart_no_data))
        } else {
            Text(stringResource(R.string.report_chart_scale_note))
            val extent = points.maxOf { it.value.abs() }
            val color = MaterialTheme.colorScheme.primary
            val axis = MaterialTheme.colorScheme.onSurfaceVariant
            points.forEach { point ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // One accessible exact label per bar; color and length never carry the sole meaning.
                    Text("${point.label}: ${formatExactDecimal(point.value)}")
                    val ratio = if (extent.signum() == 0) 0f else
                        point.value.divide(extent, MathContext.DECIMAL64).toFloat().coerceIn(-1f, 1f)
                    Canvas(Modifier.fillMaxWidth().height(24.dp).clearAndSetSemantics { }) {
                        val middle = size.width / 2f
                        val length = kotlin.math.abs(ratio) * middle
                        drawRect(color, Offset(if (ratio < 0f) middle - length else middle, 4.dp.toPx()),
                            Size(length, size.height - 8.dp.toPx()))
                        drawLine(axis, Offset(middle, 0f), Offset(middle, size.height), 1.dp.toPx())
                    }
                }
            }
        }
    }
}
