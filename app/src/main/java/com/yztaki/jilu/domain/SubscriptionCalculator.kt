package com.yztaki.jilu.domain

import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.BillingCycle
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import java.text.DecimalFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

data class ScheduledCharge(
    val subscription: Subscription,
    val billingDate: LocalDate,
    val originalAmount: Double,
    val convertedAmount: Double
)

data class UpcomingBucket(
    val title: String,
    val items: List<ScheduledCharge>
)

data class CategoryBreakdown(
    val category: SubscriptionCategory,
    val monthlyAmount: Double,
    val yearlyAmount: Double,
    val percentage: Float,
    val count: Int
)

data class CycleBreakdown(
    val cycle: BillingCycle,
    val monthlyAmount: Double,
    val yearlyAmount: Double,
    val count: Int
)

data class CurrencyBreakdown(
    val currency: CurrencyCode,
    val originalMonthlyAmount: Double,
    val convertedMonthlyAmount: Double,
    val count: Int
)

data class SubscriptionSummary(
    val monthlyNormalizedTotal: Double,
    val yearlyNormalizedTotal: Double,
    val currentMonthActualTotal: Double,
    val currentMonthRemainingTotal: Double,
    val currentMonthPaidCount: Int,
    val currentMonthChargeCount: Int,
    val currentMonthRenewalDays: Set<Int>,
    val nextSpotlightCharge: ScheduledCharge?,
    val upcomingBuckets: List<UpcomingBucket>,
    val activeCount: Int,
    val pausedCount: Int,
    val cancelledCount: Int,
    val upcomingWithin7Days: List<ScheduledCharge>,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val cycleBreakdowns: List<CycleBreakdown>,
    val currencyBreakdowns: List<CurrencyBreakdown>
)

object SubscriptionCalculator {

    private val twoDecimalFormat = DecimalFormat("#,##0.00")
    private val integerFormat = DecimalFormat("#,##0")
    private val compactDecimalFormat = DecimalFormat("#,##0.##")

    private val chineseMonthNames = arrayOf(
        "一月", "二月", "三月", "四月", "五月", "六月",
        "七月", "八月", "九月", "十月", "十一月", "十二月"
    )

    private val chineseShortWeekdays = arrayOf("一", "二", "三", "四", "五", "六", "日")

    fun chineseMonthName(monthValue: Int): String =
        chineseMonthNames[(monthValue - 1).coerceIn(0, 11)]

    fun chineseWeekdayShort(dayOfWeek: DayOfWeek): String =
        chineseShortWeekdays[(dayOfWeek.value - 1).coerceIn(0, 6)]

    fun convertAmount(
        amount: Double,
        from: CurrencyCode,
        to: CurrencyCode,
        ratesToCny: Map<CurrencyCode, Double>
    ): Double {
        if (from == to) return amount
        val fromRate = ratesToCny[from]?.takeIf { it > 0.0 } ?: from.defaultRateToCny
        val toRate = ratesToCny[to]?.takeIf { it > 0.0 } ?: to.defaultRateToCny
        return amount * fromRate / toRate
    }

    fun monthlyNormalizedAmount(
        subscription: Subscription,
        settings: AppSettings
    ): Double {
        val converted = convertAmount(
            amount = subscription.amount,
            from = subscription.currency,
            to = settings.baseCurrency,
            ratesToCny = settings.effectiveRatesToCny()
        )
        return converted * subscription.cycle.monthlyFactor
    }

    fun yearlyNormalizedAmount(
        subscription: Subscription,
        settings: AppSettings
    ): Double {
        val converted = convertAmount(
            amount = subscription.amount,
            from = subscription.currency,
            to = settings.baseCurrency,
            ratesToCny = settings.effectiveRatesToCny()
        )
        return converted * subscription.cycle.yearlyFactor
    }

