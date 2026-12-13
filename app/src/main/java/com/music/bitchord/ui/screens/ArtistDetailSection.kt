package com.music.bitchord.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.transformations
import com.music.bitchord.R
import com.music.bitchord.data.DebugLog as Log
import com.music.bitchord.data.canvas.AppleArtistArt
import com.music.bitchord.data.canvas.ArtistSignature
import com.music.bitchord.data.canvas.CanvasArtwork
import com.music.bitchord.data.canvas.SignatureInkTransformation
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.DetailPage
import com.music.bitchord.data.model.HEADER_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.SubscriptionState
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.DownloadedBadge
import com.music.bitchord.ui.components.ExplicitSongTitle
import com.music.bitchord.ui.components.FadingText
import com.music.bitchord.ui.components.LIBRARY_GRID_SPACING
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.ROW_DIVIDER_INSET
import com.music.bitchord.ui.components.RowMoreButton
import com.music.bitchord.ui.components.SHELF_CARD_WIDTH
import com.music.bitchord.ui.components.SearchPlayingBars
import com.music.bitchord.ui.components.SongRow
import com.music.bitchord.ui.components.continuous
import com.music.bitchord.ui.components.expressive.expressiveClickable
import com.music.bitchord.ui.components.libraryGrid
import com.music.bitchord.ui.components.lightweightLiquidGlass
import com.music.bitchord.ui.components.liquidGlassRim
import com.music.bitchord.ui.components.longPressMenuClickable
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.components.topBarContentPadding
import com.music.bitchord.ui.components.trackArtSize
import com.music.bitchord.ui.graphics.FADE_CURVE_STOPS
import com.music.bitchord.ui.graphics.smootherStep
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.player.CanvasArtworkPlayer
import com.music.bitchord.ui.theme.ArtworkPalette
import com.music.bitchord.ui.theme.HushModeTag
import com.music.bitchord.ui.theme.RetroLiveOrange
import com.music.bitchord.ui.theme.contrastInkFor
import com.music.bitchord.ui.theme.currentUiStyleMode
import com.music.bitchord.ui.theme.hushAdaptivePanel
import com.music.bitchord.ui.theme.hushGlassSurface
import com.music.bitchord.ui.theme.rememberHushModeChrome
import com.music.bitchord.ui.theme.rememberHushModeTokens
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val HEADER_DROP = 44.dp
private val ARTIST_HEADER_LIFT = 64.dp
private val ARTIST_PLAY_BUTTON = 70.dp
private const val ARTIST_PLAY_ICON_SCALE = 0.56f
private val ARTIST_SIDE_BUTTON = 52.dp
private val ARTIST_ACTION_GAP = 24.dp
private const val ARTIST_LOGO_WIDTH = 0.82f
private val ABOUT_LOGO_HEIGHT = 56.dp
private const val SIGNATURE_SCALE = 0.7f
private const val ARTIST_LOGO_MAX_HEIGHT = 0.30f
private const val LOGO_RETRIES = 2
private const val LOGO_RETRY_DELAY_MS = 800L
private const val SVG_DECODE_WIDTH = 1600

private val TOP_RELEASE_CORNER = 24.dp
private val TOP_RELEASE_INSET = 12.dp
private const val TOP_RELEASE_SECONDARY_ALPHA = 0.55f
private val TOP_RELEASE_TITLE_LINE_HEIGHT = 22.sp
private const val DISABLED_ACTION_ALPHA = 0.38f
private const val TOP_RELEASE_EDGE_ALPHA = 0.14f
private const val TOP_RELEASE_COVER_EDGE_ALPHA = 0.215f

private val RELEASE_YEAR = Regex("""\b(19|20)\d{2}\b""")

@Immutable
internal data class ArtistVeilColors(
    val fill: Color,
    val border: Color,
    val ink: Color,
)

