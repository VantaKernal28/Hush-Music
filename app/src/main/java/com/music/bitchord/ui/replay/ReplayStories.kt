package com.music.bitchord.ui.replay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.stats.ReplaySummary
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.MeshPalette
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.theme.AccentRed
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class StoryTapBurst(
    val origin: Offset,
    val startNanos: Long,
    val tint: Color,
)

/**
 * Hush Wrap interactive full-screen story sequence with choreographed
 * entrances, beat-reactive motion, kinetic data counters, and 3D depth page transitions.
 */
@Composable
fun ReplayStories(
    summary: ReplaySummary,
    start: ReplayStoryPage,
    onClose: () -> Unit,
    onShare: (ReplayStoryPage) -> Unit,
    paused: Boolean = false,
) {
    val pages = remember(summary) {
        ReplayStoryPage.ordered.filter { page ->
            when (page) {
                ReplayStoryPage.ALBUMS -> summary.albums.isNotEmpty()
                ReplayStoryPage.GENRES -> summary.genres.isNotEmpty()
                else -> true
            }
        }
    }
    val initialIdx = pages.indexOf(start).coerceAtLeast(0)
    val pagerState = rememberPagerState(
        initialPage = initialIdx,
        pageCount = { pages.size },
    )
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    var held by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val current by remember { derivedStateOf { pagerState.settledPage } }
    var targetPage by remember { mutableIntStateOf(initialIdx) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }

    fun goTo(target: Int, animate: Boolean) {
        val next = target.coerceIn(0, pages.lastIndex)
        targetPage = next
        scrollJob?.cancel()
        scrollJob = scope.launch {
            progress.snapTo(0f)
            if (animate && !reduceAnimation) {
                pagerState.animateScrollToPage(
                    next,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
                )
            } else {
                pagerState.scrollToPage(next)
            }
        }
    }

    fun step(forward: Boolean) {
        val anchor = if (scrollJob?.isActive == true) targetPage else pagerState.settledPage
        if (forward && anchor == pages.lastIndex) {
            scope.launch { onClose() }
            return
        }
        haptics.play(Haptic.Tap)
        goTo(anchor + if (forward) 1 else -1, animate = true)
    }

    LaunchedEffect(current) {
        targetPage = current
        progress.snapTo(0f)
    }
    LaunchedEffect(current, held, paused) {
        if (held || paused) return@LaunchedEffect
        if (current == pages.lastIndex) {
            progress.animateTo(1f, tween(PAGE_MILLIS.toInt(), easing = LinearEasing))
            scope.launch { onClose() }
            return@LaunchedEffect
        }
        val remaining = ((1f - progress.value) * PAGE_MILLIS).toInt().coerceAtLeast(0)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        goTo(current + 1, animate = true)
    }

    val page = pages.getOrElse(current) { ReplayStoryPage.INTRO }
    val artwork = summary.storyArtwork(page)
    val palette = rememberArtworkColors(artwork).rotated(storyHue(page))

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        StoryFrame {
            Stage(
                pages = pages,
                pagerState = pagerState,
                summary = summary,
                current = current,
                progress = progress,
                held = held || paused,
                reduceAnimation = reduceAnimation,
                onHold = { held = it },
                onStep = ::step,
                onClose = onClose,
                onShare = onShare,
                palette = palette,
                page = page,
            )
        }
    }
}

@Composable
private fun StoryFrame(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val fitsByWidth = maxWidth / maxHeight < STORY_ASPECT
        Box(
            Modifier
                .then(if (fitsByWidth) Modifier.fillMaxWidth() else Modifier.fillMaxHeight())
                .aspectRatio(STORY_ASPECT),
        ) {
            content()
        }
    }
}

