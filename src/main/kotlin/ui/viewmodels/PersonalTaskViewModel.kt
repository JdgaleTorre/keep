package ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import data.local.repositories.PersonalTaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

class PersonalTaskViewModel(private val repo: PersonalTaskRepository) : ViewModel() {

    val reminders: StateFlow<List<PersonalTask>> = repo.getAllReminders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val trackers: StateFlow<List<PersonalTask>> = repo.getAllTrackers()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun createTask(
        type: PersonalTaskType,
        title: String,
        description: String,
        icon: String?,
        dueDate: Instant?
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
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
    }
}
