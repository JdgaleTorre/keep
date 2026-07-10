package widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import data.local.database.KeepDatabase
import data.local.database.PersonalTask
import data.local.database.PersonalTaskType
import data.local.repositories.PersonalTaskRepository
import keep.formatDueIn
import keep.reminderProgress
import kotlinx.coroutines.flow.first

// ponytail: duplicated palette from KeepColorScheme (private in MainActivity), extract if it grows
val WidgetPrimary = Color(0xFF006D77)
val WidgetPrimaryContainer = Color(0xFF83C5BE)
val WidgetSurface = Color(0xFFEDF6F9)
val WidgetCard = Color.White
val WidgetOnSurface = Color(0xFF1A1C1E)
val WidgetOnSurfaceVariant = Color(0xFF40484B)

suspend fun updateAllKeepWidgets(context: Context) {
    SingleTaskWidget().updateAll(context)
    TaskGridWidget().updateAll(context)
    ContributionWidget().updateAll(context)
}

val TaskIdKey = ActionParameters.Key<String>("taskId")
val TaskTypeKey = ActionParameters.Key<String>("taskType")

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[TaskIdKey] ?: return
        val db = KeepDatabase.getInstance(context)
        val repo = PersonalTaskRepository(db.personalTaskDao(), db.trackerEntryDao())
        when (parameters[TaskTypeKey]) {
            PersonalTaskType.TRACKER.name -> repo.toggleTrackerToday(taskId)
            // re-fetch: the composed widget may hold a stale dueDate for recurring reminders
            PersonalTaskType.REMINDER.name ->
                db.personalTaskDao().getById(taskId).first()?.let { repo.completeReminder(it) }
        }
        updateAllKeepWidgets(context)
    }
}

@Composable
fun TaskCell(task: PersonalTask, doneToday: Boolean, modifier: GlanceModifier = GlanceModifier) {
    val isTracker = task.type == PersonalTaskType.TRACKER
    val done = isTracker && doneToday
    Box(
        modifier = modifier
            .background(if (done) WidgetPrimaryContainer else WidgetCard)
            .cornerRadius(16.dp)
            .padding(8.dp)
            .clickable(
                actionRunCallback<ToggleTaskAction>(
                    actionParametersOf(TaskIdKey to task.id, TaskTypeKey to task.type.name)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!isTracker && task.dueDate != null) {
                Image(
                    provider = ImageProvider(renderCircularProgress(reminderProgress(task.createdAt, task.dueDate))),
                    contentDescription = "Progress",
                    modifier = GlanceModifier.size(48.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Text(
                text = task.title,
                style = TextStyle(
                    color = ColorProvider(WidgetOnSurface),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                ),
                maxLines = 2
            )
            val subtitle = when {
                !isTracker && task.dueDate != null -> formatDueIn(task.dueDate)
                isTracker -> if (done) "Done today" else "Tap to complete"
                else -> null
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(
                        color = ColorProvider(WidgetOnSurfaceVariant),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private fun renderCircularProgress(progress: Float): Bitmap {
    val sizePx = 96
    val strokePx = 12f
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val inset = strokePx / 2
    val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeCap = Paint.Cap.ROUND
    }
    // track
    paint.color = 0xFFEDF6F9.toInt()
    canvas.drawArc(rect, 0f, 360f, false, paint)
    // progress arc
    paint.color = 0xFF006D77.toInt()
    canvas.drawArc(rect, -90f, 360f * progress, false, paint)
    return bmp
}
