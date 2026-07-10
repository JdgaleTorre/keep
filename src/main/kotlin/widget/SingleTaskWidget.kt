package widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import data.local.database.KeepDatabase
import data.local.database.PersonalTaskType
import keep.MainActivity
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class SingleTaskWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    companion object {
        val KEY_TASK_ID = stringPreferencesKey("taskId")
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // provideGlance reruns on every update(), so one-shot reads are enough
        val taskId = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[KEY_TASK_ID]
        val db = KeepDatabase.getInstance(context)
        val task = taskId?.let { db.personalTaskDao().getById(it).first() }
        val doneToday = if (task?.type == PersonalTaskType.TRACKER)
            db.trackerEntryDao().getByTaskIdAndDateSync(task.id, LocalDate.now())?.completed == true
        else false

        provideContent {
            if (task == null) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetCard)
                        .cornerRadius(16.dp)
                        .padding(8.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Task removed.\nTap to open Keep.",
                        style = TextStyle(
                            color = ColorProvider(WidgetOnSurfaceVariant),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            } else {
                TaskCell(task, doneToday, GlanceModifier.fillMaxSize())
            }
        }
    }
}

class SingleTaskWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleTaskWidget()
}
