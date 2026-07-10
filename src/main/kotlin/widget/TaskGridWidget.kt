package widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import keep.MainActivity
import java.time.LocalDate

class TaskGridWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = KeepDatabase.getInstance(context)

        provideContent {
            // reads live inside the composition so Room flows drive recomposition —
            // a Glance session is long-lived and update() does not re-run provideGlance
            val reminders by remember { db.personalTaskDao().getAllReminders() }.collectAsState(emptyList())
            val trackers by remember { db.personalTaskDao().getAllTrackers() }.collectAsState(emptyList())
            val completedToday by remember { db.trackerEntryDao().getCompletedSince(LocalDate.now()) }.collectAsState(emptyList())
            val tasks = (reminders + trackers).take(6)
            val doneIds = completedToday.map { it.taskId }.toSet()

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
                                    TaskCell(task, task.id in doneIds, GlanceModifier.fillMaxSize())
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