internal fun artistVeilColors(palette: ArtworkPalette?): ArtistVeilColors {
    val lightInk = palette?.onBackground?.luminance()?.let { it > 0.5f } ?: true
    return if (lightInk) {
        ArtistVeilColors(
            fill = Color.White.copy(alpha = 0.09f),
            border = Color.White.copy(alpha = TOP_RELEASE_EDGE_ALPHA),
            ink = palette?.onBackground ?: Color.White,
        )
    } else {
        ArtistVeilColors(
            fill = Color.Black.copy(alpha = 0.06f),
            border = Color.Black.copy(alpha = 0.12f),
            ink = palette?.onBackground ?: Color(0xFF141418),
        )
    }
}

/**
 * Resolves the artist's featured latest release from shelf items (`MPRE…`, `OLAK…`, or `VLOLAK…`),
 * preferring explicit `MPRE` releases and latest four-digit year.
 */
internal fun List<HomeShelf>.topRelease(): ShelfItem? {
    val candidates = asSequence()
        .flatMap { it.items.asSequence() }
        .filter { item ->
            val id = item.browseId ?: return@filter false
            id.startsWith("MPRE") || id.startsWith("OLAK") || id.startsWith("VLOLAK")
        }
        .withIndex()
        .toList()
    if (candidates.isEmpty()) return null
    val albumCandidates = candidates.filter { it.value.browseId?.startsWith("MPRE") == true }
    val pool = albumCandidates.ifEmpty { candidates }
    return pool.maxWithOrNull(
        compareBy<IndexedValue<ShelfItem>> { it.value.releaseYear() ?: 0 }
            .thenByDescending { it.index },
    )?.value
}

internal fun List<HomeShelf>.filterByQuery(query: String): List<HomeShelf> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return mapNotNull { shelf ->
        val matching = shelf.items.filter {
            it.title.contains(needle, ignoreCase = true) ||
                it.subtitle.contains(needle, ignoreCase = true)
        }
        if (matching.isEmpty()) null else shelf.copy(items = matching)
    }
}

private fun ShelfItem.releaseYear(): Int? =
    RELEASE_YEAR.find(subtitle)?.value?.toIntOrNull()

@androidx.annotation.StringRes
private fun ShelfItem.recentLabel(): Int {
    val kind = subtitle.lowercase()
    return when {
        kind.contains("single") -> R.string.recent_single
        Regex("""\bep\b""").containsMatchIn(kind) -> R.string.recent_ep
        else -> R.string.recent_album
    }
}

/** Clamps artist logo / signature aspect ratios safely, guarding against NaN, Infinity, or <= 0. */
internal fun safeLogoAspect(rawAspect: Float?): Float =
    rawAspect?.takeIf { it.isFinite() && it > 0f }?.coerceIn(0.4f, 6f) ?: 1f

/**
 * Artist name or editorial title/signature logo over the dissolving hero backdrop.
 */
