package keep

import android.view.HapticFeedbackConstants
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import data.local.database.KeepDatabase
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import data.local.repositories.PersonalTaskRepository
import ui.components.CreateTaskSheet
import ui.components.iconForName
import ui.viewmodels.PersonalTaskViewModel
import widget.updateAllKeepWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = KeepColorScheme) {
                KeepApp()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // ponytail: refresh-on-leave; move into repository writes if split-screen staleness matters
        CoroutineScope(Dispatchers.IO).launch { updateAllKeepWidgets(applicationContext) }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier, tab: Tab) {
    val (icon, title, subtitle) = when (tab) {
        Tab.Reminders -> Triple(
            Icons.Outlined.Notifications,
            "All clear",
            "No reminders yet.\nTap + to add one."
        )
        Tab.Trackers -> Triple(
            Icons.Outlined.CheckCircle,
            "No habits tracked",
            "Start tracking a habit\nto see your progress here."
        )
        Tab.Household -> Triple(
            Icons.Outlined.Home,
            "No household yet",
            "Create a household\nand add tasks to get started."
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private val KeepColorScheme = lightColorScheme(
    primary = Color(0xFF006D77),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF83C5BE),
    onPrimaryContainer = Color(0xFF00363B),
    secondary = Color(0xFF83C5BE),
    onSecondary = Color(0xFF00363B),
    secondaryContainer = Color(0xFFFFDDD2),
    onSecondaryContainer = Color(0xFF5C3D36),
    surface = Color(0xFFEDF6F9),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF40484B),
    background = Color(0xFFEDF6F9),
    onBackground = Color(0xFF1A1C1E),
)

private enum class Tab(val label: String, val icon: ImageVector) {
    Reminders("Reminders", Icons.Outlined.Notifications),
    Trackers("Trackers", Icons.Outlined.CheckCircle),
    Household("Household", Icons.Outlined.Home),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeepApp() {
    val context = LocalContext.current
    val db = remember { KeepDatabase.getInstance(context) }
    val viewModel: PersonalTaskViewModel = viewModel {
        PersonalTaskViewModel(
            PersonalTaskRepository(db.personalTaskDao(), db.trackerEntryDao())
        )
    }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()
    val trackerCompletions by viewModel.trackerCompletions.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(Tab.Reminders) }
    var showCreateSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Keep") },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                )
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { if (tab != Tab.Household) selectedTab = tab },
                        enabled = tab != Tab.Household,
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab != Tab.Household) {
                FloatingActionButton(onClick = { showCreateSheet = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        val tasks = when (selectedTab) {
            Tab.Reminders -> reminders
            Tab.Trackers -> trackers
            Tab.Household -> emptyList()
        }
        if (tasks.isEmpty()) {
            EmptyState(
                modifier = Modifier.fillMaxSize().padding(padding),
                tab = selectedTab
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        isCompletedToday = trackerCompletions[task.id] ?: false,
                        onToggleTracker = { viewModel.toggleTrackerToday(task.id) },
                        onComplete = { viewModel.completeReminder(task) },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateTaskSheet(
            isReminder = selectedTab == Tab.Reminders,
            onDismiss = { showCreateSheet = false },
            onSave = { title, description, icon, dueDate, frequency, frequencyInterval ->
                viewModel.createTask(
                    type = if (selectedTab == Tab.Reminders) PersonalTaskType.REMINDER else PersonalTaskType.TRACKER,
                    title = title,
                    description = description,
                    icon = icon,
                    dueDate = dueDate,
                    frequency = frequency,
                    frequencyInterval = frequencyInterval
                )
                showCreateSheet = false
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskCard(
    task: PersonalTask,
    isCompletedToday: Boolean,
    onToggleTracker: () -> Unit,
    onEdit: () -> Unit = {},
    onComplete: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val isTracker = task.type == PersonalTaskType.TRACKER
    val icon = task.icon?.let { iconForName(it) } ?: Icons.Outlined.CheckCircle
    var showMenu by remember { mutableStateOf(false) }
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.95f else 1f, label = "cardScale")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { if (isTracker) onToggleTracker() },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    showMenu = true
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isTracker && isCompletedToday)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!isTracker && task.dueDate != null) {
                CircularProgressIndicator(
                    progress = { reminderProgress(task.createdAt, task.dueDate) },
                    modifier = Modifier.size(72.dp),
                    strokeWidth = 6.dp,
                    strokeCap = StrokeCap.Round,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = task.title,
                modifier = Modifier.size(36.dp),
                tint = if (isTracker && isCompletedToday)
                    MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isTracker && task.dueDate != null) {
                    Text(
                        text = formatDueIn(task.dueDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Edit") },
                    onClick = { showMenu = false; onEdit() }
                )
                if (isTracker) {
                    DropdownMenuItem(
                        text = { Text(if (isCompletedToday) "Undo Complete" else "Complete") },
                        onClick = { showMenu = false; onToggleTracker() }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Complete") },
                        onClick = { showMenu = false; onComplete() }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = { showMenu = false; onDelete() }
                )
            }
        }
    }
}

internal fun formatDueIn(dueDate: Instant): String {
    val dur = Duration.between(Instant.now(), dueDate)
    val negative = dur.isNegative
    val abs = dur.abs()
    val label = when {
        abs.toHours() < 1 -> "${abs.toMinutes()} min"
        abs.toDays() < 1 -> "${abs.toHours()} hours"
        abs.toDays() < 30 -> "${abs.toDays()} days"
        else -> "${abs.toDays() / 30} months"
    }
    return if (negative) "overdue by $label" else "due in $label"
}

// ponytail: linear interpolation, clamp to 0..1
internal fun reminderProgress(createdAt: Instant, dueDate: Instant): Float {
    val now = Instant.now()
    val total = dueDate.toEpochMilli() - createdAt.toEpochMilli()
    if (total <= 0) return 1f
    val elapsed = now.toEpochMilli() - createdAt.toEpochMilli()
    return (1f - elapsed.toFloat() / total).coerceIn(0f, 1f)
}
