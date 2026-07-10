package data.local.repositories

import data.local.database.*
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class PersonalTaskRepository(
    private val dao: PersonalTaskDao,
    private val trackerDao: TrackerEntryDao
) {
    fun getAllReminders() = dao.getAllReminders()
    fun getAllTrackers() = dao.getAllTrackers()
    suspend fun insert(task: PersonalTask) = dao.insert(task)
    suspend fun delete(task: PersonalTask) = dao.delete(task)

    suspend fun completeReminder(task: PersonalTask) {
        if (task.frequency != null && task.dueDate != null) {
            // next occurrence counts from completion time, not the old due date,
            // so an overdue reminder doesn't come back still overdue
            val zoned = Instant.now().atZone(ZoneId.systemDefault())
            val next = when (task.frequency) {
                TaskFrequency.DAYS -> zoned.plusDays(task.frequencyInterval.toLong())
                TaskFrequency.WEEKS -> zoned.plusWeeks(task.frequencyInterval.toLong())
                TaskFrequency.MONTHS -> zoned.plusMonths(task.frequencyInterval.toLong())
                TaskFrequency.YEARS -> zoned.plusYears(task.frequencyInterval.toLong())
            }
            dao.update(task.copy(dueDate = next.toInstant(), updatedAt = Instant.now()))
        } else {
            dao.delete(task)
        }
    }

    fun isTrackerCompletedToday(taskId: String): Flow<Boolean?> =
        trackerDao.isCompletedOn(taskId, LocalDate.now())

    suspend fun toggleTrackerToday(taskId: String) {
        val today = LocalDate.now()
        val existing = trackerDao.getByTaskIdAndDateSync(taskId, today)
        if (existing != null) {
            trackerDao.update(existing.copy(completed = !existing.completed))
        } else {
            trackerDao.insert(
                TrackerEntry(
                    id = java.util.UUID.randomUUID().toString(),
                    taskId = taskId,
                    date = today,
                    completed = true
                )
            )
        }
    }
}
