package widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import data.local.database.KeepDatabase
import keep.MainActivity
import java.time.LocalDate
import kotlin.math.ceil

private const val MAX_WEEKS = 30
private const val CARD_PADDING_DP = 12f

class ContributionWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = KeepDatabase.getInstance(context)

        provideContent {
            // reads live inside the composition so Room flows drive recomposition —
            // a Glance session is long-lived and update() does not re-run provideGlance
            val trackers by remember { db.personalTaskDao().getAllTrackers() }.collectAsState(emptyList())
            val completed by remember {
                db.trackerEntryDao().getCompletedSince(LocalDate.now().minusWeeks(MAX_WEEKS.toLong()))
            }.collectAsState(emptyList())
            val trackerIds = trackers.map { it.id }.toSet()
            val counts = completed
                .filter { it.taskId in trackerIds }
                .groupingBy { it.date }
                .eachCount()

            val size = LocalSize.current
            val density = LocalContext.current.resources.displayMetrics.density
            val widthPx = ((size.width.value - 2 * CARD_PADDING_DP) * density).toInt()
            val heightPx = ((size.height.value - 2 * CARD_PADDING_DP) * density).toInt()
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(WidgetCard)
                    .cornerRadius(16.dp)
                    .padding(CARD_PADDING_DP.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                if (widthPx > 0 && heightPx > 0) {
                    Image(
                        provider = ImageProvider(
                            renderContributionGrid(counts, trackers.size, widthPx, heightPx)
                        ),
                        contentDescription = "Tracker completion history",
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

// darkest = all trackers completed that day; empty/none = lightest
private val LEVEL_COLORS = intArrayOf(
    0xFFDDE7E9.toInt(),
    0xFFB9DBD8.toInt(),
    0xFF83C5BE.toInt(),
    0xFF3E9EA0.toInt(),
    0xFF006D77.toInt(),
)

private fun renderContributionGrid(
    counts: Map<LocalDate, Int>,
    totalTrackers: Int,
    widthPx: Int,
    heightPx: Int
): Bitmap {
    val pitch = heightPx / 7f
    val weeks = (widthPx / pitch).toInt().coerceIn(1, MAX_WEEKS)
    val cell = pitch * 0.82f
    val radius = cell * 0.2f
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val today = LocalDate.now()
    // columns = weeks (rightmost = current), rows = Monday..Sunday top to bottom
    val lastMonday = today.minusDays((today.dayOfWeek.value - 1).toLong())
    val xOffset = widthPx - weeks * pitch
    for (w in 0 until weeks) {
        val weekStart = lastMonday.minusWeeks((weeks - 1 - w).toLong())
        for (d in 0..6) {
            val date = weekStart.plusDays(d.toLong())
            if (date.isAfter(today)) continue
            val count = counts[date] ?: 0
            val level = if (totalTrackers == 0 || count == 0) 0
            else ceil(count * 4f / totalTrackers).toInt().coerceIn(1, 4)
            paint.color = LEVEL_COLORS[level]
            val left = xOffset + w * pitch
            val top = d * pitch
            canvas.drawRoundRect(left, top, left + cell, top + cell, radius, radius, paint)
        }
    }
    return bitmap
}

class ContributionWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ContributionWidget()
}
