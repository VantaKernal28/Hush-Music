package com.music.bitchord

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.player.LocalHushAnimatedVisibilityScope
import com.music.bitchord.ui.player.PlayerSharedKeys
import com.music.bitchord.ui.player.hushSharedBounds
import kotlinx.coroutines.CancellationException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.music.bitchord.data.LocalGroups
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.scrobbling.primaryArtist
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.QueueCoordinator
import com.music.bitchord.playback.setQueueDragActive
import com.music.bitchord.playback.toggleAutoplay
import com.music.bitchord.playback.toggleShuffle
import com.music.bitchord.ui.MainViewModel
import com.music.bitchord.ui.components.DacVolumeKeys
import com.music.bitchord.ui.components.IosMenuPopover
import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.snapshotBackdropSource
import com.music.bitchord.ui.navigation.AppRoute
import com.music.bitchord.ui.components.LocalPlayerDisplayModeAction
import com.music.bitchord.ui.player.AndroidPlayerHost
import com.music.bitchord.ui.player.LocalPlayerDock
import com.music.bitchord.ui.player.NowPlayingScreen
import com.music.bitchord.ui.replay.ReplayStoryPage
import com.music.bitchord.ui.utils.guardSheetFromContentTouches
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Hosts the full-screen in-window player overlay with shared-element morph & swipe-to-dismiss. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NowPlayingSheetHost(
    playerSong: Song?,
    windowWidth: Dp,
    windowHeight: Dp,
    overlays: MainOverlayState,
    chrome: MainChromeState,
    nav: MainNavState,
    feeds: MainFeedState,
    scroll: MainScrollState,
    playerDock: PlayerDockState,
    playback: MainPlaybackActions,
    downloads: MainDownloadActions,
    viewModel: MainViewModel,
) {
    if (playerSong == null) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dismissDragThresholdPx = with(density) { 150.dp.toPx() }
    val dragOffsetY = remember { Animatable(0f) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(overlays.showNowPlaying) {
        if (!overlays.showNowPlaying) {
            predictiveBackProgress = 0f
            dragOffsetY.snapTo(0f)
        }
    }

    AnimatedVisibility(
        visible = overlays.showNowPlaying,
        enter = fadeIn(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) +
            scaleIn(
                initialScale = 0.96f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            ),
        exit = fadeOut(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)) +
            scaleOut(targetScale = 0.95f),
        modifier = Modifier.fillMaxSize(),
    ) {
        PredictiveBackHandler(enabled = overlays.showNowPlaying && !playerDock.reducePlayerMotion) { progress ->
            try {
                progress.collect { backEvent ->
                    predictiveBackProgress = backEvent.progress.coerceIn(0f, 1f)
                }
                overlays.showNowPlaying = false
            } catch (_: CancellationException) {
                predictiveBackProgress = 0f
            }
        }
        if (playerDock.reducePlayerMotion) {
            BackHandler(enabled = overlays.showNowPlaying) {
                overlays.showNowPlaying = false
            }
        }

        DacVolumeKeys()
        val openDisplayModeFromPlayer: () -> Unit = {
            overlays.songActions = null
            overlays.showDisplayModePrompt = false
            overlays.standByTriggeredManually = true
            overlays.showStandByDisplayMode = true
        }
        DisposableEffect(overlays, viewModel) {
            AndroidPlayerHost.uiCallbacks = AndroidPlayerHost.UiCallbacks(
                onOpenDisplayMode = openDisplayModeFromPlayer,
                onOpenAddToPlaylist = { targetSong ->
                    overlays.songActions = null
                    if (targetSong.localUri != null &&
                        (targetSong.videoId.startsWith("content://") || targetSong.videoId.startsWith("file://"))
                    ) {
                        overlays.offlinePlaylistTarget = targetSong
                    } else {
                        viewModel.loadPlaylists()
                        overlays.playlistTarget = targetSong
                    }
                },
            )
            onDispose { AndroidPlayerHost.uiCallbacks = null }
        }

        val backFraction = predictiveBackProgress.coerceIn(0f, 1f)
        val dragFraction = (dragOffsetY.value / (dismissDragThresholdPx * 2f)).coerceIn(0f, 1f)
        val combinedDismissFraction = maxOf(backFraction, dragFraction)
        val overlayScale = 1f - (combinedDismissFraction * 0.08f)
        val cornerDp = (28f * combinedDismissFraction).dp
        val predictiveShiftPx = backFraction * with(density) { 64.dp.toPx() }
        val scrimAlpha = if (combinedDismissFraction > 0.001f) (1f - combinedDismissFraction) * 0.56f else 0f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha)),
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dragOffsetY.value + predictiveShiftPx
                    scaleX = overlayScale
                    scaleY = overlayScale
                }
                .clip(RoundedCornerShape(cornerDp))
                .hushSharedBounds(PlayerSharedKeys.CONTAINER)
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    val velocityTracker = VelocityTracker()
                    detectVerticalDragGestures(
                        onDragStart = { velocityTracker.resetTracking() },
                        onVerticalDrag = { change, dragAmount ->
                            // Only intercept clear downward pulls when starting near top header or already dragging
                            if (dragOffsetY.value > 0f || (dragAmount > 0f && change.position.y < with(density) { 140.dp.toPx() })) {
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                scope.launch {
                                    val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                    dragOffsetY.snapTo(next)
                                }
                            }
                        },
                        onDragEnd = {
                            val vy = velocityTracker.calculateVelocity().y
                            if (dragOffsetY.value > dismissDragThresholdPx || vy > 950f) {
                                overlays.showNowPlaying = false
                            } else {
                                scope.launch {
                                    dragOffsetY.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                dragOffsetY.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        },
                    )
                },
        ) {
            val playerMenuUp = overlays.songActions != null &&
                overlays.songMenuOrigin == null &&
                overlays.menuFromPlayer
            LaunchedEffect(playerMenuUp, chrome.reduceDynamicBlur) {
                if (!playerMenuUp || chrome.reduceDynamicBlur) {
                    delay(SNAPSHOT_RELEASE_DELAY_MS)
                    chrome.playerBackdrop.release()
                }
            }
            Box(
                when {
                    chrome.reduceDynamicBlur -> Modifier
                    chrome.playerLiveCanvas -> Modifier.layerBackdrop(chrome.livePlayerBackdrop)
                    else -> Modifier.snapshotBackdropSource(chrome.playerBackdrop)
                },
            ) {
                CompositionLocalProvider(
                    LocalPlayerDock provides null,
                    LocalHushAnimatedVisibilityScope provides this@AnimatedVisibility,
                ) {
                    MainNowPlayingScreen(
                        song = playerSong,
                        windowWidth = windowWidth,
                        windowHeight = windowHeight,
                        overlays = overlays,
                        chrome = chrome,
                        feeds = feeds,
                        scroll = scroll,
                        dismissPlayer = playerDock.onDismiss,
                        playback = playback,
                        viewModel = viewModel,
                    )
                }
            }
            IosMenuPopover(
                item = overlays.songActions?.takeIf { overlays.songMenuOrigin == null && overlays.menuFromPlayer },
                anchor = overlays.songMenuAnchor,
                onDismiss = { overlays.songActions = null },
                backdrop = if (chrome.playerLiveCanvas) chrome.livePlayerBackdrop else chrome.playerBackdrop,
            ) { song ->
                CompositionLocalProvider(LocalPlayerDisplayModeAction provides openDisplayModeFromPlayer) {
                    SongMenuBody(
                        heldSong = song,
                        overlays = overlays,
                        nav = nav,
                        feeds = feeds,
                        dismissPlayer = playerDock.onDismiss,
                        playback = playback,
                        downloads = downloads,
                        viewModel = viewModel,
                    )
                }
            }
        }
        }
    }
}

