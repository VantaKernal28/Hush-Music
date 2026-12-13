package com.music.bitchord.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.RemoteViews
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import com.music.bitchord.playback.PlayerDeepLink

/** Shared drawing & PendingIntent utilities for Hush Music's RemoteViews home widgets. */
internal object WidgetRenderUtils {

    const val ALPHA_ENABLED = 255
    const val ALPHA_DISABLED = 97
    const val RENDER_TIMEOUT_MS = 6_000L

    fun openPlayerIntent(context: Context, requestCode: Int, openPlayer: Boolean = true): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .apply {
                if (openPlayer) putExtra(PlayerDeepLink.EXTRA_OPEN_PLAYER, true)
            }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Creates an Expressive dark/deep tonal card bitmap with subtle top specular hairline. */
    fun drawCardBackground(
        widthPx: Int,
        heightPx: Int,
        topHex: String,
        bottomHex: String,
        borderAlpha: Int = 42,
        cornerRadiusPx: Float = 48f,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(
            0f,
            0f,
            widthPx.toFloat(),
            heightPx.toFloat(),
            intArrayOf(Color.parseColor(topHex), Color.parseColor(bottomHex)),
            null,
            Shader.TileMode.CLAMP,
        )
        canvas.drawRoundRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(), cornerRadiusPx, cornerRadiusPx, paint)
        paint.shader = null
        paint.color = Color.argb(borderAlpha, 255, 255, 255)
        paint.strokeWidth = 2f
        paint.style = Paint.Style.STROKE
        canvas.drawRoundRect(
            RectF(1f, 1f, widthPx - 1f, heightPx - 1f),
            cornerRadiusPx,
            cornerRadiusPx,
            paint,
        )
        return bitmap
    }

    fun bindTransport(
        context: Context,
        views: RemoteViews,
        snapshot: MediaWidgetSnapshot,
        openPi: PendingIntent,
        prevId: Int,
        toggleId: Int,
        nextId: Int,
    ) {
        views.setImageViewResource(
            toggleId,
            if (snapshot.isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        views.setContentDescription(
            toggleId,
            context.getString(if (snapshot.isPlaying) R.string.widget_pause else R.string.widget_play),
        )
        if (snapshot.hasTrack) {
            views.setInt(toggleId, "setImageAlpha", ALPHA_ENABLED)
            views.setInt(prevId, "setImageAlpha", if (snapshot.hasPrevious) ALPHA_ENABLED else ALPHA_DISABLED)
            views.setInt(nextId, "setImageAlpha", if (snapshot.hasNext) ALPHA_ENABLED else ALPHA_DISABLED)
            views.setOnClickPendingIntent(prevId, MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_PREVIOUS))
            views.setOnClickPendingIntent(toggleId, MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_TOGGLE))
            views.setOnClickPendingIntent(nextId, MediaWidgetActions.pendingIntent(context, MediaWidgetActions.ACTION_NEXT))
        } else {
            for (btn in intArrayOf(prevId, toggleId, nextId)) {
                views.setInt(btn, "setImageAlpha", ALPHA_DISABLED)
                views.setOnClickPendingIntent(btn, openPi)
            }
        }
    }
}
