package data.local.repositories

import data.local.database.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class PersonalTaskRepository(
    private val dao: PersonalTaskDao,
    private val trackerDao: TrackerEntryDao
) {
    fun getAllReminders() = dao.getAllReminders()
    fun getAllTrackers() = dao.getAllTrackers()
    suspend fun insert(task: PersonalTask) = dao.insert(task)
    suspend fun delete(task: PersonalTask) = dao.delete(task)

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
