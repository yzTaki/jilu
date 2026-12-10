package com.yztaki.jilu.data.serialization

import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.BillingCycle
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.IconPreset
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionBackup
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.data.model.ThemeMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Pure-Kotlin pretty-printed JSON encoder and RFC 8259 parser for local storage and backup export/import.
 * Works identically on Android and JVM unit tests without extra serialization plugin dependencies.
 */
object SubscriptionJsonCodec {

    fun encode(backup: SubscriptionBackup): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"version\": ").append(backup.version).append(",\n")
        sb.append("  \"exportedAt\": ").append(quote(backup.exportedAt)).append(",\n")
        sb.append("  \"settings\": ")
        encodeSettings(sb, backup.settings)
        sb.append(",\n")
        sb.append("  \"subscriptions\": [")
        if (backup.subscriptions.isNotEmpty()) {
            sb.append("\n")
            backup.subscriptions.forEachIndexed { index, item ->
                sb.append("    ")
                encodeSubscription(sb, item)
                if (index < backup.subscriptions.lastIndex) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ")
        }
        sb.append("]\n")
        sb.append("}\n")
        return sb.toString()
    }

    fun parseJson(json: String): Any? {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("JSON 内容为空")
        }
        return JsonParser(trimmed).parseRoot()
    }

    fun decode(json: String): SubscriptionBackup {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("备份文件内容为空")
        }
        val root = JsonParser(trimmed).parseRoot()
        val rootObj = root as? Map<*, *>
            ?: throw IllegalArgumentException("JSON 根节点必须是对象格式")

        val version = (rootObj["version"] as? Number)?.toInt() ?: SubscriptionBackup.CURRENT_VERSION
        val exportedAt = rootObj["exportedAt"] as? String
            ?: LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)

        val settings = parseSettings(rootObj["settings"] as? Map<*, *>)

        val rawList = rootObj["subscriptions"] as? List<*>
            ?: throw IllegalArgumentException("缺少 subscriptions 字段或格式不正确")

        val subscriptions = rawList.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            parseSubscription(map)
        }

        return SubscriptionBackup(
            version = version,
            exportedAt = exportedAt,
            settings = settings,
            subscriptions = subscriptions
        )
    }

    private fun encodeSettings(sb: StringBuilder, settings: AppSettings) {
        sb.append("{\n")
        sb.append("    \"baseCurrency\": ").append(quote(settings.baseCurrency.name)).append(",\n")
        sb.append("    \"monthlyBudget\": ")
        if (settings.monthlyBudget != null && settings.monthlyBudget.isFinite()) {
            sb.append(formatNumber(settings.monthlyBudget))
        } else {
            sb.append("null")
        }
        sb.append(",\n")
        sb.append("    \"themeMode\": ").append(quote(settings.themeMode.name)).append(",\n")
        sb.append("    \"customRatesToCny\": {")
        val rates = settings.effectiveRatesToCny().entries.toList()
        if (rates.isNotEmpty()) {
            sb.append("\n")
            rates.forEachIndexed { idx, (code, rate) ->
                sb.append("      ").append(quote(code.name)).append(": ").append(formatNumber(rate))
                if (idx < rates.lastIndex) sb.append(",")
                sb.append("\n")
            }
            sb.append("    ")
        }
        sb.append("}\n")
        sb.append("  }")
    }

    private fun encodeSubscription(sb: StringBuilder, sub: Subscription) {
        sb.append("{\n")
        sb.append("      \"id\": ").append(quote(sub.id)).append(",\n")
        sb.append("      \"name\": ").append(quote(sub.name)).append(",\n")
        sb.append("      \"amount\": ").append(formatNumber(sub.amount)).append(",\n")
        sb.append("      \"currency\": ").append(quote(sub.currency.name)).append(",\n")
        sb.append("      \"cycle\": ").append(quote(sub.cycle.name)).append(",\n")
        sb.append("      \"category\": ").append(quote(sub.category.name)).append(",\n")
        sb.append("      \"firstBillingDate\": ").append(quote(sub.firstBillingDate.toString())).append(",\n")
        sb.append("      \"status\": ").append(quote(sub.status.name)).append(",\n")
        sb.append("      \"brandColorHex\": ").append(sub.brandColorHex).append(",\n")
        sb.append("      \"iconText\": ").append(quote(sub.iconText)).append(",\n")
        sb.append("      \"iconPreset\": ").append(quote(sub.iconPreset.name)).append(",\n")
        if (sub.customIconBase64.isNotBlank()) {
            sb.append("      \"customIconBase64\": ").append(quote(sub.customIconBase64)).append(",\n")
        }
        sb.append("      \"paymentMethod\": ").append(quote(sub.paymentMethod)).append(",\n")
        sb.append("      \"note\": ").append(quote(sub.note)).append(",\n")
        sb.append("      \"autoRenew\": ").append(sub.autoRenew).append(",\n")
        sb.append("      \"createdAtEpochMillis\": ").append(sub.createdAtEpochMillis).append("\n")
        sb.append("    }")
    }

    private fun parseSettings(map: Map<*, *>?): AppSettings {
        if (map == null) return AppSettings()
        val baseCurrency = CurrencyCode.fromNameOrDefault(map["baseCurrency"] as? String)
        val monthlyBudget = (map["monthlyBudget"] as? Number)?.toDouble()?.takeIf { it > 0.0 && it.isFinite() }
        val themeMode = ThemeMode.fromNameOrDefault(map["themeMode"] as? String)

        val ratesMap = CurrencyCode.defaultRatesToCny().toMutableMap()
        val rawRates = map["customRatesToCny"] as? Map<*, *>
        rawRates?.forEach { (k, v) ->
            val key = k as? String ?: return@forEach
            val code = CurrencyCode.entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: return@forEach
            val rate = (v as? Number)?.toDouble() ?: return@forEach
            if (rate > 0.0 && rate.isFinite()) {
                ratesMap[code] = rate
            }
        }
        ratesMap[CurrencyCode.CNY] = 1.0

        return AppSettings(
            baseCurrency = baseCurrency,
            monthlyBudget = monthlyBudget,
            themeMode = themeMode,
            customRatesToCny = ratesMap
        )
    }

    private fun parseSubscription(map: Map<*, *>): Subscription? {
        val name = (map["name"] as? String)?.trim().orEmpty()
        if (name.isEmpty()) return null

        val amount = (map["amount"] as? Number)?.toDouble()?.takeIf { it >= 0.0 && it.isFinite() } ?: return null
        val id = (map["id"] as? String)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val currency = CurrencyCode.fromNameOrDefault(map["currency"] as? String)
        val cycle = BillingCycle.fromNameOrDefault(map["cycle"] as? String)
        val category = SubscriptionCategory.fromNameOrDefault(map["category"] as? String)
        val firstBillingDate = (map["firstBillingDate"] as? String)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: LocalDate.now()
        val status = SubscriptionStatus.fromNameOrDefault(map["status"] as? String)
        val brandColorHex = (map["brandColorHex"] as? Number)?.toLong() ?: category.colorHex
        val iconText = (map["iconText"] as? String).orEmpty()
        val iconPreset = IconPreset.fromNameOrDefault(map["iconPreset"] as? String)
        val customIconBase64 = (map["customIconBase64"] as? String).orEmpty()
        val paymentMethod = (map["paymentMethod"] as? String).orEmpty()
        val note = (map["note"] as? String).orEmpty()
        val autoRenew = (map["autoRenew"] as? Boolean) ?: true
        val createdAt = (map["createdAtEpochMillis"] as? Number)?.toLong() ?: System.currentTimeMillis()

        return Subscription(
            id = id,
            name = name,
            amount = amount,
            currency = currency,
            cycle = cycle,
            category = category,
            firstBillingDate = firstBillingDate,
            status = status,
            brandColorHex = brandColorHex,
            iconText = iconText,
            iconPreset = iconPreset,
            customIconBase64 = customIconBase64,
            paymentMethod = paymentMethod,
            note = note,
            autoRenew = autoRenew,
            createdAtEpochMillis = createdAt
        )
    }

    private fun formatNumber(value: Double): String {
        return if (value % 1.0 == 0.0 && value in -1e15..1e15) {
            value.toLong().toString()
        } else {
            value.toString()
        }
    }

    private fun quote(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format("\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private class JsonParser(private val input: String) {
        private var pos = 0

        fun parseRoot(): Any? {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            if (pos < input.length) {
                throw IllegalArgumentException("JSON 末尾存在多余字符，位置 $pos")
            }
            return value
        }

        private fun parseValue(): Any? {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("JSON 意外结束")
            return when (val ch = input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> parseLiteral("true", true)
                'f' -> parseLiteral("false", false)
                'n' -> parseLiteral("null", null)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("无法解析字符 '$ch'，位置 $pos")
            }
        }

        private fun parseObject(): Map<String, Any?> {
            expect('{')
            skipWhitespace()
            val result = LinkedHashMap<String, Any?>()
            if (peek() == '}') {
                pos++
                return result
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                result[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("对象缺少 ',' 或 '}'，位置 $pos")
                }
            }
        }

        private fun parseArray(): List<Any?> {
            expect('[')
            skipWhitespace()
            val result = ArrayList<Any?>()
            if (peek() == ']') {
                pos++
                return result
            }
            while (true) {
                result.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return result
                    }
                    else -> throw IllegalArgumentException("数组缺少 ',' 或 ']'，位置 $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("转义序列不完整")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Unicode 转义不完整")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("未知转义字符 '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("字符串未闭合")
        }

        private fun parseNumber(): Number {
            val start = pos
            if (peek() == '-') pos++
            var hasDigits = false
            while (pos < input.length && input[pos] in '0'..'9') {
                pos++
                hasDigits = true
            }
            if (!hasDigits) throw IllegalArgumentException("无效数字，位置 $start")
            var isFloat = false
            if (peek() == '.') {
                isFloat = true
                pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            if (peek() == 'e' || peek() == 'E') {
                isFloat = true
                pos++
                if (peek() == '+' || peek() == '-') pos++
                while (pos < input.length && input[pos] in '0'..'9') pos++
            }
            val token = input.substring(start, pos)
            return if (isFloat) {
                token.toDoubleOrNull() ?: throw IllegalArgumentException("无效浮点数: $token")
            } else {
                token.toLongOrNull() ?: token.toDoubleOrNull()
                    ?: throw IllegalArgumentException("无效整数: $token")
            }
        }

        private fun parseLiteral(expected: String, value: Any?): Any? {
            if (!input.startsWith(expected, pos)) {
                throw IllegalArgumentException("期望 '$expected'，位置 $pos")
            }
            pos += expected.length
            return value
        }

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun expect(ch: Char) {
            if (pos >= input.length || input[pos] != ch) {
                throw IllegalArgumentException("期望 '$ch'，位置 $pos")
            }
            pos++
        }
    }
}
