package io.github.aliomar139.nevermiss.ui

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.aliomar139.nevermiss.data.local.AppDatabase
import io.github.aliomar139.nevermiss.data.repository.NotificationRepository
import io.github.aliomar139.nevermiss.data.repository.ChatMarks
import io.github.aliomar139.nevermiss.data.repository.PreferencesRepository
import io.github.aliomar139.nevermiss.data.repository.ThemeMode
import io.github.aliomar139.nevermiss.domain.model.AppPolicy
import io.github.aliomar139.nevermiss.domain.model.CaptureGap
import io.github.aliomar139.nevermiss.domain.model.ChatPolicy
import io.github.aliomar139.nevermiss.domain.model.NotificationItem
import io.github.aliomar139.nevermiss.domain.model.NotificationType
import io.github.aliomar139.nevermiss.domain.model.RecorderHealth
import io.github.aliomar139.nevermiss.domain.model.RecordingPolicy
import io.github.aliomar139.nevermiss.service.NotificationRecorderService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class DateFilter(val label: String) {
    ALL("All Time"),
    TODAY("Today"),
    YESTERDAY("Yesterday"),
    LAST_7_DAYS("Last 7 Days")
}

data class TimelineUiState(
    val notifications: List<NotificationItem> = emptyList(),
    val searchQuery: String = "",
    val selectedType: NotificationType? = null,
    val selectedDateFilter: DateFilter = DateFilter.ALL,
    val selectedPackage: String? = null,
    val isSortNewestFirst: Boolean = true,
    val selectedIds: Set<Long> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val totalCount: Int = 0,
    val hasMore: Boolean = false
)

private const val TIMELINE_PAGE_SIZE = 200

private data class TimelineFilter(
    val query: String = "",
    val type: NotificationType? = null,
    val date: DateFilter = DateFilter.ALL,
    val packageName: String? = null,
    val newestFirst: Boolean = true,
    val limit: Int = TIMELINE_PAGE_SIZE
)