@Composable
internal fun ArtistHeader(
    page: DetailPage,
    palette: ArtworkPalette,
    artHeight: Dp,
    appleArt: AppleArtistArt?,
    signature: ArtistSignature?,
) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    Box(Modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().height((artHeight + HEADER_DROP - ARTIST_HEADER_LIFT).coerceAtLeast(0.dp)))
        val logoUrl = appleArt?.logoUrl
        val signatureUrl = signature?.imageUrl.takeIf { logoUrl == null }
        val imageUrl = logoUrl ?: signatureUrl
        val tint = if (logoUrl == null && signature?.format == "svg") {
            ColorFilter.tint(palette.onBackground)
        } else {
            null
        }
        var logoShown by remember(imageUrl) { mutableStateOf(false) }
        var attempt by remember(imageUrl) { mutableIntStateOf(0) }
        var failed by remember(imageUrl) { mutableStateOf(false) }
        val permanentlyFailed = imageUrl == null || (failed && attempt >= LOGO_RETRIES)

        if (imageUrl != null && !permanentlyFailed) {
            val context = LocalPlatformContext.current
            val isSignatureSvg = logoUrl == null && signature?.format == "svg"
            val isSignatureScan = logoUrl == null && signature != null && !isSignatureSvg
            val aspect = safeLogoAspect(if (logoUrl != null) appleArt?.logoAspect else signature?.aspect)
            val targetDecodeHeight = (SVG_DECODE_WIDTH / aspect)
                .takeIf { it.isFinite() }
                ?.roundToInt()
                ?.coerceIn(64, 2400)
                ?: SVG_DECODE_WIDTH
            val request = remember(imageUrl, attempt, targetDecodeHeight, isSignatureSvg, isSignatureScan) {
                ImageRequest.Builder(context).data(imageUrl).apply {
                    when {
                        isSignatureSvg -> size(SVG_DECODE_WIDTH, targetDecodeHeight)
                        isSignatureScan -> {
                            size(SVG_DECODE_WIDTH, targetDecodeHeight)
                            allowHardware(false)
                            transformations(SignatureInkTransformation)
                        }
                        else -> size(HEADER_ART_PX)
                    }
                }.build()
            }
            LaunchedEffect(failed, attempt) {
                if (failed && attempt < LOGO_RETRIES) {
                    delay(LOGO_RETRY_DELAY_MS)
                    failed = false
                    attempt++
                }
            }
            val isSignature = logoUrl == null && signature != null
            val sizeFactor = if (isSignature) SIGNATURE_SCALE else 1f
            val maxLogoHeight = artHeight * ARTIST_LOGO_MAX_HEIGHT * sizeFactor
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .alpha(if (logoShown) 1f else 0f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AsyncImage(
                    model = request,
                    contentDescription = page.title,
                    contentScale = ContentScale.Fit,
                    colorFilter = tint,
                    onState = { state ->
                        when (state) {
                            is AsyncImagePainter.State.Success -> logoShown = true
                            is AsyncImagePainter.State.Error -> {
                                val cause = state.result.throwable.let { "${it.javaClass.simpleName}: ${it.message}" }
                                Log.d("ArtistHeader", "image load failed: $imageUrl attempt $attempt cause=$cause")
                                failed = true
                            }
                            else -> Unit
                        }
                    },
                    modifier = Modifier
                        .padding(top = 14.dp, bottom = if (isSignature) 6.dp else 20.dp)
                        .layout { measurable, constraints ->
                            val maxW = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) constraints.maxWidth.toFloat() else 1080f
                            val widest = maxW * ARTIST_LOGO_WIDTH * sizeFactor
                            val safeAspect = if (!aspect.isFinite() || aspect <= 0.01f) 1f else aspect
                            val maxHPx = maxLogoHeight.toPx()
                            val maxH = if (!maxHPx.isFinite() || maxHPx <= 0f) 100f else maxHPx
                            val rawHeight = minOf(widest / safeAspect, maxH).roundToInt().coerceAtLeast(1)
                            val maxHeightBound = constraints.maxHeight.coerceAtLeast(constraints.minHeight)
                            val height = rawHeight.coerceIn(constraints.minHeight, maxHeightBound)
                            val rawWidth = (height * safeAspect).roundToInt().coerceAtLeast(1)
                            val maxWidthBound = constraints.maxWidth.coerceAtLeast(constraints.minWidth)
                            val width = rawWidth.coerceIn(constraints.minWidth, maxWidthBound)
                            val placeable = measurable.measure(Constraints.fixed(width, height))
                            layout(width, height) { placeable.place(0, 0) }
                        },
                )
                if (isSignature && logoShown) {
                    SignedByCaption(
                        name = page.title,
                        palette = palette,
                        modifier = Modifier.padding(horizontal = HEADER_GUTTER).padding(bottom = 20.dp),
                    )
                }
            }
        }

        AnimatedContent(
            targetState = !logoShown || permanentlyFailed,
            transitionSpec = {
                if (reduceAnimation) fadeIn(snap()) togetherWith fadeOut(snap())
                else fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "artistTitleFallback",
            modifier = Modifier.align(Alignment.BottomCenter),
        ) { showTitle ->
            if (showTitle) {
                Text(
                    text = page.title,
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.onBackground,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = HEADER_GUTTER, end = HEADER_GUTTER, top = 14.dp, bottom = 7.dp),
                )
            }
        }
    }
}

