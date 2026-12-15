package com.yztaki.jilu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.domain.CategoryBreakdown
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.components.EmptyStateCard
import com.yztaki.jilu.ui.components.MinimalCard
import com.yztaki.jilu.ui.components.SubscriptionAvatar
import com.yztaki.jilu.ui.components.iconVector
import kotlin.math.roundToInt

private enum class AnalyticsPeriod(val label: String) {
    MONTHLY("月均折算"),
    YEARLY("年度总计")
}

@Composable
fun AnalyticsScreen(
    uiState: SubscriptionUiState,
    onSubscriptionClick: (Subscription) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var period by remember { mutableStateOf(AnalyticsPeriod.MONTHLY) }
    var highlightedCategory by remember { mutableStateOf<SubscriptionCategory?>(null) }

    val summary = uiState.summary
    val settings = uiState.settings
    val totalAmount = if (period == AnalyticsPeriod.MONTHLY) {
        summary.monthlyNormalizedTotal
    } else {
        summary.yearlyNormalizedTotal
    }

    val topActiveSubscriptions = remember(uiState.subscriptions, settings) {
        uiState.subscriptions
            .filter { it.status == SubscriptionStatus.ACTIVE }
            .sortedByDescending { SubscriptionCalculator.monthlyNormalizedAmount(it, settings) }
            .take(5)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "analytics_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回"
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "支出统计",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "洞察分类占比、计费周期与外币订阅分布",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AnalyticsPeriod.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = period == option,
                            onClick = { period = option },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = AnalyticsPeriod.entries.size
                            ),
                            label = { Text(option.label) }
                        )
                    }
                }
            }
        }

        if (summary.activeCount == 0) {
            item(key = "analytics_empty") {
                EmptyStateCard(
                    icon = Icons.Rounded.PieChart,
                    title = "暂无生效中的订阅数据",
                    subtitle = "添加或恢复至少一项生效订阅后，这里会自动生成分类图表与周期统计"
                )
            }
        } else {
            item(key = "donut_card") {
                MinimalCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "分类支出占比",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "点击下方分类可高亮查看详情",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(18.dp))

                    val selectedBreakdown = summary.categoryBreakdowns.firstOrNull {
                        it.category == highlightedCategory
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CategoryDonutChart(
                            breakdowns = summary.categoryBreakdowns,
                            highlightedCategory = highlightedCategory,
                            modifier = Modifier.size(196.dp)
                        )
                        AnimatedContent(
                            targetState = Pair(selectedBreakdown, period),
                            transitionSpec = {
                                (fadeIn(spring(stiffness = 500f)) + scaleIn(spring(dampingRatio = 0.75f, stiffness = 450f), initialScale = 0.92f)) togetherWith
                                    (fadeOut(spring(stiffness = 500f)) + scaleOut(targetScale = 0.94f))
                            },
                            label = "donutCenterContent"
                        ) { (activeBreakdown, activePeriod) ->
                            val activeTotal = if (activePeriod == AnalyticsPeriod.MONTHLY) {
                                summary.monthlyNormalizedTotal
                            } else {
                                summary.yearlyNormalizedTotal
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = activeBreakdown?.category?.displayName ?: activePeriod.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val centerAmount = when {
                                    activeBreakdown != null && activePeriod == AnalyticsPeriod.MONTHLY ->
                                        activeBreakdown.monthlyAmount
                                    activeBreakdown != null ->
                                        activeBreakdown.yearlyAmount
                                    else -> activeTotal
                                }
                                Text(
                                    text = SubscriptionCalculator.formatMoney(
                                        centerAmount,
                                        settings.baseCurrency,
                                        compact = true
                                    ),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (activeBreakdown != null) {
                                        "占比 ${(activeBreakdown.percentage * 100f).roundToInt()}% · ${activeBreakdown.count} 项"
                                    } else {
                                        "共 ${summary.activeCount} 项生效"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        summary.categoryBreakdowns.forEach { item ->
                            val isSelected = highlightedCategory == item.category
                            val amount = if (period == AnalyticsPeriod.MONTHLY) {
                                item.monthlyAmount
                            } else {
                                item.yearlyAmount
                            }
                            CategoryBreakdownRow(
                                item = item,
                                formattedAmount = SubscriptionCalculator.formatMoney(
                                    amount,
                                    settings.baseCurrency
                                ),
                                selected = isSelected,
                                onClick = {
                                    highlightedCategory = if (isSelected) null else item.category
                                }
                            )
                        }
                    }
                }
            }

            item(key = "cycle_card") {
                MinimalCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "按计费周期分布",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        summary.cycleBreakdowns.forEach { cycleItem ->
                            val amount = if (period == AnalyticsPeriod.MONTHLY) {
                                cycleItem.monthlyAmount
                            } else {
                                cycleItem.yearlyAmount
                            }
                            val ratio = if (totalAmount > 0.0) {
                                (amount / totalAmount).toFloat().coerceIn(0f, 1f)
                            } else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cycleItem.cycle.displayName} · ${cycleItem.count} 项",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${SubscriptionCalculator.formatMoney(amount, settings.baseCurrency)} (${(ratio * 100f).roundToInt()}%)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item(key = "currency_card") {
                MinimalCard(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Text(
                        text = "多币种敞口（月均折算）",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        summary.currencyBreakdowns.forEachIndexed { idx, currItem ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = currItem.currency.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${currItem.count} 项订阅",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = SubscriptionCalculator.formatMoney(
                                            currItem.originalMonthlyAmount,
                                            currItem.currency
                                        ) + "/月",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (currItem.currency != settings.baseCurrency) {
                                        Text(
                                            text = "≈ ${SubscriptionCalculator.formatMoney(currItem.convertedMonthlyAmount, settings.baseCurrency)}/月",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (idx < summary.currencyBreakdowns.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            if (topActiveSubscriptions.isNotEmpty()) {
                item(key = "top_subs_card") {
                    MinimalCard(
                        cornerRadius = 22.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text(
                            text = "支出排行 Top ${topActiveSubscriptions.size}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            topActiveSubscriptions.forEachIndexed { idx, sub ->
                                val amount = if (period == AnalyticsPeriod.MONTHLY) {
                                    SubscriptionCalculator.monthlyNormalizedAmount(sub, settings)
                                } else {
                                    SubscriptionCalculator.yearlyNormalizedAmount(sub, settings)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSubscriptionClick(sub) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(22.dp)
                                    )
                                    SubscriptionAvatar(
                                        subscription = sub,
                                        size = 36.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sub.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${sub.category.displayName} · ${sub.cycle.displayName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = SubscriptionCalculator.formatMoney(
                                            amount,
                                            settings.baseCurrency
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryDonutChart(
    breakdowns: List<CategoryBreakdown>,
    highlightedCategory: SubscriptionCategory?,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(breakdowns) {
        sweepProgress.snapTo(0.12f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 150f)
        )
    }

    val progress = sweepProgress.value
    Canvas(modifier = modifier) {
        val strokeWidth = 24.dp.toPx()
        val inset = strokeWidth / 2f + 4.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        if (breakdowns.isEmpty()) return@Canvas

        val maxDrawAngle = 360f * progress
        val gapDegrees = if (breakdowns.size > 1) 3.5f else 0f
        var accumulatedAngle = 0f

        breakdowns.forEach { item ->
            if (accumulatedAngle >= maxDrawAngle) return@forEach
            val rawSweep = item.percentage * 360f
            val visibleRaw = (maxDrawAngle - accumulatedAngle).coerceAtMost(rawSweep)
            val sweep = (visibleRaw - gapDegrees).coerceAtLeast(1.5f)
            val isHighlighted = highlightedCategory == null || highlightedCategory == item.category
            val color = Color(item.category.colorHex).copy(alpha = if (isHighlighted) 1f else 0.28f)
            val activeStroke = if (highlightedCategory == item.category) strokeWidth + 4.dp.toPx() else strokeWidth

            drawArc(
                color = color,
                startAngle = -90f + accumulatedAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = activeStroke, cap = StrokeCap.Round)
            )
            accumulatedAngle += rawSweep
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    item: CategoryBreakdown,
    formattedAmount: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val catColor = Color(item.category.colorHex)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) catColor.copy(alpha = 0.09f) else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.category.iconVector(),
                    contentDescription = null,
                    tint = catColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.category.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${item.count} 项订阅",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${(item.percentage * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = catColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        LinearProgressIndicator(
            progress = { item.percentage.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = catColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
