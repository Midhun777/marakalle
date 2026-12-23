package com.marakalle.app.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.ReminderFilter
import com.marakalle.app.domain.ReminderWithSchedules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RemindersUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<Category> = emptyList(),
    val reminders: List<ReminderWithSchedules> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: ReminderFilter = ReminderFilter.ALL,
    val selectedCategoryId: String? = null,
    val lastDeleted: ReminderWithSchedules? = null,
)

class RemindersViewModel(
    private val repository: MarakalleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(ReminderFilter.ALL)
    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val lastDeleted = MutableStateFlow<ReminderWithSchedules?>(null)

    val uiState: StateFlow<RemindersUiState> = combine(
        repository.remindersFlow,
        repository.categoriesFlow,
        settingsRepository.settingsFlow,
        searchQuery,
        selectedFilter,
        selectedCategoryId,
        lastDeleted,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[0] as List<ReminderWithSchedules>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<Category>
        val settings = values[2] as AppSettings
        val query = values[3] as String
        val filter = values[4] as ReminderFilter
        val catId = values[5] as String?
        val deleted = values[6] as ReminderWithSchedules?

        val normalizedQuery = query.trim().lowercase()
        val filtered = all.filter { item ->
            val matchesFilter = when (filter) {
                ReminderFilter.ALL -> true
                ReminderFilter.UPCOMING -> item.reminder.enabled && !item.reminder.completed
                ReminderFilter.PAUSED -> !item.reminder.enabled && !item.reminder.completed
                ReminderFilter.COMPLETED -> item.reminder.completed
            }
            val matchesCategory = catId == null || item.reminder.categoryId == catId
            val matchesSearch = normalizedQuery.isEmpty() ||
                item.reminder.title.lowercase().contains(normalizedQuery) ||
                item.reminder.description.lowercase().contains(normalizedQuery)
            matchesFilter && matchesCategory && matchesSearch
        }.sortedWith(
            compareBy<ReminderWithSchedules> { it.reminder.completed }
                .thenBy { !it.reminder.enabled }
                .thenBy { it.nextTriggerAt ?: Long.MAX_VALUE },
        )

        RemindersUiState(
            settings = settings,
            categories = categories,
            reminders = filtered,
            searchQuery = query,
            selectedFilter = filter,
            selectedCategoryId = catId,
            lastDeleted = deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RemindersUiState(),
    )

    fun onSearchChange(q: String) {
        searchQuery.value = q
    }

    fun onFilterSelect(filter: ReminderFilter) {
        selectedFilter.value = filter
    }

    fun onCategorySelect(categoryId: String?) {
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
    }

    fun toggleEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch { repository.setReminderEnabled(id, enabled) }
    }

    fun toggleCompleted(item: ReminderWithSchedules) {
        viewModelScope.launch { repository.setReminderCompleted(item.reminder.id, !item.reminder.completed) }
    }

    fun deleteReminder(item: ReminderWithSchedules) {
        viewModelScope.launch {
            lastDeleted.value = item
            repository.deleteReminder(item.reminder.id)
        }
    }

    fun undoDelete() {
        val snapshot = lastDeleted.value ?: return
        lastDeleted.value = null
        viewModelScope.launch { repository.restoreReminder(snapshot) }
    }

    fun clearLastDeleted() {
        lastDeleted.value = null
    }
}
