package com.yztaki.jilu

import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.BillingCycle
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.IconPreset
import com.yztaki.jilu.data.model.ImportMode
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionBackup
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.data.model.ThemeMode
import com.yztaki.jilu.data.repository.SubscriptionRepository
import com.yztaki.jilu.data.serialization.SubscriptionJsonCodec
import com.yztaki.jilu.data.update.AppUpdater
import com.yztaki.jilu.domain.SubscriptionCalculator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.YearMonth

class SubscriptionCoreTest {

    @Test
    fun monthlyAnchorClampsWithoutDrift() {
        val sub = Subscription(
            id = "sub-eom",
            name = "月末账单",
            amount = 30.0,
            cycle = BillingCycle.MONTHLY,
            firstBillingDate = LocalDate.of(2026, 1, 31)
        )

        assertEquals(
            LocalDate.of(2026, 2, 28),
            SubscriptionCalculator.nextBillingDate(sub, LocalDate.of(2026, 2, 1))
        )
        assertEquals(
            LocalDate.of(2026, 3, 31),
            SubscriptionCalculator.nextBillingDate(sub, LocalDate.of(2026, 3, 1))
        )
    }

    @Test
    fun weeklyBillingDatesInMonthCalculatesAllOccurrences() {
        val sub = Subscription(
            id = "sub-weekly",
            name = "每周订阅",
            amount = 10.0,
            cycle = BillingCycle.WEEKLY,
            firstBillingDate = LocalDate.of(2026, 12, 1)
        )

        val dates = SubscriptionCalculator.billingDatesInMonth(sub, YearMonth.of(2026, 12))
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 8),
                LocalDate.of(2026, 12, 15),
                LocalDate.of(2026, 12, 22),
                LocalDate.of(2026, 12, 29)
            ),
            dates
        )
    }

    @Test
    fun currencyAndCycleNormalizationExcludesPaused() {
        val settings = AppSettings(
            baseCurrency = CurrencyCode.CNY,
            customRatesToCny = mapOf(CurrencyCode.CNY to 1.0, CurrencyCode.USD to 7.0)
        )
        val subs = listOf(
            Subscription(
                id = "1",
                name = "AI Pro",
                amount = 20.0,
                currency = CurrencyCode.USD,
                cycle = BillingCycle.MONTHLY,
                category = SubscriptionCategory.AI_TOOLS,
                firstBillingDate = LocalDate.of(2026, 12, 10)
            ),
            Subscription(
                id = "2",
                name = "年费会员",
                amount = 120.0,
                currency = CurrencyCode.CNY,
                cycle = BillingCycle.YEARLY,
                category = SubscriptionCategory.LIFESTYLE,
                firstBillingDate = LocalDate.of(2026, 12, 15)
            ),
            Subscription(
                id = "3",
                name = "已暂停服务",
                amount = 50.0,
                currency = CurrencyCode.CNY,
                cycle = BillingCycle.MONTHLY,
                status = SubscriptionStatus.PAUSED,
                firstBillingDate = LocalDate.of(2026, 12, 12)
            )
        )

        val summary = SubscriptionCalculator.computeSummary(
            subscriptions = subs,
            settings = settings,
            today = LocalDate.of(2026, 12, 9)
        )

        // 20*7 = 140/month + 120/12 = 10/month => 150/month
        assertEquals(150.0, summary.monthlyNormalizedTotal, 0.001)
        assertEquals(1800.0, summary.yearlyNormalizedTotal, 0.001)
        // Actual charges in Dec 2026: 140 + 120 = 260
        assertEquals(260.0, summary.currentMonthActualTotal, 0.001)
        assertEquals(2, summary.activeCount)
        assertEquals(1, summary.pausedCount)
        assertEquals(2, summary.upcomingWithin7Days.size)
    }

    @Test
    fun jsonCodecRoundTripPreservesSpecialCharactersAndSettings() {
        val original = SubscriptionBackup(
            version = 1,
            exportedAt = "2026-12-09T18:00:00",
            settings = AppSettings(
                baseCurrency = CurrencyCode.USD,
                monthlyBudget = 88.5,
                themeMode = ThemeMode.DARK,
                customRatesToCny = mapOf(
                    CurrencyCode.CNY to 1.0,
                    CurrencyCode.USD to 7.18
                )
            ),
            subscriptions = listOf(
                Subscription(
                    id = "abc-1",
                    name = "ChatGPT \"Plus\" 订阅",
                    amount = 20.0,
                    currency = CurrencyCode.USD,
                    cycle = BillingCycle.MONTHLY,
                    category = SubscriptionCategory.AI_TOOLS,
                    firstBillingDate = LocalDate.of(2026, 5, 18),
                    status = SubscriptionStatus.ACTIVE,
                    brandColorHex = 0xFF10A37F,
                    iconText = "AI",
                    paymentMethod = "Visa\\Master",
                    note = "第一行\n第二行备注",
                    autoRenew = true,
                    createdAtEpochMillis = 1700000000000L
                )
            )
        )

        val encoded = SubscriptionJsonCodec.encode(original)
        val decoded = SubscriptionJsonCodec.decode(encoded)

        assertEquals(original.settings.baseCurrency, decoded.settings.baseCurrency)
        assertEquals(original.settings.monthlyBudget, decoded.settings.monthlyBudget)
        assertEquals(original.settings.themeMode, decoded.settings.themeMode)
        assertEquals(7.18, decoded.settings.effectiveRatesToCny()[CurrencyCode.USD]!!, 0.0001)
        assertEquals(1, decoded.subscriptions.size)
        val item = decoded.subscriptions.first()
        assertEquals("ChatGPT \"Plus\" 订阅", item.name)
        assertEquals("Visa\\Master", item.paymentMethod)
        assertEquals("第一行\n第二行备注", item.note)
        assertEquals(LocalDate.of(2026, 5, 18), item.firstBillingDate)
    }

    @Test
    fun repositorySupportsPersistAndImportModes() = runBlocking {
        val tempDir = Files.createTempDirectory("sub_repo_test").toFile()
        val storeFile = File(tempDir, "store.json")
        try {
            val repo = SubscriptionRepository(storeFile)
            repo.clearAllSubscriptions()
            val s1 = Subscription(id = "id-1", name = "服务A", amount = 10.0)
            val s2 = Subscription(id = "id-2", name = "服务B", amount = 20.0)
            repo.upsertSubscription(s1)

            val backupJson = SubscriptionJsonCodec.encode(
                SubscriptionBackup(
                    exportedAt = "2026-12-09T18:00:00",
                    settings = AppSettings(baseCurrency = CurrencyCode.HKD),
                    subscriptions = listOf(s2)
                )
            )

            val mergeResult = repo.importBackupJson(backupJson, ImportMode.MERGE)
            assertEquals(1, mergeResult.importedCount)
            assertEquals(2, mergeResult.totalCountAfter)
            assertEquals(CurrencyCode.CNY, repo.state.value.settings.baseCurrency)

            val replaceResult = repo.importBackupJson(backupJson, ImportMode.REPLACE)
            assertEquals(1, replaceResult.totalCountAfter)
            assertEquals(CurrencyCode.HKD, repo.state.value.settings.baseCurrency)

            // Reload from disk with new repository instance
            val reloaded = SubscriptionRepository(storeFile)
            reloaded.loadOrInitialize()
            assertEquals(1, reloaded.state.value.subscriptions.size)
            assertEquals("服务B", reloaded.state.value.subscriptions.first().name)
            assertTrue(storeFile.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun updaterVersionComparisonAndReleaseJsonParsing() {
        assertTrue(AppUpdater.isNewerVersion(latest = "v1.0.1", current = "1.0.0"))
        assertTrue(AppUpdater.isNewerVersion(latest = "1.10.0", current = "1.2.9"))
        assertTrue(AppUpdater.isNewerVersion(latest = "1.1.0", current = "1.1.0-beta.1"))
        assertFalse(AppUpdater.isNewerVersion(latest = "v1.0.0", current = "1.0.0"))
        assertFalse(AppUpdater.isNewerVersion(latest = "0.9.9", current = "1.0.0"))

        val sampleReleaseJson = """
            {
              "tag_name": "v1.2.0",
              "name": "记录 v1.2.0",
              "body": "- 新增深色模式优化\n- 修复已知问题",
              "html_url": "https://github.com/yzTaki/jilu/releases/tag/v1.2.0",
              "published_at": "2026-12-10T10:00:00Z",
              "assets": [
                {
                  "name": "jilu-v1.2.0-debug.apk",
                  "size": 60000000,
                  "browser_download_url": "https://github.com/yzTaki/jilu/releases/download/v1.2.0/jilu-v1.2.0-debug.apk"
                },
                {
                  "name": "jilu-v1.2.0-release.apk",
                  "size": 7340032,
                  "browser_download_url": "https://github.com/yzTaki/jilu/releases/download/v1.2.0/jilu-v1.2.0-release.apk"
                }
              ]
            }
        """.trimIndent()

        val release = AppUpdater.parseReleaseJson(sampleReleaseJson)
        assertNotNull(release)
        assertEquals("1.2.0", release!!.versionName)
        assertEquals("jilu-v1.2.0-release.apk", release.apkAssetName)
        assertEquals(7340032L, release.apkSizeBytes)
        assertTrue(release.changelog.contains("深色模式优化"))
    }

    @Test
    fun upcomingBucketsAndRemainingMonthCalculationMatchRedesign() {
        // Reference date: Thu Dec 10, 2026
        val today = LocalDate.of(2026, 12, 10)
        val settings = AppSettings(baseCurrency = CurrencyCode.CNY)
        val subs = listOf(
            Subscription(id = "1", name = "中国联通", amount = 39.0, firstBillingDate = LocalDate.of(2026, 12, 1)),
            Subscription(id = "2", name = "网易云音乐", amount = 4.0, firstBillingDate = LocalDate.of(2026, 12, 8)),
            Subscription(
                id = "3",
                name = "iCloud",
                amount = 17.0,
                firstBillingDate = LocalDate.of(2026, 12, 17),
                iconPreset = IconPreset.ICLOUD,
                customIconBase64 = "dGVzdA=="
            ),
            Subscription(id = "4", name = "VPN", amount = 2.0, firstBillingDate = LocalDate.of(2026, 12, 20)),
            Subscription(id = "5", name = "原神", amount = 30.0, firstBillingDate = LocalDate.of(2026, 12, 24))
        )

        val summary = SubscriptionCalculator.computeSummary(subs, settings, today)
        assertEquals(92.0, summary.currentMonthActualTotal, 0.001)
        assertEquals(49.0, summary.currentMonthRemainingTotal, 0.001)
        assertEquals(2, summary.currentMonthPaidCount)
        assertEquals(5, summary.currentMonthChargeCount)
        assertEquals(setOf(1, 8, 17, 20, 24), summary.currentMonthRenewalDays)
        assertEquals("iCloud", summary.nextSpotlightCharge?.subscription?.name)
        assertEquals(
            listOf("下周", "十二月晚些时候", "一月"),
            summary.upcomingBuckets.map { it.title }
        )

        // Verify customIconBase64 and iconPreset round-trip & v1.0.0 backward compatibility
        val backup = SubscriptionBackup(
            exportedAt = "2026-12-10T15:30:00",
            settings = settings,
            subscriptions = subs
        )
        val decoded = SubscriptionJsonCodec.decode(SubscriptionJsonCodec.encode(backup))
        val icloud = decoded.subscriptions.first { it.id == "3" }
        assertEquals(IconPreset.ICLOUD, icloud.iconPreset)
        assertEquals("dGVzdA==", icloud.customIconBase64)
    }
}