/**
 * Full-bleed artist hero backdrop dissolving seamlessly into [ArtworkPalette.wash].
 */
@Composable
internal fun ArtistPageBackground(
    page: DetailPage,
    palette: ArtworkPalette,
    canvas: CanvasArtwork?,
    artHeight: Dp,
    listState: LazyListState,
    heroUrl: String? = null,
    modifier: Modifier = Modifier,
) {
    val art = heroUrl ?: page.thumbnailUrl.artworkAt(HEADER_ART_PX)
    val dissolveBrush = remember(palette.wash) {
        val curve = Array(FADE_CURVE_STOPS + 1) { i ->
            val t = i / FADE_CURVE_STOPS.toFloat()
            val y = 0.38f + t * 0.62f
            y to palette.wash.copy(alpha = smootherStep(t))
        }
        Brush.verticalGradient(
            0.00f to Color.Black.copy(alpha = 0.24f),
            0.26f to Color.Transparent,
            *curve,
        )
    }

    Box(modifier.clipToBounds()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(artHeight)
                .offset {
                    val topPx = listState.headerTop(artHeight.toPx())
                    IntOffset(0, if (topPx.isFinite()) topPx.roundToInt() else 0)
                },
        ) {
            AsyncImage(
                model = art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.elevated),
            )

            canvas?.let { clip ->
                CanvasArtworkPlayer(
                    canvas = clip,
                    isPlaying = true,
                    modifier = Modifier.matchParentSize(),
                )
            }

            Box(
                Modifier
                    .matchParentSize()
                    .background(dissolveBrush),
            )
        }
    }
}

private fun LazyListState.headerTop(artHeightPx: Float): Float =
    if (firstVisibleItemIndex == 0) -firstVisibleItemScrollOffset.toFloat() else -artHeightPx * 2f

