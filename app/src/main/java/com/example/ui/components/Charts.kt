package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryEntity
import com.example.util.PersianFormat

data class CategoryBreakdownItem(
    val category: CategoryEntity,
    val totalToman: Long,
    val count: Int,
    val sharePercent: Int
)

@Composable
fun CategoryDonutChart(
    items: List<CategoryBreakdownItem>,
    totalToman: Long,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "donut_sweep"
    )

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val strokeWidth = 24.dp.toPx()
                val diameter = size.minDimension - strokeWidth
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                // Track ring
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth)
                )

                if (totalToman > 0L && items.isNotEmpty()) {
                    val gapDegrees = if (items.size > 1) 2.5f else 0f
                    var currentAngle = -90f
                    items.forEach { item ->
                        val fraction = (item.totalToman.toDouble() / totalToman.toDouble()).toFloat()
                        val fullSweep = (fraction * 360f) * sweepProgress
                        val sweep = (fullSweep - gapDegrees).coerceAtLeast(1f)
                        val isHighlighted = selectedCategoryId == null || selectedCategoryId == item.category.id
                        val sliceColor = CategoryVisuals.colorFor(item.category.colorHex)
                            .copy(alpha = if (isHighlighted) 1f else 0.28f)
                        drawArc(
                            color = sliceColor,
                            startAngle = currentAngle + gapDegrees / 2f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(
                                width = if (selectedCategoryId == item.category.id) strokeWidth + 5.dp.toPx() else strokeWidth,
                                cap = StrokeCap.Butt
                            )
                        )
                        currentAngle += fullSweep
                    }
                }
            }

            val focused = items.firstOrNull { it.category.id == selectedCategoryId }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = focused?.category?.name ?: "جمع کل ماه",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = PersianFormat.formatCompactToman(focused?.totalToman ?: totalToman),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (focused != null) {
                    Text(
                        text = "${PersianFormat.toPersianDigits(focused.sharePercent.toString())}٪",
                        style = MaterialTheme.typography.labelSmall,
                        color = CategoryVisuals.colorFor(focused.category.colorHex)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Interactive legend & proportional horizontal bars
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val isSelected = selectedCategoryId == item.category.id
                val catColor = CategoryVisuals.colorFor(item.category.colorHex)
                val barFraction by animateFloatAsState(
                    targetValue = if (totalToman > 0L) (item.totalToman.toDouble() / totalToman.toDouble()).toFloat() else 0f,
                    animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                    label = "bar_${item.category.id}"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) catColor.copy(alpha = 0.12f)
                            else Color.Transparent
                        )
                        .clickable {
                            onSelectCategory(if (isSelected) null else item.category.id)
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(catColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.category.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(96.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(trackColor)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFraction.coerceIn(0f, 1f))
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(catColor)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(82.dp)) {
                        Text(
                            text = PersianFormat.formatNumber(item.totalToman),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "${PersianFormat.toPersianDigits(item.sharePercent.toString())}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
