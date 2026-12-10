package com.yztaki.jilu.data.model

import java.time.LocalDate

data class SubscriptionPreset(
    val name: String,
    val defaultAmount: Double,
    val currency: CurrencyCode,
    val cycle: BillingCycle,
    val category: SubscriptionCategory,
    val brandColorHex: Long,
    val iconText: String,
    val iconPreset: IconPreset = IconPreset.MONOGRAM,
    val paymentMethod: String = ""
)

object SubscriptionPresets {
    val brandColorPalette: List<Long> = listOf(
        0xFF3897F0, // Sky Blue (iCloud)
        0xFFE60026, // NetEase / China Unicom Red
        0xFF10A37F, // OpenAI Emerald
        0xFFD97757, // Claude Terracotta
        0xFF1DB954, // Spotify Green
        0xFFFB7299, // Bilibili Pink
        0xFF7C3AED, // Violet
        0xFFF59E0B, // Amber
        0xFFEA580C, // Orange
        0xFF8E8A84, // Warm Taupe Gray (VPN style)
        0xFF3B5BDB, // Deep Indigo
        0xFF1E293B  // Dark Slate
    )

    val commonPaymentMethods: List<String> = listOf(
        "微信支付",
        "支付宝",
        "Apple Pay",
        "信用卡",
        "借记卡"
    )

    val presets: List<SubscriptionPreset> = listOf(
        SubscriptionPreset("iCloud+", 21.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.CLOUD, 0xFF3897F0, "iC", IconPreset.ICLOUD, "Apple Pay"),
        SubscriptionPreset("网易云音乐", 18.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFE60026, "云", IconPreset.MUSIC, "微信支付"),
        SubscriptionPreset("ChatGPT Plus", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFF10A37F, "AI", IconPreset.AI, "信用卡"),
        SubscriptionPreset("Claude Pro", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFFD97757, "CL", IconPreset.AI, "信用卡"),
        SubscriptionPreset("Cursor Pro", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFF1E293B, "CU", IconPreset.PRODUCTIVITY, "信用卡"),
        SubscriptionPreset("B站大会员", 25.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFFB7299, "B", IconPreset.VIDEO, "支付宝"),
        SubscriptionPreset("原神月卡", 30.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.GAMING, 0xFF6366F1, "原", IconPreset.GAME, "支付宝"),
        SubscriptionPreset("手机话费套餐", 39.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.LIFESTYLE, 0xFFD71920, "通", IconPreset.TELECOM, "微信支付"),
        SubscriptionPreset("Spotify", 15.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFF1DB954, "SP", IconPreset.MUSIC, "微信支付"),
        SubscriptionPreset("Netflix", 15.49, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFE50914, "N", IconPreset.MONOGRAM, "信用卡"),
        SubscriptionPreset("YouTube Premium", 13.99, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFFF0000, "YT", IconPreset.VIDEO, "信用卡"),
        SubscriptionPreset("网络加速 / VPN", 15.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.CLOUD, 0xFF8E8A84, "V", IconPreset.MONOGRAM, "支付宝"),
        SubscriptionPreset("Notion Plus", 10.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.PRODUCTIVITY, 0xFF1E293B, "No", IconPreset.PRODUCTIVITY, "信用卡"),
        SubscriptionPreset("WPS 超级会员", 148.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.PRODUCTIVITY, 0xFFE53935, "W", IconPreset.PRODUCTIVITY, "支付宝"),
        SubscriptionPreset("淘宝 88VIP", 88.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.LIFESTYLE, 0xFFEA580C, "88", IconPreset.SHOPPING, "支付宝"),
        SubscriptionPreset("京东 PLUS", 99.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.LIFESTYLE, 0xFFE11D48, "JD", IconPreset.SHOPPING, "微信支付")
    )

    fun createSampleSubscriptions(today: LocalDate = LocalDate.now()): List<Subscription> = listOf(
        Subscription(
            id = "sample-icloud",
            name = "iCloud",
            amount = 21.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.CLOUD,
            firstBillingDate = today.plusDays(7).minusMonths(6),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF3897F0,
            iconText = "iC",
            iconPreset = IconPreset.ICLOUD,
            paymentMethod = "Apple Pay",
            note = "200GB 家庭共享存储"
        ),
        Subscription(
            id = "sample-vpn",
            name = "VPN",
            amount = 15.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.CLOUD,
            firstBillingDate = today.plusDays(10).minusMonths(3),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF8E8A84,
            iconText = "V",
            iconPreset = IconPreset.MONOGRAM,
            paymentMethod = "支付宝"
        ),
        Subscription(
            id = "sample-game",
            name = "原神空月祝福",
            amount = 30.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.GAMING,
            firstBillingDate = today.plusDays(14).minusMonths(2),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF6366F1,
            iconText = "原",
            iconPreset = IconPreset.GAME,
            paymentMethod = "支付宝"
        ),
        Subscription(
            id = "sample-music",
            name = "网易云音乐",
            amount = 18.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.ENTERTAINMENT,
            firstBillingDate = today.minusDays(2).minusMonths(4),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFFE60026,
            iconText = "云",
            iconPreset = IconPreset.MUSIC,
            paymentMethod = "微信支付"
        ),
        Subscription(
            id = "sample-telecom",
            name = "中国联通",
            amount = 39.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.LIFESTYLE,
            firstBillingDate = today.withDayOfMonth(1).minusMonths(5),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFFD71920,
            iconText = "通",
            iconPreset = IconPreset.TELECOM,
            paymentMethod = "微信支付"
        )
    )
}
