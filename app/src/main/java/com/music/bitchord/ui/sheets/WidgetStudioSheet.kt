package com.music.bitchord.ui.sheets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.stats.ListeningStats
import com.music.bitchord.data.stats.ReplayPeriod
import com.music.bitchord.data.stats.ReplaySummary
import com.music.bitchord.ui.components.ContinuousCornerShape
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.widget.ClassicWidget
import com.music.bitchord.widget.LyricsWidget
import com.music.bitchord.widget.M3Widget
import com.music.bitchord.widget.MediaWidgetPill
import com.music.bitchord.widget.MediaWidgetSnapshot
import com.music.bitchord.widget.MediaWidgetSquare
import com.music.bitchord.widget.QuickMixWidget
import com.music.bitchord.widget.WrapStatsWidget
import dev.chrisbanes.haze.HazeState

enum class WidgetStyle(val label: String, val subtitle: String, val sizeHint: String) {
    MATERIAL_3("M3 Expressive", "Material You dynamic color with squircle cover", "4×1"),
    CLASSIC("Liquid Glass", "Translucent frosted glass with specular highlight", "4×2"),
    PILL("Compact Pill", "Minimalist single-row player capsule", "4×1"),
    ART_DECK("Art Deck", "Edge-to-edge album sleeve with glass transport", "2×2"),
    LYRICS("Live Lyrics", "Real-time synced lyric line with playback deck", "4×2"),
    WRAP_STATS("Hush Wrap", "Monthly listening minutes, top artist & top track", "4×2"),
    QUICK_MIX("Quick Mix", "Shuffle, Favorite & quick transport controls", "4×2"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetStudioSheet(
    onDismiss: () -> Unit,
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState? = null,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStyle by remember { mutableStateOf(WidgetStyle.MATERIAL_3) }

    val snapshot = remember { MediaWidgetSnapshot.load(context) }
    var wrapSummary by remember { mutableStateOf<ReplaySummary?>(null) }
    LaunchedEffect(Unit) {
        wrapSummary = runCatching { ListeningStats.summary(ReplayPeriod.THIS_MONTH) }.getOrNull()
    }

    val title = if (snapshot.hasTrack) snapshot.title else "Midnight Resonance"
    val artist = if (snapshot.hasTrack) snapshot.artist else "Hush Studio • Spatial Audio"
    val lyricLine = snapshot.lyricLine?.takeIf { it.isNotBlank() } ?: "“Hold the frequency while the night unfolds”"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shape = ContinuousCornerShape(32.dp),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Home Screen Widgets",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${WidgetStyle.entries.size} styles tailored for launcher & Dynamic layouts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Horizontal scrollable pill selector covering all 7 widget families
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WidgetStyle.entries, key = { it.name }) { style ->
                    val isSelected = selectedStyle == style
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                shape = CircleShape,
                            )
                            .clickable { selectedStyle = style }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Live Interactive Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9.2f)
                    .clip(ContinuousCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1A1C24), Color(0xFF101218)),
                        ),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.12f), ContinuousCornerShape(24.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    var seed = 0x9e3779b97f4a7c15uL.toLong()
                    for (i in 0 until 1200) {
                        seed = seed * 6364136223846793005L + 1442695040888963407L
                        val nx = ((seed ushr 16) and 0xFFFFL).toFloat() / 65535f
                        val ny = ((seed ushr 32) and 0xFFFFL).toFloat() / 65535f
                        drawRect(
                            color = if ((i and 1) == 0) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.045f),
                            topLeft = Offset(nx * size.width, ny * size.height),
                            size = Size(2f, 2f),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = selectedStyle,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "widget_preview",
                    ) { style ->
                        when (style) {
                            WidgetStyle.MATERIAL_3 -> WidgetPreviewM3(title, artist)
                            WidgetStyle.CLASSIC -> WidgetPreviewGlass(title, artist)
                            WidgetStyle.PILL -> WidgetPreviewPill(title, artist)
                            WidgetStyle.ART_DECK -> WidgetPreviewArtDeck(title, artist)
                            WidgetStyle.LYRICS -> WidgetPreviewLyrics(title, artist, lyricLine)
                            WidgetStyle.WRAP_STATS -> WidgetPreviewWrap(wrapSummary)
                            WidgetStyle.QUICK_MIX -> WidgetPreviewQuickMix(title, artist)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "${selectedStyle.sizeHint} · ${selectedStyle.subtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = { pinWidgetToHomeScreen(context, selectedStyle) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = ContinuousCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Add ${selectedStyle.label} to Home",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Tip: Touch & hold your launcher home screen, tap Widgets, and pick Hush Music to place or resize any of the 7 styles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WidgetPreviewM3(title: String, artist: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .height(94.dp)
            .clip(ContinuousCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), ContinuousCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(ContinuousCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.Play, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun WidgetPreviewGlass(title: String, artist: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .height(106.dp)
            .clip(ContinuousCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF262A36), Color(0xFF15171F))))
            .border(1.2.dp, Color.White.copy(alpha = 0.22f), ContinuousCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(ContinuousCornerShape(14.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF5D6A8A), Color(0xFF262C3C))))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), ContinuousCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, color = Color.White, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, color = Color.White.copy(alpha = 0.72f), overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Icon(SfIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun WidgetPreviewPill(title: String, artist: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .height(64.dp)
            .clip(CircleShape)
            .background(Color(0xFF222530))
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, color = Color.White, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.labelSmall, maxLines = 1, color = Color.White.copy(alpha = 0.65f), overflow = TextOverflow.Ellipsis)
            }
            Icon(SfIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun WidgetPreviewArtDeck(title: String, artist: String) {
    Box(
        modifier = Modifier
            .size(152.dp)
            .clip(ContinuousCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF3E4A68), Color(0xFF171A24))))
            .border(1.dp, Color.White.copy(alpha = 0.2f), ContinuousCornerShape(24.dp))
            .padding(12.dp),
    ) {
        Icon(
            SfIcons.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.size(56.dp).align(Alignment.Center),
        )
        Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(artist, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Icon(SfIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun WidgetPreviewLyrics(title: String, artist: String, lyricLine: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(ContinuousCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF262331), Color(0xFF15151C))))
            .border(1.dp, Color.White.copy(alpha = 0.16f), ContinuousCornerShape(22.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(36.dp).clip(ContinuousCornerShape(10.dp)).background(Color(0xFF3D3852)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lyrics, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(SfIcons.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = lyricLine,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF6F7FC),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WidgetPreviewWrap(summary: ReplaySummary?) {
    val minutes = summary?.minutes ?: 0L
    val plays = summary?.totalPlays ?: 0
    val topArtist = summary?.artists?.firstOrNull()?.title ?: "Explore & play in Hush"
    val topSong = summary?.songs?.firstOrNull()?.song?.title ?: "Your monthly chart fills live"
    Column(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(ContinuousCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1F2438), Color(0xFF121521))))
            .border(1.dp, Color.White.copy(alpha = 0.18f), ContinuousCornerShape(22.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.ic_hush_transparent_logo),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "HUSH WRAP · ${summary?.label?.uppercase() ?: "THIS MONTH"}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD5DDF7),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Text(
                text = "$plays plays",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFC5CEE8),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text("$minutes min listened", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(3.dp))
        Text("Top artist: $topArtist", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD4DEFA), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("Top song: $topSong", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7B3D6), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WidgetPreviewQuickMix(title: String, artist: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(ContinuousCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF28202B), Color(0xFF15121A))))
            .border(1.dp, Color.White.copy(alpha = 0.16f), ContinuousCornerShape(22.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(ContinuousCornerShape(12.dp)).background(Color(0xFF47374F)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(artist, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.68f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SfIcons.Play, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

private fun pinWidgetToHomeScreen(context: Context, style: WidgetStyle) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val providerClass = when (style) {
            WidgetStyle.MATERIAL_3 -> M3Widget::class.java
            WidgetStyle.CLASSIC -> ClassicWidget::class.java
            WidgetStyle.PILL -> MediaWidgetPill::class.java
            WidgetStyle.ART_DECK -> MediaWidgetSquare::class.java
            WidgetStyle.LYRICS -> LyricsWidget::class.java
            WidgetStyle.WRAP_STATS -> WrapStatsWidget::class.java
            WidgetStyle.QUICK_MIX -> QuickMixWidget::class.java
        }
        val provider = ComponentName(context, providerClass)

        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            val pinned = appWidgetManager.requestPinAppWidget(provider, null, null)
            if (pinned) {
                Toast.makeText(context, "Adding ${style.label} widget to Home Screen…", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Touch and hold your Home Screen to place widget", Toast.LENGTH_LONG).show()
            }
        } else {
            Toast.makeText(
                context,
                "Launcher does not support direct pinning. Touch and hold Home Screen -> Widgets -> Hush Music",
                Toast.LENGTH_LONG,
            ).show()
        }
    } else {
        Toast.makeText(
            context,
            "Touch and hold your Home Screen -> Widgets -> Hush Music to add widgets.",
            Toast.LENGTH_LONG,
        ).show()
    }
}
