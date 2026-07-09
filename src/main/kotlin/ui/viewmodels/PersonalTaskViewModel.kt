package ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import data.local.database.TaskFrequency
import data.local.repositories.PersonalTaskRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

class PersonalTaskViewModel(private val repo: PersonalTaskRepository) : ViewModel() {

    val reminders: StateFlow<List<PersonalTask>> = repo.getAllReminders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val trackers: StateFlow<List<PersonalTask>> = repo.getAllTrackers()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _trackerCompletions = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val trackerCompletions: StateFlow<Map<String, Boolean>> = _trackerCompletions

    init {
        trackers.onEach { tasks ->
            tasks.forEach { task -> observeTrackerCompletion(task.id) }
        }.launchIn(viewModelScope)
    }

    private fun observeTrackerCompletion(taskId: String) {
        repo.isTrackerCompletedToday(taskId).onEach { completed ->
            _trackerCompletions.update { it + (taskId to (completed ?: false)) }
        }.launchIn(viewModelScope)
    }

    fun toggleTrackerToday(taskId: String) {
        viewModelScope.launch { repo.toggleTrackerToday(taskId) }
    }

    fun deleteTask(task: PersonalTask) {
        viewModelScope.launch { repo.delete(task) }
    }

    fun completeReminder(task: PersonalTask) {
        viewModelScope.launch { repo.completeReminder(task) }
    }

    fun createTask(
        type: PersonalTaskType,
        title: String,
        description: String,
        icon: String?,
        dueDate: Instant?,
        frequency: TaskFrequency? = null,
        frequencyInterval: Int = 1
    ) {
        viewModelScope.launch {
            val now = Instant.now()
            repo.insert(
                PersonalTask(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    type = type,
                    description = description,
                    icon = icon,
                    dueDate = dueDate,
                    frequency = frequency,
                    frequencyInterval = frequencyInterval,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }
}
