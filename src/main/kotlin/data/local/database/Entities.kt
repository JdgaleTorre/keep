package data.local.database

import androidx.room.*
import java.time.Instant
import java.time.LocalDate

enum class PersonalTaskType {
    REMINDER,
    TRACKER
}

enum class TaskFrequency {
    DAYS,
    WEEKS,
    MONTHS,
    YEARS
}

@Entity(
    tableName = "households"
)
data class Household(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Instant
)

@Entity(
    tableName = "household_members",
    foreignKeys = [ForeignKey(
        entity = Household::class,
        parentColumns = ["id"],
        childColumns = ["householdId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("householdId")]
)
data class HouseholdMember(
    @PrimaryKey val id: String,
    val householdId: String,
    val name: String,
    val joinedAt: Instant
)

@Entity(
    tableName = "personal_tasks",
    indices = [
        Index("title"),
        Index("type"),
        Index("dueDate")
    ]
)
data class PersonalTask(
    @PrimaryKey val id: String,
    val title: String,
    val type: PersonalTaskType,
    val description: String = "",
    val icon: String? = null,
    val dueDate: Instant? = null,
    val frequency: TaskFrequency? = null,
    val frequencyInterval: Int = 1,
    val createdAt: Instant,
    val updatedAt: Instant
)

@Entity(
    tableName = "tracker_entries",
    foreignKeys = [ForeignKey(
        entity = PersonalTask::class,
        parentColumns = ["id"],
        childColumns = ["taskId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["taskId", "date"], unique = true)]
)
data class TrackerEntry(
    @PrimaryKey val id: String,
    val taskId: String,
    val date: LocalDate,
    val completed: Boolean,
    val notes: String = ""
)

@Entity(
    tableName = "recurring_task_templates",
    foreignKeys = [ForeignKey(
        entity = Household::class,
        parentColumns = ["id"],
        childColumns = ["householdId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("householdId")]
)
data class RecurringTaskTemplate(
    @PrimaryKey val id: String,
    val householdId: String,
    val title: String,
    val estimatedMinutes: Int,
    val frequency: TaskFrequency,
    // ponytail: JSON string of member IDs, no ORM relation needed for MVP
    val participants: String,
    val currentAssigneeIndex: Int,
    val createdAt: Instant
)

@Entity(
    tableName = "household_task_instances",
    foreignKeys = [ForeignKey(
        entity = RecurringTaskTemplate::class,
        parentColumns = ["id"],
        childColumns = ["templateId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["templateId", "assignedTo", "dueDate"])]
)
data class HouseholdTaskInstance(
    @PrimaryKey val id: String,
    val templateId: String,
    val assignedTo: String,
    val dueDate: Instant,
    val completedAt: Instant? = null,
    val completedBy: String? = null,
    val createdAt: Instant
)
