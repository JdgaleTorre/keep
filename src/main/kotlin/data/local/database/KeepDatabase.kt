package data.local.database

import android.content.Context
import androidx.room.*
import java.time.Instant
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromPersonalTaskType(value: PersonalTaskType): String = value.name

    @TypeConverter
    fun toPersonalTaskType(value: String): PersonalTaskType = PersonalTaskType.valueOf(value)

    @TypeConverter
    fun fromTaskFrequency(value: TaskFrequency): String = value.name

    @TypeConverter
    fun toTaskFrequency(value: String): TaskFrequency = TaskFrequency.valueOf(value)
}

@Database(
    entities = [
        Household::class,
        HouseholdMember::class,
        PersonalTask::class,
        TrackerEntry::class,
        RecurringTaskTemplate::class,
        HouseholdTaskInstance::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class KeepDatabase : RoomDatabase() {
    abstract fun householdDao(): HouseholdDao
    abstract fun householdMemberDao(): HouseholdMemberDao
    abstract fun personalTaskDao(): PersonalTaskDao
    abstract fun trackerEntryDao(): TrackerEntryDao
    abstract fun recurringTaskTemplateDao(): RecurringTaskTemplateDao
    abstract fun householdTaskInstanceDao(): HouseholdTaskInstanceDao

    companion object {
        @Volatile
        private var instance: KeepDatabase? = null

        fun getInstance(context: Context): KeepDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeepDatabase::class.java,
                    "keep.db"
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