    fun nextBillingDate(
        subscription: Subscription,
        referenceDate: LocalDate = LocalDate.now()
    ): LocalDate {
        val anchor = subscription.firstBillingDate
        if (!anchor.isBefore(referenceDate)) return anchor

        return when (subscription.cycle) {
            BillingCycle.WEEKLY -> {
                val days = ChronoUnit.DAYS.between(anchor, referenceDate)
                val weeks = (days + 6L) / 7L
                anchor.plusWeeks(weeks)
            }
            BillingCycle.MONTHLY -> nextMonthSteppedDate(anchor, referenceDate, 1L)
            BillingCycle.QUARTERLY -> nextMonthSteppedDate(anchor, referenceDate, 3L)
            BillingCycle.SEMI_ANNUAL -> nextMonthSteppedDate(anchor, referenceDate, 6L)
            BillingCycle.YEARLY -> nextMonthSteppedDate(anchor, referenceDate, 12L)
        }
    }

    private fun nextMonthSteppedDate(
        anchor: LocalDate,
        referenceDate: LocalDate,
        stepMonths: Long
    ): LocalDate {
        val monthDiff = ChronoUnit.MONTHS.between(
            anchor.withDayOfMonth(1),
            referenceDate.withDayOfMonth(1)
        )
        var step = max(0L, monthDiff / stepMonths)
        while (step > 0L && !anchor.plusMonths((step - 1L) * stepMonths).isBefore(referenceDate)) {
            step--
        }
        var candidate = anchor.plusMonths(step * stepMonths)
        while (candidate.isBefore(referenceDate)) {
            step++
            candidate = anchor.plusMonths(step * stepMonths)
        }
        return candidate
    }

    fun billingDatesInMonth(
        subscription: Subscription,
        yearMonth: YearMonth
    ): List<LocalDate> {
        if (subscription.status != SubscriptionStatus.ACTIVE) return emptyList()
        val monthStart = yearMonth.atDay(1)
        val monthEnd = yearMonth.atEndOfMonth()
        val anchor = subscription.firstBillingDate
        if (anchor.isAfter(monthEnd)) return emptyList()

        val result = mutableListOf<LocalDate>()
        when (subscription.cycle) {
            BillingCycle.WEEKLY -> {
                var weekStep = if (anchor.isBefore(monthStart)) {
                    val days = ChronoUnit.DAYS.between(anchor, monthStart)
                    (days + 6L) / 7L
                } else {
                    0L
                }
                while (true) {
                    val date = anchor.plusWeeks(weekStep)
                    if (date.isAfter(monthEnd)) break
                    if (!date.isBefore(monthStart)) {
                        result.add(date)
                    }
                    weekStep++
                }
            }
            BillingCycle.MONTHLY,
            BillingCycle.QUARTERLY,
            BillingCycle.SEMI_ANNUAL,
            BillingCycle.YEARLY -> {
                val stepMonths = when (subscription.cycle) {
                    BillingCycle.MONTHLY -> 1L
                    BillingCycle.QUARTERLY -> 3L
                    BillingCycle.SEMI_ANNUAL -> 6L
                    BillingCycle.YEARLY -> 12L
                    else -> 1L
                }
                val firstInOrAfterMonth = nextMonthSteppedDate(anchor, monthStart, stepMonths)
                if (!firstInOrAfterMonth.isAfter(monthEnd)) {
                    result.add(firstInOrAfterMonth)
                }
            }
        }
        return result
    }

    fun scheduledChargesInMonth(
        subscriptions: List<Subscription>,
        yearMonth: YearMonth,
        settings: AppSettings
    ): List<ScheduledCharge> {
        val rates = settings.effectiveRatesToCny()
        val charges = mutableListOf<ScheduledCharge>()
        subscriptions
            .filter { it.status == SubscriptionStatus.ACTIVE }
            .forEach { sub ->
                val converted = convertAmount(sub.amount, sub.currency, settings.baseCurrency, rates)
                billingDatesInMonth(sub, yearMonth).forEach { date ->
                    charges.add(
                        ScheduledCharge(
                            subscription = sub,
                            billingDate = date,
                            originalAmount = sub.amount,
                            convertedAmount = converted
                        )
                    )
                }
            }
        return charges.sortedWith(
            compareBy<ScheduledCharge> { it.billingDate }
                .thenByDescending { it.convertedAmount }
                .thenBy { it.subscription.name }
        )
    }