@Composable
internal fun MainNowPlayingScreen(
    song: Song,
    windowWidth: Dp,
    windowHeight: Dp,
    overlays: MainOverlayState,
    chrome: MainChromeState,
    feeds: MainFeedState,
    scroll: MainScrollState,
    dismissPlayer: () -> Unit,
    playback: MainPlaybackActions,
    viewModel: MainViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = playback.controller
    val player = playback.player
    val displayedSong = resolveDisplayedSong(song, playback.versions)
    val playedBy = resolvePlayedBy(feeds.partyState, displayedSong)

    NowPlayingScreen(
        song = displayedSong,
        playedBy = playedBy,
        accountName = feeds.account?.name,
        onDismissPlayer = dismissPlayer,
        windowWidth = windowWidth,
        windowHeight = windowHeight,
        menuOpen = { overlays.songActions != null && overlays.menuFromPlayer && overlays.songMenuOrigin == null },
        onLiveCanvasChanged = { chrome.playerLiveCanvas = it },
        onOpenMixer = {
            overlays.showSongMixer = true
        },
        isPlaying = player.isPlaying,
        isLoading = playback.playPauseBusy,
        position = player.position,
        durationMs = player.durationMs,
        audioVersionSwitching = playback.versions.switchingAudioVersion,
        qualityUpgraded = player.isQualityUpgraded,
        onPlayPause = { playback.togglePlayPause() },
        onNext = { controller?.seekToNextMediaItem() },
        onPrevious = { controller?.seekToPrevious() },
        onBlockedControl = playback.showHostOnlyNotice,
        onSeekFraction = { fraction -> seekByFraction(controller, fraction) },
        onSeek = { target -> seekToTimestamp(controller, target) },
        queue = player.queue,
        queueIndex = player.queueIndex,
        hasPrevious = player.hasPrevious,
        hasNext = player.hasNext,
        repeatMode = player.repeatMode,
        shuffleEnabled = feeds.shuffleEnabled,
        autoplayEnabled = feeds.autoplayEnabled,
        signedIn = feeds.signedIn,
        likeStatus = playback.likeStatusOf(song),
        onToggleLike = { playback.toggleLikeOf(song) },
        onToggleShuffle = { controller?.toggleShuffle() },
        onCycleRepeat = { cycleControllerRepeat(controller) },
        onToggleAutoplay = { controller?.toggleAutoplay() },
        onJumpTo = { index ->
            controller?.let { c ->
                c.seekTo(index, 0L)
                c.play()
            }
        },
        onRemoveFromQueue = { controller?.removeMediaItem(it) },
        onMoveInQueue = { from, to -> controller?.moveMediaItem(from, to) },
        onQueueDragActiveChange = { active -> controller?.setQueueDragActive(active) },
        onOpenMenu = {
            overlays.openSongMenuFromPlayer(
                song = song,
                captureSnapshot = !AppSettings.materialUiMode.value &&
                    !AppSettings.reduceDynamicBlur.value &&
                    !chrome.playerLiveCanvas,
                playerBackdrop = chrome.playerBackdrop,
            )
        },
        onOpenAlbum = { id ->
            dismissPlayer()
            viewModel.openDetail(
                id,
                song.albumName ?: song.title,
                song.artist,
                song.thumbnailUrl,
                BrowseType.ALBUM,
            )
        },
        onOpenArtist = { id, name ->
            openArtistFromPlayer(id, name, context, scope, dismissPlayer, viewModel)
        },
        onOpenPlaybackSource = {
            openPlaybackSourceFromPlayer(
                displayedSong = displayedSong,
                queueLabel = scroll.queueLabel,
                context = context,
                overlays = overlays,
                dismissPlayer = dismissPlayer,
                viewModel = viewModel,
            )
        },
        lyrics = feeds.lyrics,
        lyricsSource = feeds.lyricsSource,
        lyricsProviderStates = feeds.lyricsProviderStates,
        onSelectLyricsProvider = viewModel::selectLyricsProvider,
        lyricsUnavailable = feeds.lyricsChecked && feeds.lyrics.isNullOrEmpty(),
        lyricsOffsetOpen = overlays.showLyricsOffset,
        onDismissLyricsOffset = { overlays.showLyricsOffset = false },
        onListenTogether = {
            dismissPlayer()
            viewModel.navigator.pushAll(AppRoute.Settings, AppRoute.ListenTogether)
        },
        onClearQueue = {
            controller?.let { c -> QueueCoordinator.clearUserQueue(c) }
        },
    )
}

