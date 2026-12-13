package com.music.bitchord.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.music.bitchord.R
import com.music.bitchord.data.stats.ListeningStats
import com.music.bitchord.data.stats.ReplayPeriod
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Monthly Hush Wrap listening stats Home Screen Widget (4×2). */
class WrapStatsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        scope.launch {
            try {
                render(app, ids)
            } finally {
                runCatching { pending.finish() }
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private const val REQUEST_OPEN_WRAP = 3202

        @Volatile
        private var cachedBg: Bitmap? = null

        fun refresh(context: Context) {
            val app = context.applicationContext
            scope.launch {
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = runCatching {
                    manager.getAppWidgetIds(ComponentName(app, WrapStatsWidget::class.java))
                }.getOrNull()
                if (ids != null && ids.isNotEmpty()) {
                    render(app, ids)
                }
            }
        }

        private suspend fun render(context: Context, ids: IntArray) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val summary = runCatching { ListeningStats.summary(ReplayPeriod.THIS_MONTH) }.getOrNull()
            val bg = cachedBg ?: WidgetRenderUtils.drawCardBackground(
                widthPx = 800,
                heightPx = 360,
                topHex = "#1E2235",
                bottomHex = "#11131D",
                borderAlpha = 50,
            ).also { cachedBg = it }

            val openPi = WidgetRenderUtils.openPlayerIntent(context, REQUEST_OPEN_WRAP, openPlayer = false)
            val minutes = summary?.minutes ?: 0L
            val plays = summary?.totalPlays ?: 0
            val topArtist = summary?.artists?.firstOrNull()?.title ?: "Start listening in Hush"
            val topSong = summary?.songs?.firstOrNull()?.song?.title ?: "Play tracks to fill your chart"

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_wrap_stats)
                views.setImageViewBitmap(R.id.widget_wrap_bg, bg)
                views.setInt(R.id.widget_wrap_root, "setBackgroundResource", 0)
                views.setTextViewText(R.id.widget_wrap_badge, "HUSH WRAP · ${summary?.label?.uppercase() ?: "THIS MONTH"}")
                views.setTextViewText(R.id.widget_wrap_plays, "$plays plays")
                views.setTextViewText(R.id.widget_wrap_minutes, "$minutes min listened")
                views.setTextViewText(R.id.widget_wrap_top_artist, "Top artist: $topArtist")
                views.setTextViewText(R.id.widget_wrap_top_song, "Top song: $topSong")
                views.setOnClickPendingIntent(R.id.widget_wrap_root, openPi)
                runCatching { manager.updateAppWidget(id, views) }
            }
        }
    }
}