internal fun dateBounds(filter: DateFilter, now: Long = System.currentTimeMillis()): Pair<Long, Long> {
    if (filter == DateFilter.ALL) return Long.MIN_VALUE to Long.MAX_VALUE
    val calendar = Calendar.getInstance().apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val today = calendar.timeInMillis
    val from = when (filter) {
        DateFilter.YESTERDAY -> -1
        DateFilter.LAST_7_DAYS -> -6
        else -> 0
    }
    calendar.add(Calendar.DATE, from)
    return calendar.timeInMillis to if (filter == DateFilter.YESTERDAY) today else Long.MAX_VALUE
}
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext
    private val database = AppDatabase.getInstance(context)
    val repository = NotificationRepository(database)
    val preferencesRepository = PreferencesRepository(context)

    // Setup & Health State
    private val _hasNotificationAccess = MutableStateFlow(false)
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess.asStateFlow()

    private val _isBatteryOptimizationExempt = MutableStateFlow(false)
    val isBatteryOptimizationExempt: StateFlow<Boolean> = _isBatteryOptimizationExempt.asStateFlow()

    val isServiceConnected: StateFlow<Boolean> = NotificationRecorderService.isServiceConnected

    // Null until the saved value is read, so the first frame never shows the wrong theme or screen.
    val themeMode: StateFlow<ThemeMode?> = preferencesRepository.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val defaultPolicy: StateFlow<RecordingPolicy> = preferencesRepository.defaultPolicyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecordingPolicy.TEMPORARY)

    val favoriteApps: StateFlow<Set<String>> = preferencesRepository.favoriteAppsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val chatMarks = preferencesRepository.chatMarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ChatMarks())

    fun setChatPinned(chatKey: String, pinned: Boolean) {
        viewModelScope.launch { preferencesRepository.setChatPinned(chatKey, pinned) }
    }

    fun setChatImportant(chatKey: String, important: Boolean) {
        viewModelScope.launch { preferencesRepository.setChatImportant(chatKey, important) }
    }

    val defaultRetentionHours: StateFlow<Long> = preferencesRepository.defaultRetentionHoursFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 168L)

    val isSetupCompleted: StateFlow<Boolean?> = preferencesRepository.isSetupCompletedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allAppPolicies: StateFlow<List<AppPolicy>> = repository.allAppPolicies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allChatPolicies: StateFlow<List<ChatPolicy>> = repository.allChatPolicies
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGaps: StateFlow<List<CaptureGap>> = repository.allGaps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val gapCount: StateFlow<Int> = repository.gapCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recordedPackages: StateFlow<List<String>> = repository.recordedPackages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val latestNotification: StateFlow<NotificationItem?> = repository.latestNotification
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val archive = repository.allNotifications.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val archiveCount = repository.notificationCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val filters = MutableStateFlow(TimelineFilter())
    private val calendarRefresh = MutableStateFlow(0L)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val multiSelect = MutableStateFlow(false)

    private val filteredPage = combine(filters, calendarRefresh) { filter, _ -> filter }
        .flatMapLatest { filter ->
            flow {
                if (filter.query.isNotBlank()) delay(200)
                val (from, until) = dateBounds(filter.date)
                emitAll(
                    repository.searchNotifications(
                        filter.query, filter.type, filter.packageName, from, until,
                        filter.newestFirst, filter.limit + 1
                    ).map { filter to it }
                )
            }
        }

    val timelineState: StateFlow<TimelineUiState> = combine(
        filteredPage, filters, selectedIds, multiSelect, archiveCount
    ) { (loadedFilter, page), filter, selected, selecting, total ->
        val current = if (loadedFilter == filter) page else emptyList()
        val visible = current.take(filter.limit)
        TimelineUiState(
            notifications = visible,
            searchQuery = filter.query,
            selectedType = filter.type,
            selectedDateFilter = filter.date,
            selectedPackage = filter.packageName,
            isSortNewestFirst = filter.newestFirst,
            selectedIds = visible.mapNotNull { it.id.takeIf(selected::contains) }.toSet(),
            isMultiSelectMode = selecting,
            totalCount = total,
            hasMore = current.size > filter.limit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TimelineUiState())

    val healthState: StateFlow<RecorderHealth> = combine(
        isServiceConnected,
        _hasNotificationAccess,
        _isBatteryOptimizationExempt,
        latestNotification,
        gapCount,
        allGaps
    ) { params ->
        val connected = params[0] as Boolean
        val access = params[1] as Boolean
        val battery = params[2] as Boolean
        val latest = params[3] as NotificationItem?
        val gapsCount = params[4] as Int
        @Suppress("UNCHECKED_CAST")
        val gapsList = params[5] as List<CaptureGap>
        val ready = access && connected
        RecorderHealth(
            isConnected = connected,
            hasNotificationAccess = access,
            isBatteryOptimizationExempt = battery,
            lastNotificationTime = latest?.timestamp,
            possibleGapsCount = gapsCount,
            recentGaps = gapsList.take(10),
            isReady = ready
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecorderHealth())

    init {
        refreshPermissionStates()
        viewModelScope.launch(Dispatchers.IO) { repository.cleanExpired() }
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val (today, _) = dateBounds(DateFilter.TODAY, now)
                val nextDay = Calendar.getInstance().apply {
                    timeInMillis = today
                    add(Calendar.DATE, 1)
                }
                delay((nextDay.timeInMillis - now).coerceAtLeast(1))
                calendarRefresh.value = System.currentTimeMillis()
            }
        }
    }

    fun refreshPermissionStates() {
        _hasNotificationAccess.value = NotificationRecorderService.isNotificationAccessGranted(context)
        _isBatteryOptimizationExempt.value =
            context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        calendarRefresh.value = System.currentTimeMillis()
    }

    fun setSearchQuery(query: String) = changeFilter { it.copy(query = query) }
    fun setSelectedType(type: NotificationType?) = changeFilter { it.copy(type = type) }
    fun setSelectedDateFilter(date: DateFilter) = changeFilter { it.copy(date = date) }
    fun setSelectedPackage(packageName: String?) = changeFilter { it.copy(packageName = packageName) }
    fun toggleSortOrder() = changeFilter { it.copy(newestFirst = !it.newestFirst) }

    private fun changeFilter(update: (TimelineFilter) -> TimelineFilter) {
        clearSelection()
        filters.update { update(it).copy(limit = TIMELINE_PAGE_SIZE) }
    }

    fun loadMore() {
        filters.update { it.copy(limit = it.limit + TIMELINE_PAGE_SIZE) }
    }

    fun toggleMultiSelectMode() {
        if (multiSelect.value) clearSelection() else multiSelect.value = true
    }

    fun toggleSelection(id: Long) {
        selectedIds.update { if (id in it) it - id else it + id }
    }

    fun selectAll(ids: List<Long>) {
        selectedIds.value = ids.toSet()
        multiSelect.value = true
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
        multiSelect.value = false
    }

    // Deletion Actions
    fun deleteNotification(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun deleteNotifications(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteByIds(ids)
        }
    }

    fun deleteSelectedNotifications() {
        val ids = timelineState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteByIds(ids)
            clearSelection()
        }
    }

    fun deleteByPackage(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteByPackage(packageName)
            if (filters.value.packageName == packageName) {
                setSelectedPackage(null)
            }
        }
    }

    fun deleteByConversation(packageName: String, conversationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteByConversation(packageName, conversationId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            database.captureLock.withLock {
                preferencesRepository.discardBefore(System.currentTimeMillis())
                repository.deleteAll()
            }
            clearSelection()
        }
    }

    fun cleanExpiredNow(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) { repository.cleanExpired() }
            onComplete(count)
        }
    }

    // Policy Configuration
    fun setAppPolicy(packageName: String, appName: String, policy: RecordingPolicy, retentionHours: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setAppPolicy(packageName, appName, policy, retentionHours)
        }
    }

    fun deleteAppPolicy(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteAppPolicy(packageName)
        }
    }

    fun setChatPolicy(packageName: String, conversationId: String, conversationName: String, policy: RecordingPolicy, retentionHours: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setChatPolicy(packageName, conversationId, conversationName, policy, retentionHours)
        }
    }

    fun deleteChatPolicy(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteChatPolicy(id)
        }
    }

    fun setDefaultPolicy(policy: RecordingPolicy) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setDefaultPolicy(policy)
        }
    }

    fun setDefaultRetentionHours(hours: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setDefaultRetentionHours(hours)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun completeSetup() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setSetupCompleted(true)
        }
    }

    fun clearCaptureGaps() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearGaps()
        }
    }

    fun toggleFavoriteApp(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.toggleFavoriteApp(packageName)
        }
    }

    fun setFavoriteApp(packageName: String, isFavorite: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.setFavoriteApp(packageName, isFavorite)
        }
    }

    // Export format generators
    fun getExportText(items: List<NotificationItem>): String = repository.exportAsText(items)
    fun getExportCsv(items: List<NotificationItem>): String = repository.exportAsCsv(items)
    fun getExportJson(items: List<NotificationItem>): String = repository.exportAsJson(items)
}
