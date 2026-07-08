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
import androidx.compose.ui.unit.dp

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
    var selectedTab by remember { mutableStateOf(Tab.Reminders) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Keep") },
                colors = TopAppBarDefaults.topAppBarColors(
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
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 24.dp),
        ) {
            Spacer(Modifier.height(24.dp))
            // ponytail: hardcoded counts until ViewModels wire real data
            val taskCount = 0
            val (title, subtitle) = when (selectedTab) {
                Tab.Reminders -> if (taskCount > 0)
                    "You have $taskCount task${if (taskCount != 1) "s" else ""} to do" to "Stay on top of your day"
                else
                    "All clear" to "No reminders. Add one to get started."
                Tab.Trackers ->
                    "Welcome back" to if (taskCount > 0) "You're tracking $taskCount habit${if (taskCount != 1) "s" else ""}" else "No trackers yet. Start tracking a habit."
                Tab.Household ->
                    "Your household" to if (taskCount > 0) "$taskCount task${if (taskCount != 1) "s" else ""} assigned" else "No household yet. Create one or add tasks."
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedTab != Tab.Household) {
                    FilledTonalIconButton(onClick = { /* TODO: open add dialog */ }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
