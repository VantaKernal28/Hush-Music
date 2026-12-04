package com.music.bitchord.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.widget.RemoteViews
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import com.music.bitchord.playback.PlayerDeepLink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Material 3 Expressive Widget (4x1 / 4x2):
 * Features squircle corners, dynamic surface container, rounded album cover artwork,
 * bold typography, and expressive M3 pill transport controls.
 */
class M3Widget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        renderAsync(context, ids)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        newOptions: Bundle?,
    ) {
        renderAsync(context, intArrayOf(id))
    }

    private fun renderAsync(context: Context, ids: IntArray) {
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
        private const val COVER_DP = 68f
        private const val COVER_RADIUS_DP = 16f
        private const val RENDER_TIMEOUT_MS = 6_000L
        private const val ALPHA_ENABLED = 255
        private const val ALPHA_DISABLED = 97
        private const val REQUEST_OPEN_PLAYER = 3101

        @Volatile
        private var cachedBg: Bitmap? = null

        fun refresh(context: Context) {
            val app = context.applicationContext
            scope.launch {
                val manager = runCatching { AppWidgetManager.getInstance(app) }.getOrNull() ?: return@launch
                val ids = runCatching {
                    manager.getAppWidgetIds(ComponentName(app, M3Widget::class.java))
                }.getOrNull() ?: return@launch
                if (ids.isNotEmpty()) {
                    render(app, ids)
                }
            }
        }

        private suspend fun render(context: Context, ids: IntArray) {
            val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return
            val snapshot = MediaWidgetSnapshot.load(context)
            val density = context.resources.displayMetrics.density
            val coverPx = (COVER_DP * density).toInt().coerceIn(48, 256)
            val radiusPx = COVER_RADIUS_DP * density
            val bg = cachedBg ?: drawM3Background(widthPx = 800, heightPx = 240).also { cachedBg = it }
            val coverKey = snapshot.artworkUrl

            val cachedCover = coverKey?.let { MediaWidgetArt.peekRoundedSquare(it, coverPx, radiusPx) }
            val openPi = openPlayer(context)

            if (coverKey != null && cachedCover == null) {
                // Push text and transport state immediately while cover artwork loads.
                for (id in ids) {
                    val views = buildViews(context, snapshot, bg, coverBitmap = null, openPi = openPi)
                    runCatching { manager.updateAppWidget(id, views) }
                }
            }

            val coverBitmap = cachedCover ?: coverKey?.let { key ->
                withTimeoutOrNull(RENDER_TIMEOUT_MS) {
                    MediaWidgetArt.roundedSquare(context, key, coverPx, radiusPx, key)
                }
            }

            if (coverKey == null || cachedCover != null || coverBitmap != null) {
                for (id in ids) {
                    val views = buildViews(context, snapshot, bg, coverBitmap = coverBitmap, openPi = openPi)
                    runCatching { manager.updateAppWidget(id, views) }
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
            val views = RemoteViews(context.packageName, R.layout.widget_m3)

            views.setTextViewText(
                R.id.widget_m3_title,
                if (snapshot.hasTrack) snapshot.title else context.getString(R.string.widget_nothing_played),
            )
            views.setTextViewText(
                R.id.widget_m3_artist,
                if (snapshot.hasTrack) snapshot.artist else "Hush Music",
            )

            views.setImageViewBitmap(R.id.widget_m3_art_background, bg)
            views.setInt(R.id.widget_m3_root, "setBackgroundResource", 0)

            if (coverBitmap != null) {
                views.setImageViewBitmap(R.id.widget_m3_cover, coverBitmap)
            } else {
                views.setImageViewResource(R.id.widget_m3_cover, R.drawable.widget_pill_art_placeholder)
            }

            views.setImageViewResource(
                R.id.widget_m3_toggle,
                if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
            )
            views.setContentDescription(
                R.id.widget_m3_toggle,
                context.getString(if (snapshot.isPlaying) R.string.widget_pause else R.string.widget_play),
            )

            views.setOnClickPendingIntent(R.id.widget_m3_root, openPi)

            if (snapshot.hasTrack) {
                views.setInt(R.id.widget_m3_toggle, "setImageAlpha", ALPHA_ENABLED)
                views.setInt(
                    R.id.widget_m3_previous,
                    "setImageAlpha",
                    if (snapshot.hasPrevious) ALPHA_ENABLED else ALPHA_DISABLED,
                )
                views.setInt(
                    R.id.widget_m3_next,
                    "setImageAlpha",
                    if (snapshot.hasNext) ALPHA_ENABLED else ALPHA_DISABLED,
                )
                views.setOnClickPendingIntent(
                    R.id.widget_m3_previous,
                    MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_PREVIOUS),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_m3_toggle,
                    MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_TOGGLE),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_m3_next,
                    MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_NEXT),
                )
            } else {
                for (button in intArrayOf(R.id.widget_m3_previous, R.id.widget_m3_toggle, R.id.widget_m3_next)) {
                    views.setInt(button, "setImageAlpha", ALPHA_DISABLED)
                    views.setOnClickPendingIntent(button, openPi)
                }
            }

            return views
        }

        private fun openPlayer(context: Context): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(PlayerDeepLink.EXTRA_OPEN_PLAYER, true)
            return PendingIntent.getActivity(
                context,
                REQUEST_OPEN_PLAYER,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun drawM3Background(widthPx: Int, heightPx: Int): Bitmap {
            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // M3 expressive container with Lyra Audio charcoal tonal depth
            paint.shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                intArrayOf(Color.parseColor("#201F24"), Color.parseColor("#131317")),
                null,
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), 48f, 48f, paint)
            paint.shader = null

            // Subtle tonal outline
            paint.color = Color.argb(38, 255, 255, 255)
            paint.strokeWidth = 2f
            paint.style = Paint.Style.STROKE
            canvas.drawRoundRect(RectF(1f, 1f, widthPx - 1f, heightPx - 1f), 48f, 48f, paint)

            return bitmap
        }
    }
}