private fun resolveDisplayedSong(song: Song, versions: VersionSwitchState): Song {
    val effectiveSong = versions.optimisticVersionSong?.takeIf {
        it.videoId == versions.convertedAudioId ||
            it.videoId == versions.convertedVideoId ||
            it.videoId == versions.keepVideoId ||
            it.videoId == YtMusicRepository.cachedAudioVersion(song.videoId)?.videoId ||
            it.videoId == YtMusicRepository.cachedVideoVersion(song.videoId)?.videoId
    } ?: song
    return versions.activeRadioSeed
        ?.takeIf { (videoId, _) -> effectiveSong.radioName == null && videoId == effectiveSong.videoId }
        ?.let { (videoId, name) ->
            effectiveSong.copy(
                radioName = name,
                playbackSource = name,
                playbackSourceType = PlaybackSourceType.SHARED_LINK,
                playbackSourceId = videoId,
            )
        }
        ?: effectiveSong
}

private fun resolvePlayedBy(
    partyState: ListenTogether.State,
    displayedSong: Song,
): String? = partyState
    .takeIf { it.inParty && it.playback.track?.videoId == displayedSong.videoId }
    ?.playback
    ?.let { playback ->
        playback.startedByName?.takeIf(String::isNotBlank)
            ?: partyState.members.firstOrNull { it.memberId == playback.startedBy }
                ?.displayName?.takeIf(String::isNotBlank)
    }

