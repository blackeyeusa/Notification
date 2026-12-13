package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PurnoContainer
import com.example.data.local.SavedMessageEntity
import com.example.data.preferences.RetentionPreferences
import com.example.data.repository.MessageRepository
import com.example.service.AppFilter
import com.example.service.SupportedMessagingApps
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PurnoUiState(
    val messages: List<SavedMessageEntity> = emptyList(),
    val totalSavedCount: Int = 0,
    val maxMessageLimit: Int = RetentionPreferences.DEFAULT_MESSAGE_LIMIT,
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val hasNotificationAccess: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val isBatteryBannerDismissed: Boolean = false,
    val selectedMessage: SavedMessageEntity? = null,
    val showSettings: Boolean = false
)

class PurnoViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: MessageRepository = PurnoContainer.getMessageRepository(application)
) : AndroidViewModel(application) {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(AppFilter.ALL)
    private val hasNotificationAccess = MutableStateFlow(
        PermissionHelper.isNotificationListenerEnabled(application)
    )
    private val isIgnoringBatteryOptimizations = MutableStateFlow(
        PermissionHelper.isIgnoringBatteryOptimizations(application)
    )
    private val selectedMessage = MutableStateFlow<SavedMessageEntity?>(null)
    private val showSettings = MutableStateFlow(false)

    private val filteredMessagesFlow = combine(
        repository.allMessages,
        searchQuery,
        selectedFilter
    ) { allMessages, query, filter ->
        val normalizedQuery = query.trim().lowercase()
        allMessages.filter { item ->
            val matchesApp = SupportedMessagingApps.matchesFilter(item.packageName, filter)
            val matchesQuery = if (normalizedQuery.isEmpty()) {
                true
            } else {
                item.senderName.lowercase().contains(normalizedQuery) ||
                    item.messageText.lowercase().contains(normalizedQuery) ||
                    item.appLabel.lowercase().contains(normalizedQuery)
            }
            matchesApp && matchesQuery
        }
    }

    private val systemStateFlow = combine(
        hasNotificationAccess,
        isIgnoringBatteryOptimizations,
        repository.isBatteryBannerDismissed,
        selectedMessage,
        showSettings
    ) { notifGranted, batteryIgnored, batteryDismissed, detailMessage, settingsOpen ->
        SystemUiSnapshot(
            hasNotificationAccess = notifGranted,
            isIgnoringBatteryOptimizations = batteryIgnored,
            isBatteryBannerDismissed = batteryDismissed,
            selectedMessage = detailMessage,
            showSettings = settingsOpen
        )
    }

    val uiState: StateFlow<PurnoUiState> = combine(
        filteredMessagesFlow,
        repository.messageCount,
        repository.maxMessageLimit,
        searchQuery,
        selectedFilter,
        systemStateFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val filteredMessages = values[0] as List<SavedMessageEntity>
        val totalCount = values[1] as Int
        val limit = values[2] as Int
        val query = values[3] as String
        val filter = values[4] as AppFilter
        val sys = values[5] as SystemUiSnapshot

        PurnoUiState(
            messages = filteredMessages,
            totalSavedCount = totalCount,
            maxMessageLimit = limit,
            searchQuery = query,
            selectedFilter = filter,
            hasNotificationAccess = sys.hasNotificationAccess,
            isIgnoringBatteryOptimizations = sys.isIgnoringBatteryOptimizations,
            isBatteryBannerDismissed = sys.isBatteryBannerDismissed,
            selectedMessage = sys.selectedMessage,
            showSettings = sys.showSettings
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PurnoUiState(
            hasNotificationAccess = hasNotificationAccess.value,
            isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations.value
        )
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun onFilterSelected(filter: AppFilter) {
        selectedFilter.value = filter
    }

    fun onMessageSelected(message: SavedMessageEntity?) {
        selectedMessage.value = message
    }

    fun onOpenSettings() {
        showSettings.value = true
    }

    fun onCloseSettings() {
        showSettings.value = false
    }

    fun onMaxLimitChanged(newLimit: Int) {
        viewModelScope.launch {
            repository.updateMaxMessageLimit(newLimit)
        }
    }

    fun onDeleteMessage(id: Long) {
        viewModelScope.launch {
            repository.deleteMessageById(id)
            if (selectedMessage.value?.id == id) {
                selectedMessage.value = null
            }
        }
    }

    fun onClearAllMessages() {
        viewModelScope.launch {
            repository.clearAllMessages()
            selectedMessage.value = null
        }
    }

    fun onDismissBatteryBanner() {
        viewModelScope.launch {
            repository.setBatteryBannerDismissed(true)
        }
    }

    fun refreshSystemPermissions(context: Context) {
        val notifEnabled = PermissionHelper.isNotificationListenerEnabled(context)
        hasNotificationAccess.value = notifEnabled
        isIgnoringBatteryOptimizations.value = PermissionHelper.isIgnoringBatteryOptimizations(context)
        if (notifEnabled) {
            PermissionHelper.requestServiceRebindIfEnabled(context)
        }
    }

    private data class SystemUiSnapshot(
        val hasNotificationAccess: Boolean,
        val isIgnoringBatteryOptimizations: Boolean,
        val isBatteryBannerDismissed: Boolean,
        val selectedMessage: SavedMessageEntity?,
        val showSettings: Boolean
    )
}
