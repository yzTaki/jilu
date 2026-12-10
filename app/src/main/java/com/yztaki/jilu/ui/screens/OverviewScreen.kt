package com.yztaki.jilu.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.BillingCycle
import com.yztaki.jilu.data.model.SortOption
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.domain.ScheduledCharge
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.domain.SubscriptionSummary
import com.yztaki.jilu.ui.StatusFilter
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.components.BrandAvatar
import com.yztaki.jilu.ui.components.EmptyStateCard
import com.yztaki.jilu.ui.components.MinimalCard
import com.yztaki.jilu.ui.components.StatusPill
import com.yztaki.jilu.ui.theme.AccentAmber
import com.yztaki.jilu.ui.theme.AccentCoral
import com.yztaki.jilu.ui.theme.AccentEmerald
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val shortDateFormatter = DateTimeFormatter.ofPattern("M月d日")

@Composable
fun OverviewScreen(
    uiState: SubscriptionUiState,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCategoryFilterChange: (SubscriptionCategory?) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onSubscriptionClick: (Subscription) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "记录",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.today.year}年${uiState.today.monthValue}月 · 清晰掌控每笔定期订阅",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded && uiState.searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        }
                    }) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "搜索订阅",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "排序方式",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayName) },
                                    trailingIcon = if (uiState.sortOption == option) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        onSortOptionChange(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "search_bar") {
            AnimatedVisibility(visible = searchExpanded || uiState.searchQuery.isNotEmpty()) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("搜索名称、分类、支付方式或备注") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清除")
                            }
                        }
                    } else null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    )
                )
            }
        }

        item(key = "hero_summary") {
            HeroSummaryCard(
                summary = uiState.summary,
                settings = uiState.settings
            )
        }

        if (uiState.summary.upcomingWithin7Days.isNotEmpty()) {
            item(key = "upcoming_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "7 天内即将扣费",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.summary.upcomingWithin7Days.size} 笔",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = uiState.summary.upcomingWithin7Days,
                            key = { "up-${it.subscription.id}-${it.billingDate}" }
                        ) { charge ->
                            UpcomingChargeMiniCard(
                                charge = charge,
                                today = uiState.today,
                                settings = uiState.settings,
                                onClick = { onSubscriptionClick(charge.subscription) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StatusFilter.entries) { filter ->
                        val count = when (filter) {
                            StatusFilter.ALL -> uiState.subscriptions.size
                            StatusFilter.ACTIVE -> uiState.summary.activeCount
                            StatusFilter.PAUSED -> uiState.summary.pausedCount
                            StatusFilter.CANCELLED -> uiState.summary.cancelledCount
                        }
                        FilterChip(
                            selected = uiState.statusFilter == filter,
                            onClick = { onStatusFilterChange(filter) },
                            label = { Text("${filter.label} ($count)") },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                val usedCategories = remember(uiState.subscriptions) {
                    uiState.subscriptions.map { it.category }.distinct()
                }
                if (usedCategories.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = uiState.selectedCategory == null,
                                onClick = { onCategoryFilterChange(null) },
                                label = { Text("全部分类") },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                        items(usedCategories) { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = {
                                    onCategoryFilterChange(
                                        if (uiState.selectedCategory == category) null else category
                                    )
                                },
                                label = { Text(category.displayName) },
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.filteredSubscriptions.isEmpty()) {
            item(key = "empty") {
                val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
                    uiState.statusFilter != StatusFilter.ALL ||
                    uiState.selectedCategory != null
                EmptyStateCard(
                    icon = Icons.Rounded.CreditCard,
                    title = if (hasActiveFilters) "没有匹配的订阅" else "还没有添加订阅",
                    subtitle = if (hasActiveFilters) {
                        "试试调整筛选条件或清除搜索关键词"
                    } else {
                        "点击右下角按钮，记录你的第一项月付或年付订阅"
                    },
                    actionLabel = if (hasActiveFilters) "清除筛选" else "添加订阅",
                    onAction = {
                        if (hasActiveFilters) {
                            onSearchQueryChange("")
                            onStatusFilterChange(StatusFilter.ALL)
                            onCategoryFilterChange(null)
                        } else {
                            onAddClick()
                        }
                    }
                )
            }
        } else {
            items(
                items = uiState.filteredSubscriptions,
                key = { it.id }
            ) { subscription ->
                SubscriptionRowCard(
                    subscription = subscription,
                    settings = uiState.settings,
                    today = uiState.today,
                    onClick = { onSubscriptionClick(subscription) }
                )
            }
        }
    }
}

@Composable
private fun HeroSummaryCard(
    summary: SubscriptionSummary,
    settings: AppSettings
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFF1E2B58),
            Color(0xFF2D4696),
            Color(0xFF3B5BDB)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "月均折算支出",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = SubscriptionCalculator.formatMoney(
                            summary.monthlyNormalizedTotal,
                            settings.baseCurrency
                        ),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "基准 ${settings.baseCurrency.name}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMetricPill(
                    label = "年度预计",
                    value = SubscriptionCalculator.formatMoney(
                        summary.yearlyNormalizedTotal,
                        settings.baseCurrency,
                        compact = true
                    ),
                    modifier = Modifier.weight(1f)
                )
                HeroMetricPill(
                    label = "本月实扣",
                    value = SubscriptionCalculator.formatMoney(
                        summary.currentMonthActualTotal,
                        settings.baseCurrency,
                        compact = true
                    ),
                    modifier = Modifier.weight(1f)
                )
                HeroMetricPill(
                    label = "生效订阅",
                    value = "${summary.activeCount} 项",
                    modifier = Modifier.weight(0.75f)
                )
            }

            val budget = settings.monthlyBudget
            if (budget != null && budget > 0.0) {
                val ratio = (summary.monthlyNormalizedTotal / budget).toFloat()
                val progress = ratio.coerceIn(0f, 1f)
                val barColor = when {
                    ratio > 1.0f -> AccentCoral
                    ratio > 0.85f -> AccentAmber
                    else -> AccentEmerald
                }
                val statusText = if (ratio > 1.0f) {
                    "超出预算 ${SubscriptionCalculator.formatMoney(summary.monthlyNormalizedTotal - budget, settings.baseCurrency, compact = true)}"
                } else {
                    "剩余预算 ${SubscriptionCalculator.formatMoney(budget - summary.monthlyNormalizedTotal, settings.baseCurrency, compact = true)}"
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "月度预算 ${SubscriptionCalculator.formatMoney(budget, settings.baseCurrency, compact = true)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (ratio > 1.0f) Color(0xFFFECACA) else Color.White
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = barColor,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.13f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.72f),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpcomingChargeMiniCard(
    charge: ScheduledCharge,
    today: LocalDate,
    settings: AppSettings,
    onClick: () -> Unit
) {
    val days = java.time.temporal.ChronoUnit.DAYS.between(today, charge.billingDate)
    val urgent = days <= 1L
    MinimalCard(
        modifier = Modifier.width(156.dp),
        onClick = onClick,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandAvatar(
                label = charge.subscription.badgeLabel,
                colorHex = charge.subscription.brandColorHex,
                size = 34.dp,
                cornerRadius = 10.dp
            )
            StatusPill(
                text = SubscriptionCalculator.formatCountdown(days),
                containerColor = if (urgent) AccentCoral.copy(alpha = 0.14f) else AccentAmber.copy(alpha = 0.14f),
                contentColor = if (urgent) AccentCoral else AccentAmber
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = charge.subscription.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = SubscriptionCalculator.formatMoney(charge.convertedAmount, settings.baseCurrency),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = charge.billingDate.format(shortDateFormatter),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SubscriptionRowCard(
    subscription: Subscription,
    settings: AppSettings,
    today: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = subscription.status == SubscriptionStatus.ACTIVE
    val nextDate = SubscriptionCalculator.nextBillingDate(subscription, today)
    val daysUntil = SubscriptionCalculator.daysUntilNextBilling(subscription, today)
    val monthlyEquiv = SubscriptionCalculator.monthlyNormalizedAmount(subscription, settings)
    val showConvertedSub = subscription.currency != settings.baseCurrency || subscription.cycle != BillingCycle.MONTHLY

    MinimalCard(
        modifier = modifier,
        onClick = onClick,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandAvatar(
                label = subscription.badgeLabel,
                colorHex = subscription.brandColorHex,
                dimmed = !isActive
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isActive) {
                        StatusPill(
                            text = subscription.status.displayName,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val metaParts = buildList {
                    add(subscription.category.displayName)
                    add(subscription.cycle.displayName)
                    if (subscription.paymentMethod.isNotBlank()) add(subscription.paymentMethod)
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (isActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "下次 ${nextDate.format(shortDateFormatter)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val badgeColor = when {
                            daysUntil <= 1L -> AccentCoral
                            daysUntil <= 5L -> AccentAmber
                            else -> MaterialTheme.colorScheme.primary
                        }
                        StatusPill(
                            text = SubscriptionCalculator.formatCountdown(daysUntil),
                            containerColor = badgeColor.copy(alpha = 0.12f),
                            contentColor = badgeColor
                        )
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = SubscriptionCalculator.formatMoney(
                        subscription.amount,
                        subscription.currency,
                        compact = true
                    ) + subscription.cycle.shortUnit,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (showConvertedSub) {
                    Text(
                        text = "≈ ${SubscriptionCalculator.formatMoney(monthlyEquiv, settings.baseCurrency, compact = true)}/月",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