@Composable
private fun Stage(
    pages: List<ReplayStoryPage>,
    pagerState: PagerState,
    summary: ReplaySummary,
    current: Int,
    progress: Animatable<Float, *>,
    held: Boolean,
    reduceAnimation: Boolean,
    onHold: (Boolean) -> Unit,
    onStep: (Boolean) -> Unit,
    onClose: () -> Unit,
    onShare: (ReplayStoryPage) -> Unit,
    palette: MeshPalette,
    page: ReplayStoryPage,
) {
    val bursts = remember { mutableStateListOf<StoryTapBurst>() }
    var frameClockNanos by remember { mutableStateOf(System.nanoTime()) }
    var boxSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val accentTint = palette.colors.firstOrNull() ?: AccentRed
    val haptics = rememberHaptics()

    LaunchedEffect(bursts.size, reduceAnimation) {
        if (bursts.isEmpty() || reduceAnimation) return@LaunchedEffect
        while (bursts.isNotEmpty()) {
            withFrameNanos { now ->
                frameClockNanos = now
                bursts.removeAll { (now - it.startNanos) > 950_000_000L }
            }
        }
    }

    val motionActive = !reduceAnimation && !held
    val ambientTransition = rememberInfiniteTransition(label = "wrapAmbient")
    val ambientPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wrapPhase",
    )
    val effectivePhase = if (motionActive) ambientPhase else 0f

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xFF141418))
            .pointerInput(Unit) {
                boxSize = size
                detectTapGestures(
                    onPress = { offset ->
                        bursts.add(StoryTapBurst(offset, System.nanoTime(), accentTint))
                        onHold(true)
                        tryAwaitRelease()
                        onHold(false)
                    },
                    onLongPress = {
                        haptics.play(Haptic.Tap)
                    },
                    onTap = { offset ->
                        bursts.add(StoryTapBurst(offset, System.nanoTime(), Color.White))
                        onStep(offset.x >= size.width * BACK_ZONE)
                    },
                )
            },
    ) {
        MeshGradientBackground(
            palette = palette,
            trackKey = page.name,
            animated = motionActive,
        )

        // Subtle kinetic aurora glow ring + vertical ink scrim.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * (0.5f + 0.16f * cos(effectivePhase))
            val cy = size.height * (0.38f + 0.10f * sin(effectivePhase * 1.3f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentTint.copy(alpha = 0.28f),
                        accentTint.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = size.width * 0.78f,
                ),
                radius = size.width * 0.78f,
                center = Offset(cx, cy),
            )
            // Interactive tap rings & floating beat sparks
            bursts.forEach { burst ->
                val t = ((frameClockNanos - burst.startNanos) / 900_000_000f).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t).coerceIn(0f, 1f)
                drawCircle(
                    color = burst.tint.copy(alpha = alpha * 0.45f),
                    radius = 18.dp.toPx() + eased * 105.dp.toPx(),
                    center = burst.origin,
                    style = Stroke(width = (3f - t * 2.2f).coerceAtLeast(0.8f).dp.toPx()),
                )
                repeat(6) { k ->
                    val ang = k * (PI.toFloat() / 3f) + t * 1.1f
                    val dist = eased * 78.dp.toPx()
                    val dotPos = Offset(
                        burst.origin.x + cos(ang) * dist,
                        burst.origin.y + sin(ang) * dist,
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.75f),
                        radius = (4.5f * (1f - t)).coerceAtLeast(1f).dp.toPx(),
                        center = dotPos,
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.44f),
                        0.36f to Color.Black.copy(alpha = 0.08f),
                        1.0f to Color.Black.copy(alpha = 0.38f),
                    ),
                ),
        )

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { index ->
            val pageOffset = (pagerState.currentPage - index) + pagerState.currentPageOffsetFraction
            val absOffset = abs(pageOffset).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!reduceAnimation && absOffset > 0.001f) {
                            val scale = 1f - absOffset * 0.08f
                            scaleX = scale
                            scaleY = scale
                            rotationY = pageOffset * -15f
                            cameraDistance = 14f * density
                            alpha = (1f - absOffset * 0.42f).coerceIn(0.42f, 1f)
                        }
                    },
            ) {
                StoryPage(
                    page = pages[index],
                    summary = summary,
                    isActive = index == current,
                    ambientPhase = effectivePhase,
                    accentTint = accentTint,
                    reduceAnimation = reduceAnimation,
                    onReactBurst = {
                        haptics.play(Haptic.Tap)
                        val center = Offset(
                            boxSize.width * 0.5f,
                            boxSize.height * 0.56f,
                        )
                        bursts.add(StoryTapBurst(center, System.nanoTime(), accentTint))
                    },
                    onShare = onShare,
                )
            }
        }

        StoryChrome(
            label = summary.localizedLabel(LocalContext.current),
            count = pages.size,
            current = current,
            progress = progress.value,
            held = held,
            ambientPhase = effectivePhase,
            accentTint = accentTint,
            onClose = onClose,
        )
    }
}

