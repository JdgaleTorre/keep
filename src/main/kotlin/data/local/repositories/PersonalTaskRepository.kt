package data.local.repositories

import data.local.database.PersonalTask
import data.local.database.PersonalTaskDao

class PersonalTaskRepository(private val dao: PersonalTaskDao) {
    fun getAllReminders() = dao.getAllReminders()
    fun getAllTrackers() = dao.getAllTrackers()
    suspend fun insert(task: PersonalTask) = dao.insert(task)
    suspend fun delete(task: PersonalTask) = dao.delete(task)
}