@Composable
internal fun ArtistActionRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    palette: ArtworkPalette,
    playEnabled: Boolean = true,
    shuffleEnabled: Boolean = true,
    bottomSpace: Dp = 22.dp,
    subscription: SubscriptionState? = null,
    onToggleSubscription: (() -> Unit)? = null,
    playColor: Color? = null,
) {
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HEADER_GUTTER),
        horizontalArrangement = Arrangement.spacedBy(ARTIST_ACTION_GAP, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            icon = BitChordIcons.Shuffle,
            contentDescription = stringResource(R.string.shuffle),
            onClick = onShuffle,
            haptic = Haptic.Resume,
            size = ARTIST_SIDE_BUTTON,
            enabled = shuffleEnabled,
            palette = palette,
        )

        when {
            uiMode.isMaterial -> {
                val container = playColor ?: scheme.primary
                val content = if (playColor != null) contrastInkFor(playColor) else scheme.onPrimary
                val playShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .size(ARTIST_PLAY_BUTTON)
                        .alpha(if (playEnabled) 1f else DISABLED_ACTION_ALPHA)
                        .clip(playShape)
                        .background(container, playShape)
                        .border(0.75.dp, Color.White.copy(alpha = 0.20f), playShape)
                        .expressiveClickable { if (playEnabled) onPlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = BitChordIcons.Play,
                        contentDescription = stringResource(R.string.play),
                        tint = content,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            uiMode.isRetro -> {
                val deckPlayShape = RoundedCornerShape(12.dp)
                val deckContainer = playColor ?: RetroLiveOrange
                val deckInk = contrastInkFor(deckContainer)
                Box(
                    modifier = Modifier
                        .size(ARTIST_PLAY_BUTTON)
                        .alpha(if (playEnabled) 1f else DISABLED_ACTION_ALPHA)
                        .clip(deckPlayShape)
                        .background(deckContainer, deckPlayShape)
                        .border(1.dp, chrome.rimBrush, deckPlayShape)
                        .clickable(enabled = playEnabled) { onPlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = BitChordIcons.Play,
                        contentDescription = stringResource(R.string.play),
                        tint = deckInk,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            else -> {
                val circleColor = playColor ?: palette.onBackground
                PlayCircle(
                    onClick = { if (playEnabled) onPlay() },
                    size = ARTIST_PLAY_BUTTON,
                    iconScale = ARTIST_PLAY_ICON_SCALE,
                    containerColor = circleColor,
                    enabled = playEnabled,
                )
            }
        }

        if (subscription != null) {
            CircleIconButton(
                icon = if (subscription.subscribed) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(
                    if (subscription.subscribed) R.string.unsubscribe else R.string.subscribe,
                ),
                onClick = { onToggleSubscription?.invoke() },
                haptic = if (subscription.subscribed) Haptic.ToggleOff else Haptic.ToggleOn,
                size = ARTIST_SIDE_BUTTON,
                palette = palette,
                accentActive = subscription.subscribed,
            )
        } else {
            CircleIconButton(
                icon = Icons.Rounded.StarBorder,
                contentDescription = stringResource(R.string.subscribe),
                onClick = {},
                size = ARTIST_SIDE_BUTTON,
                enabled = false,
                palette = palette,
            )
        }
    }
    Spacer(Modifier.height(bottomSpace))
}

@Composable
private fun PlayCircle(
    onClick: () -> Unit,
    size: Dp,
    iconScale: Float,
    containerColor: Color,
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    val description = stringResource(R.string.play)
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ACTION_ALPHA)
            .clip(CircleShape)
            .clickable(enabled = enabled) {
                haptics.play(Haptic.Resume)
                onClick()
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawCircle(containerColor)
                val box = this.size.minDimension * iconScale
                val unit = box / 24f
                val origin = Offset((this.size.width - box) / 2f, (this.size.height - box) / 2f)
                val triangle = Path().apply {
                    moveTo(origin.x + 6.8f * unit, origin.y + 4.8f * unit)
                    lineTo(origin.x + 19.2f * unit, origin.y + 12f * unit)
                    lineTo(origin.x + 6.8f * unit, origin.y + 19.2f * unit)
                    close()
                }
                drawPath(triangle, Color.Black, blendMode = BlendMode.Clear)
                drawPath(
                    triangle,
                    Color.Black,
                    style = Stroke(
                        width = 2f * unit,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                    blendMode = BlendMode.Clear,
                )
            }
            .semantics { contentDescription = description },
    )
}

@Composable
internal fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    haptic: Haptic = Haptic.Tap,
    size: Dp = 50.dp,
    enabled: Boolean = true,
    palette: ArtworkPalette? = null,
    accentActive: Boolean = false,
) {
    val haptics = rememberHaptics()
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val veil = artistVeilColors(palette)
    val buttonShape = when {
        uiMode.isRetro -> RoundedCornerShape(10.dp)
        uiMode.isMaterial -> RoundedCornerShape(18.dp)
        else -> CircleShape
    }
    val fillColor = when {
        accentActive && uiMode.isRetro -> RetroLiveOrange.copy(alpha = 0.22f)
        accentActive && uiMode.isMaterial -> MaterialTheme.colorScheme.secondaryContainer
        uiMode.isGlass -> veil.fill
        else -> chrome.elevatedFill
    }
    val inkTint = when {
        accentActive && uiMode.isRetro -> RetroLiveOrange
        accentActive && uiMode.isMaterial -> MaterialTheme.colorScheme.onSecondaryContainer
        uiMode.isGlass -> veil.ink
        else -> MaterialTheme.colorScheme.onSurface
    }
    val clickMod = if (uiMode.isMaterial) {
        Modifier.expressiveClickable(enabled = enabled) {
            haptics.play(haptic)
            onClick()
        }
    } else {
        Modifier.clickable(enabled = enabled) {
            haptics.play(haptic)
            onClick()
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else DISABLED_ACTION_ALPHA)
            .clip(buttonShape)
            .background(fillColor, buttonShape)
            .then(
                if (uiMode.isGlass) {
                    Modifier
                        .liquidGlassRim(buttonShape)
                        .border(0.75.dp, veil.border, buttonShape)
                } else {
                    Modifier.border(chrome.rimWidth, chrome.rimBrush, buttonShape)
                },
            )
            .then(clickMod),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = inkTint,
            modifier = Modifier.size(size * 0.44f),
        )
    }
}

