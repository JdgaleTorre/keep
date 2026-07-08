# Keep — Habit & Task Tracker
 
**Vision:** Minimal habit tracker + personal reminders + household task rotation.  
No notifications. No cloud. Just keep it going.
 
---
 
## Product Overview
 
### Three Core Features
 
1. **Personal Reminders** (Upcoming Tasks)
   - Tasks with due dates (doctor appointments, project deadlines, groceries)
   - No notifications; subtle widget only
   - Mark done when completed
   - View overdue status
2. **Personal Trackers** (Habit History)
   - GitHub-style grid: 52 weeks × 7 days (last 365 days)
   - Green square = completed that day
   - Click to toggle complete/incomplete
   - Show current streak (consecutive days)
   - Pure motivation/accountability via visual history
   - No predictions or suggestions
3. **Household Tasks** (Shared Rotation)
   - Recurring chores assigned to household members
   - Round-robin rotation (Person A → B → C → repeat)
   - Mark done; auto-assigns to next person
   - Weekly fairness summary (Phase 2)
   - Works offline-first; sync added later (Phase 2+)
---
 
## Architecture
 
### Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Database:** Room (SQLite)
- **State Management:** MVVM with Coroutines + Flow
- **Build Tool:** Gradle
- **No external APIs** in Phase 1
- **Target:** Android 12+
### Module Structure
```
app/
├── data/
│   ├── local/
│   │   ├── database/        # Room entities, DAOs
│   │   ├── repositories/    # Data access patterns
│   │   └── preferences/     # DataStore (future)
│   └── models/              # Data classes
├── domain/
│   ├── usecases/            # Business logic
│   └── models/              # Business entities
├── ui/
│   ├── screens/
│   │   ├── reminders/
│   │   ├── trackers/
│   │   ├── household/
│   │   └── setup/
│   ├── components/          # Reusable Compose elements
│   ├── viewmodels/          # ViewModel classes
│   └── theme/               # Material 3 colors, typography
└── MainActivity.kt
```
 
### Naming Conventions
- **Entities:** PascalCase (e.g., `PersonalTask`, `HouseholdTask`)
- **DAOs:** `{Entity}Dao` (e.g., `PersonalTaskDao`)
- **ViewModels:** `{Feature}ViewModel` (e.g., `RemindersViewModel`)
- **Screens/Composables:** `{Feature}Screen`, `{Component}` (e.g., `RemindersScreen`, `TrackerGrid`)
- **Database methods:** verb-first (e.g., `getAllReminders()`, `markTrackerDay()`)
---
 
## Data Model
 
### Enums
```kotlin
enum class PersonalTaskType {
    REMINDER,  // has due_date
    TRACKER    // has tracker history, no due_date
}
 
enum class TaskFrequency {
    ONE_TIME,
    DAILY,
    WEEKLY,
    MONTHLY,
    CUSTOM
}
```
 
### Entities
 
**Household**
- `id: String` (UUID)
- `name: String` (e.g., "Home", "Apartment")
- `createdAt: Instant`
**HouseholdMember**
- `id: String` (UUID)
- `householdId: String` (FK)
- `name: String`
- `joinedAt: Instant`
**PersonalTask**
- `id: String` (UUID)
- `title: String`
- `type: PersonalTaskType` (REMINDER or TRACKER)
- `description: String` (optional)
- `dueDate: Instant?` (only for REMINDER)
- `createdAt: Instant`
- `updatedAt: Instant`
**TrackerEntry**
- `id: String` (UUID)
- `taskId: String` (FK to PersonalTask)
- `date: LocalDate`
- `completed: Boolean`
- `notes: String` (optional, for future use)
**RecurringTaskTemplate** (Household)
- `id: String` (UUID)
- `householdId: String` (FK)
- `title: String`
- `estimatedMinutes: Int`
- `frequency: TaskFrequency`
- `participants: String` (JSON array of member IDs: `["id1", "id2", "id3"]`)
- `currentAssigneeIndex: Int` (pointer to rotation position)
- `createdAt: Instant`
**HouseholdTaskInstance** (Generated from template)
- `id: String` (UUID)
- `templateId: String` (FK)
- `assignedTo: String` (member ID)
- `dueDate: Instant`
- `completedAt: Instant?`
- `completedBy: String?` (member ID)
- `createdAt: Instant`
### Database Indexes
- `PersonalTask`: `title`, `type`, `dueDate`
- `TrackerEntry`: `taskId`, `date` (composite)
- `HouseholdMember`: `householdId`
- `HouseholdTaskInstance`: `templateId`, `assignedTo`, `dueDate`
---
 
