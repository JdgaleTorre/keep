package widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.state.PreferencesGlanceStateDefinition
import data.local.database.KeepDatabase
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import keep.reminderProgress
import kotlinx.coroutines.flow.flowOf
import ui.components.iconForName
import java.time.LocalDate

class SingleTaskWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        val KEY_TASK_ID = stringPreferencesKey("taskId")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = KeepDatabase.getInstance(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val configIntent = Intent(context, SingleTaskWidgetConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }

        provideContent {
            // all reads live inside the composition: a Glance session is long-lived
            // and update() only recomposes — provideGlance is NOT re-run
            val taskId = currentState<Preferences>()[KEY_TASK_ID]
            val task by remember(taskId) {
                taskId?.let { db.personalTaskDao().getById(it) } ?: flowOf(null)
            }.collectAsState(null)
            val doneToday by remember(task?.id) {
                task?.takeIf { it.type == PersonalTaskType.TRACKER }
                    ?.let { db.trackerEntryDao().isCompletedOn(it.id, LocalDate.now()) }
                    ?: flowOf(null)
            }.collectAsState(null)

            val widgetSize = LocalSize.current
            val density = LocalContext.current.resources.displayMetrics.density
            val side = min(widgetSize.width, widgetSize.height) - 16.dp
            val imageDp = side * 0.7f
            val imagePx = (imageDp.value * density).toInt().coerceAtLeast(24)

            val currentTask = task
            if (currentTask == null) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetCard)
                        .cornerRadius(16.dp)
                        .clickable(actionStartActivity(configIntent)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(renderCircularProgress(0f, Icons.Outlined.Add, 0xFF40484B.toInt(), imagePx)),
                        contentDescription = "Configure",
                        modifier = GlanceModifier.size(imageDp),
                        contentScale = ContentScale.Fit
                    )
                }
            } else {
                TaskContent(currentTask, doneToday == true, imageDp, imagePx)
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun TaskContent(task: PersonalTask, done: Boolean, imageDp: androidx.compose.ui.unit.Dp, imagePx: Int) {
        val isTracker = task.type == PersonalTaskType.TRACKER
        val showDone = isTracker && done
        val icon = task.icon?.let { iconForName(it) } ?: Icons.Outlined.CheckCircle
        val iconColor = if (showDone) 0xFF00363B.toInt() else 0xFF40484B.toInt()

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(if (showDone) WidgetPrimaryContainer else WidgetCard)
                .cornerRadius(16.dp)
                .clickable(
                    actionRunCallback<ToggleTaskAction>(
                        actionParametersOf(TaskIdKey to task.id, TaskTypeKey to task.type.name)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!isTracker && task.dueDate != null) {
                Image(
                    provider = ImageProvider(renderCircularProgress(reminderProgress(task.createdAt, task.dueDate), icon, iconColor, imagePx)),
                    contentDescription = task.title,
                    modifier = GlanceModifier.size(imageDp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Image(
                    provider = ImageProvider(renderIcon(icon, iconColor, imagePx)),
                    contentDescription = task.title,
                    modifier = GlanceModifier.size(imageDp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

class SingleTaskWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleTaskWidget()
}
