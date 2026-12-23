package com.marakalle.app.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.Category
import com.marakalle.app.domain.CategoryDefaults
import com.marakalle.app.domain.Priority
import com.marakalle.app.domain.Reminder
import com.marakalle.app.domain.ReminderSchedule
import com.marakalle.app.domain.RepeatType
import com.marakalle.app.domain.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

data class EditableSchedule(
    val localKey: String = UUID.randomUUID().toString(),
    val persistedId: Long = 0L,
    val label: String = "",
    val hour: Int = 8,
    val minute: Int = 0,
    val repeatType: RepeatType = RepeatType.DAILY,
    val selectedDaysMask: Int = ReminderSchedule.WEEKDAY_ALL_MASK,
    val intervalDays: Int = 2,
    val startDateEpochDay: Long = LocalDate.now().toEpochDay(),
    val endDateEpochDay: Long? = null,
    val enabled: Boolean = true,
) {
    fun toDomain(reminderId: Long = 0L): ReminderSchedule = ReminderSchedule(
        id = persistedId,
        reminderId = reminderId,
        label = label,
        hour = hour,
        minute = minute,
        repeatType = repeatType,
        selectedDaysMask = selectedDaysMask,
        intervalDays = intervalDays,
        startDateEpochDay = startDateEpochDay,
        endDateEpochDay = endDateEpochDay,
        enabled = enabled,
    )
}

data class ReminderEditorUiState(
    val isLoaded: Boolean = false,
    val isEditing: Boolean = false,
    val reminderId: Long = 0L,
    val title: String = "",
    val description: String = "",
    val categoryId: String = CategoryDefaults.PERSONAL_ID,
    val priority: Priority = Priority.MEDIUM,
    val enabled: Boolean = true,
    val completed: Boolean = false,
    val soundUri: String? = null,
    val soundLabel: String? = null,
    val schedules: List<EditableSchedule> = emptyList(),
    val categories: List<Category> = CategoryDefaults.list,
    val settings: AppSettings = AppSettings(),
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val savedSuccessfully: Boolean = false,
    val deletedSuccessfully: Boolean = false,
)