## UI Structure
 
### Tab Navigation (TabRow at top)
1. **Personal Reminders** — upcoming tasks with due dates
2. **Personal Trackers** — GitHub-style habit grids
3. **Household** — rotation tasks and member management
### Screen Breakdown
 
#### Tab 1: Reminders Screen
- List of personal reminders (sorted by due date)
- Show: title, due date, overdue status
- "Add Reminder" FAB
- "Mark Done" button per task
- Empty state: "No reminders. Add one to get started."
#### Tab 2: Trackers Screen
- List of active trackers (each with a GitHub grid below)
- For each tracker:
  - Title
  - GitHub-style grid (52 weeks × 7 days)
  - Current streak (e.g., "12 days 🔥")
  - Click day to toggle
- "Add Tracker" FAB
- Empty state: "No trackers yet. Start tracking a habit."
#### Tab 3: Household Screen
- Household name + member list
- Recurring tasks list with rotation info
- For each task:
  - Title
  - Current assignee (highlighted)
  - Next in rotation (queue)
  - "Mark Done" button
- "Add Household Task" button
- "Manage Members" button (add/remove/view members)
- Empty state: "No household yet. Create one or add tasks."
### Setup Flow (First Launch)
1. **Create Household** — enter name (e.g., "Home")
2. **Add Members** — add yourself + housemates
3. **Done** — proceed to main tabs
### Widget (Future/Phase 2)
- Shows next task from Reminders tab only
- No notifications, no badges
- Subtle, non-intrusive
---
 
## Business Logic
 
