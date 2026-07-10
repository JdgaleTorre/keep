package widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.toPath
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
import ui.components.iconForName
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
        // no updateAllKeepWidgets: widgets collect Room flows and recompose on DB changes
    }
}

@Composable
fun TaskCell(task: PersonalTask, doneToday: Boolean, modifier: GlanceModifier = GlanceModifier) {
    val isTracker = task.type == PersonalTaskType.TRACKER
    val done = isTracker && doneToday
    val icon = task.icon?.let { iconForName(it) } ?: Icons.Outlined.CheckCircle
    val iconColor = if (done) 0xFF00363B.toInt() else 0xFF40484B.toInt()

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
                    provider = ImageProvider(renderCircularProgress(reminderProgress(task.createdAt, task.dueDate), icon, iconColor)),
                    contentDescription = task.title,
                    modifier = GlanceModifier.size(48.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Image(
                    provider = ImageProvider(renderIcon(icon, iconColor)),
                    contentDescription = task.title,
                    modifier = GlanceModifier.size(28.dp),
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

internal fun renderCircularProgress(progress: Float, icon: ImageVector, iconColor: Int, sizePx: Int = 96): Bitmap {
    val strokePx = sizePx / 8f
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val inset = strokePx / 2
    val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeCap = Paint.Cap.ROUND
    }
    paint.color = 0xFFEDF6F9.toInt()
    canvas.drawArc(rect, 0f, 360f, false, paint)
    paint.color = 0xFF006D77.toInt()
    canvas.drawArc(rect, -90f, 360f * progress, false, paint)
    drawIconOnCanvas(canvas, icon, iconColor, sizePx)
    return bmp
}

internal fun renderIcon(icon: ImageVector, color: Int, sizePx: Int = 56): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    drawIconOnCanvas(Canvas(bmp), icon, color, sizePx)
    return bmp
}

private fun drawIconOnCanvas(canvas: Canvas, icon: ImageVector, color: Int, sizePx: Int) {
    val iconPx = sizePx * 0.45f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }
    val scale = iconPx / icon.defaultWidth.value
    canvas.save()
    canvas.translate((sizePx - iconPx) / 2f, (sizePx - iconPx) / 2f)
    canvas.scale(scale, scale)
    icon.root.forEach { group ->
        if (group is androidx.compose.ui.graphics.vector.VectorPath) {
            val path = group.pathData.toPath()
            paint.style = if (group.fill != null) Paint.Style.FILL else Paint.Style.STROKE
            if (group.fill == null) paint.strokeWidth = group.strokeLineWidth
            canvas.drawPath(path.asAndroidPath(), paint)
        }
    }
    canvas.restore()
}