class ReminderEditorViewModel(
    private val reminderId: Long,
    private val repository: MarakalleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReminderEditorUiState())
    val uiState: StateFlow<ReminderEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val settings = settingsRepository.getCurrent()
            val categories = runCatching { repository.categoriesFlow.first() }
                .getOrDefault(CategoryDefaults.list)
                .ifEmpty { CategoryDefaults.list }

            if (reminderId > 0L) {
                val existing = repository.getReminderById(reminderId)
                if (existing != null) {
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            isEditing = true,
                            reminderId = existing.reminder.id,
                            title = existing.reminder.title,
                            description = existing.reminder.description,
                            categoryId = existing.reminder.categoryId,
                            priority = existing.reminder.priority,
                            enabled = existing.reminder.enabled,
                            completed = existing.reminder.completed,
                            soundUri = existing.reminder.soundUri,
                            soundLabel = existing.reminder.soundLabel,
                            schedules = existing.schedules.map { s ->
                                EditableSchedule(
                                    persistedId = s.id,
                                    label = s.label,
                                    hour = s.hour,
                                    minute = s.minute,
                                    repeatType = s.repeatType,
                                    selectedDaysMask = s.selectedDaysMask,
                                    intervalDays = s.intervalDays,
                                    startDateEpochDay = s.startDateEpochDay,
                                    endDateEpochDay = s.endDateEpochDay,
                                    enabled = s.enabled,
                                )
                            },
                            categories = categories,
                            settings = settings,
                        )
                    }
                    return@launch
                }
            }

            _uiState.update {
                it.copy(
                    isLoaded = true,
                    isEditing = false,
                    categoryId = settings.defaultCategoryId,
                    priority = settings.defaultPriority,
                    categories = categories,
                    settings = settings,
                    schedules = listOf(
                        EditableSchedule(
                            label = "Morning",
                            hour = 8,
                            minute = 0,
                            repeatType = settings.defaultRepeatType,
                            selectedDaysMask = ReminderSchedule.WEEKDAY_ALL_MASK,
                        ),
                    ),
                )
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, errorMessage = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun onCategorySelect(id: String) = _uiState.update { it.copy(categoryId = id) }
    fun onPrioritySelect(priority: Priority) = _uiState.update { it.copy(priority = priority) }
    fun onEnabledChange(enabled: Boolean) = _uiState.update { it.copy(enabled = enabled) }

    fun onSoundSelected(uri: String?, label: String?) = _uiState.update {
        it.copy(soundUri = uri, soundLabel = label, errorMessage = null)
    }

    fun setError(message: String) = _uiState.update { it.copy(errorMessage = message) }

    fun applyMedicinePreset() {
        val today = LocalDate.now().toEpochDay()
        _uiState.update { state ->
            state.copy(
                title = state.title.ifBlank { "Daily Medicine" },
                categoryId = CategoryDefaults.HEALTH_ID,
                priority = Priority.HIGH,
                schedules = listOf(
                    EditableSchedule(label = "Morning", hour = 8, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = today),
                    EditableSchedule(label = "Evening", hour = 18, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = today),
                    EditableSchedule(label = "Night", hour = 21, minute = 0, repeatType = RepeatType.DAILY, startDateEpochDay = today),
                ),
                errorMessage = null,
            )
        }
    }

    fun addSchedule() {
        val state = _uiState.value
        val nextHour = when (state.schedules.size) {
            0 -> 8
            1 -> 18
            2 -> 21
            else -> ((state.schedules.last().hour + 2) % 24)
        }
        val nextLabel = when (nextHour) {
            in 5..11 -> "Morning"
            in 12..16 -> "Afternoon"
            in 17..20 -> "Evening"
            else -> "Night"
        }
        _uiState.update {
            it.copy(
                schedules = it.schedules + EditableSchedule(
                    label = nextLabel,
                    hour = nextHour,
                    minute = 0,
                    repeatType = it.settings.defaultRepeatType,
                ),
                errorMessage = null,
            )
        }
    }

    fun removeSchedule(localKey: String) {
        _uiState.update { state ->
            if (state.schedules.size <= 1) state
            else state.copy(schedules = state.schedules.filterNot { it.localKey == localKey })
        }
    }

    fun updateScheduleLabel(localKey: String, label: String) = mutateSchedule(localKey) {
        it.copy(label = label)
    }

    fun updateScheduleTime(localKey: String, hour: Int, minute: Int) = mutateSchedule(localKey) {
        it.copy(hour = hour, minute = minute)
    }

    fun updateScheduleEnabled(localKey: String, enabled: Boolean) = mutateSchedule(localKey) {
        it.copy(enabled = enabled)
    }

    fun updateScheduleRepeat(localKey: String, repeatType: RepeatType) = mutateSchedule(localKey) {
        val mask = when (repeatType) {
            RepeatType.DAILY -> ReminderSchedule.WEEKDAY_ALL_MASK
            RepeatType.WEEKLY, RepeatType.CUSTOM_DAYS -> if (it.selectedDaysMask == 0) {
                1 shl (LocalDate.ofEpochDay(it.startDateEpochDay).dayOfWeek.value - 1)
            } else it.selectedDaysMask
            else -> it.selectedDaysMask
        }
        it.copy(repeatType = repeatType, selectedDaysMask = mask)
    }

    fun toggleScheduleDay(localKey: String, day: DayOfWeek) = mutateSchedule(localKey) {
        val bit = 1 shl (day.value - 1)
        val nextMask = it.selectedDaysMask xor bit
        it.copy(selectedDaysMask = nextMask)
    }

    fun updateScheduleInterval(localKey: String, intervalDays: Int) = mutateSchedule(localKey) {
        it.copy(intervalDays = intervalDays.coerceIn(1, 365))
    }

    fun updateScheduleStartDate(localKey: String, date: LocalDate) = mutateSchedule(localKey) {
        val nextEnd = it.endDateEpochDay?.takeIf { end -> end >= date.toEpochDay() }
        it.copy(startDateEpochDay = date.toEpochDay(), endDateEpochDay = nextEnd)
    }

    fun updateScheduleEndDate(localKey: String, date: LocalDate?) = mutateSchedule(localKey) {
        it.copy(endDateEpochDay = date?.toEpochDay())
    }

    private fun mutateSchedule(localKey: String, transform: (EditableSchedule) -> EditableSchedule) {
        _uiState.update { state ->
            state.copy(
                schedules = state.schedules.map { if (it.localKey == localKey) transform(it) else it },
                errorMessage = null,
            )
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val domainSchedules = state.schedules.map { it.toDomain(state.reminderId) }
        val validation = Validators.validateReminder(state.title, domainSchedules)
        if (!validation.isValid) {
            _uiState.update { it.copy(errorMessage = validation.errorMessage) }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val reminder = Reminder(
                    id = state.reminderId,
                    title = state.title.trim(),
                    description = state.description.trim(),
                    categoryId = state.categoryId,
                    priority = state.priority,
                    enabled = state.enabled,
                    completed = if (state.enabled) false else state.completed,
                    soundUri = state.soundUri,
                    soundLabel = state.soundLabel,
                )
                repository.saveReminder(reminder, domainSchedules)
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Could not save reminder. Please try again.",
                    )
                }
            }
        }
    }

    fun delete() {
        val id = _uiState.value.reminderId
        if (id <= 0L || _uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            repository.deleteReminder(id)
            _uiState.update { it.copy(isSaving = false, deletedSuccessfully = true) }
        }
    }
}
