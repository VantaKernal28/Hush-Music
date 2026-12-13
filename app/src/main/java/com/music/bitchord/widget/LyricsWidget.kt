package com.music.bitchord.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.widget.RemoteViews
import com.music.bitchord.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Live Synced Lyrics Home Screen Widget (4×2). */
class LyricsWidget : AppWidgetProvider() {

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
        private const val REQUEST_OPEN_LYRICS = 3201
        private const val COVER_DP = 42f
        private const val COVER_RADIUS_DP = 11f

        @Volatile
        private var cachedBg: Bitmap? = null

        fun refresh(context: Context) {
            val app = context.applicationContext
            scope.launch {
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = runCatching {
                    manager.getAppWidgetIds(ComponentName(app, LyricsWidget::class.java))
                }.getOrNull()
                if (ids != null && ids.isNotEmpty()) {
                    render(app, ids)
                }
            }
        }

        private suspend fun render(context: Context, ids: IntArray) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val snapshot = MediaWidgetSnapshot.load(context)
            val density = context.resources.displayMetrics.density
            val coverPx = (COVER_DP * density).toInt().coerceIn(48, 192)
            val radiusPx = COVER_RADIUS_DP * density
            val bg = cachedBg ?: WidgetRenderUtils.drawCardBackground(
                widthPx = 800,
                heightPx = 360,
                topHex = "#24222D",
                bottomHex = "#14141A",
                borderAlpha = 46,
            ).also { cachedBg = it }

            val openPi = WidgetRenderUtils.openPlayerIntent(context, REQUEST_OPEN_LYRICS)
            val key = snapshot.artworkUrl
            val cached = key?.let { MediaWidgetArt.peekRoundedSquare(it, coverPx, radiusPx) }
            if (key != null && cached == null) {
                for (id in ids) {
                    runCatching { manager.updateAppWidget(id, buildViews(context, snapshot, bg, null, openPi)) }
                }
            }
            val cover = cached ?: key?.let {
                withTimeoutOrNull(WidgetRenderUtils.RENDER_TIMEOUT_MS) {
                    MediaWidgetArt.roundedSquare(context, it, coverPx, radiusPx, it)
                }
            }
            if (key == null || cached != null || cover != null) {
                for (id in ids) {
                    runCatching { manager.updateAppWidget(id, buildViews(context, snapshot, bg, cover, openPi)) }
                }
            }
        }

        private fun buildViews(
            context: Context,
            snapshot: MediaWidgetSnapshot,
            bg: Bitmap,
            coverBitmap: Bitmap?,
            openPi: PendingIntent,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_lyrics)
            views.setImageViewBitmap(R.id.widget_lyrics_bg, bg)
            views.setInt(R.id.widget_lyrics_root, "setBackgroundResource", 0)
            views.setTextViewText(
                R.id.widget_lyrics_title,
                if (snapshot.hasTrack) snapshot.title else context.getString(R.string.widget_nothing_played),
            )
            views.setTextViewText(
                R.id.widget_lyrics_artist,
                if (snapshot.hasTrack) snapshot.artist else "Hush Music",
            )
            val lyricText = when {
                !snapshot.lyricLine.isNullOrBlank() -> snapshot.lyricLine
                snapshot.hasTrack && snapshot.isPlaying -> "Playing — tap to open synced lyrics"
                snapshot.hasTrack -> "Paused — tap to resume playback"
                else -> "Live lyrics appear here while streaming"
            }
            views.setTextViewText(R.id.widget_lyrics_line, lyricText)
            if (coverBitmap != null) {
                views.setImageViewBitmap(R.id.widget_lyrics_cover, coverBitmap)
            } else {
                views.setImageViewResource(R.id.widget_lyrics_cover, R.drawable.widget_pill_art_placeholder)
            }
            views.setOnClickPendingIntent(R.id.widget_lyrics_root, openPi)
            WidgetRenderUtils.bindTransport(
                context = context,
                views = views,
                snapshot = snapshot,
                openPi = openPi,
                prevId = R.id.widget_lyrics_prev,
                toggleId = R.id.widget_lyrics_toggle,
                nextId = R.id.widget_lyrics_next,
            )
            return views
        }
    }
}
