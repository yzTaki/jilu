package com.yztaki.jilu.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.domain.ScheduledCharge
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.components.EmptyStateCard
import com.yztaki.jilu.ui.components.FrostedCircleButton
import com.yztaki.jilu.ui.components.FrostedProgressProfilePill
import com.yztaki.jilu.ui.components.SubscriptionAvatar
import com.yztaki.jilu.ui.components.SwipeableSubscriptionGroupRow
import com.yztaki.jilu.ui.components.springClickable
import com.yztaki.jilu.ui.theme.AccentOrange
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun UpcomingScreen(
    uiState: SubscriptionUiState,
    onSubscriptionClick: (Subscription) -> Unit,
    onEditSubscription: (Subscription) -> Unit = {},
    onTogglePauseResume: (Subscription) -> Unit = {},
    onAddClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.summary
    val settings = uiState.settings
    val today = uiState.today
    val bgColor = MaterialTheme.colorScheme.background
    var revealedSwipeKey by remember { mutableStateOf<String?>(null) }

    val upcoming7DayDates = remember(today) {
        (0L..6L).map { today.plusDays(it) }
    }
    val next7RenewalDateSet = remember(summary.upcomingWithin7Days) {
        summary.upcomingWithin7Days.map { it.billingDate }.toSet()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item(key = "hero_and_remaining_card") {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Deep midnight-navy radial + vertical glow fading seamlessly into the page background
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(355.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF060E1C),
                                0.35f to Color(0xFF102A52),
                                0.68f to Color(0xFF0B1C38),
                                0.88f to Color(0xFF091322),
                                1.0f to bgColor
                            )
                        )
                ) {
                    // Subtle ambient blue spotlight glow behind the hero area
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2864B8).copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.58f, size.height * 0.42f),
                                radius = size.width * 0.72f
                            ),
                            center = Offset(size.width * 0.58f, size.height * 0.42f),
                            radius = size.width * 0.72f
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(Modifier.height(10.dp))

                    // Top bar: "即将到来" + (5/6 & Profile pill) + (+)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "即将到来",
                            fontSize = 31.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (-0.5).sp
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FrostedProgressProfilePill(
                                paidCount = summary.currentMonthPaidCount,
                                totalCount = summary.currentMonthChargeCount,
                                onClick = onOpenSettings
                            )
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

                    Spacer(Modifier.height(26.dp))

                    // Next renewal spotlight
                    SpotlightRenewalSection(
                        spotlight = summary.nextSpotlightCharge,
                        today = today,
                        settings = settings,
                        onSubscriptionClick = onSubscriptionClick
                    )

                    Spacer(Modifier.height(26.dp))

                    // 7-day rolling week strip with Saturday | Sunday divider
                    RollingSevenDayStrip(
                        dates = upcoming7DayDates,
                        today = today,
                        renewalDates = next7RenewalDateSet,
                        onClick = onOpenCalendar
                    )

                    Spacer(Modifier.height(20.dp))

                    // Overlapping "十二月剩余" card with dot-matrix mini calendar
                    MonthlyRemainingCard(
                        today = today,
                        remainingAmount = summary.currentMonthRemainingTotal,
                        monthTotalAmount = summary.currentMonthActualTotal,
                        renewalDaysInMonth = summary.currentMonthRenewalDays,
                        settings = settings,
                        onClick = onOpenCalendar
                    )
                }
            }
        }

        if (summary.upcomingBuckets.isEmpty()) {
            item(key = "empty_upcoming") {
                EmptyStateCard(
                    icon = Icons.Rounded.EventAvailable,
                    title = "暂无即将到来的续费",
                    subtitle = "点击右上角 + 录入你的月付或年付订阅，系统会自动按时间整理续费清单",
                    actionLabel = "添加第一项订阅",
                    onAction = onAddClick,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp)
                )
            }
        } else {
            items(
                items = summary.upcomingBuckets,
                key = { "bucket-${it.title}" }
            ) { bucket ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = spring(stiffness = 420f),
                            placementSpec = spring(dampingRatio = 0.78f, stiffness = 380f),
                            fadeOutSpec = spring(stiffness = 420f)
                        )
                        .padding(horizontal = 18.dp)
                        .padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = bucket.title,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .animateContentSize(
                                animationSpec = spring(dampingRatio = 0.82f, stiffness = 380f)
                            )
                    ) {
                        Column {
                            bucket.items.forEachIndexed { idx, charge ->
                                val rowKey = "up-${charge.subscription.id}-${charge.billingDate}"
                                key(rowKey) {
                                    SwipeableSubscriptionGroupRow(
                                        subscription = charge.subscription,
                                        subtitle = SubscriptionCalculator.formatRenewalSubtitle(
                                            charge.billingDate,
                                            today
                                        ),
                                        settings = settings,
                                        isRevealed = revealedSwipeKey == rowKey,
                                        onRevealChange = { open ->
                                            revealedSwipeKey = if (open) rowKey else if (revealedSwipeKey == rowKey) null else revealedSwipeKey
                                        },
                                        onClick = { onSubscriptionClick(charge.subscription) },
                                        onEdit = onEditSubscription,
                                        onTogglePauseResume = onTogglePauseResume
                                    )
                                    if (idx < bucket.items.lastIndex) {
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
}

@Composable
private fun SpotlightRenewalSection(
    spotlight: ScheduledCharge?,
    today: LocalDate,
    settings: AppSettings,
    onSubscriptionClick: (Subscription) -> Unit
) {
    if (spotlight == null) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "当前没有待续费项目",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "添加活跃订阅后，这里会提示最近一笔续费",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.68f)
            )
        }
        return
    }

    val sub = spotlight.subscription
    val dateLabel = when {
        spotlight.billingDate == today -> "今天"
        spotlight.billingDate.year == today.year ->
            "${spotlight.billingDate.monthValue}月${spotlight.billingDate.dayOfMonth}日"
        else ->
            "${spotlight.billingDate.year}年${spotlight.billingDate.monthValue}月${spotlight.billingDate.dayOfMonth}日"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(
                pressedScale = 0.975f,
                onClick = { onSubscriptionClick(sub) }
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${sub.name} 将于 $dateLabel\n续费",
                fontSize = 23.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            val priceText = SubscriptionCalculator.formatMoney(sub.amount, sub.currency)
            val extraEquiv = if (sub.currency != settings.baseCurrency) {
                "（≈${SubscriptionCalculator.formatMoney(spotlight.convertedAmount, settings.baseCurrency, compact = true)}）"
            } else ""
            Text(
                text = "$priceText$extraEquiv · ${sub.cycle.subscriptionLabel}",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.72f)
            )
        }

        SubscriptionAvatar(
            subscription = sub,
            size = 76.dp
        )
    }
}

