package com.music.bitchord.playback

import android.app.Notification
import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import com.google.common.collect.ImmutableList
import com.music.bitchord.R

/**
 * Media3 [MediaNotification.Provider] wrapping [DefaultMediaNotificationProvider]
 * to attach Vivo / iQOO OriginOS 6 Origin Island (`notification.superx.*`) and
 * Android 16 promoted ongoing live capsule metadata alongside standard MediaStyle controls.
 */
@UnstableApi
internal class OriginIslandNotificationProvider(
    context: Context,
    channelId: String,
    channelNameRes: Int,
) : MediaNotification.Provider {

    private val delegate = DefaultMediaNotificationProvider.Builder(context)
        .setChannelId(channelId)
        .setChannelName(channelNameRes)
        .build()
        .apply { setSmallIcon(R.drawable.ic_notification_logo) }

    override fun createNotification(
        mediaSession: MediaSession,
        customLayout: ImmutableList<CommandButton>,
        actionFactory: MediaNotification.ActionFactory,
        onNotificationChangedCallback: MediaNotification.Provider.Callback,
    ): MediaNotification {
        val base = delegate.createNotification(
            mediaSession,
            customLayout,
            actionFactory,
            onNotificationChangedCallback,
        )
        enrichForOriginIsland(mediaSession.player, base.notification)
        return base
    }

    override fun getNotificationChannelInfo(): MediaNotification.Provider.NotificationChannelInfo =
        delegate.notificationChannelInfo

    override fun handleCustomCommand(
        session: MediaSession,
        action: String,
        extras: Bundle,
    ): Boolean = delegate.handleCustomCommand(session, action, extras)

    private fun enrichForOriginIsland(player: Player, notification: Notification) {
        val isPlaying = player.playWhenReady && player.playbackState != Player.STATE_ENDED
        val metadata = player.mediaMetadata
        val title = metadata.title?.toString()?.takeIf { it.isNotBlank() } ?: "Hush Music"
        val subtitle = metadata.subtitle?.toString()?.takeIf { it.isNotBlank() }
            ?: metadata.artist?.toString()?.takeIf { it.isNotBlank() }
            ?: "Playing"

        if (isPlaying) {
            notification.flags = notification.flags or Notification.FLAG_ONGOING_EVENT
        }

        val extras = notification.extras ?: Bundle().also { notification.extras = it }
        // Android 16+ promoted live activity / dynamic pill hint.
        if (Build.VERSION.SDK_INT >= 36) {
            extras.putBoolean("android.requestPromotedOngoing", isPlaying)
        }

        // Vivo / iQOO OriginOS 6 Origin Island ("Atomic Island" / SuperX) live media metadata.
        if (isOriginOsOrVivoDevice()) {
            val capsule = Bundle().apply {
                putString("title", title)
                putString("content", subtitle)
                putInt("bgColor", Color.parseColor("#181A24"))
                putInt("contentColor", Color.WHITE)
            }
            extras.putInt("notification.superx.version", 1)
            extras.putInt("notification.superx.operation", if (isPlaying) 0 else 1)
            extras.putString("notification.superx.scene", "MEDIA_PLAYBACK")
            extras.putBundle("notification.superx.capsule", capsule)
            extras.putBoolean("notification.superx.showCapsule", isPlaying || player.mediaItemCount > 0)
        }
    }

    private fun isOriginOsOrVivoDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        return manufacturer.equals("vivo", ignoreCase = true) ||
            brand.equals("vivo", ignoreCase = true) ||
            brand.equals("iqoo", ignoreCase = true)
    }
}
