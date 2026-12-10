package com.yztaki.jilu.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.yztaki.jilu.BuildConfig
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.ThemeMode
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.SubscriptionUiState
import com.yztaki.jilu.ui.UpdateUiState
import com.yztaki.jilu.ui.components.MinimalCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SubscriptionUiState,
    updateUiState: UpdateUiState = UpdateUiState(),
    onBaseCurrencyChange: (CurrencyCode) -> Unit,
    onMonthlyBudgetChange: (Double?) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUpdateExchangeRate: (CurrencyCode, Double) -> Unit,
    onResetExchangeRates: () -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onLoadSampleData: () -> Unit,
    onClearAllData: () -> Unit,
    onCheckUpdateClick: () -> Unit = {},
    onOpenGitHubClick: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val effectiveRates = remember(settings) { settings.effectiveRatesToCny() }

    var showBudgetDialog by remember { mutableStateOf(false) }
    var editingRateCurrency by remember { mutableStateOf<CurrencyCode?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showResetSampleConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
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
                        text = "设置与备份",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "基准货币、自定义汇率、主题与本地 JSON 备份",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "base_currency_card") {
            MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "基准展示货币",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "总览和图表会将所有外币订阅按汇率折算为基准货币",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CurrencyCode.entries.forEach { code ->
                        FilterChip(
                            selected = settings.baseCurrency == code,
                            onClick = { onBaseCurrencyChange(code) },
                            label = { Text("${code.symbol} ${code.name}") },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))

                SettingsActionRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "每月订阅预算上限",
                    subtitle = settings.monthlyBudget?.let {
                        SubscriptionCalculator.formatMoney(it, settings.baseCurrency)
                    } ?: "未设置（点击设置预算进度条）",
                    onClick = { showBudgetDialog = true }
                )
            }
        }

        item(key = "rates_card") {
            MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "自定义参考汇率",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "以人民币 (CNY) 为换算基准，点击币种可修改",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onResetExchangeRates) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("恢复默认")
                    }
                }

                Spacer(Modifier.height(10.dp))

                val foreignCurrencies = CurrencyCode.entries.filter { it != CurrencyCode.CNY }
                foreignCurrencies.forEachIndexed { idx, code ->
                    val rate = effectiveRates[code] ?: code.defaultRateToCny
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { editingRateCurrency = code }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1 ${code.name} (${code.symbol})",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "≈ ¥${String.format("%.4f", rate).trimEnd('0').trimEnd('.')}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < foreignCurrencies.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        item(key = "theme_card") {
            MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "外观主题",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            label = { Text(mode.displayName) }
                        )
                    }
                }
            }
        }

        item(key = "backup_card") {
            MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "本地存储与 JSON 备份",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "所有数据仅存储在本地设备，当前共 ${uiState.subscriptions.size} 条订阅记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                SettingsActionRow(
                    icon = Icons.Rounded.FileDownload,
                    title = "导出 JSON 备份文件",
                    subtitle = "保存全部订阅、基准货币与汇率配置到手机文件",
                    onClick = onExportJsonClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.FileUpload,
                    title = "导入 JSON 备份文件",
                    subtitle = "从本地备份恢复，支持“合并导入”或“覆盖导入”",
                    onClick = onImportJsonClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "加载示例订阅数据",
                    subtitle = "快速体验多币种、年付/月付和图表效果",
                    onClick = { showResetSampleConfirm = true }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = "清空全部订阅记录",
                    subtitle = "移除当前所有订阅，建议先导出 JSON 备份",
                    iconTint = MaterialTheme.colorScheme.error,
                    titleColor = MaterialTheme.colorScheme.error,
                    onClick = { showClearConfirm = true }
                )
            }
        }

        item(key = "about_update_card") {
            MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "关于与版本更新",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "记录 v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · MIT 开源协议",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                SettingsActionRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = if (updateUiState.isChecking) "正在检查更新…" else "检查新版本",
                    subtitle = updateUiState.statusHint,
                    trailingContent = if (updateUiState.isChecking) {
                        {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                    } else null,
                    onClick = onCheckUpdateClick
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingsActionRow(
                    icon = Icons.Rounded.Code,
                    title = "GitHub 开源仓库",
                    subtitle = "github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}",
                    onClick = onOpenGitHubClick
                )
            }
        }
    }

    if (showBudgetDialog) {
        var budgetInput by remember {
            mutableStateOf(settings.monthlyBudget?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("设置月度订阅预算") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "设置后，总览页将展示本月预算使用进度（单位：${settings.baseCurrency.displayName}）。留空表示关闭预算提醒。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = { budgetInput = it },
                        label = { Text("月度预算金额 (${settings.baseCurrency.symbol})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = budgetInput.trim().toDoubleOrNull()
                    onMonthlyBudgetChange(parsed?.takeIf { it > 0.0 })
                    showBudgetDialog = false
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    editingRateCurrency?.let { code ->
        val currentRate = effectiveRates[code] ?: code.defaultRateToCny
        var rateInput by remember(code) { mutableStateOf(currentRate.toString()) }
        AlertDialog(
            onDismissRequest = { editingRateCurrency = null },
            title = { Text("修改 ${code.displayName} 汇率") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "输入 1 ${code.name} 可折算的人民币 (CNY) 金额：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rateInput,
                        onValueChange = { rateInput = it },
                        label = { Text("1 ${code.name} = ? CNY") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = rateInput.trim().toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        onUpdateExchangeRate(code, parsed)
                    }
                    editingRateCurrency = null
                }) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRateCurrency = null }) {
                    Text("取消")
                }
            }
        )
    }

    if (showResetSampleConfirm) {
        AlertDialog(
            onDismissRequest = { showResetSampleConfirm = false },
            title = { Text("加载示例订阅？") },
            text = { Text("这会将当前订阅列表替换为内置的示例订阅数据（不会修改你的主题设置）。") },
            confirmButton = {
                TextButton(onClick = {
                    onLoadSampleData()
                    showResetSampleConfirm = false
                }) {
                    Text("确认加载")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSampleConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空全部订阅？") },
            text = { Text("此操作将永久删除本地所有订阅记录，且无法撤销。建议先导出 JSON 备份。") },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllData()
                    showClearConfirm = false
                }) {
                    Text("确认清空", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = titleColor
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (trailingContent != null) {
            trailingContent()
        } else {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
