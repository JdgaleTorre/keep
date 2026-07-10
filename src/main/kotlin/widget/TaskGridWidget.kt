package widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import data.local.database.KeepDatabase
import data.local.database.PersonalTaskType
import keep.MainActivity
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class TaskGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = KeepDatabase.getInstance(context)
        val dao = db.personalTaskDao()
        val tasks = (dao.getAllReminders().first() + dao.getAllTrackers().first()).take(6)
        val today = LocalDate.now()
        val done = tasks
            .filter { it.type == PersonalTaskType.TRACKER }
            .associate {
                it.id to (db.trackerEntryDao().getByTaskIdAndDateSync(it.id, today)?.completed == true)
            }

        provideContent {
            if (tasks.isEmpty()) {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetCard)
                        .cornerRadius(16.dp)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No tasks yet.\nTap to open Keep.",
                        style = TextStyle(
                            color = ColorProvider(WidgetOnSurfaceVariant),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            } else {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(WidgetSurface)
                        .cornerRadius(16.dp)
                        .padding(2.dp)
                ) {
                    tasks.chunked(3).forEach { row ->
                        Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                            row.forEach { task ->
                                // outer Box gives the gap; Glance backgrounds fill view padding
                                Box(GlanceModifier.defaultWeight().fillMaxHeight().padding(2.dp)) {
                                    TaskCell(task, done[task.id] == true, GlanceModifier.fillMaxSize())
                                }
                            }
                            repeat(3 - row.size) { Spacer(GlanceModifier.defaultWeight()) }
                        }
                    }
                }
            }
        }
    }
}

class TaskGridWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskGridWidget()
}
