package com.yztaki.jilu.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.BillingCycle
import com.yztaki.jilu.data.model.CurrencyCode
import com.yztaki.jilu.data.model.IconPreset
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionCategory
import com.yztaki.jilu.data.model.SubscriptionPresets
import com.yztaki.jilu.data.model.SubscriptionStatus
import com.yztaki.jilu.domain.SubscriptionCalculator
import com.yztaki.jilu.ui.components.IconImageCodec
import com.yztaki.jilu.ui.components.MinimalCard
import com.yztaki.jilu.ui.components.PresetOrMonogramAvatar
import com.yztaki.jilu.ui.components.StatusPill
import com.yztaki.jilu.ui.components.SubscriptionAvatar
import com.yztaki.jilu.ui.theme.AccentAmber
import com.yztaki.jilu.ui.theme.AccentCoral
import com.yztaki.jilu.ui.theme.AccentEmerald
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

private val fullDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailSheet(
    subscription: Subscription,
    settings: AppSettings,
    today: LocalDate,
    onDismiss: () -> Unit,
    onEdit: (Subscription) -> Unit,
    onUpdateStatus: (Subscription, SubscriptionStatus) -> Unit,
    onDelete: (Subscription) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val nextDate = SubscriptionCalculator.nextBillingDate(subscription, today)
    val daysUntil = SubscriptionCalculator.daysUntilNextBilling(subscription, today)
    val monthlyEquiv = SubscriptionCalculator.monthlyNormalizedAmount(subscription, settings)
    val yearlyEquiv = SubscriptionCalculator.yearlyNormalizedAmount(subscription, settings)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubscriptionAvatar(
                    subscription = subscription,
                    size = 56.dp,
                    dimmed = subscription.status != SubscriptionStatus.ACTIVE
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val (pillBg, pillFg) = when (subscription.status) {
                            SubscriptionStatus.ACTIVE -> AccentEmerald.copy(alpha = 0.14f) to AccentEmerald
                            SubscriptionStatus.PAUSED -> AccentAmber.copy(alpha = 0.14f) to AccentAmber
                            SubscriptionStatus.CANCELLED -> AccentCoral.copy(alpha = 0.14f) to AccentCoral
                        }
                        StatusPill(
                            text = subscription.status.displayName,
                            containerColor = pillBg,
                            contentColor = pillFg
                        )
                        Text(
                            text = "${subscription.category.displayName} · ${subscription.cycle.subscriptionLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            MinimalCard(
                cornerRadius = 18.dp,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DetailMetricCol(
                        label = "账单原价",
                        value = SubscriptionCalculator.formatMoney(
                            subscription.amount,
                            subscription.currency,
                            compact = true
                        ) + subscription.cycle.shortUnit
                    )
                    DetailMetricCol(
                        label = "月均折算",
                        value = SubscriptionCalculator.formatMoney(monthlyEquiv, settings.baseCurrency),
                        alignment = Alignment.CenterHorizontally
                    )
                    DetailMetricCol(
                        label = "年度折算",
                        value = SubscriptionCalculator.formatMoney(yearlyEquiv, settings.baseCurrency, compact = true),
                        alignment = Alignment.End
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subscription.status == SubscriptionStatus.ACTIVE) {
                    DetailInfoRow(
                        label = "下次扣费日期",
                        value = "${nextDate.format(fullDateFormatter)}（${SubscriptionCalculator.formatCountdown(daysUntil)}）"
                    )
                }
                DetailInfoRow(
                    label = "首扣 / 基准日期",
                    value = subscription.firstBillingDate.format(fullDateFormatter)
                )
                DetailInfoRow(
                    label = "自动续费",
                    value = if (subscription.autoRenew) "已开启" else "手动续费"
                )
                if (subscription.paymentMethod.isNotBlank()) {
                    DetailInfoRow(
                        label = "支付方式",
                        value = subscription.paymentMethod
                    )
                }
                if (subscription.note.isNotBlank()) {
                    DetailInfoRow(
                        label = "备注",
                        value = subscription.note
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onEdit(subscription) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("编辑")
                }

                val isPausedOrCancelled = subscription.status != SubscriptionStatus.ACTIVE
                OutlinedButton(
                    onClick = {
                        val target = if (isPausedOrCancelled) {
                            SubscriptionStatus.ACTIVE
                        } else {
                            SubscriptionStatus.PAUSED
                        }
                        onUpdateStatus(subscription, target)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isPausedOrCancelled) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPausedOrCancelled) "恢复生效" else "暂停订阅")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (subscription.status != SubscriptionStatus.CANCELLED) {
                    OutlinedButton(
                        onClick = {
                            onUpdateStatus(subscription, SubscriptionStatus.CANCELLED)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("标记已取消")
                    }
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("删除")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除「${subscription.name}」？") },
            text = { Text("删除后将无法恢复，如只是暂时不用也可以选择“暂停订阅”。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(subscription)
                    onDismiss()
                }) {
                    Text("确认删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun DetailMetricCol(
    label: String,
    value: String,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = alignment, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditSubscriptionDialog(
    editing: Subscription?,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (Subscription, Boolean) -> Unit
) {
    val isNew = editing == null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
    var amountText by remember(editing) {
        mutableStateOf(
            editing?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }
    var currency by remember(editing) { mutableStateOf(editing?.currency ?: settings.baseCurrency) }
    var cycle by remember(editing) { mutableStateOf(editing?.cycle ?: BillingCycle.MONTHLY) }
    var category by remember(editing) { mutableStateOf(editing?.category ?: SubscriptionCategory.ENTERTAINMENT) }
    var firstBillingDate by remember(editing) { mutableStateOf(editing?.firstBillingDate ?: LocalDate.now()) }
    var status by remember(editing) { mutableStateOf(editing?.status ?: SubscriptionStatus.ACTIVE) }
    var brandColorHex by remember(editing) {
        mutableLongStateOf(editing?.brandColorHex ?: SubscriptionPresets.brandColorPalette.first())
    }
    var iconText by remember(editing) { mutableStateOf(editing?.iconText.orEmpty()) }
    var iconPreset by remember(editing) { mutableStateOf(editing?.iconPreset ?: IconPreset.MONOGRAM) }
    var customIconBase64 by remember(editing) { mutableStateOf(editing?.customIconBase64.orEmpty()) }
    var paymentMethod by remember(editing) { mutableStateOf(editing?.paymentMethod.orEmpty()) }
    var note by remember(editing) { mutableStateOf(editing?.note.orEmpty()) }
    var autoRenew by remember(editing) { mutableStateOf(editing?.autoRenew ?: true) }

    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            IconImageCodec.encodeUriToBase64(context, uri)
                .onSuccess { encoded ->
                    customIconBase64 = encoded
                    validationError = null
                }
                .onFailure { err ->
                    validationError = "图片读取失败：${err.message ?: "请换一张图片试试"}"
                }
        }
    }

    val liveAvatarSub = remember(name, brandColorHex, iconText, iconPreset, customIconBase64) {
        Subscription(
            id = "live-avatar",
            name = name.ifBlank { "订" },
            amount = 0.0,
            brandColorHex = brandColorHex,
            iconText = iconText,
            iconPreset = iconPreset,
            customIconBase64 = customIconBase64
        )
    }

    val parsedAmount = amountText.trim().toDoubleOrNull()
    val previewSub = if (parsedAmount != null && parsedAmount >= 0.0) {
        liveAvatarSub.copy(
            amount = parsedAmount,
            currency = currency,
            cycle = cycle,
            category = category,
            firstBillingDate = firstBillingDate,
            status = status
        )
    } else null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = { Text(if (isNew) "添加订阅" else "编辑订阅") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val cleanName = name.trim()
                                val amount = amountText.trim().toDoubleOrNull()
                                when {
                                    cleanName.isEmpty() -> validationError = "请输入订阅服务名称"
                                    amount == null || amount < 0.0 || !amount.isFinite() ->
                                        validationError = "请输入有效的扣费金额"
                                    else -> {
                                        val result = Subscription(
                                            id = editing?.id ?: UUID.randomUUID().toString(),
                                            name = cleanName,
                                            amount = amount,
                                            currency = currency,
                                            cycle = cycle,
                                            category = category,
                                            firstBillingDate = firstBillingDate,
                                            status = status,
                                            brandColorHex = brandColorHex,
                                            iconText = iconText.trim().take(2),
                                            iconPreset = iconPreset,
                                            customIconBase64 = customIconBase64,
                                            paymentMethod = paymentMethod.trim(),
                                            note = note.trim(),
                                            autoRenew = autoRenew,
                                            createdAtEpochMillis = editing?.createdAtEpochMillis
                                                ?: System.currentTimeMillis()
                                        )
                                        onSave(result, isNew)
                                        onDismiss()
                                    }
                                }
                            }
                        ) {
                            Text("保存", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isNew) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "热门服务快速填充",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SubscriptionPresets.presets) { preset ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            name = preset.name
                                            amountText = if (preset.defaultAmount % 1.0 == 0.0) {
                                                preset.defaultAmount.toLong().toString()
                                            } else {
                                                preset.defaultAmount.toString()
                                            }
                                            currency = preset.currency
                                            cycle = preset.cycle
                                            category = preset.category
                                            brandColorHex = preset.brandColorHex
                                            iconText = preset.iconText
                                            iconPreset = preset.iconPreset
                                            customIconBase64 = ""
                                            paymentMethod = preset.paymentMethod
                                            validationError = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PresetOrMonogramAvatar(
                                            label = preset.iconText,
                                            colorHex = preset.brandColorHex,
                                            preset = preset.iconPreset,
                                            size = 30.dp
                                        )
                                        Column {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = SubscriptionCalculator.formatMoney(
                                                    preset.defaultAmount,
                                                    preset.currency,
                                                    compact = true
                                                ) + preset.cycle.shortUnit,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                validationError?.let { error ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Avatar & Basic Info Card
                MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SubscriptionAvatar(
                            subscription = liveAvatarSub,
                            size = 60.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "订阅图标",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { imagePickerLauncher.launch("image/*") },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (customIconBase64.isBlank()) "从相册选图" else "更换图片")
                                }
                                if (customIconBase64.isNotBlank()) {
                                    TextButton(
                                        onClick = { customIconBase64 = "" }
                                    ) {
                                        Text("恢复默认图标")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationError = null
                        },
                        label = { Text("订阅名称 *") },
                        placeholder = { Text("如 iCloud、原神、网易云音乐") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = {
                                amountText = it
                                validationError = null
                            },
                            label = { Text("扣费金额 (${currency.symbol}) *") },
                            placeholder = { Text("0.00") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = iconText,
                            onValueChange = { if (it.length <= 2) iconText = it },
                            label = { Text("圆标文字") },
                            placeholder = { Text("1-2字") },
                            singleLine = true,
                            enabled = customIconBase64.isBlank() && iconPreset == IconPreset.MONOGRAM,
                            modifier = Modifier.weight(0.8f)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "计费币种",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CurrencyCode.entries.forEach { code ->
                            FilterChip(
                                selected = currency == code,
                                onClick = { currency = code },
                                label = { Text("${code.symbol} ${code.name}") },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "计费周期",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BillingCycle.entries.forEach { option ->
                            FilterChip(
                                selected = cycle == option,
                                onClick = { cycle = option },
                                label = { Text(option.subscriptionLabel) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    if (previewSub != null) {
                        Spacer(Modifier.height(10.dp))
                        val previewMonthly = SubscriptionCalculator.monthlyNormalizedAmount(previewSub, settings)
                        val previewYearly = SubscriptionCalculator.yearlyNormalizedAmount(previewSub, settings)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "折算月均 ${SubscriptionCalculator.formatMoney(previewMonthly, settings.baseCurrency)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "年均 ${SubscriptionCalculator.formatMoney(previewYearly, settings.baseCurrency, compact = true)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Icon Style, Category & Brand Color Card
                MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    if (customIconBase64.isBlank()) {
                        Text(
                            text = "内置图标样式",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = iconPreset == preset,
                                    onClick = { iconPreset = preset },
                                    label = { Text(preset.displayName) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    Text(
                        text = "所属分类",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SubscriptionCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.displayName) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "品牌标色",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SubscriptionPresets.brandColorPalette.forEach { colorHex ->
                            val selected = brandColorHex == colorHex
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorHex))
                                    .let {
                                        if (selected) {
                                            it.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else it
                                    }
                                    .clickable { brandColorHex = colorHex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Schedule & Notes Card
                MinimalCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "续费基准日（首扣或下次续费日）",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = firstBillingDate.format(fullDateFormatter),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "选择日期",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = { paymentMethod = it },
                        label = { Text("支付方式（可选）") },
                        placeholder = { Text("如 微信支付、支付宝、Apple Pay") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubscriptionPresets.commonPaymentMethods) { method ->
                            FilterChip(
                                selected = paymentMethod == method,
                                onClick = { paymentMethod = method },
                                label = { Text(method) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "自动续费",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "开启后列表右侧显示自动续费标识",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoRenew,
                            onCheckedChange = { autoRenew = it }
                        )
                    }

                    if (!isNew) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "订阅状态",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SubscriptionStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = status == st,
                                    onClick = { status = st },
                                    label = { Text(st.displayName) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("备注（可选）") },
                        placeholder = { Text("记录账号、家庭共享成员或退订备忘") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = firstBillingDate
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        firstBillingDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    showDatePicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
