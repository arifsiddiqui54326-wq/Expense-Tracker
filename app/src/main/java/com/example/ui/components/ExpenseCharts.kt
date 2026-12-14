package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.viewmodel.CategorySpendSummary
import com.example.util.DateTimeUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDonutChart(
    breakdown: List<CategorySpendSummary>,
    totalSpent: Double,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val activeSlices = remember(breakdown) { breakdown.filter { it.totalAmount > 0.0 } }
    var highlightedCategory by remember(breakdown) { mutableStateOf<ExpenseCategory?>(null) }

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(activeSlices) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val selectedSummary = activeSlices.firstOrNull { it.category == highlightedCategory }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(216.dp)
                .semantics {
                    contentDescription = "Spending pie chart totaling ${
                        DateTimeUtils.formatCurrency(totalSpent, currencyCode)
                    }"
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val baseStroke = 28.dp.toPx()
                val highlightStroke = 34.dp.toPx()
                val diameter = size.minDimension - highlightStroke
                val topLeft = Offset(
                    (size.width - diameter) / 2f,
                    (size.height - diameter) / 2f
                )
                val arcSize = Size(diameter, diameter)

                // Background ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = baseStroke)
                )

                var startAngle = -90f
                val gapDegrees = if (activeSlices.size > 1) 3f else 0f

                activeSlices.forEach { slice ->
                    val rawSweep = (slice.percentage * 360f) * sweepProgress.value
                    val adjustedSweep = (rawSweep - gapDegrees).coerceAtLeast(1.5f)
                    val isSelected = highlightedCategory == slice.category
                    val color = slice.category.accentColor(isDark).copy(
                        alpha = if (highlightedCategory == null || isSelected) 1f else 0.35f
                    )

                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = adjustedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = if (isSelected) highlightStroke else baseStroke,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += rawSweep
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = selectedSummary?.category?.label ?: "Total Spent",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = DateTimeUtils.formatCurrency(
                        selectedSummary?.totalAmount ?: totalSpent,
                        currencyCode
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedSummary != null) {
                    Text(
                        text = "${(selectedSummary.percentage * 100).toInt()}% of month",
                        style = MaterialTheme.typography.labelSmall,
                        color = selectedSummary.category.accentColor(isDark)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            activeSlices.forEach { slice ->
                val isSelected = highlightedCategory == slice.category
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) {
                        slice.category.containerColor(isDark)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            highlightedCategory =
                                if (highlightedCategory == slice.category) null else slice.category
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(slice.category.accentColor(isDark))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.category.label} ${(slice.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBarChart(
    breakdown: List<CategorySpendSummary>,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val ordered = remember(breakdown) {
        ExpenseCategory.entries.map { cat ->
            breakdown.firstOrNull { it.category == cat }
                ?: CategorySpendSummary(cat, 0.0, 0, 0f)
        }
    }
    val maxAmount = remember(ordered) {
        (ordered.maxOfOrNull { it.totalAmount } ?: 1.0).coerceAtLeast(1.0)
    }

    val barProgress = remember { Animatable(0f) }
    LaunchedEffect(ordered) {
        barProgress.snapTo(0f)
        barProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
        )
    }

    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Category spending bar chart" }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            ordered.forEach { item ->
                val fraction = ((item.totalAmount / maxAmount).toFloat() * barProgress.value)
                    .coerceIn(0f, 1f)
                val barColor = item.category.accentColor(isDark)

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (item.totalAmount > 0.0) {
                            DateTimeUtils.formatCurrency(item.totalAmount, currencyCode)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .weight(1f)
                    ) {
                        val corner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = corner
                        )
                        if (fraction > 0f) {
                            val barHeight = (size.height * fraction).coerceAtLeast(8.dp.toPx())
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(0f, size.height - barHeight),
                                size = Size(size.width, barHeight),
                                cornerRadius = corner
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Icon(
                        imageVector = item.category.icon,
                        contentDescription = item.category.label,
                        tint = barColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
