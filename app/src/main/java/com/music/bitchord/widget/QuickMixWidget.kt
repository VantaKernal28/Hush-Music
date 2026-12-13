package com.music.bitchord.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.view.View
import android.widget.RemoteViews
import com.music.bitchord.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Quick Mix & Shuffle Control Home Screen Widget (4×2). */
class QuickMixWidget : AppWidgetProvider() {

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
        private const val REQUEST_OPEN_MIX = 3203
        private const val COVER_DP = 58f
        private const val COVER_RADIUS_DP = 14f

        @Volatile
        private var cachedBg: Bitmap? = null

        fun refresh(context: Context) {
            val app = context.applicationContext
            scope.launch {
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = runCatching {
                    manager.getAppWidgetIds(ComponentName(app, QuickMixWidget::class.java))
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
            val coverPx = (COVER_DP * density).toInt().coerceIn(48, 224)
            val radiusPx = COVER_RADIUS_DP * density
            val bg = cachedBg ?: WidgetRenderUtils.drawCardBackground(
                widthPx = 800,
                heightPx = 360,
                topHex = "#251E28",
                bottomHex = "#141219",
                borderAlpha = 44,
            ).also { cachedBg = it }

            val openPi = WidgetRenderUtils.openPlayerIntent(context, REQUEST_OPEN_MIX)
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
            val views = RemoteViews(context.packageName, R.layout.widget_quick_mix)
            views.setImageViewBitmap(R.id.widget_quick_mix_bg, bg)
            views.setInt(R.id.widget_quick_mix_root, "setBackgroundResource", 0)
            views.setTextViewText(
                R.id.widget_quick_mix_title,
                if (snapshot.hasTrack) snapshot.title else context.getString(R.string.widget_nothing_played),
            )
            views.setTextViewText(
                R.id.widget_quick_mix_artist,
                if (snapshot.hasTrack) snapshot.artist else "Tap Shuffle or Play in Hush",
            )
            if (coverBitmap != null) {
                views.setImageViewBitmap(R.id.widget_quick_mix_cover, coverBitmap)
            } else {
                views.setImageViewResource(R.id.widget_quick_mix_cover, R.drawable.widget_pill_art_placeholder)
            }
            views.setOnClickPendingIntent(R.id.widget_quick_mix_root, openPi)

            views.setViewVisibility(R.id.widget_quick_mix_like, if (snapshot.canLike) View.VISIBLE else View.GONE)
            views.setImageViewResource(
                R.id.widget_quick_mix_like,
                if (snapshot.isLiked) R.drawable.ic_widget_star_filled else R.drawable.ic_widget_star,
            )
            views.setOnClickPendingIntent(
                R.id.widget_quick_mix_like,
                if (snapshot.hasTrack && snapshot.canLike) {
                    MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_LIKE)
                } else {
                    openPi
                },
            )

            views.setInt(
                R.id.widget_quick_mix_shuffle,
                "setBackgroundResource",
                if (snapshot.shuffleEnabled) R.drawable.widget_toggle_on else R.drawable.widget_transport_button,
            )
            views.setInt(
                R.id.widget_quick_mix_shuffle,
                "setImageAlpha",
                if (snapshot.hasTrack) WidgetRenderUtils.ALPHA_ENABLED else WidgetRenderUtils.ALPHA_DISABLED,
            )
            views.setOnClickPendingIntent(
                R.id.widget_quick_mix_shuffle,
                if (snapshot.hasTrack) {
                    MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_SHUFFLE)
                } else {
                    openPi
                },
            )

            WidgetRenderUtils.bindTransport(
                context = context,
                views = views,
                snapshot = snapshot,
                openPi = openPi,
                prevId = R.id.widget_quick_mix_prev,
                toggleId = R.id.widget_quick_mix_toggle,
                nextId = R.id.widget_quick_mix_next,
            )
            return views
        }
    }
}