### Personal Reminders
- `addReminder(title, description, dueDate): Flow<Result>`
- `getAllReminders(): Flow<List<PersonalTask>>`
- `markReminderDone(taskId)`
- `deleteReminder(taskId)`
- `getOverdueReminders(): Flow<List<PersonalTask>>` (due date < today)
### Personal Trackers
- `addTracker(title, description): Flow<Result>`
- `markTrackerDay(taskId, date, completed): Flow<Result>`
- `getTrackerHistory(taskId, days: Int = 365): Flow<List<TrackerEntry>>`
- `getCurrentStreak(taskId): Flow<Int>` (consecutive completed days up to today)
- `deleteTracker(taskId)`
- Grid rendering: ensure entries exist for all 365 days (backfill missing dates as `completed=false`)
### Household Tasks
- `createHousehold(name): Flow<Result>`
- `addMember(householdId, name): Flow<Result>`
- `addRecurringTask(householdId, title, estimatedMinutes, frequency, participants): Flow<Result>`
- `markHouseholdTaskDone(templateId, markedBy): Flow<Result>` — updates completedAt/completedBy, advances rotation
- `getNextAssignee(participants, currentIndex): HouseholdMember` — round-robin logic
- `getHouseholdTasks(householdId): Flow<List<RecurringTaskTemplate>>`
- `generateNextTaskInstance(template): HouseholdTaskInstance` — creates next instance after completion
### Streak Calculation
- Streak = consecutive days with `completed=true`
- Streak breaks if there's a gap (any day with `completed=false`)
- Only count up to today (don't count future predictions)
### Rotation Logic
- On task completion, calculate `nextIndex = (currentIndex + 1) % participants.size`
- Update `currentAssigneeIndex` in template
- Generate next `HouseholdTaskInstance` with new assignee
---
 
## Constraints & Rules
 
### No Notifications
- Even if a reminder is overdue, no notification
- Widget only shows next task (silent)
- Overdue status visible in UI only
### Local-Only MVP
- No cloud sync in Phase 1
- All data in Room/SQLite
- Sync added in Phase 2 (optional)
### Timestamps
- All timestamps stored as UTC `Instant`
- Display as local time in UI
- No timezone conversion logic needed for MVP
### APK Size
- Target < 15MB
- Avoid heavy dependencies
### Data Persistence
- Room handles all persistence
- No manual file I/O
- Use Flow for reactive updates
### Offline-First Design
- All features work without internet
- No API calls in Phase 1
- Future: JSON export/import for backups
---
 
## Development Phases
 
### Phase 1 (Week 1–2): Core Features
- ✅ Room setup + DAOs
- ✅ Add/view reminders
- ✅ Add/view trackers + GitHub grid
- ✅ Add household + members
- ✅ Add recurring tasks + rotation
- ✅ Mark tasks done
- ✅ Basic UI (three tabs)
- ✅ No styling, just functionality
### Phase 2 (Week 3–4): Polish + Analytics
- Fairness tracking (time per person on household tasks)
- Streak display + current streak logic
- Weekly summary for household
- Task swaps (basic)
- Better styling + Material 3 theme
### Phase 3+ (Future)
- Sync protocol (LAN-first, then cloud option)
- Widgets
- Task history export
- Notifications (optional, if users ask)
- Dark mode
---
 
## Testing Strategy
 
### Unit Tests
- `TaskRotation.kt`: test round-robin assignment
- `StreakCalculation.kt`: test streak counting logic
- `OverdueReminders.kt`: test due date comparison
### Integration Tests
- DAO operations (insert, update, delete)
- Household member management
- Task creation and completion flow
### Manual Testing
- Test on emulator
- Create household with 2–3 members
- Add reminders, mark done
- Add trackers, mark days
- Verify rotation advances correctly
---
 
## Code Style & Patterns
 
### ViewModels
```kotlin
class RemindersViewModel(
    private val repository: ReminderRepository
) : ViewModel() {
    val reminders: StateFlow<List<PersonalTask>> = repository
        .getAllReminders()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
 
    fun markDone(taskId: String) {
        viewModelScope.launch {
            repository.markReminderDone(taskId)
        }
    }
}
```
 
### Composables
- Use `@Composable` for all UI functions
- Pass state down, callbacks up (unidirectional flow)
- Use `LazyColumn` / `LazyVerticalGrid` for lists
- Avoid mutable state outside ViewModels
### Repository Pattern
- All database access via Repository classes
- Repositories use DAOs internally
- Repositories expose Flow<T> for reactivity
- Example: `ReminderRepository`, `TrackerRepository`, `HouseholdRepository`
### Error Handling
- Use `Result<T>` sealed class for operations
- Propagate errors via Flow
- Show user-friendly messages in UI
---
 
## Important Notes
 
### Do NOT Touch
- `/build/` — auto-generated
- `.gradle/` — auto-generated
- Modify only: `build.gradle.kts`, `AndroidManifest.xml`, `src/` directory
### No External APIs
- Keep dependencies minimal (Room, Compose, Coroutines only)
- No Firebase, no cloud services, no web calls
### Database Migrations
- For MVP, start fresh each time
- No migrations needed until Phase 2+
### Widget
- Minimal implementation if added
- Show next task only (from Reminders tab)
- Update on app launch, not real-time
---
 
## Files to Create First
 
1. `src/main/kotlin/data/local/database/` — Room entities + DAOs
2. `src/main/kotlin/domain/usecases/` — Business logic
3. `src/main/kotlin/ui/screens/` — Compose screens
4. `src/main/kotlin/ui/viewmodels/` — ViewModels
---
 
## Claude Code Usage
 
Each session should focus on one layer:
1. **Session 1:** Room setup (entities, DAOs)
2. **Session 2:** Business logic (repositories, use cases)
3. **Session 3:** ViewModels + state management
4. **Session 4:** UI screens + components
5. **Session 5:** Integration + testing
Keep sessions focused. Use fresh Claude Code terminal for each.
 
---
 
**Status:** Ready to build. Start with Room setup.