@Composable
private fun StoryChrome(
    label: String,
    count: Int,
    current: Int,
    progress: Float,
    held: Boolean,
    ambientPhase: Float,
    accentTint: Color,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = held,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(180)),
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = "PAUSED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close_replay),
                tint = Color.White,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .padding(4.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(count) { index ->
                Segment(
                    fraction = when {
                        index < current -> 1f
                        index > current -> 0f
                        else -> progress
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (label.length == 4 && label.all { it.isDigit() }) {
                    "Hush Wrap '${label.takeLast(2)}"
                } else {
                    "Hush Wrap · $label"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W800,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            // Live miniature equalizer bars beside Hush logo
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(14.dp).padding(end = 8.dp),
            ) {
                for (bar in 0..3) {
                    val hFrac = (0.35f + 0.65f * abs(sin(ambientPhase * 2.2f + bar * 0.9f))).coerceIn(0.25f, 1f)
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight(hFrac)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.lerp(Color.White, accentTint, 0.35f)),
                    )
                }
            }
            Image(
                painter = painterResource(R.drawable.ic_hush_transparent_logo),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = "Hush",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.W700,
                color = Color.White.copy(alpha = 0.92f),
            )
        }
    }
}

@Composable
private fun Segment(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(3.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.28f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(3.dp)
                .background(Color.White),
        )
    }
}

// ── One card ────────────────────────────────────────────────────────────────

@Composable
private fun StoryPage(
    page: ReplayStoryPage,
    summary: ReplaySummary,
    isActive: Boolean,
    ambientPhase: Float,
    accentTint: Color,
    reduceAnimation: Boolean,
    onReactBurst: () -> Unit,
    onShare: (ReplayStoryPage) -> Unit,
) {
    val reveal = remember(page) { Animatable(if (reduceAnimation) 1f else 0f) }
    LaunchedEffect(isActive, reduceAnimation) {
        if (reduceAnimation) {
            reveal.snapTo(1f)
        } else if (isActive) {
            reveal.snapTo(0f)
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            )
        }
    }

    val progress = reveal.value
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = CHROME_HEIGHT, bottom = 18.dp),
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                val headline = summary.storyHeadline(LocalContext.current, page)
                when (page) {
                    ReplayStoryPage.INTRO -> Intro(summary, headline, progress, ambientPhase, accentTint)
                    ReplayStoryPage.MINUTES -> Minutes(summary, headline, progress, ambientPhase, accentTint)
                    ReplayStoryPage.SONGS ->
                        Leaderboard(headline, summary.songRows(STORY_ROWS), circular = false, progress = progress, accentTint = accentTint)
                    ReplayStoryPage.ARTISTS ->
                        Leaderboard(headline, summary.artistRows(STORY_ROWS), circular = true, progress = progress, accentTint = accentTint)
                    ReplayStoryPage.ALBUMS ->
                        Leaderboard(headline, summary.albumRows(STORY_ROWS), circular = false, progress = progress, accentTint = accentTint)
                    ReplayStoryPage.GENRES -> Genres(summary, headline, progress, accentTint)
                    ReplayStoryPage.HABITS -> Habits(summary, headline, progress, accentTint)
                    ReplayStoryPage.SUMMARY -> Recap(summary, headline, progress, accentTint)
                }
            }
        }

        // Interactive Vibe Pulse + Share row
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onReactBurst)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Pulse effect",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (page == ReplayStoryPage.SUMMARY) "Replay Finale" else "Pulse",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
            }

            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .clickable { onShare(page) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = stringResource(R.string.share_my_replay),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun Headline(parts: List<HeadlineRun>, progress: Float) {
    val headFrac = (progress / 0.45f).coerceIn(0f, 1f)
    Text(
        text = buildAnnotatedString {
            parts.forEach { run ->
                withStyle(
                    SpanStyle(
                        fontWeight = if (run.bold) FontWeight.W800 else FontWeight.W600,
                        color = if (run.bold) Color.White else Color.White.copy(alpha = 0.65f),
                    ),
                ) { append(run.text) }
            }
        },
        style = MaterialTheme.typography.displayLarge,
        fontSize = 30.sp,
        lineHeight = 37.sp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = (1f - headFrac) * 22.dp.toPx()
                alpha = headFrac
                val s = 0.95f + 0.05f * headFrac
                scaleX = s
                scaleY = s
            },
    )
}

// ── The cards ───────────────────────────────────────────────────────────────

@Composable
private fun ColumnScope.Intro(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    progress: Float,
    ambientPhase: Float,
    accentTint: Color,
) {
    Headline(headline, progress)
    Spacer(Modifier.weight(1f))
    ArtworkCollage(summary, progress, ambientPhase, accentTint)
    Spacer(Modifier.weight(1f))
    Text(
        text = stringResource(R.string.replay_private_counting),
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.55f * ((progress - 0.35f) / 0.65f).coerceIn(0f, 1f)),
    )
}

