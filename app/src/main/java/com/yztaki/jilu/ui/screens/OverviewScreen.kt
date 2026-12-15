package com.yztaki.jilu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.SortOption
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.domain.SubscriptionSummary
import com.yztaki.jilu.ui.StatusFilter
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.components.EmptyStateCard
import com.yztaki.jilu.ui.components.FrostedCircleButton
import com.yztaki.jilu.ui.components.SubscriptionAvatar
import com.yztaki.jilu.ui.components.SwipeableSubscriptionGroupRow
import com.yztaki.jilu.ui.components.formatSubscriptionRowSubtitle
import com.yztaki.jilu.ui.components.springClickable
import com.yztaki.jilu.ui.theme.AccentOrange

@Composable
fun OverviewScreen(
    uiState: SubscriptionUiState,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onCategoryFilterChange: (SubscriptionCategory?) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onSubscriptionClick: (Subscription) -> Unit,
    onEditSubscription: (Subscription) -> Unit = {},
    onTogglePauseResume: (Subscription) -> Unit = {},
    onAddClick: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var statusMenuExpanded by remember { mutableStateOf(false) }
    var revealedSwipeId by remember { mutableStateOf<String?>(null) }

    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.red < 0.2f
    val activeSubscriptions = remember(uiState.subscriptions) {
        uiState.subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item(key = "top_header_and_bento") {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Warm taupe-gray ambient top wash matching Screenshot 2
                val topGradient = if (isDark) {
                    Brush.verticalGradient(
                        0.0f to Color(0xFF23252E),
                        0.55f to Color(0xFF151820),
                        1.0f to bgColor
                    )
                } else {
                    Brush.verticalGradient(
                        0.0f to Color(0xFF6B6862),
                        0.45f to Color(0xFFA6A39E),
                        0.82f to Color(0xFFDDDCD9),
                        1.0f to bgColor
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(215.dp)
                        .background(topGradient)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(Modifier.height(10.dp))

                    // Header row: "订阅" + Profile circle + Add circle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "订阅",
                            fontSize = 31.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FrostedCircleButton(
                                onClick = onOpenSettings,
                                contentDescription = "设置与更新"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = "设置与更新",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            FrostedCircleButton(
                                onClick = onAddClick,
                                contentDescription = "添加订阅"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "添加订阅",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Two-column Bento Summary Cards
                    BentoSummaryRow(
                        summary = uiState.summary,
                        settings = uiState.settings,
                        activeSubscriptions = activeSubscriptions,
                        onOpenAnalytics = onOpenAnalytics
                    )
                }
            }
        }

        item(key = "section_toolbar") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(top = 18.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { statusMenuExpanded = true }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val headerLabel = when (uiState.statusFilter) {
                                StatusFilter.ALL -> "所有订阅"
                                StatusFilter.ACTIVE -> "活跃订阅"
                                StatusFilter.PAUSED -> "已暂停订阅"
                                StatusFilter.CANCELLED -> "已取消订阅"
                            }
                            Text(
                                text = headerLabel,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "筛选状态",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = statusMenuExpanded,
                            onDismissRequest = { statusMenuExpanded = false }
                        ) {
                            StatusFilter.entries.forEach { filter ->
                                val count = when (filter) {
                                    StatusFilter.ALL -> uiState.subscriptions.size
                                    StatusFilter.ACTIVE -> uiState.summary.activeCount
                                    StatusFilter.PAUSED -> uiState.summary.pausedCount
                                    StatusFilter.CANCELLED -> uiState.summary.cancelledCount
                                }
                                DropdownMenuItem(
                                    text = { Text("${filter.label} ($count)") },
                                    trailingIcon = if (uiState.statusFilter == filter) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        onStatusFilterChange(filter)
                                        statusMenuExpanded = false
                                    }
                                )
                            }
                        }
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
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = "排序方式",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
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

                AnimatedVisibility(visible = searchExpanded || uiState.searchQuery.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("搜索名称、分类、支付方式或备注") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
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
                                items(usedCategories) { cat ->
                                    FilterChip(
                                        selected = uiState.selectedCategory == cat,
                                        onClick = {
                                            onCategoryFilterChange(
                                                if (uiState.selectedCategory == cat) null else cat
                                            )
                                        },
                                        label = { Text(cat.displayName) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.filteredSubscriptions.isEmpty()) {
            item(key = "empty_list") {
                val hasFilters = uiState.searchQuery.isNotBlank() ||
                    uiState.statusFilter != StatusFilter.ALL ||
                    uiState.selectedCategory != null
                EmptyStateCard(
                    icon = Icons.Rounded.CreditCard,
                    title = if (hasFilters) "没有匹配的订阅" else "还没有记录任何订阅",
                    subtitle = if (hasFilters) {
                        "点击“所有订阅 >”或清除搜索条件查看全部项目"
                    } else {
                        "点击右上角 + 添加你的第一项订阅"
                    },
                    actionLabel = if (hasFilters) "重置筛选" else "添加订阅",
                    onAction = {
                        if (hasFilters) {
                            onSearchQueryChange("")
                            onStatusFilterChange(StatusFilter.ALL)
                            onCategoryFilterChange(null)
                        } else {
                            onAddClick()
                        }
                    },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        } else {
            item(key = "grouped_subscriptions_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .animateContentSize(
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
                        )
                ) {
                    Column {
                        uiState.filteredSubscriptions.forEachIndexed { idx, sub ->
                            key(sub.id) {
                                SwipeableSubscriptionGroupRow(
                                    subscription = sub,
                                    subtitle = formatSubscriptionRowSubtitle(sub, uiState.today),
                                    settings = uiState.settings,
                                    isRevealed = revealedSwipeId == sub.id,
                                    onRevealChange = { open ->
                                        revealedSwipeId = if (open) sub.id else if (revealedSwipeId == sub.id) null else revealedSwipeId
                                    },
                                    onClick = { onSubscriptionClick(sub) },
                                    onEdit = onEditSubscription,
                                    onTogglePauseResume = onTogglePauseResume
                                )
                                if (idx < uiState.filteredSubscriptions.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 71.dp, end = 16.dp),
                                        thickness = 0.6.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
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
private fun BentoSummaryRow(
    summary: SubscriptionSummary,
    settings: AppSettings,
    activeSubscriptions: List<Subscription>,
    onOpenAnalytics: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Bento Card: 月均支出 & 年均支出 (tapping opens Analytics)
        Surface(
            modifier = Modifier
                .weight(1.16f)
                .fillMaxHeight()
                .springClickable(
                    pressedScale = 0.968f,
                    showIndication = true,
                    onClick = onOpenAnalytics
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(AccentOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = "月均支出",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = SubscriptionCalculator.formatMoney(
                            summary.monthlyNormalizedTotal,
                            settings.baseCurrency
                        ),
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        letterSpacing = (-0.5).sp
                    )
                }

                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "年均支出",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = SubscriptionCalculator.formatMoney(
                            summary.yearlyNormalizedTotal,
                            settings.baseCurrency
                        ),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        letterSpacing = (-0.3).sp
                    )
                }
            }
        }

        // Right Bento Card: Clustered icon bubbles + "5 个活跃 订阅"
        Surface(
            modifier = Modifier
                .weight(0.84f)
                .fillMaxHeight()
                .springClickable(
                    pressedScale = 0.968f,
                    showIndication = true,
                    onClick = onOpenAnalytics
                ),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                ActiveBubbleCollage(
                    subscriptions = activeSubscriptions.take(5),
                    ringColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                )

                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            ) {
                                append(summary.activeCount.toString())
                            }
                            withStyle(
                                SpanStyle(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            ) {
                                append(" 个活跃")
                            }
                        }
                    )
                    Text(
                        text = "订阅",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private data class BubblePlacement(
    val offsetX: Dp,
    val offsetY: Dp,
    val size: Dp
)

private val bubblePlacements = listOf(
    BubblePlacement((-16).dp, (-10).dp, 38.dp),
    BubblePlacement(22.dp, (-2).dp, 28.dp),
    BubblePlacement((-2).dp, 20.dp, 34.dp),
    BubblePlacement(24.dp, 24.dp, 22.dp),
    BubblePlacement(8.dp, (-22).dp, 20.dp)
)

@Composable
private fun ActiveBubbleCollage(
    subscriptions: List<Subscription>,
    ringColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        subscriptions.forEachIndexed { index, sub ->
            val slot = bubblePlacements.getOrElse(index) { bubblePlacements.last() }
            SubscriptionAvatar(
                subscription = sub,
                size = slot.size,
                ringBorderColor = ringColor,
                modifier = Modifier.offset(x = slot.offsetX, y = slot.offsetY)
            )
        }
    }
}