@Composable
private fun RollingSevenDayStrip(
    dates: List<LocalDate>,
    today: LocalDate,
    renewalDates: Set<LocalDate>,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(pressedScale = 0.975f, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        dates.forEachIndexed { index, date ->
            val isToday = date == today
            val hasRenewal = date in renewalDates
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = SubscriptionCalculator.chineseWeekdayShort(date.dayOfWeek),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.55f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isToday) AccentOrange else Color.Transparent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasRenewal) Color.White.copy(alpha = 0.85f) else Color.Transparent
                        )
                )
            }

            // Week divider line between Saturday and Sunday matching Screenshot 1
            if (index < dates.lastIndex && date.dayOfWeek == DayOfWeek.SATURDAY) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(Color.White.copy(alpha = 0.22f))
                )
            }
        }
    }
}

@Composable
private fun MonthlyRemainingCard(
    today: LocalDate,
    remainingAmount: Double,
    monthTotalAmount: Double,
    renewalDaysInMonth: Set<Int>,
    settings: AppSettings,
    onClick: () -> Unit
) {
    val monthTitle = "${SubscriptionCalculator.chineseMonthName(today.monthValue)}剩余"
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val cardColor = if (isDark) {
        Color(0xFF1A1E28)
    } else {
        Color(0xFFF9FAFC)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .springClickable(
                pressedScale = 0.972f,
                showIndication = true,
                onClick = onClick
            ),
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 12.dp, top = 18.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(AccentOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = SubscriptionCalculator.formatMoney(
                        remainingAmount,
                        settings.baseCurrency
                    ),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.5).sp
                )

                val budgetText = settings.monthlyBudget?.takeIf { it > 0.0 }?.let { budget ->
                    " · 预算 ${SubscriptionCalculator.formatMoney(budget, settings.baseCurrency, compact = true)}"
                }.orEmpty()
                Text(
                    text = "总额 ${SubscriptionCalculator.formatMoney(monthTotalAmount, settings.baseCurrency)}$budgetText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MiniMonthDotMatrix(
                    yearMonth = YearMonth.from(today),
                    todayDay = today.dayOfMonth,
                    renewalDays = renewalDaysInMonth,
                    isDark = isDark
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "打开完整扣费日历",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniMonthDotMatrix(
    yearMonth: YearMonth,
    todayDay: Int,
    renewalDays: Set<Int>,
    isDark: Boolean
) {
    val firstDayOffset = yearMonth.atDay(1).dayOfWeek.value - 1 // Mon=0..Sun=6
    val totalDays = yearMonth.lengthOfMonth()
    val rows = (firstDayOffset + totalDays + 6) / 7

    val normalDotColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFFC8CCD4)
    val renewalDotColor = if (isDark) Color.White else Color(0xFF1C1C1E)

    Canvas(
        modifier = Modifier
            .width(104.dp)
            .height((rows * 13).dp)
    ) {
        val colSpacing = size.width / 7f
        val rowSpacing = size.height / rows.toFloat()
        val radius = 2.9.dp.toPx()

        for (day in 1..totalDays) {
            val cell = firstDayOffset + day - 1
            val col = cell % 7
            val row = cell / 7
            val cx = col * colSpacing + colSpacing / 2f
            val cy = row * rowSpacing + rowSpacing / 2f

            val color = when {
                day == todayDay -> AccentOrange
                day in renewalDays -> renewalDotColor
                else -> normalDotColor
            }
            drawCircle(
                color = color,
                radius = if (day == todayDay || day in renewalDays) radius * 1.12f else radius,
                center = Offset(cx, cy)
            )
        }
    }
}