@Composable
private fun ColumnScope.Minutes(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    progress: Float,
    ambientPhase: Float,
    accentTint: Color,
) {
    val context = LocalContext.current
    val countFrac = ((progress - 0.08f) / 0.72f).coerceIn(0f, 1f)
    val animatedMinutes = (summary.minutes * countFrac).roundToInt()

    Headline(headline, progress)
    Spacer(Modifier.height(10.dp))
    // Kinetic counter ribbon + mini beat spectrum
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = ((progress - 0.1f) / 0.4f).coerceIn(0f, 1f)
            },
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "${grouped(animatedMinutes.toLong())} min",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.W800,
            color = Color.White,
        )
        Canvas(
            modifier = Modifier
                .width(110.dp)
                .height(26.dp),
        ) {
            val bars = 14
            val gap = 3.dp.toPx()
            val bw = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            for (i in 0 until bars) {
                val wave = abs(sin(ambientPhase * 2.4f + i * 0.52f))
                val h = (size.height * (0.24f + 0.76f * wave) * countFrac).coerceAtLeast(3f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.35f + 0.55f * wave),
                    topLeft = Offset(i * (bw + gap), size.height - h),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(bw / 2f, bw / 2f),
                )
            }
        }
    }
    Spacer(Modifier.weight(1f))
    ArtworkCollage(summary, progress, ambientPhase, accentTint)
    Spacer(Modifier.weight(1f))
    Text(
        text = buildString {
            if (summary.hours >= 1) {
                append(context.getString(R.string.replay_hours_across, grouped(summary.hours)))
                append(", ")
            } else {
                append(context.getString(R.string.replay_across))
                append(" ")
            }
            append(
                context.resources.getQuantityString(
                    R.plurals.replay_play_count,
                    summary.totalPlays,
                    grouped(summary.totalPlays.toLong()),
                ),
            )
            if (summary.peakHour != null) {
                append(", mostly around ")
                append(formatHour(context, summary.peakHour!!))
                append(".")
            } else {
                append(".")
            }
        },
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.68f * ((progress - 0.3f) / 0.7f).coerceIn(0f, 1f)),
    )
}

