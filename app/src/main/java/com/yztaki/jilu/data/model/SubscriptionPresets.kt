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
    val paymentMethod: String = ""
)

object SubscriptionPresets {
    val brandColorPalette: List<Long> = listOf(
        0xFF3B5BDB, // Indigo
        0xFF10A37F, // OpenAI Emerald
        0xFFD97757, // Claude Terracotta
        0xFFE50914, // Netflix Red
        0xFF1DB954, // Spotify Green
        0xFF007AFF, // Apple Blue
        0xFFFB7299, // Bilibili Pink
        0xFF7C3AED, // Violet
        0xFFF59E0B, // Amber
        0xFF0284C7, // Sky
        0xFFEA580C, // Orange
        0xFF1E293B  // Slate Dark
    )

    val commonPaymentMethods: List<String> = listOf(
        "微信支付",
        "支付宝",
        "Apple Pay",
        "信用卡",
        "借记卡"
    )

    val presets: List<SubscriptionPreset> = listOf(
        SubscriptionPreset("ChatGPT Plus", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFF10A37F, "AI", "信用卡"),
        SubscriptionPreset("Claude Pro", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFFD97757, "CL", "信用卡"),
        SubscriptionPreset("Cursor Pro", 20.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.AI_TOOLS, 0xFF1E293B, "CU", "信用卡"),
        SubscriptionPreset("iCloud+ 200GB", 21.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.CLOUD, 0xFF007AFF, "iC", "Apple Pay"),
        SubscriptionPreset("Netflix", 15.49, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFE50914, "N", "信用卡"),
        SubscriptionPreset("Spotify", 15.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFF1DB954, "SP", "微信支付"),
        SubscriptionPreset("YouTube Premium", 13.99, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFFF0000, "YT", "信用卡"),
        SubscriptionPreset("B站大会员", 25.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFFB7299, "B", "支付宝"),
        SubscriptionPreset("网易云音乐黑胶", 18.0, CurrencyCode.CNY, BillingCycle.MONTHLY, SubscriptionCategory.ENTERTAINMENT, 0xFFC20C0C, "云", "微信支付"),
        SubscriptionPreset("Notion Plus", 10.0, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.PRODUCTIVITY, 0xFF1E293B, "No", "信用卡"),
        SubscriptionPreset("WPS 超级会员", 148.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.PRODUCTIVITY, 0xFFE53935, "W", "支付宝"),
        SubscriptionPreset("淘宝 88VIP", 88.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.LIFESTYLE, 0xFFEA580C, "88", "支付宝"),
        SubscriptionPreset("京东 PLUS", 99.0, CurrencyCode.CNY, BillingCycle.YEARLY, SubscriptionCategory.LIFESTYLE, 0xFFE11D48, "JD", "微信支付"),
        SubscriptionPreset("Google One 200GB", 2.99, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.CLOUD, 0xFF2563EB, "G1", "信用卡"),
        SubscriptionPreset("Xbox Game Pass", 11.99, CurrencyCode.USD, BillingCycle.MONTHLY, SubscriptionCategory.GAMING, 0xFF107C10, "XG", "信用卡")
    )

    fun createSampleSubscriptions(today: LocalDate = LocalDate.now()): List<Subscription> = listOf(
        Subscription(
            id = "sample-chatgpt",
            name = "ChatGPT Plus",
            amount = 20.0,
            currency = CurrencyCode.USD,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.AI_TOOLS,
            firstBillingDate = today.plusDays(2).minusMonths(3),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF10A37F,
            iconText = "AI",
            paymentMethod = "信用卡",
            note = "日常研发与写作助手"
        ),
        Subscription(
            id = "sample-icloud",
            name = "iCloud+ 200GB",
            amount = 21.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.CLOUD,
            firstBillingDate = today.plusDays(5).minusMonths(6),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF007AFF,
            iconText = "iC",
            paymentMethod = "Apple Pay",
            note = "照片与设备云备份"
        ),
        Subscription(
            id = "sample-bilibili",
            name = "B站大会员",
            amount = 25.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.ENTERTAINMENT,
            firstBillingDate = today.plusDays(11).minusMonths(2),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFFFB7299,
            iconText = "B",
            paymentMethod = "支付宝",
            note = "4K 番剧与纪录片"
        ),
        Subscription(
            id = "sample-spotify",
            name = "Spotify",
            amount = 15.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.ENTERTAINMENT,
            firstBillingDate = today.plusDays(16).minusMonths(4),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFF1DB954,
            iconText = "SP",
            paymentMethod = "微信支付",
            note = "通勤歌单"
        ),
        Subscription(
            id = "sample-wps",
            name = "WPS 超级会员",
            amount = 148.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.YEARLY,
            category = SubscriptionCategory.PRODUCTIVITY,
            firstBillingDate = today.plusDays(24).minusYears(1),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFFE53935,
            iconText = "W",
            paymentMethod = "支付宝",
            note = "PDF 转换与云文档"
        ),
        Subscription(
            id = "sample-88vip",
            name = "淘宝 88VIP",
            amount = 88.0,
            currency = CurrencyCode.CNY,
            cycle = BillingCycle.YEARLY,
            category = SubscriptionCategory.LIFESTYLE,
            firstBillingDate = today.minusDays(8),
            status = SubscriptionStatus.ACTIVE,
            brandColorHex = 0xFFEA580C,
            iconText = "88",
            paymentMethod = "支付宝",
            note = "含网易云与优酷权益"
        ),
        Subscription(
            id = "sample-netflix",
            name = "Netflix",
            amount = 15.49,
            currency = CurrencyCode.USD,
            cycle = BillingCycle.MONTHLY,
            category = SubscriptionCategory.ENTERTAINMENT,
            firstBillingDate = today.plusDays(9).minusMonths(5),
            status = SubscriptionStatus.PAUSED,
            brandColorHex = 0xFFE50914,
            iconText = "N",
            paymentMethod = "信用卡",
            note = "等新剧上线再恢复",
            autoRenew = false
        )
    )
}
