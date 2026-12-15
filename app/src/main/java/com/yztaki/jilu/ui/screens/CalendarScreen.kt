package com.yztaki.jilu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.domain.ScheduledCharge
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.components.EmptyStateCard
import com.yztaki.jilu.ui.components.MinimalCard
import com.yztaki.jilu.ui.components.StatusPill
import com.yztaki.jilu.ui.components.SubscriptionAvatar
import com.yztaki.jilu.ui.components.springClickable
import com.yztaki.jilu.ui.theme.AccentAmber
import com.yztaki.jilu.ui.theme.AccentCoral
import com.yztaki.jilu.ui.theme.AccentEmerald
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val weekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")
private val dayMonthFormatter = DateTimeFormatter.ofPattern("M月d日")

@Composable
fun CalendarScreen(
    uiState: SubscriptionUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpCurrentMonth: () -> Unit,
    onToggleDate: (LocalDate) -> Unit,
    onSubscriptionClick: (Subscription) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val chargesByDate = remember(uiState.selectedMonthCharges) {
        uiState.selectedMonthCharges.groupBy { it.billingDate }
    }
    val monthTotal = remember(uiState.selectedMonthCharges) {
        uiState.selectedMonthCharges.sumOf { it.convertedAmount }
    }
    val displayedCharges = remember(uiState.selectedMonthCharges, uiState.selectedCalendarDate) {
        val date = uiState.selectedCalendarDate
        if (date != null) {
            uiState.selectedMonthCharges.filter { it.billingDate == date }
        } else {
            uiState.selectedMonthCharges
        }
    }
    val isCurrentMonth = uiState.selectedMonth == YearMonth.from(uiState.today)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "calendar_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                            text = "扣费日历",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "按日期查看每月实扣与即将到期时间线",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!isCurrentMonth) {
                    TextButton(onClick = onJumpCurrentMonth) {
                        Text("回到本月")
                    }
                }
            }
        }

        item(key = "calendar_card") {
            MinimalCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPreviousMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "上个月"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${uiState.selectedMonth.year}年${uiState.selectedMonth.monthValue}月",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "预计实扣 ${SubscriptionCalculator.formatMoney(monthTotal, uiState.settings.baseCurrency)} · ${uiState.selectedMonthCharges.size} 笔",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "下个月"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayLabels.forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                AnimatedContent(
                    targetState = uiState.selectedMonth,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val slideSpring = spring<androidx.compose.ui.unit.IntOffset>(
                            dampingRatio = 0.82f,
                            stiffness = 400f
                        )
                        if (forward) {
                            (slideInHorizontally(slideSpring) { it / 3 } + fadeIn(spring(stiffness = 500f))) togetherWith
                                (slideOutHorizontally(slideSpring) { -it / 3 } + fadeOut(spring(stiffness = 500f)))
                        } else {
                            (slideInHorizontally(slideSpring) { -it / 3 } + fadeIn(spring(stiffness = 500f))) togetherWith
                                (slideOutHorizontally(slideSpring) { it / 3 } + fadeOut(spring(stiffness = 500f)))
                        } using SizeTransform(clip = true)
                    },
                    label = "calendarMonthSlide"
                ) { animatedMonth ->
                    val monthChargesForGrid = if (animatedMonth == uiState.selectedMonth) {
                        chargesByDate
                    } else {
                        emptyMap()
                    }
                    MonthCalendarGrid(
                        yearMonth = animatedMonth,
                        today = uiState.today,
                        selectedDate = uiState.selectedCalendarDate,
                        chargesByDate = monthChargesForGrid,
                        onDateClick = onToggleDate
                    )
                }
            }
        }

        item(key = "timeline_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val selectedDate = uiState.selectedCalendarDate
                Text(
                    text = if (selectedDate != null) {
                        "${selectedDate.format(dayMonthFormatter)} 扣费明细"
                    } else {
                        "${uiState.selectedMonth.monthValue}月 扣费时间线"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (selectedDate != null) {
                    AssistChip(
                        onClick = { onToggleDate(selectedDate) },
                        label = { Text("查看整月") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                } else {
                    Text(
                        text = "${displayedCharges.size} 笔",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (displayedCharges.isEmpty()) {
            item(key = "calendar_empty") {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = if (uiState.selectedCalendarDate != null) "当天无扣费计划" else "本月无扣费计划",
                    subtitle = "只有“生效中”的订阅会出现在扣费日历与时间线中"
                )
            }
        } else {
            items(
                items = displayedCharges,
                key = { "cal-${it.subscription.id}-${it.billingDate}" }
            ) { charge ->
                Box(
                    modifier = Modifier.animateItem(
                        fadeInSpec = spring(stiffness = 450f),
                        placementSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
                        fadeOutSpec = spring(stiffness = 450f)
                    )
                ) {
                    TimelineChargeCard(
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

@Composable
private fun MonthCalendarGrid(
    yearMonth: YearMonth,
    today: LocalDate,
    selectedDate: LocalDate?,
    chargesByDate: Map<LocalDate, List<ScheduledCharge>>,
    onDateClick: (LocalDate) -> Unit
) {
    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value - 1 // Monday = 1 -> 0 blanks
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIndex = row * 7 + col
                    val dayNumber = cellIndex - leadingBlanks + 1
                    if (dayNumber !in 1..daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val date = yearMonth.atDay(dayNumber)
                        val dayCharges = chargesByDate[date].orEmpty()
                        val isToday = date == today
                        val isSelected = date == selectedDate
                        CalendarDayCell(
                            dayNumber = dayNumber,
                            isToday = isToday,
                            isSelected = isSelected,
                            charges = dayCharges,
                            onClick = { onDateClick(date) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    dayNumber: Int,
    isToday: Boolean,
    isSelected: Boolean,
    charges: List<ScheduledCharge>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasCharges = charges.isNotEmpty()
    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hasCharges -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .aspectRatio(0.95f)
            .springClickable(pressedScale = 0.88f, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .let {
                if (isToday && !isSelected) {
                    it.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    it
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isToday || isSelected || hasCharges) FontWeight.Bold else FontWeight.Normal,
                color = textColor
            )
            Spacer(Modifier.height(3.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                charges.take(3).forEach { charge ->
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) Color.White else Color(charge.subscription.brandColorHex)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineChargeCard(
    charge: ScheduledCharge,
    today: LocalDate,
    settings: AppSettings,
    onClick: () -> Unit
) {
    val daysDiff = ChronoUnit.DAYS.between(today, charge.billingDate)
    val isPast = daysDiff < 0L
    val statusText = when {
        isPast -> "本月已扣"
        else -> SubscriptionCalculator.formatCountdown(daysDiff)
    }
    val statusColor = when {
        isPast -> AccentEmerald
        daysDiff <= 1L -> AccentCoral
        daysDiff <= 5L -> AccentAmber
        else -> MaterialTheme.colorScheme.primary
    }

    MinimalCard(
        onClick = onClick,
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.width(52.dp)
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${charge.billingDate.monthValue}月",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = charge.billingDate.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            SubscriptionAvatar(
                subscription = charge.subscription,
                size = 40.dp
            )

            Spacer(Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = charge.subscription.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = statusText,
                        containerColor = statusColor.copy(alpha = 0.12f),
                        contentColor = statusColor
                    )
                    Text(
                        text = charge.subscription.cycle.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = SubscriptionCalculator.formatMoney(
                        charge.convertedAmount,
                        settings.baseCurrency
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (charge.subscription.currency != settings.baseCurrency) {
                    Text(
                        text = SubscriptionCalculator.formatMoney(
                            charge.originalAmount,
                            charge.subscription.currency,
                            compact = true
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
