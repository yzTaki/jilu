package com.yztaki.jilu.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yztaki.jilu.BuildConfig
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.ImportMode
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionPresets
import com.yztaki.jilu.data.update.AppUpdater
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.screens.AddEditSubscriptionDialog
import com.yztaki.jilu.ui.screens.AnalyticsScreen
import com.yztaki.jilu.ui.screens.CalendarScreen
import com.yztaki.jilu.ui.screens.OverviewScreen
import com.yztaki.jilu.ui.screens.SettingsScreen
import com.yztaki.jilu.ui.screens.SubscriptionDetailSheet
import com.yztaki.jilu.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private enum class AppTab(
    val label: String,
    val icon: ImageVector
) {
    OVERVIEW("总览", Icons.Rounded.Home),
    CALENDAR("日历", Icons.Rounded.CalendarMonth),
    ANALYTICS("统计", Icons.Rounded.PieChart),
    SETTINGS("设置", Icons.Rounded.Settings)
}

@Composable
fun SubscriptionApp(
    viewModel: SubscriptionViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateUiState by viewModel.updateState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }.onFailure {
            viewModel.notifyMessage("无法打开浏览器，请手动访问：$url")
        }
    }

    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = viewModel.generateBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("无法写入目标文件")
                }
            }.onSuccess {
                viewModel.notifyMessage("JSON 备份导出成功")
            }.onFailure { err ->
                viewModel.notifyMessage("导出失败：${err.message ?: "请检查存储权限"}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("无法读取备份文件")
                }
            }.onSuccess { text ->
                pendingImportJson = text
            }.onFailure { err ->
                viewModel.notifyMessage("读取文件失败：${err.message ?: "无法打开文件"}")
            }
        }
    }

    MyApplicationTheme(themeMode = uiState.settings.themeMode) {
        SubscriptionAppContent(
            uiState = uiState,
            updateUiState = updateUiState,
            snackbarHostState = snackbarHostState,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onStatusFilterChange = viewModel::updateStatusFilter,
            onCategoryFilterChange = viewModel::updateCategoryFilter,
            onSortOptionChange = viewModel::updateSortOption,
            onPreviousMonth = { viewModel.changeCalendarMonth(-1) },
            onNextMonth = { viewModel.changeCalendarMonth(1) },
            onJumpCurrentMonth = viewModel::jumpToCurrentMonth,
            onToggleDate = viewModel::toggleCalendarDate,
            onSaveSubscription = viewModel::saveSubscription,
            onUpdateSubscriptionStatus = viewModel::updateSubscriptionStatus,
            onDeleteSubscription = viewModel::deleteSubscription,
            onBaseCurrencyChange = viewModel::updateBaseCurrency,
            onMonthlyBudgetChange = viewModel::updateMonthlyBudget,
            onThemeModeChange = viewModel::updateThemeMode,
            onUpdateExchangeRate = viewModel::updateExchangeRate,
            onResetExchangeRates = viewModel::resetExchangeRates,
            onExportJsonClick = {
                val dateSuffix = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                exportLauncher.launch("jilu_backup_$dateSuffix.json")
            },
            onImportJsonClick = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onLoadSampleData = viewModel::resetToSampleData,
            onClearAllData = viewModel::clearAllSubscriptions,
            onCheckUpdateClick = viewModel::checkForUpdate,
            onOpenGitHubClick = { openUrl(AppUpdater.githubRepoUrl) }
        )

        updateUiState.availableRelease?.let { release ->
            val apkSizeLabel = AppUpdater.formatFileSize(release.apkSizeBytes)
            val alreadyDownloaded = updateUiState.downloadedApkFile?.exists() == true
            AlertDialog(
                onDismissRequest = { viewModel.dismissUpdateDialog() },
                title = { Text("发现新版本 v${release.versionName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = buildString {
                                append("当前版本 v${BuildConfig.VERSION_NAME} → 最新 v${release.versionName}")
                                if (apkSizeLabel.isNotEmpty()) append("（$apkSizeLabel）")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (release.changelog.isNotBlank()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = release.changelog,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        if (updateUiState.isDownloading) {
                            val pct = (updateUiState.downloadProgress * 100).toInt()
                            Text(
                                text = "正在下载安装包… $pct%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { updateUiState.downloadProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                },
                confirmButton = {
                    if (release.apkDownloadUrl != null) {
                        TextButton(
                            enabled = !updateUiState.isDownloading,
                            onClick = { viewModel.downloadAndInstallUpdate() }
                        ) {
                            Text(
                                when {
                                    updateUiState.isDownloading -> "下载中…"
                                    alreadyDownloaded -> "立即安装"
                                    else -> "下载并更新"
                                }
                            )
                        }
                    } else {
                        TextButton(onClick = {
                            openUrl(release.htmlUrl.ifBlank { AppUpdater.githubReleasesUrl })
                            viewModel.dismissUpdateDialog()
                        }) {
                            Text("前往 GitHub 下载")
                        }
                    }
                },
                dismissButton = {
                    if (!updateUiState.isDownloading) {
                        TextButton(onClick = {
                            openUrl(release.htmlUrl.ifBlank { AppUpdater.githubReleasesUrl })
                        }) {
                            Text("浏览器打开")
                        }
                    }
                }
            )
        }

        pendingImportJson?.let { rawJson ->
            AlertDialog(
                onDismissRequest = { pendingImportJson = null },
                title = { Text("选择导入方式") },
                text = {
                    Text("“合并导入”会保留现有订阅并补充/更新同 ID 记录；“覆盖导入”会用备份文件完整替换当前订阅与设置。")
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.importBackupJson(rawJson, ImportMode.MERGE)
                        pendingImportJson = null
                    }) {
                        Text("合并导入")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        viewModel.importBackupJson(rawJson, ImportMode.REPLACE)
                        pendingImportJson = null
                    }) {
                        Text("覆盖导入", color = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    }
}

@Composable
fun SubscriptionAppContent(
    uiState: SubscriptionUiState,
    updateUiState: UpdateUiState = UpdateUiState(),
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSearchQueryChange: (String) -> Unit = {},
    onStatusFilterChange: (StatusFilter) -> Unit = {},
    onCategoryFilterChange: (com.yztaki.jilu.data.model.SubscriptionCategory?) -> Unit = {},
    onSortOptionChange: (com.yztaki.jilu.data.model.SortOption) -> Unit = {},
    onPreviousMonth: () -> Unit = {},
    onNextMonth: () -> Unit = {},
    onJumpCurrentMonth: () -> Unit = {},
    onToggleDate: (LocalDate) -> Unit = {},
    onSaveSubscription: (Subscription, Boolean) -> Unit = { _, _ -> },
    onUpdateSubscriptionStatus: (Subscription, com.yztaki.jilu.data.model.SubscriptionStatus) -> Unit = { _, _ -> },
    onDeleteSubscription: (Subscription) -> Unit = {},
    onBaseCurrencyChange: (com.yztaki.jilu.data.model.CurrencyCode) -> Unit = {},
    onMonthlyBudgetChange: (Double?) -> Unit = {},
    onThemeModeChange: (com.yztaki.jilu.data.model.ThemeMode) -> Unit = {},
    onUpdateExchangeRate: (com.yztaki.jilu.data.model.CurrencyCode, Double) -> Unit = { _, _ -> },
    onResetExchangeRates: () -> Unit = {},
    onExportJsonClick: () -> Unit = {},
    onImportJsonClick: () -> Unit = {},
    onLoadSampleData: () -> Unit = {},
    onClearAllData: () -> Unit = {},
    onCheckUpdateClick: () -> Unit = {},
    onOpenGitHubClick: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableStateOf(AppTab.OVERVIEW) }
    var inspectedSubscriptionId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingSubscription by remember { mutableStateOf<Subscription?>(null) }

    val inspectedSubscription = remember(inspectedSubscriptionId, uiState.subscriptions) {
        inspectedSubscriptionId?.let { id -> uiState.subscriptions.firstOrNull { it.id == id } }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (selectedTab == AppTab.OVERVIEW || selectedTab == AppTab.CALENDAR) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingSubscription = null
                        showEditor = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("添加订阅") },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                AppTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            AppTab.OVERVIEW -> OverviewScreen(
                uiState = uiState,
                onSearchQueryChange = onSearchQueryChange,
                onStatusFilterChange = onStatusFilterChange,
                onCategoryFilterChange = onCategoryFilterChange,
                onSortOptionChange = onSortOptionChange,
                onSubscriptionClick = { inspectedSubscriptionId = it.id },
                onAddClick = {
                    editingSubscription = null
                    showEditor = true
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.CALENDAR -> CalendarScreen(
                uiState = uiState,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onJumpCurrentMonth = onJumpCurrentMonth,
                onToggleDate = onToggleDate,
                onSubscriptionClick = { inspectedSubscriptionId = it.id },
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.ANALYTICS -> AnalyticsScreen(
                uiState = uiState,
                onSubscriptionClick = { inspectedSubscriptionId = it.id },
                modifier = Modifier.padding(innerPadding)
            )

            AppTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                updateUiState = updateUiState,
                onBaseCurrencyChange = onBaseCurrencyChange,
                onMonthlyBudgetChange = onMonthlyBudgetChange,
                onThemeModeChange = onThemeModeChange,
                onUpdateExchangeRate = onUpdateExchangeRate,
                onResetExchangeRates = onResetExchangeRates,
                onExportJsonClick = onExportJsonClick,
                onImportJsonClick = onImportJsonClick,
                onLoadSampleData = onLoadSampleData,
                onClearAllData = onClearAllData,
                onCheckUpdateClick = onCheckUpdateClick,
                onOpenGitHubClick = onOpenGitHubClick,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    inspectedSubscription?.let { sub ->
        SubscriptionDetailSheet(
            subscription = sub,
            settings = uiState.settings,
            today = uiState.today,
            onDismiss = { inspectedSubscriptionId = null },
            onEdit = { target ->
                inspectedSubscriptionId = null
                editingSubscription = target
                showEditor = true
            },
            onUpdateStatus = onUpdateSubscriptionStatus,
            onDelete = onDeleteSubscription
        )
    }

    if (showEditor) {
        AddEditSubscriptionDialog(
            editing = editingSubscription,
            settings = uiState.settings,
            onDismiss = {
                showEditor = false
                editingSubscription = null
            },
            onSave = onSaveSubscription
        )
    }
}

private fun samplePreviewState(): SubscriptionUiState {
    val today = LocalDate.of(2026, 12, 9)
    val subs = SubscriptionPresets.createSampleSubscriptions(today)
    val settings = AppSettings(monthlyBudget = 300.0)
    return SubscriptionUiState(
        isLoaded = true,
        subscriptions = subs,
        filteredSubscriptions = subs,
        settings = settings,
        summary = SubscriptionCalculator.computeSummary(subs, settings, today),
        selectedMonth = YearMonth.of(2026, 12),
        selectedMonthCharges = SubscriptionCalculator.scheduledChargesInMonth(
            subs,
            YearMonth.of(2026, 12),
            settings
        ),
        today = today
    )
}

@Preview(showBackground = true, name = "Overview Light")
@Composable
fun OverviewScreenPreview() {
    MyApplicationTheme(themeMode = com.yztaki.jilu.data.model.ThemeMode.LIGHT) {
        SubscriptionAppContent(uiState = samplePreviewState())
    }
}

@Preview(showBackground = true, name = "Calendar Light")
@Composable
fun CalendarScreenPreview() {
    MyApplicationTheme(themeMode = com.yztaki.jilu.data.model.ThemeMode.LIGHT) {
        CalendarScreen(
            uiState = samplePreviewState(),
            onPreviousMonth = {},
            onNextMonth = {},
            onJumpCurrentMonth = {},
            onToggleDate = {},
            onSubscriptionClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Analytics Dark")
@Composable
fun AnalyticsScreenPreview() {
    MyApplicationTheme(themeMode = com.yztaki.jilu.data.model.ThemeMode.DARK) {
        AnalyticsScreen(
            uiState = samplePreviewState(),
            onSubscriptionClick = {}
        )
    }
}
