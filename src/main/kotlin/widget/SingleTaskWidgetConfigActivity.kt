package widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import data.local.database.KeepDatabase
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import kotlinx.coroutines.launch

class SingleTaskWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultIntent)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val db = KeepDatabase.getInstance(applicationContext)
        setContent {
            MaterialTheme {
                val reminders by db.personalTaskDao().getAllReminders().collectAsState(emptyList())
                val trackers by db.personalTaskDao().getAllTrackers().collectAsState(emptyList())
                LazyColumn(Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = "Choose a task for this widget",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    items(reminders + trackers, key = { it.id }) { task ->
                        ListItem(
                            headlineContent = { Text(task.title) },
                            supportingContent = {
                                Text(if (task.type == PersonalTaskType.TRACKER) "Tracker" else "Reminder")
                            },
                            modifier = Modifier.clickable { pick(task, appWidgetId, resultIntent) }
                        )
                    }
                }
            }
        }
    }

    private fun pick(task: PersonalTask, appWidgetId: Int, resultIntent: Intent) {
        // finish() only after the state write + update complete — it cancels lifecycleScope
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(this@SingleTaskWidgetConfigActivity)
                .getGlanceIdBy(appWidgetId)
            updateAppWidgetState(
                this@SingleTaskWidgetConfigActivity,
                PreferencesGlanceStateDefinition,
                glanceId
            ) { prefs ->
                prefs.toMutablePreferences().apply { this[SingleTaskWidget.KEY_TASK_ID] = task.id }
            }
            SingleTaskWidget().update(this@SingleTaskWidgetConfigActivity, glanceId)
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }
}
