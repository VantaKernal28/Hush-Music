package com.music.bitchord.ui.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.ContinuousCornerShape
import com.music.bitchord.ui.components.expressive.M3EShapes
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.replay.cacheForSharing
import com.music.bitchord.ui.replay.saveToGallery
import com.music.bitchord.ui.replay.sendIntent
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private sealed class StudioSelection {
    data object None : StudioSelection()
    data object Header : StudioSelection()
    data object Lyrics : StudioSelection()
    data class CustomText(val id: String) : StudioSelection()
    data class Sticker(val id: String) : StudioSelection()
}

private val STUDIO_EMOJIS = listOf(
    "🎧", "💿", "🎵", "🎸", "🎹", "🎙️",
    "✨", "🌙", "🔥", "💫", "💔", "❤️‍🔥",
    "🦋", "🕊️", "🪩", "👑", "☕", "🌃",
)

private val STUDIO_BADGE_STAMPS = listOf(
    "NOW SPINNING",
    "HUSH STUDIO",
    "LATE NIGHT",
    "MOOD",
    "REPEAT ONE",
    "SIDE A",
    "LOSSLESS",
)

private val STUDIO_SWATCHES = listOf(
    0xFF282040.toInt(),
    0xFF0F2C38.toInt(),
    0xFF3E182A.toInt(),
    0xFF1B3A24.toInt(),
    0xFF332614.toInt(),
    0xFF1F1F27.toInt(),
)

private val STUDIO_TEXT_COLORS = listOf(
    null to "Auto",
    0xFFFFFFFF.toInt() to "White",
    0xFF141418.toInt() to "Ink",
    0xFFFFD166.toInt() to "Gold",
    0xFFFF7EB6.toInt() to "Rose",
    0xFF7BF1A8.toInt() to "Mint",
)

/**
 * Full-screen Interactive Lyric Card Customizer Studio Page:
 * - Drag & reposition Track Header, Lyric Block, Custom Text notes, Stickers, and Stamps anywhere on the card
 * - Customize Font, Alignment, Scale, Rotation, Aspect Ratio (3:4 / 1:1 / 9:16), Artwork Shape, and Theme
 * - Pixel-accurate high-res PNG Bitmap rendering for Save to Gallery, Share Intent, and Instagram/FB Stories
 */