@Composable
private fun ColumnScope.Leaderboard(
    headline: List<HeadlineRun>,
    rows: List<ReplayRow>,
    circular: Boolean,
    progress: Float,
    accentTint: Color,
) {
    val context = LocalContext.current
    val lead = rows.firstOrNull() ?: return
    val shape = if (circular) CircleShape else RoundedCornerShape(12.dp)
    val heroFrac = ((progress - 0.08f) / 0.45f).coerceIn(0f, 1f)
    val maxMs = lead.ms.coerceAtLeast(1L).toFloat()

    Headline(headline, progress)
    Spacer(Modifier.height(18.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.graphicsLayer {
            val s = 0.88f + 0.12f * heroFrac
            scaleX = s
            scaleY = s
            alpha = heroFrac
        },
    ) {
        Cover(lead.artworkUrl, lead.title, 116.dp, shape, HEADER_ART_PX, elevated = true)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = lead.title,
                style = MaterialTheme.typography.headlineMedium,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.W800,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            lead.subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${formatListening(context, lead.ms)} · " + context.resources.getQuantityString(
                    R.plurals.replay_play_count,
                    lead.plays,
                    grouped(lead.plays.toLong()),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.60f),
            )
        }
    }
    Spacer(Modifier.weight(1f))
    rows.drop(1).forEachIndexed { idx, row ->
        val rowDelay = 0.25f + idx * 0.11f
        val rowFrac = ((progress - rowDelay) / 0.35f).coerceIn(0f, 1f)
        val shareRatio = (row.ms / maxMs).coerceIn(0.16f, 1f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .graphicsLayer {
                    translationY = (1f - rowFrac) * 18.dp.toPx()
                    alpha = rowFrac
                },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(row.rank, AccentRed)
                Cover(row.artworkUrl, row.title, 36.dp, shape, ROW_ART_PX)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.W600,
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatListening(context, row.ms),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.56f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((shareRatio * rowFrac).coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.White.copy(alpha = 0.85f), accentTint.copy(alpha = 0.9f)),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.Genres(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    progress: Float,
    accentTint: Color,
) {
    val context = LocalContext.current
    val rows = summary.genreRows(STORY_ROWS)
    val lead = rows.firstOrNull() ?: return
    val heroFrac = ((progress - 0.1f) / 0.42f).coerceIn(0f, 1f)
    val maxMs = lead.ms.coerceAtLeast(1L).toFloat()

    Headline(headline, progress)
    Spacer(Modifier.weight(1f))
    Text(
        text = lead.title,
        style = MaterialTheme.typography.displayLarge,
        fontSize = 58.sp,
        lineHeight = 60.sp,
        fontWeight = FontWeight.W800,
        color = Color.White,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.graphicsLayer {
            val s = 0.86f + 0.14f * heroFrac
            scaleX = s
            scaleY = s
            alpha = heroFrac
        },
    )
    Text(
        text = formatListening(context, lead.ms),
        style = MaterialTheme.typography.titleMedium,
        color = Color.White.copy(alpha = 0.65f * heroFrac),
    )
    Spacer(Modifier.height(22.dp))
    rows.drop(1).forEachIndexed { idx, row ->
        val rowFrac = ((progress - (0.30f + idx * 0.10f)) / 0.35f).coerceIn(0f, 1f)
        val shareRatio = (row.ms / maxMs).coerceIn(0.18f, 1f)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .graphicsLayer {
                    translationX = (1f - rowFrac) * -16.dp.toPx()
                    alpha = rowFrac
                },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RankBadge(row.rank, AccentRed)
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.W600,
                    color = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatListening(context, row.ms),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.52f),
                )
            }
            Spacer(Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((shareRatio * rowFrac).coerceIn(0f, 1f))
                        .height(2.dp)
                        .background(accentTint.copy(alpha = 0.88f)),
                )
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun ColumnScope.Habits(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    progress: Float,
    accentTint: Color,
) {
    val context = LocalContext.current
    Headline(headline, progress)
    Spacer(Modifier.weight(1f))
    if (summary.distinctAlbums > 0) {
        val f1 = ((progress - 0.15f) / 0.45f).coerceIn(0f, 1f)
        val animatedAlbums = (summary.distinctAlbums * f1).roundToInt()
        BigStat(
            value = grouped(animatedAlbums.toLong()),
            label = stringResource(R.string.different_albums),
            fraction = f1,
            accentTint = accentTint,
        )
    }
    summary.busiestDay?.let {
        val f2 = ((progress - 0.30f) / 0.45f).coerceIn(0f, 1f)
        BigStat(
            value = formatDay(context, it),
            label = stringResource(R.string.your_biggest_day, formatListening(context, summary.busiestDayMs)),
            fraction = f2,
            accentTint = accentTint,
        )
    }
    summary.peakHour?.let {
        val f3 = ((progress - 0.45f) / 0.45f).coerceIn(0f, 1f)
        BigStat(
            value = formatHour(context, it),
            label = stringResource(R.string.when_you_listen_the_most),
            fraction = f3,
            accentTint = accentTint,
        )
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun BigStat(value: String, label: String, fraction: Float, accentTint: Color) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
            .graphicsLayer {
                translationY = (1f - fraction) * 16.dp.toPx()
                alpha = fraction
            }
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .border(0.75.dp, accentTint.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.W800,
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.65f),
        )
    }
}

@Composable
private fun ColumnScope.Recap(
    summary: ReplaySummary,
    headline: List<HeadlineRun>,
    progress: Float,
    accentTint: Color,
) {
    Headline(headline, progress)
    Spacer(Modifier.height(18.dp))
    val lines = buildList {
        add(stringResource(R.string.minutes) to formatMinutes(summary.totalMs))
        summary.songs.firstOrNull()?.let { add(stringResource(R.string.top_song) to it.song.title) }
        summary.artists.firstOrNull()?.let { add(stringResource(R.string.top_artist) to it.title) }
        summary.albums.firstOrNull()?.let { add(stringResource(R.string.top_album) to it.title) }
        summary.genres.firstOrNull()?.let { add(stringResource(R.string.top_genre) to it.title) }
    }
    lines.forEachIndexed { idx, (label, value) ->
        val f = ((progress - (0.12f + idx * 0.11f)) / 0.38f).coerceIn(0f, 1f)
        RecapLine(label, value, f, accentTint)
    }
    Spacer(Modifier.weight(1f))
    Text(
        text = stringResource(R.string.tap_share_for_picture),
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.62f * ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)),
    )
}