    fun daysUntilNextBilling(
        subscription: Subscription,
        referenceDate: LocalDate = LocalDate.now()
    ): Long {
        val next = nextBillingDate(subscription, referenceDate)
        return ChronoUnit.DAYS.between(referenceDate, next)
    }

    fun buildUpcomingBuckets(
        activeSubscriptions: List<Subscription>,
        settings: AppSettings,
        today: LocalDate
    ): Pair<ScheduledCharge?, List<UpcomingBucket>> {
        if (activeSubscriptions.isEmpty()) return null to emptyList()
        val rates = settings.effectiveRatesToCny()

        val allNextCharges = activeSubscriptions.map { sub ->
            val nextDate = nextBillingDate(sub, today)
            ScheduledCharge(
                subscription = sub,
                billingDate = nextDate,
                originalAmount = sub.amount,
                convertedAmount = convertAmount(sub.amount, sub.currency, settings.baseCurrency, rates)
            )
        }.sortedWith(
            compareBy<ScheduledCharge> { it.billingDate }
                .thenByDescending { it.convertedAmount }
                .thenBy { it.subscription.name }
        )

        val spotlight = allNextCharges.firstOrNull()

        val currentMonth = YearMonth.from(today)
        val endOfCurrentWeek = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val endOfNextWeek = endOfCurrentWeek.plusWeeks(1)

        val grouped = LinkedHashMap<String, MutableList<ScheduledCharge>>()
        for (charge in allNextCharges) {
            val date = charge.billingDate
            val bucketTitle = when {
                date == today -> "今天"
                !date.isAfter(endOfCurrentWeek) -> "本周"
                !date.isAfter(endOfNextWeek) -> "下周"
                YearMonth.from(date) == currentMonth -> "${chineseMonthName(currentMonth.monthValue)}晚些时候"
                else -> {
                    val targetYm = YearMonth.from(date)
                    val monthsAhead = ChronoUnit.MONTHS.between(currentMonth, targetYm)
                    if (monthsAhead <= 11L) {
                        chineseMonthName(date.monthValue)
                    } else {
                        "${date.year}年${chineseMonthName(date.monthValue)}"
                    }
                }
            }
            grouped.getOrPut(bucketTitle) { mutableListOf() }.add(charge)
        }

        val buckets = grouped.map { (title, items) -> UpcomingBucket(title, items) }
        return spotlight to buckets
    }

