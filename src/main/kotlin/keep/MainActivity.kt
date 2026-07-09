package keep

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import data.local.database.KeepDatabase
import data.local.database.PersonalTaskType
import data.local.repositories.PersonalTaskRepository
import ui.components.CreateTaskSheet
import ui.viewmodels.PersonalTaskViewModel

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
    surfaceVariant = Color(0xFFDDE4E6),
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
    val viewModel: PersonalTaskViewModel = viewModel {
        PersonalTaskViewModel(
            PersonalTaskRepository(KeepDatabase.getInstance(context).personalTaskDao())
        )
    }
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val trackers by viewModel.trackers.collectAsStateWithLifecycle()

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
        }
    }

    if (showCreateSheet) {
        CreateTaskSheet(
            isReminder = selectedTab == Tab.Reminders,
            onDismiss = { showCreateSheet = false },
            onSave = { title, description, icon, dueDate ->
                viewModel.createTask(
                    type = if (selectedTab == Tab.Reminders) PersonalTaskType.REMINDER else PersonalTaskType.TRACKER,
                    title = title,
                    description = description,
                    icon = icon,
                    dueDate = dueDate
                )
                showCreateSheet = false
            }
        )
    }
}
