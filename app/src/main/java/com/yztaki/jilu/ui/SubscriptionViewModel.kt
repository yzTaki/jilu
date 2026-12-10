package com.yztaki.jilu.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yztaki.jilu.BuildConfig
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.ImportMode
import com.yztaki.jilu.data.model.SortOption
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.data.model.ThemeMode
import com.yztaki.jilu.data.repository.SubscriptionRepository
import com.yztaki.jilu.data.update.ApkInstallLaunchResult
import com.yztaki.jilu.data.update.AppUpdater
import com.yztaki.jilu.data.update.GitHubReleaseInfo
import com.yztaki.jilu.data.update.UpdateCheckResult
import com.yztaki.jilu.domain.ScheduledCharge
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.domain.SubscriptionSummary
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth

data class UpdateUiState(
    val isChecking: Boolean = false,
    val availableRelease: GitHubReleaseInfo? = null,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApkFile: File? = null,
    val statusHint: String = "点击检查 GitHub Releases 最新版本"
)

enum class StatusFilter(val label: String) {
    ALL("全部"),
    ACTIVE("生效中"),
    PAUSED("已暂停"),
    CANCELLED("已取消")
}

data class SubscriptionUiState(
    val isLoaded: Boolean = false,
    val subscriptions: List<Subscription> = emptyList(),
    val filteredSubscriptions: List<Subscription> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val summary: SubscriptionSummary = SubscriptionCalculator.computeSummary(emptyList(), AppSettings()),
    val searchQuery: String = "",
    val statusFilter: StatusFilter = StatusFilter.ALL,
    val selectedCategory: SubscriptionCategory? = null,
    val sortOption: SortOption = SortOption.NEXT_BILLING,
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate? = null,
    val selectedMonthCharges: List<ScheduledCharge> = emptyList(),
    val today: LocalDate = LocalDate.now()
)

