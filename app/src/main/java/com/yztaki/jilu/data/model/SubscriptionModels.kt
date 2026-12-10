package com.yztaki.jilu.data.model

import java.time.LocalDate
import java.util.UUID

enum class BillingCycle(
    val displayName: String,
    val subscriptionLabel: String,
    val shortUnit: String,
    val monthlyFactor: Double,
    val yearlyFactor: Double
) {
    WEEKLY("周付", "按周订阅", "/周", 52.0 / 12.0, 52.0),
    MONTHLY("月付", "按月订阅", "/月", 1.0, 12.0),
    QUARTERLY("季付", "按季订阅", "/季", 1.0 / 3.0, 4.0),
    SEMI_ANNUAL("半年付", "每半年订阅", "/半年", 1.0 / 6.0, 2.0),
    YEARLY("年付", "按年订阅", "/年", 1.0 / 12.0, 1.0);

    companion object {
        fun fromNameOrDefault(name: String?): BillingCycle =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MONTHLY
    }
}

enum class IconPreset(val displayName: String) {
    MONOGRAM("字母圆标"),
    ICLOUD("云朵"),
    MUSIC("音乐"),
    GAME("游戏"),
    AI("AI 星芒"),
    VIDEO("影音"),
    GLOBE("网络/VPN"),
    TELECOM("通信"),
    SHOPPING("购物"),
    PRODUCTIVITY("文档效率");

    companion object {
        fun fromNameOrDefault(name: String?): IconPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MONOGRAM
    }
}

enum class CurrencyCode(
    val symbol: String,
    val displayName: String,
    val defaultRateToCny: Double
) {
    CNY("¥", "人民币 (CNY)", 1.0),
    USD("$", "美元 (USD)", 7.25),
    HKD("HK$", "港币 (HKD)", 0.93),
    EUR("€", "欧元 (EUR)", 7.85),
    GBP("£", "英镑 (GBP)", 9.20),
    JPY("JP¥", "日元 (JPY)", 0.048),
    TWD("NT$", "新台币 (TWD)", 0.225);

    companion object {
        fun defaultRatesToCny(): Map<CurrencyCode, Double> =
            entries.associateWith { it.defaultRateToCny }

        fun fromNameOrDefault(name: String?): CurrencyCode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CNY
    }
}

enum class SubscriptionCategory(
    val displayName: String,
    val colorHex: Long
) {
    ENTERTAINMENT("影音娱乐", 0xFFE11D48),
    AI_TOOLS("AI 工具", 0xFF7C3AED),
    CLOUD("云与存储", 0xFF0284C7),
    PRODUCTIVITY("效率办公", 0xFF059669),
    GAMING("游戏会员", 0xFFEA580C),
    READING("阅读资讯", 0xFFD97706),
    LIFESTYLE("生活购物", 0xFFDB2777),
    OTHER("其他", 0xFF64748B);

    companion object {
        fun fromNameOrDefault(name: String?): SubscriptionCategory =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: OTHER
    }
}

enum class SubscriptionStatus(val displayName: String) {
    ACTIVE("生效中"),
    PAUSED("已暂停"),
    CANCELLED("已取消");

    companion object {
        fun fromNameOrDefault(name: String?): SubscriptionStatus =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ACTIVE
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色模式"),
    DARK("深色模式");

    companion object {
        fun fromNameOrDefault(name: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: SYSTEM
    }
}

enum class SortOption(val displayName: String) {
    NEXT_BILLING("按扣费日期"),
    MONTHLY_COST_DESC("按月均金额"),
    NAME_ASC("按名称排序")
}

enum class ImportMode {
    MERGE,
    REPLACE
}

data class Subscription(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val amount: Double,
    val currency: CurrencyCode = CurrencyCode.CNY,
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val category: SubscriptionCategory = SubscriptionCategory.OTHER,
    val firstBillingDate: LocalDate = LocalDate.now(),
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val brandColorHex: Long = 0xFF3B5BDB,
    val iconText: String = "",
    val iconPreset: IconPreset = IconPreset.MONOGRAM,
    val customIconBase64: String = "",
    val paymentMethod: String = "",
    val note: String = "",
    val autoRenew: Boolean = true,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
) {
    val badgeLabel: String
        get() {
            val trimmed = iconText.trim()
            if (trimmed.isNotEmpty()) return trimmed.take(2)
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return "订"
            return cleanName.take(1).uppercase()
        }
}

data class AppSettings(
    val baseCurrency: CurrencyCode = CurrencyCode.CNY,
    val monthlyBudget: Double? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val customRatesToCny: Map<CurrencyCode, Double> = CurrencyCode.defaultRatesToCny()
) {
    fun effectiveRatesToCny(): Map<CurrencyCode, Double> {
        val merged = CurrencyCode.defaultRatesToCny().toMutableMap()
        customRatesToCny.forEach { (code, rate) ->
            if (rate > 0.0 && rate.isFinite()) {
                merged[code] = rate
            }
        }
        merged[CurrencyCode.CNY] = 1.0
        return merged
    }
}

data class SubscriptionBackup(
    val version: Int = CURRENT_VERSION,
    val exportedAt: String,
    val settings: AppSettings,
    val subscriptions: List<Subscription>
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}