    fun computeSummary(
        subscriptions: List<Subscription>,
        settings: AppSettings,
        today: LocalDate = LocalDate.now()
    ): SubscriptionSummary {
        val active = subscriptions.filter { it.status == SubscriptionStatus.ACTIVE }
        val pausedCount = subscriptions.count { it.status == SubscriptionStatus.PAUSED }
        val cancelledCount = subscriptions.count { it.status == SubscriptionStatus.CANCELLED }
        val rates = settings.effectiveRatesToCny()

        val monthlyTotal = active.sumOf { monthlyNormalizedAmount(it, settings) }
        val yearlyTotal = active.sumOf { yearlyNormalizedAmount(it, settings) }

        val currentMonthCharges = scheduledChargesInMonth(active, YearMonth.from(today), settings)
        val currentMonthActual = currentMonthCharges.sumOf { it.convertedAmount }
        val currentMonthRemaining = currentMonthCharges
            .filter { !it.billingDate.isBefore(today) }
            .sumOf { it.convertedAmount }
        val currentMonthPaidCount = currentMonthCharges.count { it.billingDate.isBefore(today) }
        val currentMonthRenewalDays = currentMonthCharges.map { it.billingDate.dayOfMonth }.toSet()

        val (spotlight, upcomingBuckets) = buildUpcomingBuckets(active, settings, today)

        val upcomingWithin7Days = active.mapNotNull { sub ->
            val next = nextBillingDate(sub, today)
            val days = ChronoUnit.DAYS.between(today, next)
            if (days in 0L..7L) {
                ScheduledCharge(
                    subscription = sub,
                    billingDate = next,
                    originalAmount = sub.amount,
                    convertedAmount = convertAmount(sub.amount, sub.currency, settings.baseCurrency, rates)
                )
            } else {
                null
            }
        }.sortedWith(compareBy<ScheduledCharge> { it.billingDate }.thenByDescending { it.convertedAmount })

        val categoryBreakdowns = active
            .groupBy { it.category }
            .map { (category, list) ->
                val catMonthly = list.sumOf { monthlyNormalizedAmount(it, settings) }
                val catYearly = list.sumOf { yearlyNormalizedAmount(it, settings) }
                val pct = if (monthlyTotal > 0.0) (catMonthly / monthlyTotal).toFloat() else 0f
                CategoryBreakdown(
                    category = category,
                    monthlyAmount = catMonthly,
                    yearlyAmount = catYearly,
                    percentage = pct,
                    count = list.size
                )
            }
            .sortedByDescending { it.monthlyAmount }

        val cycleBreakdowns = active
            .groupBy { it.cycle }
            .map { (cycle, list) ->
                CycleBreakdown(
                    cycle = cycle,
                    monthlyAmount = list.sumOf { monthlyNormalizedAmount(it, settings) },
                    yearlyAmount = list.sumOf { yearlyNormalizedAmount(it, settings) },
                    count = list.size
                )
            }
            .sortedByDescending { it.monthlyAmount }

        val currencyBreakdowns = active
            .groupBy { it.currency }
            .map { (currency, list) ->
                val origMonthly = list.sumOf { it.amount * it.cycle.monthlyFactor }
                val convMonthly = list.sumOf { monthlyNormalizedAmount(it, settings) }
                CurrencyBreakdown(
                    currency = currency,
                    originalMonthlyAmount = origMonthly,
                    convertedMonthlyAmount = convMonthly,
                    count = list.size
                )
            }
            .sortedByDescending { it.convertedMonthlyAmount }

        return SubscriptionSummary(
            monthlyNormalizedTotal = monthlyTotal,
            yearlyNormalizedTotal = yearlyTotal,
            currentMonthActualTotal = currentMonthActual,
            currentMonthRemainingTotal = currentMonthRemaining,
            currentMonthPaidCount = currentMonthPaidCount,
            currentMonthChargeCount = currentMonthCharges.size,
            currentMonthRenewalDays = currentMonthRenewalDays,
            nextSpotlightCharge = spotlight,
            upcomingBuckets = upcomingBuckets,
            activeCount = active.size,
            pausedCount = pausedCount,
            cancelledCount = cancelledCount,
            upcomingWithin7Days = upcomingWithin7Days,
            categoryBreakdowns = categoryBreakdowns,
            cycleBreakdowns = cycleBreakdowns,
            currencyBreakdowns = currencyBreakdowns
        )
    }

    fun formatMoney(
        amount: Double,
        currency: CurrencyCode,
        compact: Boolean = false
    ): String {
        val safe = if (amount.isFinite()) amount else 0.0
        val formatted = when {
            currency == CurrencyCode.JPY && safe % 1.0 == 0.0 -> integerFormat.format(safe)
            compact -> compactDecimalFormat.format(safe)
            else -> twoDecimalFormat.format(safe)
        }
        return "${currency.symbol}$formatted"
    }

    fun formatRenewalSubtitle(billingDate: LocalDate, today: LocalDate): String {
        return when {
            billingDate == today -> "于 今天 续费"
            billingDate.year == today.year -> "于 ${billingDate.monthValue}月${billingDate.dayOfMonth}日 续费"
            else -> "于 ${billingDate.year}年${billingDate.monthValue}月${billingDate.dayOfMonth}日 续费"
        }
    }

    fun formatCountdown(days: Long): String = when {
        days <= 0L -> "今天扣费"
        days == 1L -> "明天扣费"
        days <= 7L -> "${days}天后扣费"
        days <= 30L -> "${days}天后"
        else -> "${days / 30}个月后"
    }
}