@Composable
internal fun AndroidLyricsShareSheet(
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState,
    request: LyricsShareRequest,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val syncedLyricsEnabled by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val lyricsSourceOrder by AppSettings.lyricsSourceOrder.collectAsStateWithLifecycle()

    val primaryColor = MaterialTheme.colorScheme.primary
    val playerPrimaryArgb = primaryColor.toArgb()
    val playerSecondaryArgb = MaterialTheme.colorScheme.secondary.toArgb()
    val playerSurfaceArgb = MaterialTheme.colorScheme.surface.toArgb()

    var loadedAllLines by remember(request) { mutableStateOf(request.allLines) }
    var loadingLyrics by remember(request) { mutableStateOf(request.allLines.isEmpty() && request.lines.isEmpty()) }
    var selectedIndices by remember(request) {
        mutableStateOf(
            request.selectedIndices
                .ifEmpty { request.lines.indices.toList() }
                .toSet(),
        )
    }

    LaunchedEffect(request.song.videoId) {
        if (request.allLines.isEmpty() && request.lines.isEmpty()) {
            loadingLyrics = true
            val fetched = withContext(Dispatchers.IO) {
                LyricsRepository.lyrics(
                    videoId = request.song.videoId,
                    title = request.song.title,
                    artist = request.song.artist,
                    durationMs = request.song.durationMillis(),
                    album = request.song.albumName,
                    sources = if (syncedLyricsEnabled) lyricsSources else lyricsSources,
                    order = lyricsSourceOrder,
                )
            }
            val parsed = fetched?.lines
                .orEmpty()
                .filter { it.text.isNotBlank() }
                .map { LyricsShareLine(text = it.text, subText = null) }
            loadedAllLines = parsed
            if (parsed.isNotEmpty()) {
                selectedIndices = (0 until minOf(4, parsed.size)).toSet()
            }
            loadingLyrics = false
        }
    }

    var custom by remember(request) { mutableStateOf(LyricsCardCustomization()) }
    var selection by remember { mutableStateOf<StudioSelection>(StudioSelection.Lyrics) }
    // 0 = Lyrics, 1 = Style & Theme, 2 = Add Text, 3 = Stickers, 4 = Presets
    var inspectorTab by remember { mutableIntStateOf(0) }
    var exportingBusy by remember { mutableStateOf(false) }
    var savedOnce by remember(request, custom) { mutableStateOf(false) }

    val activeLines = remember(request, loadedAllLines, selectedIndices) {
        val pool = loadedAllLines
        if (pool.isEmpty()) {
            request.lines
        } else {
            val sorted = selectedIndices.filter { it in pool.indices }.sorted()
            if (sorted.isEmpty()) {
                pool.take(minOf(4, pool.size))
            } else {
                buildList {
                    sorted.forEachIndexed { pos, idx ->
                        if (pos > 0 && idx > sorted[pos - 1] + 1) {
                            add(LyricsShareLine(text = "", subText = null, isGap = true))
                        }
                        pool.getOrNull(idx)?.let(::add)
                    }
                }
            }
        }
    }

    val effectiveRequest = remember(request, activeLines, loadedAllLines) {
        request.copy(lines = activeLines, allLines = loadedAllLines)
    }

    var cardPalette by remember {
        mutableStateOf(
            LyricsCardPaletteColors(
                startArgb = playerPrimaryArgb,
                endArgb = playerSurfaceArgb,
                glowArgb = playerSecondaryArgb,
                inkArgb = android.graphics.Color.WHITE,
                subInkArgb = android.graphics.Color.LTGRAY,
                lightSurface = false,
            ),
        )
    }

    LaunchedEffect(
        request.artworkUrl,
        custom.themeMode,
        custom.customBgArgb,
        custom.lyricTextColorArgb,
        playerPrimaryArgb,
        playerSecondaryArgb,
        playerSurfaceArgb,
    ) {
        cardPalette = resolveLyricsCardPalette(
            context = context,
            artworkUrl = request.artworkUrl,
            custom = custom,
            playerPrimaryArgb = playerPrimaryArgb,
            playerSecondaryArgb = playerSecondaryArgb,
            playerSurfaceArgb = playerSurfaceArgb,
        )
    }

    suspend fun renderFinal(story: Boolean): LyricsCardRenderResult? = runCatching {
        renderLyricsShareCardWithColors(
            context = context,
            card = effectiveRequest,
            story = story,
            custom = custom,
            playerPrimaryArgb = playerPrimaryArgb,
            playerSecondaryArgb = playerSecondaryArgb,
            playerSurfaceArgb = playerSurfaceArgb,
        )
    }.getOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Studio Top Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = "Lyric Card Studio",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = "Drag items freely on card",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.58f),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable {
                            custom = LyricsCardCustomization()
                            selection = StudioSelection.Lyrics
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White, modifier = Modifier.size(17.dp))
                }
                StudioExportPill(
                    label = if (savedOnce) "Saved" else "Save",
                    accent = false,
                    enabled = !exportingBusy && !loadingLyrics,
                ) {
                    haptics.play(Haptic.Tap)
                    scope.launch {
                        exportingBusy = true
                        val res = renderFinal(story = custom.aspect == LyricsCardAspect.STORY)
                        if (res != null) {
                            savedOnce = saveToGallery(context, res.bitmap, request.song.title, LYRICS_FILE_PREFIX)
                            if (savedOnce) Toast.makeText(context, "Saved to Gallery", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                        }
                        exportingBusy = false
                    }
                }
                StudioExportPill(
                    label = "Story",
                    accent = true,
                    enabled = !exportingBusy && !loadingLyrics,
                ) {
                    haptics.play(Haptic.Select)
                    scope.launch {
                        exportingBusy = true
                        val res = renderFinal(story = true)
                        val uri = res?.let { cacheForSharing(context, it.bitmap, STORY_FILE_NAME) }
                        exportingBusy = false
                        if (res != null && uri != null) {
                            launchAddToStory(context, uri, res.topHexColor, res.bottomHexColor)
                        } else {
                            Toast.makeText(context, "Could not prepare Story", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(enabled = !exportingBusy && !loadingLyrics) {
                            haptics.play(Haptic.Tap)
                            scope.launch {
                                exportingBusy = true
                                val res = renderFinal(story = custom.aspect == LyricsCardAspect.STORY)
                                val uri = res?.let { cacheForSharing(context, it.bitmap, LYRICS_FILE_NAME) }
                                exportingBusy = false
                                if (uri != null) {
                                    context.startActivity(
                                        Intent.createChooser(sendIntent(uri), context.getString(R.string.share_your_lyrics)),
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (exportingBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Rounded.IosShare, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }

        // Interactive WYSIWYG Drag-and-Drop Card Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.54f)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (loadingLyrics) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CircularProgressIndicator(color = primaryColor, modifier = Modifier.size(28.dp))
                    Text("Loading lyrics...", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                }
            } else {
                StudioCanvasStage(
                    request = effectiveRequest,
                    palette = cardPalette,
                    custom = custom,
                    selection = selection,
                    onSelect = { selection = it },
                    onUpdateCustom = { custom = it },
                )
            }
        }

        // Context Mini Toolbar for the Currently Selected Item on Canvas
        StudioSelectionBar(
            selection = selection,
            custom = custom,
            onUpdateCustom = { custom = it },
            onClearSelection = { selection = StudioSelection.None },
        )

        // Bottom Studio Inspector Panel
        StudioInspectorDock(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.46f),
            tab = inspectorTab,
            onTabChange = { inspectorTab = it },
            allLines = loadedAllLines,
            selectedIndices = selectedIndices,
            onSelectedIndicesChange = { selectedIndices = it },
            custom = custom,
            selection = selection,
            onSelect = { selection = it },
            onUpdateCustom = { custom = it },
        )
    }
}

@Composable
private fun StudioExportPill(
    label: String,
    accent: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (accent) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f)
    val fg = if (accent) MaterialTheme.colorScheme.onPrimary else Color.White
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.35f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}

@Composable
private fun StudioCanvasStage(
    request: LyricsShareRequest,
    palette: LyricsCardPaletteColors,
    custom: LyricsCardCustomization,
    selection: StudioSelection,
    onSelect: (StudioSelection) -> Unit,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    val ratio = custom.aspect.widthPx.toFloat() / custom.aspect.heightPx.toFloat()
    var canvasPx by remember { mutableStateOf(IntSize(1, 1)) }
    val density = LocalDensity.current

    val startColor = Color(palette.startArgb)
    val endColor = Color(palette.endArgb)
    val glowColor = Color(palette.glowArgb)
    val inkColor = Color(palette.inkArgb)
    val subInk = Color(palette.subInkArgb)

    val fontFamily = when (custom.fontStyle) {
        LyricsCardFontStyle.SANS -> FontFamily.SansSerif
        LyricsCardFontStyle.SERIF -> FontFamily.Serif
        LyricsCardFontStyle.MONO -> FontFamily.Monospace
        LyricsCardFontStyle.BOLD_CAPS -> FontFamily.SansSerif
    }
    val textAlign = when (custom.lyricAlign) {
        LyricsCardAlign.LEFT -> TextAlign.Start
        LyricsCardAlign.CENTER -> TextAlign.Center
        LyricsCardAlign.RIGHT -> TextAlign.End
    }

    val cardShape = ContinuousCornerShape(22.dp)

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
            .shadow(18.dp, cardShape)
            .clip(cardShape)
            .background(Brush.linearGradient(listOf(startColor, endColor)))
            .background(
                Brush.radialGradient(
                    colors = listOf(glowColor.copy(alpha = 0.38f), Color.Transparent),
                    center = Offset(canvasPx.width * 0.8f, canvasPx.height * 0.2f),
                    radius = (canvasPx.width.coerceAtLeast(100)) * 0.85f,
                ),
            )
            .border(1.dp, inkColor.copy(alpha = 0.16f), cardShape)
            .onSizeChanged { canvasPx = it }
            .clickable { onSelect(StudioSelection.None) },
    ) {
        val cw = canvasPx.width.coerceAtLeast(1).toFloat()
        val ch = canvasPx.height.coerceAtLeast(1).toFloat()
        val previewScaleFactor = cw / custom.aspect.widthPx.toFloat()

        // 1. Track Header Block (Draggable)
        if (custom.showHeader) {
            val isSelected = selection == StudioSelection.Header
            val coverDp = with(density) { (104f * custom.headerScale * previewScaleFactor).coerceAtLeast(22f).toDp() }
            Row(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (custom.headerX.coerceIn(0.02f, 0.82f) * cw).roundToInt(),
                            (custom.headerY.coerceIn(0.02f, 0.86f) * ch).roundToInt(),
                        )
                    }
                    .then(
                        if (isSelected) Modifier.border(1.dp, Color.White, RoundedCornerShape(10.dp)).padding(3.dp)
                        else Modifier.padding(3.dp),
                    )
                    .pointerInput(custom.headerX, custom.headerY, cw, ch) {
                        detectDragGestures(
                            onDragStart = { onSelect(StudioSelection.Header) },
                        ) { change, dragAmount ->
                            change.consume()
                            val nx = (custom.headerX + dragAmount.x / cw).coerceIn(0.02f, 0.82f)
                            val ny = (custom.headerY + dragAmount.y / ch).coerceIn(0.02f, 0.86f)
                            onUpdateCustom(custom.copy(headerX = nx, headerY = ny))
                        }
                    }
                    .clickable { onSelect(StudioSelection.Header) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (custom.showArtwork) {
                    val shape = M3EShapes.fromName(custom.coverShapeName)
                    AsyncImage(
                        model = request.artworkUrl,
                        contentDescription = request.song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(coverDp).clip(shape),
                    )
                }
                Column(modifier = Modifier.widthIn(max = 175.dp)) {
                    Text(
                        text = request.song.title,
                        color = inkColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = (11.5f * custom.headerScale).coerceIn(8f, 20f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = request.song.artist,
                        color = subInk,
                        fontSize = (9.5f * custom.headerScale).coerceIn(7f, 16f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // 2. Lyric Block (Draggable)
        val lyricsSelected = selection == StudioSelection.Lyrics
        val displayLines = remember(request.lines, custom.quoteMarks) {
            val base = request.lines.ifEmpty {
                listOf(LyricsShareLine(request.song.title, request.song.artist))
            }
            if (!custom.quoteMarks) base
            else base.mapIndexed { idx, l ->
                when {
                    l.isGap -> l
                    idx == 0 && base.size == 1 -> l.copy(text = "“${l.text}”")
                    idx == 0 -> l.copy(text = "“${l.text}")
                    idx == base.lastIndex -> l.copy(text = "${l.text}”")
                    else -> l
                }
            }
        }
        val lyricWidthDp = with(density) { (cw * 0.82f).toDp() }
        val lyricOffsetX = when (custom.lyricAlign) {
            LyricsCardAlign.LEFT -> (custom.lyricX.coerceIn(0.03f, 0.88f) * cw).roundToInt()
            LyricsCardAlign.CENTER -> ((custom.lyricX.coerceIn(0.08f, 0.92f) * cw) - (cw * 0.41f)).roundToInt()
            LyricsCardAlign.RIGHT -> ((custom.lyricX.coerceIn(0.12f, 0.96f) * cw) - (cw * 0.82f)).roundToInt()
        }
        Column(
            modifier = Modifier
                .offset { IntOffset(lyricOffsetX, (custom.lyricY.coerceIn(0.04f, 0.88f) * ch).roundToInt()) }
                .width(lyricWidthDp)
                .then(
                    if (custom.lyricPillBg) {
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (palette.lightSurface) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.16f))
                    } else Modifier,
                )
                .then(
                    if (lyricsSelected) Modifier.border(1.2.dp, Color.White, RoundedCornerShape(10.dp)) else Modifier,
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .pointerInput(custom.lyricX, custom.lyricY, cw, ch) {
                    detectDragGestures(
                        onDragStart = { onSelect(StudioSelection.Lyrics) },
                    ) { change, dragAmount ->
                        change.consume()
                        val nx = (custom.lyricX + dragAmount.x / cw).coerceIn(0.03f, 0.94f)
                        val ny = (custom.lyricY + dragAmount.y / ch).coerceIn(0.04f, 0.88f)
                        onUpdateCustom(custom.copy(lyricX = nx, lyricY = ny))
                    }
                }
                .clickable { onSelect(StudioSelection.Lyrics) },
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val fontSp = (14f * custom.lyricScale).coerceIn(8f, 26f).sp
            displayLines.forEach { line ->
                if (line.isGap) {
                    Text(
                        text = "(...)",
                        color = inkColor.copy(alpha = 0.55f),
                        fontSize = (fontSp.value * 0.72f).sp,
                        fontFamily = fontFamily,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        text = line.text,
                        color = inkColor,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSp,
                        lineHeight = (fontSp.value * 1.18f).sp,
                        textAlign = textAlign,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val sub = line.subText
                    if (!sub.isNullOrBlank() && sub != line.text) {
                        Text(
                            text = sub,
                            color = subInk,
                            fontFamily = fontFamily,
                            fontSize = (fontSp.value * 0.65f).sp,
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // 3. Custom Freeform Text Notes (Draggable)
        custom.customTexts.forEach { item ->
            val selected = selection == StudioSelection.CustomText(item.id)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (item.xFrac * cw).roundToInt() - 48,
                            (item.yFrac * ch).roundToInt() - 18,
                        )
                    }
                    .graphicsLayer { rotationZ = item.rotationDeg }
                    .then(
                        if (selected) Modifier.border(1.2.dp, Color.White, RoundedCornerShape(14.dp)) else Modifier,
                    )
                    .then(
                        if (item.pillBg) {
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (palette.lightSurface) Color.White.copy(alpha = 0.85f) else Color(0xFF141418).copy(alpha = 0.78f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        } else Modifier.padding(4.dp),
                    )
                    .pointerInput(item.id, custom.customTexts, cw, ch) {
                        detectDragGestures(
                            onDragStart = { onSelect(StudioSelection.CustomText(item.id)) },
                        ) { change, drag ->
                            change.consume()
                            val updated = custom.customTexts.map {
                                if (it.id == item.id) {
                                    it.copy(
                                        xFrac = (it.xFrac + drag.x / cw).coerceIn(0.06f, 0.94f),
                                        yFrac = (it.yFrac + drag.y / ch).coerceIn(0.06f, 0.94f),
                                    )
                                } else it
                            }
                            onUpdateCustom(custom.copy(customTexts = updated))
                        }
                    }
                    .clickable { onSelect(StudioSelection.CustomText(item.id)) },
            ) {
                Text(
                    text = item.text,
                    color = item.colorArgb?.let { Color(it) } ?: inkColor,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (11f * item.scale).coerceIn(7f, 24f).sp,
                )
            }
        }

        // 4. Draggable Stickers & Stamp Badges
        custom.stickers.forEach { st ->
            val selected = selection == StudioSelection.Sticker(st.id)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (st.xFrac * cw).roundToInt() - 28,
                            (st.yFrac * ch).roundToInt() - 22,
                        )
                    }
                    .graphicsLayer { rotationZ = st.rotationDeg }
                    .then(
                        if (selected) Modifier.border(1.2.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier,
                    )
                    .pointerInput(st.id, custom.stickers, cw, ch) {
                        detectDragGestures(
                            onDragStart = { onSelect(StudioSelection.Sticker(st.id)) },
                        ) { change, drag ->
                            change.consume()
                            val updated = custom.stickers.map {
                                if (it.id == st.id) {
                                    it.copy(
                                        xFrac = (it.xFrac + drag.x / cw).coerceIn(0.05f, 0.95f),
                                        yFrac = (it.yFrac + drag.y / ch).coerceIn(0.05f, 0.95f),
                                    )
                                } else it
                            }
                            onUpdateCustom(custom.copy(stickers = updated))
                        }
                    }
                    .clickable { onSelect(StudioSelection.Sticker(st.id)) }
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (st.isBadgeStamp) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(st.accentArgb ?: palette.glowArgb).copy(alpha = 0.88f))
                            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = st.content,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = (8.5f * st.scale).coerceIn(6f, 18f).sp,
                            letterSpacing = 0.6.sp,
                        )
                    }
                } else {
                    Text(
                        text = st.content,
                        fontSize = (24f * st.scale).coerceIn(14f, 52f).sp,
                    )
                }
            }
        }

        // 5. Optional Hush Music Footer Mark
        if (custom.showFooterBrand) {
            Text(
                text = "Hush Music",
                color = inkColor.copy(alpha = 0.85f),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun StudioSelectionBar(
    selection: StudioSelection,
    custom: LyricsCardCustomization,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
    onClearSelection: () -> Unit,
) {
    val activeCustomText = (selection as? StudioSelection.CustomText)?.let { s ->
        custom.customTexts.firstOrNull { it.id == s.id }
    }
    val activeSticker = (selection as? StudioSelection.Sticker)?.let { s ->
        custom.stickers.firstOrNull { it.id == s.id }
    }
    if (selection == StudioSelection.None) return

    val label = when (selection) {
        StudioSelection.Header -> "Song Header (drag to move)"
        StudioSelection.Lyrics -> "Lyric Block (drag to move)"
        is StudioSelection.CustomText -> "Text: \"${activeCustomText?.text.orEmpty()}\""
        is StudioSelection.Sticker -> "Sticker: ${activeSticker?.content.orEmpty()}"
        StudioSelection.None -> ""
    }

    val currentScale = when (selection) {
        StudioSelection.Header -> custom.headerScale
        StudioSelection.Lyrics -> custom.lyricScale
        is StudioSelection.CustomText -> activeCustomText?.scale ?: 1f
        is StudioSelection.Sticker -> activeSticker?.scale ?: 1f
        StudioSelection.None -> 1f
    }

    val currentRotation = when (selection) {
        is StudioSelection.CustomText -> activeCustomText?.rotationDeg ?: 0f
        is StudioSelection.Sticker -> activeSticker?.rotationDeg ?: 0f
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("Size", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
        Slider(
            value = currentScale,
            onValueChange = { s ->
                when (selection) {
                    StudioSelection.Header -> onUpdateCustom(custom.copy(headerScale = s))
                    StudioSelection.Lyrics -> onUpdateCustom(custom.copy(lyricScale = s))
                    is StudioSelection.CustomText -> onUpdateCustom(
                        custom.copy(customTexts = custom.customTexts.map { if (it.id == selection.id) it.copy(scale = s) else it }),
                    )
                    is StudioSelection.Sticker -> onUpdateCustom(
                        custom.copy(stickers = custom.stickers.map { if (it.id == selection.id) it.copy(scale = s) else it }),
                    )
                    StudioSelection.None -> Unit
                }
            },
            valueRange = 0.6f..1.9f,
            modifier = Modifier.width(86.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
        if (currentRotation != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable {
                        val nextRot = ((currentRotation + 15f + 45f) % 90f) - 45f
                        when (selection) {
                            is StudioSelection.CustomText -> onUpdateCustom(
                                custom.copy(customTexts = custom.customTexts.map { if (it.id == selection.id) it.copy(rotationDeg = nextRot) else it }),
                            )
                            is StudioSelection.Sticker -> onUpdateCustom(
                                custom.copy(stickers = custom.stickers.map { if (it.id == selection.id) it.copy(rotationDeg = nextRot) else it }),
                            )
                            else -> Unit
                        }
                    }
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            ) {
                Text("${currentRotation.roundToInt()}°", style = MaterialTheme.typography.labelSmall, color = Color.White)
            }
        }
        if (selection is StudioSelection.CustomText || selection is StudioSelection.Sticker) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete",
                tint = Color(0xFFEF4444),
                modifier = Modifier
                    .size(20.dp)
                    .clickable {
                        when (selection) {
                            is StudioSelection.CustomText -> onUpdateCustom(
                                custom.copy(customTexts = custom.customTexts.filterNot { it.id == selection.id }),
                            )
                            is StudioSelection.Sticker -> onUpdateCustom(
                                custom.copy(stickers = custom.stickers.filterNot { it.id == selection.id }),
                            )
                            else -> Unit
                        }
                        onClearSelection()
                    },
            )
        }
    }
}

@Composable
private fun StudioInspectorDock(
    tab: Int,
    onTabChange: (Int) -> Unit,
    allLines: List<LyricsShareLine>,
    selectedIndices: Set<Int>,
    onSelectedIndicesChange: (Set<Int>) -> Unit,
    custom: LyricsCardCustomization,
    selection: StudioSelection,
    onSelect: (StudioSelection) -> Unit,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(Color(0xFF15161D))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val tabs = listOf("Lyrics", "Style", "Add Text", "Stickers", "Presets")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEachIndexed { idx, label ->
                val active = tab == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) primary else Color.White.copy(alpha = 0.08f))
                        .clickable { onTabChange(idx) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (active) onPrimary else Color.White.copy(alpha = 0.8f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (tab) {
                0 -> StudioLyricsInspector(
                    allLines = allLines,
                    selectedIndices = selectedIndices,
                    onSelectedIndicesChange = onSelectedIndicesChange,
                    custom = custom,
                    onUpdateCustom = onUpdateCustom,
                )
                1 -> StudioStyleInspector(
                    custom = custom,
                    onUpdateCustom = onUpdateCustom,
                )
                2 -> StudioCustomTextInspector(
                    custom = custom,
                    selection = selection,
                    onSelect = onSelect,
                    onUpdateCustom = onUpdateCustom,
                )
                3 -> StudioStickersInspector(
                    custom = custom,
                    onSelect = onSelect,
                    onUpdateCustom = onUpdateCustom,
                )
                else -> StudioPresetsInspector(
                    custom = custom,
                    onUpdateCustom = onUpdateCustom,
                )
            }
        }
    }
}

@Composable
private fun StudioLyricsInspector(
    allLines: List<LyricsShareLine>,
    selectedIndices: Set<Int>,
    onSelectedIndicesChange: (Set<Int>) -> Unit,
    custom: LyricsCardCustomization,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Align:", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
        listOf(
            LyricsCardAlign.LEFT to Icons.Rounded.FormatAlignLeft,
            LyricsCardAlign.CENTER to Icons.Rounded.FormatAlignCenter,
            LyricsCardAlign.RIGHT to Icons.Rounded.FormatAlignRight,
        ).forEach { (align, icon) ->
            val active = custom.lyricAlign == align
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) primary else Color.White.copy(alpha = 0.08f))
                    .clickable { onUpdateCustom(custom.copy(lyricAlign = align)) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = align.label, tint = if (active) onPrimary else Color.White, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.width(6.dp))
        StudioChipToggle("Quotes", custom.quoteMarks) { onUpdateCustom(custom.copy(quoteMarks = !custom.quoteMarks)) }
        StudioChipToggle("Backdrop", custom.lyricPillBg) { onUpdateCustom(custom.copy(lyricPillBg = !custom.lyricPillBg)) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LyricsCardFontStyle.entries.forEach { font ->
            StudioChipToggle(font.label, custom.fontStyle == font) {
                onUpdateCustom(custom.copy(fontStyle = font))
            }
        }
    }

    if (allLines.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Quick lines:", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
            listOf(2, 4, 6).forEach { count ->
                val anchor = selectedIndices.minOrNull()?.coerceIn(0, allLines.lastIndex) ?: 0
                StudioChipToggle("$count lines", selectedIndices.size == count) {
                    val end = (anchor + count - 1).coerceAtMost(allLines.lastIndex)
                    onSelectedIndicesChange((anchor..end).toSet())
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            allLines.forEachIndexed { idx, line ->
                if (line.text.isBlank()) return@forEachIndexed
                val checked = idx in selectedIndices
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (checked) primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                        .clickable {
                            onSelectedIndicesChange(
                                if (checked && selectedIndices.size > 1) selectedIndices - idx
                                else selectedIndices + idx,
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (checked) primary else Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = line.text,
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioStyleInspector(
    custom: LyricsCardCustomization,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LyricsCardAspect.entries.forEach { aspect ->
            StudioChipToggle(aspect.label, custom.aspect == aspect) {
                onUpdateCustom(custom.copy(aspect = aspect))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LyricsCardThemeMode.entries.forEach { mode ->
            StudioChipToggle(mode.label, custom.themeMode == mode) {
                onUpdateCustom(custom.copy(themeMode = mode))
            }
        }
    }

    if (custom.themeMode == LyricsCardThemeMode.CUSTOM_COLOR) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            STUDIO_SWATCHES.forEach { argb ->
                val active = custom.customBgArgb == argb
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (active) 2.5.dp else 1.dp, Color.White, CircleShape)
                        .clickable { onUpdateCustom(custom.copy(customBgArgb = argb)) },
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Ink:", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterVertically))
        STUDIO_TEXT_COLORS.forEach { (argb, label) ->
            StudioChipToggle(label, custom.lyricTextColorArgb == argb) {
                onUpdateCustom(custom.copy(lyricTextColorArgb = argb))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StudioChipToggle("Show Header", custom.showHeader) { onUpdateCustom(custom.copy(showHeader = !custom.showHeader)) }
        StudioChipToggle("Album Art", custom.showArtwork) { onUpdateCustom(custom.copy(showArtwork = !custom.showArtwork)) }
        StudioChipToggle("Hush Mark", custom.showFooterBrand) { onUpdateCustom(custom.copy(showFooterBrand = !custom.showFooterBrand)) }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("Squircle", "Circle", "Flower", "Pill", "8-Leaf Clover", "4-Sided Cookie").forEach { shape ->
            StudioChipToggle(shape, custom.coverShapeName == shape) {
                onUpdateCustom(custom.copy(coverShapeName = shape))
            }
        }
    }
}

@Composable
private fun StudioCustomTextInspector(
    custom: LyricsCardCustomization,
    selection: StudioSelection,
    onSelect: (StudioSelection) -> Unit,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    var draftText by remember { mutableStateOf("") }
    var draftPill by remember { mutableStateOf(true) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (draftText.isEmpty()) {
                Text("Type caption, @handle, mood...", color = Color.White.copy(alpha = 0.45f), style = MaterialTheme.typography.bodySmall)
            }
            BasicTextField(
                value = draftText,
                onValueChange = { draftText = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        StudioChipToggle("Pill", draftPill) { draftPill = !draftPill }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary)
                .clickable {
                    val trimmed = draftText.trim()
                    if (trimmed.isNotEmpty()) {
                        val id = "txt_${System.nanoTime()}"
                        val item = CustomTextElement(id = id, text = trimmed, pillBg = draftPill)
                        onUpdateCustom(custom.copy(customTexts = custom.customTexts + item))
                        onSelect(StudioSelection.CustomText(id))
                        draftText = ""
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text("+ Add", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimary)
        }
    }

    custom.customTexts.forEach { item ->
        val selected = selection == StudioSelection.CustomText(item.id)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                .clickable { onSelect(StudioSelection.CustomText(item.id)) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.TextFields, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Text(item.text, color = Color.White, style = MaterialTheme.typography.bodySmall)
            }
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Remove",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(18.dp).clickable {
                    onUpdateCustom(custom.copy(customTexts = custom.customTexts.filterNot { it.id == item.id }))
                },
            )
        }
    }
}

@Composable
private fun StudioStickersInspector(
    custom: LyricsCardCustomization,
    onSelect: (StudioSelection) -> Unit,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    Text("Aesthetic Stamp Badges", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        STUDIO_BADGE_STAMPS.forEach { stamp ->
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), CircleShape)
                    .clickable {
                        val id = "stk_${System.nanoTime()}"
                        val st = StickerElement(id = id, content = stamp, isBadgeStamp = true, xFrac = 0.72f, yFrac = 0.14f)
                        onUpdateCustom(custom.copy(stickers = custom.stickers + st))
                        onSelect(StudioSelection.Sticker(id))
                    }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
            ) {
                Text(stamp, color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }
    }

    Text("Tap to place Sticker", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall)
    STUDIO_EMOJIS.chunked(6).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            row.forEach { emoji ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable {
                            val id = "stk_${System.nanoTime()}"
                            val st = StickerElement(id = id, content = emoji, isBadgeStamp = false, xFrac = 0.75f, yFrac = 0.22f)
                            onUpdateCustom(custom.copy(stickers = custom.stickers + st))
                            onSelect(StudioSelection.Sticker(id))
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(emoji, fontSize = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun StudioPresetsInspector(
    custom: LyricsCardCustomization,
    onUpdateCustom: (LyricsCardCustomization) -> Unit,
) {
    val presets = listOf(
        "Hush Classic" to custom.copy(
            themeMode = LyricsCardThemeMode.ALBUM_GRADIENT,
            lyricAlign = LyricsCardAlign.LEFT,
            fontStyle = LyricsCardFontStyle.SANS,
            headerX = 0.08f, headerY = 0.06f,
            lyricX = 0.08f, lyricY = 0.24f,
            quoteMarks = false, lyricPillBg = false, showHeader = true, showArtwork = true,
        ),
        "Centered Poster" to custom.copy(
            themeMode = LyricsCardThemeMode.VINYL_DARK,
            lyricAlign = LyricsCardAlign.CENTER,
            fontStyle = LyricsCardFontStyle.BOLD_CAPS,
            headerX = 0.20f, headerY = 0.74f,
            lyricX = 0.50f, lyricY = 0.20f,
            quoteMarks = true, lyricPillBg = false, showHeader = true, showArtwork = true,
        ),
        "Editorial Paper" to custom.copy(
            themeMode = LyricsCardThemeMode.PAPER_CREAM,
            lyricAlign = LyricsCardAlign.LEFT,
            fontStyle = LyricsCardFontStyle.SERIF,
            headerX = 0.08f, headerY = 0.76f,
            lyricX = 0.08f, lyricY = 0.14f,
            quoteMarks = true, lyricPillBg = false, showHeader = true, showArtwork = true,
        ),
        "Neon Club Story" to custom.copy(
            themeMode = LyricsCardThemeMode.NEON_MESH,
            aspect = LyricsCardAspect.STORY,
            lyricAlign = LyricsCardAlign.CENTER,
            fontStyle = LyricsCardFontStyle.MONO,
            headerX = 0.12f, headerY = 0.10f,
            lyricX = 0.50f, lyricY = 0.34f,
            quoteMarks = false, lyricPillBg = true, showHeader = true, showArtwork = true,
        ),
    )

    presets.forEach { (name, target) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .clickable { onUpdateCustom(target) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(name, color = Color.White, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            }
            Text("Apply", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
        }
    }
}

@Composable
private fun StudioChipToggle(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}

private fun launchAddToStory(
    context: Context,
    storyUri: Uri,
    topColorHex: String,
    bottomColorHex: String,
) {
    val pm = context.packageManager

    val igIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
        setDataAndType(storyUri, "image/png")
        putExtra("source_application", context.packageName)
        putExtra("top_background_color", topColorHex)
        putExtra("bottom_background_color", bottomColorHex)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    val fbIntent = Intent("com.facebook.stories.ADD_TO_STORY").apply {
        setDataAndType(storyUri, "image/png")
        putExtra("com.facebook.platform.extra.APPLICATION_ID", context.packageName)
        putExtra("top_background_color", topColorHex)
        putExtra("bottom_background_color", bottomColorHex)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    val hasIg = pm.queryIntentActivities(igIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
    val hasFb = pm.queryIntentActivities(fbIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()

    listOf("com.instagram.android", "com.facebook.katana", "com.facebook.lite").forEach { pkg ->
        runCatching { context.grantUriPermission(pkg, storyUri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    val fallbackSend = sendIntent(storyUri)

    runCatching {
        when {
            hasIg && hasFb -> {
                val chooser = Intent.createChooser(fallbackSend, "Add to Story").apply {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(igIntent, fbIntent))
                }
                context.startActivity(chooser)
            }
            hasIg -> {
                val chooser = Intent.createChooser(fallbackSend, "Add to Story").apply {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(igIntent))
                }
                context.startActivity(chooser)
            }
            hasFb -> {
                val chooser = Intent.createChooser(fallbackSend, "Add to Story").apply {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(fbIntent))
                }
                context.startActivity(chooser)
            }
            else -> {
                context.startActivity(Intent.createChooser(fallbackSend, "Add to Story"))
            }
        }
    }.onFailure {
        runCatching {
            context.startActivity(Intent.createChooser(fallbackSend, "Add to Story"))
        }
    }
}

private const val LYRICS_FILE_NAME = "lyrics.png"
private const val STORY_FILE_NAME = "lyrics-story.png"
private const val LYRICS_FILE_PREFIX = "hush-lyrics"