class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SubscriptionRepository.create(application)

    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow(StatusFilter.ALL)
    private val selectedCategory = MutableStateFlow<SubscriptionCategory?>(null)
    private val sortOption = MutableStateFlow(SortOption.NEXT_BILLING)
    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedCalendarDate = MutableStateFlow<LocalDate?>(null)

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _updateState = MutableStateFlow(UpdateUiState())
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()

    private val filterFlow = combine(
        searchQuery,
        statusFilter,
        selectedCategory,
        sortOption
    ) { query, status, category, sort ->
        FilterParams(query, status, category, sort)
    }

    private val calendarFlow = combine(
        selectedMonth,
        selectedCalendarDate
    ) { month, date ->
        month to date
    }

    val uiState: StateFlow<SubscriptionUiState> = combine(
        repository.state,
        filterFlow,
        calendarFlow
    ) { store, filters, (month, calendarDate) ->
        val today = LocalDate.now()
        val summary = SubscriptionCalculator.computeSummary(
            subscriptions = store.subscriptions,
            settings = store.settings,
            today = today
        )
        val filtered = applyFiltersAndSort(
            list = store.subscriptions,
            filters = filters,
            settings = store.settings,
            today = today
        )
        val monthCharges = SubscriptionCalculator.scheduledChargesInMonth(
            subscriptions = store.subscriptions,
            yearMonth = month,
            settings = store.settings
        )
        val validSelectedDate = calendarDate?.takeIf { YearMonth.from(it) == month }
        SubscriptionUiState(
            isLoaded = store.loaded,
            subscriptions = store.subscriptions,
            filteredSubscriptions = filtered,
            settings = store.settings,
            summary = summary,
            searchQuery = filters.query,
            statusFilter = filters.statusFilter,
            selectedCategory = filters.category,
            sortOption = filters.sortOption,
            selectedMonth = month,
            selectedCalendarDate = validSelectedDate,
            selectedMonthCharges = monthCharges,
            today = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubscriptionUiState()
    )

    init {
        viewModelScope.launch {
            repository.loadOrInitialize()
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateStatusFilter(filter: StatusFilter) {
        statusFilter.value = filter
    }

    fun updateCategoryFilter(category: SubscriptionCategory?) {
        selectedCategory.value = category
    }

    fun updateSortOption(option: SortOption) {
        sortOption.value = option
    }

    fun changeCalendarMonth(deltaMonths: Long) {
        val next = selectedMonth.value.plusMonths(deltaMonths)
        selectedMonth.value = next
        selectedCalendarDate.value = null
    }

    fun jumpToCurrentMonth() {
        selectedMonth.value = YearMonth.now()
        selectedCalendarDate.value = null
    }

    fun toggleCalendarDate(date: LocalDate) {
        selectedCalendarDate.value = if (selectedCalendarDate.value == date) null else date
    }

    fun saveSubscription(subscription: Subscription, isNew: Boolean) {
        viewModelScope.launch {
            repository.upsertSubscription(subscription)
            _toastMessage.tryEmit(if (isNew) "已添加「${subscription.name}」" else "已更新「${subscription.name}」")
        }
    }

    fun updateSubscriptionStatus(subscription: Subscription, newStatus: SubscriptionStatus) {
        viewModelScope.launch {
            repository.upsertSubscription(subscription.copy(status = newStatus))
            _toastMessage.tryEmit("「${subscription.name}」已标记为${newStatus.displayName}")
        }
    }

    fun deleteSubscription(subscription: Subscription) {
        viewModelScope.launch {
            repository.deleteSubscription(subscription.id)
            _toastMessage.tryEmit("已删除「${subscription.name}」")
        }
    }

    fun updateBaseCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(baseCurrency = currency) }
            _toastMessage.tryEmit("基准货币已切换为 ${currency.displayName}")
        }
    }

    fun updateMonthlyBudget(budget: Double?) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(monthlyBudget = budget?.takeIf { v -> v > 0.0 }) }
            _toastMessage.tryEmit(if (budget != null && budget > 0.0) "月度预算已更新" else "已清除月度预算")
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun updateExchangeRate(currency: CurrencyCode, rateToCny: Double) {
        if (currency == CurrencyCode.CNY || rateToCny <= 0.0 || !rateToCny.isFinite()) return
        viewModelScope.launch {
            repository.updateSettings { current ->
                val updated = current.effectiveRatesToCny().toMutableMap()
                updated[currency] = rateToCny
                current.copy(customRatesToCny = updated)
            }
            _toastMessage.tryEmit("${currency.name} 汇率已更新")
        }
    }

    fun resetExchangeRates() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(customRatesToCny = CurrencyCode.defaultRatesToCny()) }
            _toastMessage.tryEmit("已恢复默认参考汇率")
        }
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.resetToSampleData()
            _toastMessage.tryEmit("已加载示例订阅数据")
        }
    }

    fun clearAllSubscriptions() {
        viewModelScope.launch {
            repository.clearAllSubscriptions()
            _toastMessage.tryEmit("已清空所有订阅记录")
        }
    }

    suspend fun generateBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String, mode: ImportMode) {
        viewModelScope.launch {
            runCatching {
                repository.importBackupJson(json, mode)
            }.onSuccess { result ->
                val modeText = if (mode == ImportMode.MERGE) "合并" else "覆盖"
                _toastMessage.tryEmit("${modeText}导入成功：读取 ${result.importedCount} 条，当前共 ${result.totalCountAfter} 条")
            }.onFailure { err ->
                _toastMessage.tryEmit("导入失败：${err.message ?: "JSON 格式错误"}")
            }
        }
    }

    fun notifyMessage(message: String) {
        _toastMessage.tryEmit(message)
    }

    fun checkForUpdate() {
        if (_updateState.value.isChecking || _updateState.value.isDownloading) return
        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isChecking = true,
                    statusHint = "正在连接 GitHub 检查最新版本…"
                )
            }
            when (val result = AppUpdater.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableRelease = result.release,
                            downloadedApkFile = null,
                            downloadProgress = 0f,
                            statusHint = "发现新版本 v${result.release.versionName}"
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusHint = "当前已是最新版本 v${result.currentVersion}"
                        )
                    }
                    _toastMessage.tryEmit("当前已是最新版本 v${result.currentVersion}")
                }
                UpdateCheckResult.NoReleaseYet -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusHint = "GitHub 仓库暂未发布 Release，当前为 v${BuildConfig.VERSION_NAME}"
                        )
                    }
                    _toastMessage.tryEmit("仓库暂未发布 Release，当前已是最新")
                }
                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            statusHint = result.message
                        )
                    }
                    _toastMessage.tryEmit(result.message)
                }
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val current = _updateState.value
        val release = current.availableRelease ?: return
        if (current.isDownloading) return

        // If already downloaded, launch installer directly
        val existingApk = current.downloadedApkFile
        if (existingApk != null && existingApk.exists()) {
            triggerInstall(existingApk)
            return
        }

        viewModelScope.launch {
            _updateState.update { it.copy(isDownloading = true, downloadProgress = 0f) }
            val result = AppUpdater.downloadApk(
                context = getApplication(),
                release = release,
                onProgress = { progress ->
                    _updateState.update { it.copy(downloadProgress = progress) }
                }
            )
            result.onSuccess { apkFile ->
                _updateState.update {
                    it.copy(
                        isDownloading = false,
                        downloadProgress = 1f,
                        downloadedApkFile = apkFile
                    )
                }
                triggerInstall(apkFile)
            }.onFailure { err ->
                _updateState.update { it.copy(isDownloading = false, downloadProgress = 0f) }
                _toastMessage.tryEmit(err.message ?: "下载安装包失败")
            }
        }
    }

    private fun triggerInstall(apkFile: File) {
        when (val launch = AppUpdater.launchApkInstall(getApplication(), apkFile)) {
            ApkInstallLaunchResult.LaunchedInstaller -> {
                _toastMessage.tryEmit("已拉起系统安装界面")
            }
            ApkInstallLaunchResult.NeedsInstallPermission -> {
                _toastMessage.tryEmit("请允许「记录」安装未知应用，返回后再点“立即安装”")
            }
            is ApkInstallLaunchResult.Failed -> {
                _toastMessage.tryEmit(launch.message)
            }
        }
    }

    fun dismissUpdateDialog() {
        if (_updateState.value.isDownloading) return
        _updateState.update { it.copy(availableRelease = null) }
    }

    private fun applyFiltersAndSort(
        list: List<Subscription>,
        filters: FilterParams,
        settings: AppSettings,
        today: LocalDate
    ): List<Subscription> {
        val query = filters.query.trim().lowercase()
        val filtered = list.filter { sub ->
            val matchesStatus = when (filters.statusFilter) {
                StatusFilter.ALL -> true
                StatusFilter.ACTIVE -> sub.status == SubscriptionStatus.ACTIVE
                StatusFilter.PAUSED -> sub.status == SubscriptionStatus.PAUSED
                StatusFilter.CANCELLED -> sub.status == SubscriptionStatus.CANCELLED
            }
            val matchesCategory = filters.category == null || sub.category == filters.category
            val matchesQuery = query.isEmpty() ||
                sub.name.lowercase().contains(query) ||
                sub.category.displayName.lowercase().contains(query) ||
                sub.paymentMethod.lowercase().contains(query) ||
                sub.note.lowercase().contains(query)
            matchesStatus && matchesCategory && matchesQuery
        }

        return when (filters.sortOption) {
            SortOption.NEXT_BILLING -> filtered.sortedWith(
                compareBy<Subscription> { if (it.status == SubscriptionStatus.ACTIVE) 0 else 1 }
                    .thenBy { SubscriptionCalculator.nextBillingDate(it, today) }
                    .thenByDescending { SubscriptionCalculator.monthlyNormalizedAmount(it, settings) }
            )
            SortOption.MONTHLY_COST_DESC -> filtered.sortedWith(
                compareBy<Subscription> { if (it.status == SubscriptionStatus.ACTIVE) 0 else 1 }
                    .thenByDescending { SubscriptionCalculator.monthlyNormalizedAmount(it, settings) }
            )
            SortOption.NAME_ASC -> filtered.sortedWith(
                compareBy<Subscription> { if (it.status == SubscriptionStatus.ACTIVE) 0 else 1 }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    private data class FilterParams(
        val query: String,
        val statusFilter: StatusFilter,
        val category: SubscriptionCategory?,
        val sortOption: SortOption
    )
}
