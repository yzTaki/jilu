package com.yztaki.jilu.data.repository

import android.content.Context
import com.yztaki.jilu.data.model.AppSettings
import com.yztaki.jilu.data.model.ImportMode
import com.yztaki.jilu.data.model.Subscription
import com.yztaki.jilu.data.model.SubscriptionBackup
import com.yztaki.jilu.data.model.SubscriptionPresets
import com.yztaki.jilu.data.serialization.SubscriptionJsonCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class StoreSnapshot(
    val subscriptions: List<Subscription> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val loaded: Boolean = false
)

data class ImportResult(
    val importedCount: Int,
    val totalCountAfter: Int
)

class SubscriptionRepository(
    private val storageFile: File
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(StoreSnapshot())
    val state: StateFlow<StoreSnapshot> = _state.asStateFlow()

    suspend fun loadOrInitialize() {
        mutex.withLock {
            if (_state.value.loaded) return
            val loadedSnapshot = withContext(Dispatchers.IO) {
                if (storageFile.exists()) {
                    runCatching {
                        val content = storageFile.readText(Charsets.UTF_8)
                        val parsed = SubscriptionJsonCodec.decode(content)
                        StoreSnapshot(
                            subscriptions = parsed.subscriptions,
                            settings = parsed.settings,
                            loaded = true
                        )
                    }.getOrNull()
                } else {
                    null
                }
            }

            if (loadedSnapshot != null) {
                _state.value = loadedSnapshot
            } else {
                val initial = StoreSnapshot(
                    subscriptions = SubscriptionPresets.createSampleSubscriptions(),
                    settings = AppSettings(),
                    loaded = true
                )
                _state.value = initial
                persistLocked(initial)
            }
        }
    }

    suspend fun upsertSubscription(subscription: Subscription) {
        mutex.withLock {
            val current = _state.value
            val existingIndex = current.subscriptions.indexOfFirst { it.id == subscription.id }
            val updatedList = if (existingIndex >= 0) {
                current.subscriptions.toMutableList().apply { set(existingIndex, subscription) }
            } else {
                listOf(subscription) + current.subscriptions
            }
            val next = current.copy(subscriptions = updatedList, loaded = true)
            _state.value = next
            persistLocked(next)
        }
    }

    suspend fun deleteSubscription(id: String) {
        mutex.withLock {
            val current = _state.value
            val next = current.copy(
                subscriptions = current.subscriptions.filterNot { it.id == id },
                loaded = true
            )
            _state.value = next
            persistLocked(next)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        mutex.withLock {
            val current = _state.value
            val next = current.copy(settings = transform(current.settings), loaded = true)
            _state.value = next
            persistLocked(next)
        }
    }

    suspend fun resetToSampleData() {
        mutex.withLock {
            val current = _state.value
            val next = current.copy(
                subscriptions = SubscriptionPresets.createSampleSubscriptions(),
                loaded = true
            )
            _state.value = next
            persistLocked(next)
        }
    }

    suspend fun clearAllSubscriptions() {
        mutex.withLock {
            val current = _state.value
            val next = current.copy(
                subscriptions = emptyList(),
                loaded = true
            )
            _state.value = next
            persistLocked(next)
        }
    }

    suspend fun exportBackupJson(): String = mutex.withLock {
        val current = _state.value
        val backup = SubscriptionBackup(
            version = SubscriptionBackup.CURRENT_VERSION,
            exportedAt = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            settings = current.settings,
            subscriptions = current.subscriptions
        )
        SubscriptionJsonCodec.encode(backup)
    }

    suspend fun importBackupJson(json: String, mode: ImportMode): ImportResult = mutex.withLock {
        val backup = SubscriptionJsonCodec.decode(json)
        val current = _state.value
        val mergedList = when (mode) {
            ImportMode.REPLACE -> backup.subscriptions
            ImportMode.MERGE -> {
                val map = LinkedHashMap<String, Subscription>()
                current.subscriptions.forEach { map[it.id] = it }
                backup.subscriptions.forEach { map[it.id] = it }
                map.values.toList()
            }
        }
        val nextSettings = when (mode) {
            ImportMode.REPLACE -> backup.settings
            ImportMode.MERGE -> current.settings
        }
        val next = StoreSnapshot(
            subscriptions = mergedList,
            settings = nextSettings,
            loaded = true
        )
        _state.value = next
        persistLocked(next)
        ImportResult(
            importedCount = backup.subscriptions.size,
            totalCountAfter = mergedList.size
        )
    }

    private suspend fun persistLocked(snapshot: StoreSnapshot) {
        withContext(Dispatchers.IO) {
            storageFile.parentFile?.mkdirs()
            val backup = SubscriptionBackup(
                version = SubscriptionBackup.CURRENT_VERSION,
                exportedAt = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                settings = snapshot.settings,
                subscriptions = snapshot.subscriptions
            )
            val json = SubscriptionJsonCodec.encode(backup)
            val tempFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
            tempFile.writeText(json, Charsets.UTF_8)
            if (storageFile.exists() && !storageFile.delete()) {
                // Fallback direct write if delete fails on certain filesystems
                storageFile.writeText(json, Charsets.UTF_8)
                tempFile.delete()
            } else if (!tempFile.renameTo(storageFile)) {
                storageFile.writeText(json, Charsets.UTF_8)
                tempFile.delete()
            }
        }
    }

    companion object {
        private const val STORE_FILE_NAME = "subscriptions_store.json"

        fun create(context: Context): SubscriptionRepository {
            val file = File(context.applicationContext.filesDir, STORE_FILE_NAME)
            return SubscriptionRepository(file)
        }
    }
}
