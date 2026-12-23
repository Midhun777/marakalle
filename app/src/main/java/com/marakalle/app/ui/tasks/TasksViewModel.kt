package com.marakalle.app.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.Task
import com.marakalle.app.domain.TaskFilter
import com.marakalle.app.domain.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TasksUiState(
    val settings: AppSettings = AppSettings(),
    val categories: List<Category> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val lastDeleted: Task? = null,
)

class TasksViewModel(
    private val repository: MarakalleRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val lastDeleted = MutableStateFlow<Task?>(null)

    val uiState: StateFlow<TasksUiState> = combine(
        repository.tasksFlow,
        repository.categoriesFlow,
        settingsRepository.settingsFlow,
        selectedFilter,
        selectedCategoryId,
        searchQuery,
        lastDeleted,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val all = values[0] as List<Task>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<Category>
        val settings = values[2] as AppSettings
        val filter = values[3] as TaskFilter
        val catId = values[4] as String?
        val query = values[5] as String
        val deleted = values[6] as Task?

        val today = LocalDate.now()
        val normalizedQuery = query.trim().lowercase()

        val filtered = all.filter { task ->
            val matchesFilter = when (filter) {
                TaskFilter.ALL -> !task.completed
                TaskFilter.TODAY -> !task.completed && (
                    task.dueDate == today || (task.dueDate != null && task.dueDate!!.isBefore(today))
                    )
                TaskFilter.UPCOMING -> !task.completed && task.dueDate != null && task.dueDate!!.isAfter(today)
                TaskFilter.COMPLETED -> task.completed
            }
            val matchesCategory = catId == null || task.categoryId == catId
            val matchesSearch = normalizedQuery.isEmpty() ||
                task.title.lowercase().contains(normalizedQuery) ||
                task.notes.lowercase().contains(normalizedQuery)
            matchesFilter && matchesCategory && matchesSearch
        }.sortedWith(
            compareBy<Task> { it.completed }
                .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
                .thenByDescending { it.priority.sortRank },
        )

        TasksUiState(
            settings = settings,
            categories = categories,
            tasks = filtered,
            selectedFilter = filter,
            selectedCategoryId = catId,
            searchQuery = query,
            lastDeleted = deleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(),
    )

    fun setFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun toggleCategory(categoryId: String) {
        selectedCategoryId.value = if (selectedCategoryId.value == categoryId) null else categoryId
    }

    fun onSearchChange(q: String) {
        searchQuery.value = q
    }

    fun toggleCompleted(task: Task, completed: Boolean) {
        viewModelScope.launch { repository.setTaskCompleted(task, completed) }
    }

    fun saveTask(task: Task, onResult: (String?) -> Unit) {
        val validation = Validators.validateTask(task.title)
        if (!validation.isValid) {
            onResult(validation.errorMessage)
            return
        }
        viewModelScope.launch {
            repository.saveTask(task)
            onResult(null)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            lastDeleted.value = task
            repository.deleteTask(task.id)
        }
    }

    fun undoDelete() {
        val snapshot = lastDeleted.value ?: return
        lastDeleted.value = null
        viewModelScope.launch { repository.saveTask(snapshot.copy(id = 0L)) }
    }

    fun clearLastDeleted() {
        lastDeleted.value = null
    }
}