@Composable
private fun RecapLine(label: String, value: String, fraction: Float, accentTint: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp)
            .graphicsLayer {
                translationY = (1f - fraction) * 14.dp.toPx()
                alpha = fraction
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .clip(CircleShape)
                .background(accentTint.copy(alpha = 0.9f)),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.58f),
            modifier = Modifier.width(88.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.W700,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

// ── Pieces ──────────────────────────────────────────────────────────────────

@Composable
private fun Cover(
    url: String?,
    fallbackText: String,
    size: Dp,
    shape: Shape,
    px: Int,
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
) {
    val base = modifier
        .size(size)
        .let {
            if (elevated) {
                it.border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            } else {
                it
            }
        }
        .clip(shape)
    when {
        url != null -> AsyncImage(
            model = url.artworkAt(px),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )
        fallbackText.isNotBlank() -> Box(base) { InitialTile(fallbackText, size, shape) }
        else -> Box(base.background(Color.White.copy(alpha = 0.10f)))
    }
}

@Composable
private fun ArtworkCollage(
    summary: ReplaySummary,
    progress: Float,
    ambientPhase: Float,
    accentTint: Color,
    modifier: Modifier = Modifier,
) {
    val covers = remember(summary) {
        summary.songs.mapNotNull { it.song.thumbnailUrl }.distinct().take(3)
    }
    val faces = remember(summary) {
        summary.artists.mapNotNull { it.artworkUrl }.distinct()
            .filterNot { it in covers }
            .take(3)
    }
    if (covers.isEmpty() && faces.isEmpty()) return

    BoxWithConstraints(modifier.fillMaxWidth().height(300.dp)) {
        val w = maxWidth
        val h = maxHeight
        val squares = listOf(
            Triple(0.26f to 0.34f, 168.dp, -3f),
            Triple(0.05f to 0.10f, 88.dp, -9f),
            Triple(0.62f to 0.04f, 72.dp, 7f),
        )
        val circles = listOf(
            Triple(0.02f to 0.62f, 62.dp, 0f),
            Triple(0.70f to 0.34f, 76.dp, 0f),
            Triple(0.44f to 0.78f, 66.dp, 0f),
        )
        covers.forEachIndexed { index, url ->
            val (position, size, baseAngle) = squares[index]
            val itemFrac = ((progress - index * 0.10f) / 0.45f).coerceIn(0f, 1f)
            val bobY = sin(ambientPhase + index * 1.4f) * 5f
            val wobbleRot = baseAngle + cos(ambientPhase * 0.8f + index) * 2.2f
            Cover(
                url = url,
                fallbackText = "",
                size = size,
                shape = RoundedCornerShape(10.dp),
                px = CARD_ART_PX,
                modifier = Modifier
                    .offset(x = w * position.first, y = h * position.second)
                    .graphicsLayer {
                        val s = 0.78f + 0.22f * itemFrac
                        scaleX = s
                        scaleY = s
                        alpha = itemFrac
                        translationY = bobY.dp.toPx()
                        rotationZ = wobbleRot
                    },
                elevated = true,
            )
        }
        faces.forEachIndexed { index, url ->
            val (position, size, _) = circles[index]
            val itemFrac = ((progress - (0.18f + index * 0.09f)) / 0.42f).coerceIn(0f, 1f)
            val bobY = cos(ambientPhase + index * 1.7f) * 4.5f
            Cover(
                url = url,
                fallbackText = "",
                size = size,
                shape = CircleShape,
                px = CARD_ART_PX,
                modifier = Modifier
                    .offset(x = w * position.first, y = h * position.second)
                    .graphicsLayer {
                        val s = 0.78f + 0.22f * itemFrac
                        scaleX = s
                        scaleY = s
                        alpha = itemFrac
                        translationY = bobY.dp.toPx()
                    }
                    .border(1.5.dp, accentTint.copy(alpha = 0.45f), CircleShape),
                elevated = true,
            )
        }
    }
}

private fun MeshPalette.rotated(degrees: Float): MeshPalette {
    if (degrees == 0f) return this
    return MeshPalette(
        colors.map { color ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(color.toArgb(), hsl)
            hsl[0] = (hsl[0] + degrees) % 360f
            Color(ColorUtils.HSLToColor(hsl))
        },
    )
}

private val CHROME_HEIGHT = 96.dp
private const val STORY_ROWS = 5
private const val STORY_ASPECT = 9f / 16f
private const val PAGE_MILLIS = 14_000f
private const val BACK_ZONE = 0.32f