private fun seekByFraction(controller: MediaController?, fraction: Float) {
    controller?.let { player ->
        val duration = player.duration
        if (duration > 0) {
            player.seekTo(
                (fraction * duration).toLong()
                    .coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L)),
            )
        }
    }
}

private fun seekToTimestamp(controller: MediaController?, target: Long) {
    controller?.let { player ->
        val duration = player.duration
        player.seekTo(
            if (duration > 0) {
                target.coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L))
            } else {
                target.coerceAtLeast(0L)
            },
        )
    }
}

private fun cycleControllerRepeat(controller: MediaController?) {
    controller?.let {
        val next = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        AppSettings.setRepeatMode(next)
        it.repeatMode = next
    }
}

private fun openArtistFromPlayer(
    id: String?,
    name: String,
    context: Context,
    scope: CoroutineScope,
    dismissPlayer: () -> Unit,
    viewModel: MainViewModel,
) {
    dismissPlayer()
    val channelId = id?.removePrefix("MPLA")?.takeIf {
        it.startsWith("UC") || it.startsWith(LocalGroups.PREFIX)
    }
    if (channelId != null) {
        val displayName = name.primaryArtist().ifBlank { name.trim() }
        viewModel.openDetail(
            channelId,
            displayName,
            context.getString(R.string.artist),
            null,
            BrowseType.ARTIST,
        )
    } else {
        scope.launch {
            val primary = name.primaryArtist().ifBlank { name.trim() }
            if (primary.isBlank()) return@launch
            val found = YtMusicRepository.findArtistPageId(primary).getOrNull()
                ?: YtMusicRepository.search(primary, SearchFilter.ARTISTS).getOrNull()
                    ?.filterIsInstance<SearchResult.Browse>()
                    ?.firstOrNull { it.item.type == BrowseType.ARTIST }
                    ?.item?.browseId
            if (found != null) {
                viewModel.openDetail(
                    found,
                    primary,
                    context.getString(R.string.artist),
                    null,
                    BrowseType.ARTIST,
                )
            } else {
                Toast.makeText(
                    context,
                    context.getString(R.string.couldnt_find, name),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}

private fun openPlaybackSourceFromPlayer(
    displayedSong: Song,
    queueLabel: String,
    context: Context,
    overlays: MainOverlayState,
    dismissPlayer: () -> Unit,
    viewModel: MainViewModel,
) {
    val sourceType = displayedSong.playbackSourceType ?: PlaybackSourceType.QUEUE
    val sourceTitle = displayedSong.playbackSource
        ?: displayedSong.albumName
        ?: queueLabel
    val sourceId = displayedSong.playbackSourceId

    dismissPlayer()
    viewModel.navigator.clear()

    when (sourceType) {
        PlaybackSourceType.BROWSE -> {
            val id = sourceId ?: return
            viewModel.closeMoodGenre()
            viewModel.openDetail(id, sourceTitle)
        }
        PlaybackSourceType.HOME -> {
            viewModel.closeMoodGenre()
            overlays.selectedTab = TAB_HOME
        }
        PlaybackSourceType.SEARCH -> {
            viewModel.closeMoodGenre()
            overlays.selectedTab = TAB_SEARCH
        }
        PlaybackSourceType.HISTORY -> {
            viewModel.navigator.push(AppRoute.History)
            viewModel.loadHistory()
        }
        PlaybackSourceType.REPLAY -> {
            overlays.replayLandingPage = ReplayStoryPage.INTRO
            viewModel.navigator.push(AppRoute.Replay)
        }
        PlaybackSourceType.EXPLORE -> overlays.selectedTab = TAB_EXPLORE
        PlaybackSourceType.SHARED_LINK -> {
            val id = sourceId ?: return
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://music.youtube.com/watch?v=$id"),
                ),
            )
        }
        PlaybackSourceType.QUEUE -> Unit
    }
}
