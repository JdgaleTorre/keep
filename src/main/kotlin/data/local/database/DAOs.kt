package data.local.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface HouseholdDao {
    @Insert
    suspend fun insert(household: Household)

    @Update
    suspend fun update(household: Household)

    @Delete
    suspend fun delete(household: Household)

    @Query("SELECT * FROM households WHERE id = :id")
    fun getById(id: String): Flow<Household?>

    @Query("SELECT * FROM households")
    fun getAll(): Flow<List<Household>>
}

@Dao
interface HouseholdMemberDao {
    @Insert
    suspend fun insert(member: HouseholdMember)

    @Delete
    suspend fun delete(member: HouseholdMember)

    @Query("SELECT * FROM household_members WHERE householdId = :householdId")
    fun getByHouseholdId(householdId: String): Flow<List<HouseholdMember>>

    @Query("SELECT * FROM household_members WHERE id = :id")
    fun getById(id: String): Flow<HouseholdMember?>
}

@Dao
interface PersonalTaskDao {
    @Insert
    suspend fun insert(task: PersonalTask)

    @Update
    suspend fun update(task: PersonalTask)

    @Delete
    suspend fun delete(task: PersonalTask)

    @Query("SELECT * FROM personal_tasks WHERE id = :id")
    fun getById(id: String): Flow<PersonalTask?>

    @Query("SELECT * FROM personal_tasks WHERE type = 'REMINDER' ORDER BY dueDate ASC")
    fun getAllReminders(): Flow<List<PersonalTask>>

    @Query("SELECT * FROM personal_tasks WHERE type = 'TRACKER' ORDER BY createdAt DESC")
    fun getAllTrackers(): Flow<List<PersonalTask>>

    @Query("SELECT * FROM personal_tasks WHERE type = 'REMINDER' AND dueDate < :now")
    fun getOverdueReminders(now: Instant): Flow<List<PersonalTask>>
}

@Dao
interface TrackerEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: TrackerEntry)

    @Update
    suspend fun update(entry: TrackerEntry)

    @Query("SELECT * FROM tracker_entries WHERE taskId = :taskId AND date = :date")
    fun getByTaskIdAndDate(taskId: String, date: LocalDate): Flow<TrackerEntry?>

    @Query(
        "SELECT * FROM tracker_entries WHERE taskId = :taskId AND date >= :since ORDER BY date ASC"
    )
    fun getHistoryByTaskIdSince(taskId: String, since: LocalDate): Flow<List<TrackerEntry>>

    @Query("SELECT completed FROM tracker_entries WHERE taskId = :taskId AND date = :date")
    fun isCompletedOn(taskId: String, date: LocalDate): Flow<Boolean?>

    @Query("SELECT * FROM tracker_entries WHERE taskId = :taskId AND date = :date")
    suspend fun getByTaskIdAndDateSync(taskId: String, date: LocalDate): TrackerEntry?

    @Query("SELECT * FROM tracker_entries WHERE date >= :since AND completed = 1")
    fun getCompletedSince(since: LocalDate): Flow<List<TrackerEntry>>

    @Query("DELETE FROM tracker_entries WHERE taskId = :taskId")
    suspend fun deleteByTaskId(taskId: String)
}

@Dao
interface RecurringTaskTemplateDao {
    @Insert
    suspend fun insert(template: RecurringTaskTemplate)

    @Update
    suspend fun update(template: RecurringTaskTemplate)

    @Query("SELECT * FROM recurring_task_templates WHERE householdId = :householdId")
    fun getByHouseholdId(householdId: String): Flow<List<RecurringTaskTemplate>>

    @Query("SELECT * FROM recurring_task_templates WHERE id = :id")
    fun getById(id: String): Flow<RecurringTaskTemplate?>
}

@Dao
interface HouseholdTaskInstanceDao {
    @Insert
    suspend fun insert(instance: HouseholdTaskInstance)

    @Update
    suspend fun update(instance: HouseholdTaskInstance)

    @Query("SELECT * FROM household_task_instances WHERE templateId = :templateId ORDER BY dueDate DESC")
    fun getByTemplateId(templateId: String): Flow<List<HouseholdTaskInstance>>

    @Query(
        """SELECT i.* FROM household_task_instances i
           JOIN recurring_task_templates t ON i.templateId = t.id
           WHERE t.householdId = :householdId AND i.completedAt IS NULL AND i.dueDate < :now"""
    )
    fun getOverdueByHouseholdId(householdId: String, now: Instant): Flow<List<HouseholdTaskInstance>>

    @Query("SELECT * FROM household_task_instances WHERE templateId = :templateId AND completedAt IS NOT NULL ORDER BY completedAt DESC")
    fun getCompletedByTemplateId(templateId: String): Flow<List<HouseholdTaskInstance>>
}