@Composable
internal fun ArtistStatsRow(
    subscriberCountText: String?,
    monthlyListenerCount: String?,
    palette: ArtworkPalette,
) {
    val subs = subscriberCountText?.trim()?.takeIf { it.isNotEmpty() }
    val monthly = monthlyListenerCount?.trim()?.takeIf { it.isNotEmpty() }
    if (subs == null && monthly == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ARTIST_CONTENT_GUTTER, end = ARTIST_CONTENT_GUTTER, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        subs?.let {
            StatChip(
                icon = Icons.Rounded.Person,
                text = stringResource(R.string.subscribers, it.substringBefore(' ')),
                palette = palette,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        monthly?.let {
            StatChip(
                icon = Icons.Rounded.GraphicEq,
                text = stringResource(R.string.monthly_listeners, it.substringBefore(' ')),
                palette = palette,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun StatChip(
    icon: ImageVector,
    text: String,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
) {
    val uiMode = currentUiStyleMode()
    val chrome = rememberHushModeChrome(uiMode)
    val veil = artistVeilColors(palette)
    val chipMod = when {
        uiMode.isGlass -> modifier
            .lightweightLiquidGlass(
                shape = CircleShape,
                fallbackColor = veil.fill,
            )
            .border(0.75.dp, veil.border, CircleShape)
        uiMode.isRetro -> modifier.hushAdaptivePanel(chrome = chrome, shape = chrome.chipShape, elevated = true)
        else -> modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f), CircleShape)
            .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f), CircleShape)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = chipMod.padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (uiMode.isRetro) RetroLiveOrange else palette.onBackgroundVariant,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (uiMode.isRetro) text.uppercase() else text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = if (uiMode.isRetro) FontFamily.Monospace else chrome.labelFontFamily,
                fontWeight = if (uiMode.isRetro) FontWeight.Bold else FontWeight.Medium,
            ),
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SignedByCaption(
    name: String,
    palette: ArtworkPalette,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    val signed = stringResource(R.string.signed_by, name)
    val nameAt = signed.indexOf(name)
    Text(
        text = buildAnnotatedString {
            append(signed)
            if (nameAt >= 0) {
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), nameAt, nameAt + name.length)
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onBackground.copy(alpha = 0.8f),
        textAlign = textAlign,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
internal fun AboutSignature(
    signature: ArtistSignature,
    name: String,
    palette: ArtworkPalette,
    horizontalPadding: Dp,
) {
    val context = LocalPlatformContext.current
    val isSvg = signature.format == "svg"
    val aspect = safeLogoAspect(signature.aspect)
    val targetDecodeHeight = (SVG_DECODE_WIDTH / aspect)
        .takeIf { it.isFinite() }
        ?.roundToInt()
        ?.coerceIn(64, 2400)
        ?: SVG_DECODE_WIDTH
    val request = remember(signature.imageUrl, targetDecodeHeight, isSvg) {
        ImageRequest.Builder(context).data(signature.imageUrl).apply {
            if (isSvg) {
                size(SVG_DECODE_WIDTH, targetDecodeHeight)
            } else {
                size(HEADER_ART_PX)
                allowHardware(false)
                transformations(SignatureInkTransformation)
            }
        }.build()
    }
    var loaded by remember(signature.imageUrl) { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
        horizontalAlignment = Alignment.Start,
    ) {
        AsyncImage(
            model = request,
            contentDescription = name,
            contentScale = ContentScale.Fit,
            colorFilter = if (isSvg) ColorFilter.tint(palette.onBackground) else null,
            onState = { if (it is AsyncImagePainter.State.Success) loaded = true },
            modifier = Modifier
                .padding(top = 20.dp, bottom = 6.dp)
                .height(ABOUT_LOGO_HEIGHT)
                .aspectRatio(aspect),
        )
        if (loaded) SignedByCaption(name = name, palette = palette, textAlign = TextAlign.Start)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactSongRow(
    song: Song,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    downloadedTint: Color? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(48.dp, song.isVideo)) {
            AsyncImage(
                model = song.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(7.dp))
                    .thumbnailBorder(RoundedCornerShape(7.dp))
                    .background(palette.elevated),
            )
            if (isCurrent && isPlaying) SearchPlayingBars(Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            ExplicitSongTitle(
                song = song,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) palette.accent else palette.onBackground,
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (downloadedTint != null) {
            DownloadedBadge(song.videoId, downloadedTint)
        }
        RowMoreButton(onClick = onLongPress, tint = palette.onBackgroundVariant)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TopReleaseCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    saved: Boolean?,
    onToggleSaved: (() -> Unit)?,
) {
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val chrome = rememberHushModeChrome(uiMode)
    val shape = remember(uiMode) {
        when {
            uiMode.isRetro -> RoundedCornerShape(12.dp)
            uiMode.isMaterial -> tokens.cardOuterShape
            else -> RoundedCornerShape(TOP_RELEASE_CORNER).continuous()
        }
    }
    val coverShape = remember(uiMode) {
        when {
            uiMode.isRetro -> RoundedCornerShape(8.dp)
            uiMode.isMaterial -> tokens.cardInnerShape
            else -> RoundedCornerShape(TOP_RELEASE_CORNER - TOP_RELEASE_INSET).continuous()
        }
    }
    val veil = artistVeilColors(palette)
    val haptics = rememberHaptics()
    val hasButton = onToggleSaved != null && saved != null
    val cardSurfaceFill = when {
        uiMode.isRetro -> chrome.panelFill.copy(alpha = 0.92f)
        uiMode.isMaterial -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
        else -> veil.fill
    }
    val cardBorderBrush = when {
        uiMode.isGlass -> Brush.verticalGradient(listOf(veil.border, veil.border.copy(alpha = 0.25f)))
        else -> chrome.rimBrush
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ARTIST_CONTENT_GUTTER)
            .padding(bottom = 20.dp)
            .clip(shape)
            .background(cardSurfaceFill, shape)
            .border(chrome.rimWidth, cardBorderBrush, shape)
            .then(
                if (uiMode.isMaterial) {
                    Modifier.expressiveClickable(onClick = onClick, onLongClick = onLongPress)
                } else {
                    Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
                },
            )
            .padding(
                start = TOP_RELEASE_INSET,
                top = TOP_RELEASE_INSET,
                bottom = TOP_RELEASE_INSET,
                end = if (hasButton) 16.dp else TOP_RELEASE_INSET,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(92.dp)
                .clip(coverShape)
                .border(0.75.dp, Color.White.copy(alpha = TOP_RELEASE_COVER_EDGE_ALPHA), coverShape)
                .background(palette.elevated),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            val secondary = palette.onBackground.copy(alpha = TOP_RELEASE_SECONDARY_ALPHA)
            HushModeTag(
                label = stringResource(item.recentLabel()),
                accent = uiMode.isRetro,
            )
            Spacer(Modifier.height(5.dp))
            FadingText(
                text = item.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    lineHeight = TOP_RELEASE_TITLE_LINE_HEIGHT,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                ),
                color = palette.onBackground,
                maxLines = 2,
            )
            if (item.subtitle.isNotBlank()) {
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = if (uiMode.isRetro) FontFamily.Monospace else chrome.labelFontFamily,
                    ),
                    color = secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onToggleSaved != null && saved != null) {
            Spacer(Modifier.width(10.dp))
            val saveShape = if (uiMode.isRetro) RoundedCornerShape(8.dp) else CircleShape
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(saveShape)
                    .background(
                        when {
                            saved && uiMode.isRetro -> RetroLiveOrange.copy(alpha = 0.20f)
                            saved && uiMode.isMaterial -> MaterialTheme.colorScheme.primaryContainer
                            else -> veil.fill
                        },
                        saveShape,
                    )
                    .border(0.75.dp, veil.border, saveShape)
                    .clickable {
                        haptics.play(if (saved) Haptic.ToggleOff else Haptic.ToggleOn)
                        onToggleSaved()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.Add,
                    contentDescription = stringResource(
                        if (saved) R.string.remove_from_library else R.string.add_to_library,
                    ),
                    tint = if (saved && uiMode.isRetro) RetroLiveOrange else palette.onBackground,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ArtistSectionCard(
    item: ShelfItem,
    palette: ArtworkPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
    onLongPress: (() -> Unit)? = null,
) {
    if (item.isVideo) {
        VideoShelfCard(
            item = item,
            onClick = onClick,
            onLongPress = onLongPress,
            modifier = modifier,
            titleColor = palette.onBackground,
            subtitleColor = palette.onBackgroundVariant,
            placeholderColor = palette.elevated,
        )
        return
    }
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val chrome = rememberHushModeChrome(uiMode)
    val artShape = when {
        uiMode.isRetro -> RoundedCornerShape(8.dp)
        else -> tokens.cardInnerShape
    }
    val clickModifier = if (uiMode.isMaterial) {
        modifier.expressiveClickable(onClick = onClick, onLongClick = onLongPress)
    } else {
        modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
    }
    Column(modifier = clickModifier) {
        AsyncImage(
            model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artShape)
                .then(
                    if (uiMode.isRetro) {
                        Modifier.border(chrome.rimWidth, chrome.rimBrush, artShape)
                    } else {
                        Modifier.thumbnailBorder(artShape)
                    },
                )
                .background(palette.elevated),
        )
        Spacer(Modifier.height(7.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (uiMode.isMaterial) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = palette.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = if (uiMode.isRetro) FontFamily.Monospace else chrome.labelFontFamily,
                ),
                color = palette.onBackgroundVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun ArtistShelfGridPage(
    shelf: HomeShelf,
    palette: ArtworkPalette,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val gridState = rememberLazyGridState()
    BoxWithConstraints(modifier.fillMaxSize().background(palette.background)) {
        val grid = libraryGrid(maxWidth - PAGE_GUTTER * 2)
        LazyVerticalGrid(
            columns = GridCells.Fixed(grid.columns),
            state = gridState,
            contentPadding = PaddingValues(
                top = topBarContentPadding(),
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(LIBRARY_GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = PAGE_GUTTER),
        ) {
            items(
                count = shelf.items.size,
                key = { idx ->
                    val item = shelf.items[idx]
                    "grid_${idx}_${item.browseId ?: item.videoId ?: item.title}"
                },
            ) { idx ->
                val item = shelf.items[idx]
                ArtistSectionCard(
                    item = item,
                    palette = palette,
                    onClick = { onItemClick(item) },
                    onLongPress = onItemLongPress?.let { { it(item) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
internal fun ArtistAllSongsPage(
    artistName: String,
    songs: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    palette: ArtworkPalette,
    downloadedTint: Color?,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onSongClick: (List<Song>, Int) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
) {
    val veil = artistVeilColors(palette)
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            top = topBarContentPadding(),
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
    ) {
        item(key = "all-songs-header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PAGE_GUTTER, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(veil.fill)
                        .border(1.dp, veil.border, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = palette.onBackground,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.top_songs),
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onBackgroundVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        itemsIndexed(
            items = songs,
            key = { idx, s -> "all_top_${idx}_${s.videoId}" },
        ) { index, song ->
            val current = currentSong?.videoId == song.videoId
            SongRow(
                song = song,
                onClick = { onSongClick(songs, index) },
                onLongPress = { onSongLongPress(song) },
                onSwipeToQueue = { onSongSwipe(song) },
                rowBackground = Color.Transparent,
                subtitleColor = palette.onBackgroundVariant,
                downloadedTint = downloadedTint,
                isCurrent = current,
                isPlaying = current && isPlaying,
                activeTint = palette.accent,
                searchPlayingStyle = true,
            )
            if (index < songs.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(start = ROW_DIVIDER_INSET),
                    thickness = 0.5.dp,
                    color = palette.divider,
                )
            }
        }
    }
}
