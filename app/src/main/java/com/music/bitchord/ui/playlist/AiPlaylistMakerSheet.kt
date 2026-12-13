package com.music.bitchord.ui.playlist

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.WatchTarget
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.ContinuousCornerShape
import com.music.bitchord.ui.components.HushCenteredCard
import com.music.bitchord.ui.components.expressive.expressiveClickable
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private val COUNT_PRESETS: List<Int?> = listOf(null, 5, 10, 15, 20)

private val GEMINI_SPECTRUM = listOf(
    Color(0xFF4285F4),
    Color(0xFF9B72CB),
    Color(0xFFD96570),
    Color(0xFFF4B400),
    Color(0xFF34A853),
    Color(0xFF4285F4),
)

private val SUGGESTION_PROMPTS = listOf(
    "Late night R&B drive" to "Velvet Midnight Drive",
    "10 upbeat indie & synth pop" to "Neon Indie Pulse",
    "Songs like Blinding Lights" to "After Hours Synth",
    "Deep focus lo-fi & ambient" to "Quiet Study Glow",
)

private sealed interface AiChatTurn {
    val id: String

    data class UserPrompt(override val id: String, val text: String) : AiChatTurn
    data class AssistantError(override val id: String, val message: String) : AiChatTurn
    data class AssistantPlaylist(
        override val id: String,
        val prompt: String,
        val title: String,
        val songs: MutableList<Song>,
    ) : AiChatTurn
}

/**
 * Animated Gemini-style four-point star sparkle orb with fluid sweep glow.
 */
@Composable
private fun GeminiSparkleOrb(
    size: Dp = 36.dp,
    spinning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "geminiOrb")
    val angleDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (spinning) 1800 else 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "geminiSweepAngle",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (spinning) 700 else 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "geminiPulse",
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(r, r)
            val rad = angleDeg * (PI / 180.0)
            val start = Offset(
                x = center.x + (r * cos(rad)).toFloat(),
                y = center.y + (r * sin(rad)).toFloat(),
            )
            val end = Offset(
                x = center.x - (r * cos(rad)).toFloat(),
                y = center.y - (r * sin(rad)).toFloat(),
            )
            val brush = Brush.linearGradient(
                colors = listOf(Color(0xFF4285F4), Color(0xFF9B72CB), Color(0xFFD96570), Color(0xFFF4B400)),
                start = start,
                end = end,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9B72CB).copy(alpha = 0.28f), Color.Transparent),
                    center = center,
                    radius = r,
                ),
                radius = r,
                center = center,
            )
            // Classic 4-point Gemini sparkle path
            val arm = r * 0.68f
            val waist = r * 0.19f
            val path = Path().apply {
                moveTo(center.x, center.y - arm)
                quadraticTo(center.x + waist * 0.4f, center.y - waist * 0.4f, center.x + arm, center.y)
                quadraticTo(center.x + waist * 0.4f, center.y + waist * 0.4f, center.x, center.y + arm)
                quadraticTo(center.x - waist * 0.4f, center.y + waist * 0.4f, center.x - arm, center.y)
                quadraticTo(center.x - waist * 0.4f, center.y - waist * 0.4f, center.x, center.y - arm)
                close()
            }
            drawPath(path = path, brush = brush)
        }
    }
}

/**
 * Gemini-inspired conversational Playlist Maker chat box with fluid animations,
 * clickable prompt suggestions, multi-turn prompt refinement, and instant Save / Play actions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPlaylistMakerSheet(
    availableSongs: List<Song>,
    onDismiss: () -> Unit,
    onCreatePlaylist: (title: String, songIds: List<String>, songs: List<Song>, playImmediately: Boolean) -> Unit,
    hazeState: HazeState? = null,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val reduceBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var customPrompt by remember { mutableStateOf("") }
    var lastSubmittedPrompt by remember { mutableStateOf("") }
    var selectedCount by remember { mutableStateOf<Int?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var turnCounter by remember { mutableIntStateOf(0) }
    val chatTurns = remember { mutableStateListOf<AiChatTurn>() }
    val listState = rememberLazyListState()

    val shimmerTransition = rememberInfiniteTransition(label = "geminiBorderSweep")
    val borderSweepAngle by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isGenerating) 1600 else 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "borderAngle",
    )

    LaunchedEffect(chatTurns.size, isGenerating) {
        val total = chatTurns.size + if (isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    fun generatePlaylist(rawInput: String, variationSeed: Int = 0, appendUserTurn: Boolean = true) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || isGenerating) return
        focusManager.clearFocus()
        lastSubmittedPrompt = trimmed
        if (appendUserTurn) {
            turnCounter += 1
            chatTurns.add(AiChatTurn.UserPrompt(id = "u_$turnCounter", text = trimmed))
            customPrompt = ""
        }

        scope.launch {
            isGenerating = true
            try {
                val intent = parsePromptIntent(trimmed, selectedCount)
                val targetCount = intent.targetCount
                val outcome = withContext(Dispatchers.IO) {
                    curateSmartPlaylist(
                        intent = intent,
                        localPool = availableSongs,
                        variationSeed = variationSeed,
                    )
                }
                val picked = outcome.songs.take(targetCount).toMutableList()
                val title = outcome.title.ifBlank { deriveEditorialTitle(intent.cleanTopic) }
                turnCounter += 1
                if (picked.isEmpty()) {
                    chatTurns.add(
                        AiChatTurn.AssistantError(
                            id = "e_$turnCounter",
                            message = "No close tracks matched \"$trimmed\". Try naming an artist, mood, or track.",
                        ),
                    )
                } else {
                    chatTurns.add(
                        AiChatTurn.AssistantPlaylist(
                            id = "a_$turnCounter",
                            prompt = trimmed,
                            title = title,
                            songs = picked,
                        ),
                    )
                }
            } catch (_: Throwable) {
                turnCounter += 1
                chatTurns.add(
                    AiChatTurn.AssistantError(
                        id = "e_$turnCounter",
                        message = "Unable to curate right now. Check your connection and retry.",
                    ),
                )
            } finally {
                isGenerating = false
            }
        }
    }

    HushCenteredCard(
        onDismiss = onDismiss,
        hazeState = hazeState,
        reduceBlur = reduceBlur,
        title = "Hush AI Studio",
        subtitle = "Gemini-Powered Conversational Curation",
        maxWidth = 420.dp,
        maxHeight = 640.dp,
        headerEnd = if (lastSubmittedPrompt.isNotBlank() && !isGenerating) {
            {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                        .clickable {
                            shuffleSeed += 1
                            generatePlaylist(lastSubmittedPrompt, variationSeed = shuffleSeed, appendUserTurn = false)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Regenerate",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            // Conversational Chat Canvas
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 260.dp, max = 390.dp)
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 6.dp),
            ) {
                if (chatTurns.isEmpty() && !isGenerating) {
                    item(key = "gemini_welcome") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                GeminiSparkleOrb(size = 38.dp, spinning = false)
                                Column {
                                    Text(
                                        text = "What should we play next?",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Describe a mood, artist, activity, or seed track.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Text(
                                text = "TRY A SUGGESTION",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SUGGESTION_PROMPTS.forEach { (promptText, labelTitle) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(16.dp),
                                            )
                                            .expressiveClickable {
                                                shuffleSeed = 0
                                                generatePlaylist(promptText)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = labelTitle,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "\"$promptText\"",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(chatTurns, key = { it.id }) { turn ->
                        when (turn) {
                            is AiChatTurn.UserPrompt -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = 20.dp,
                                                    topEnd = 6.dp,
                                                    bottomStart = 20.dp,
                                                    bottomEnd = 20.dp,
                                                ),
                                            )
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = turn.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }

                            is AiChatTurn.AssistantError -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    GeminiSparkleOrb(size = 26.dp, spinning = false)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                                            .padding(12.dp),
                                    ) {
                                        Text(
                                            text = turn.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }

                            is AiChatTurn.AssistantPlaylist -> {
                                val trackSnapshot = remember { mutableStateListOf<Song>().apply { addAll(turn.songs) } }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    GeminiSparkleOrb(size = 26.dp, spinning = false, modifier = Modifier.padding(top = 4.dp))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(ContinuousCornerShape(20.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                                ContinuousCornerShape(20.dp),
                                            )
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = turn.title,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${trackSnapshot.size} curated tracks",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .clickable(enabled = !isGenerating) {
                                                        shuffleSeed += 1
                                                        generatePlaylist(turn.prompt, variationSeed = shuffleSeed, appendUserTurn = false)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = "Remix",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            trackSnapshot.forEachIndexed { idx, song ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(ContinuousCornerShape(12.dp))
                                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.85f))
                                                        .padding(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    AsyncImage(
                                                        model = song.thumbnailUrl,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(ContinuousCornerShape(8.dp)),
                                                    )
                                                    Spacer(Modifier.width(9.dp))
                                                    Column(Modifier.weight(1f)) {
                                                        Text(
                                                            text = song.title,
                                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                        Text(
                                                            text = song.artist,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { trackSnapshot.removeAt(idx) },
                                                        modifier = Modifier.size(26.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Remove",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                                    .expressiveClickable(enabled = trackSnapshot.isNotEmpty()) {
                                                        onCreatePlaylist(
                                                            turn.title,
                                                            trackSnapshot.map { it.videoId },
                                                            trackSnapshot.toList(),
                                                            false,
                                                        )
                                                        onDismiss()
                                                    }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Icon(Icons.Rounded.Save, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                                                    Text("Save", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .expressiveClickable(enabled = trackSnapshot.isNotEmpty()) {
                                                        onCreatePlaylist(
                                                            turn.title,
                                                            trackSnapshot.map { it.videoId },
                                                            trackSnapshot.toList(),
                                                            true,
                                                        )
                                                        onDismiss()
                                                    }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                                                    Text("Save & Play", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onPrimary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isGenerating) {
                    item(key = "gemini_thinking") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GeminiSparkleOrb(size = 28.dp, spinning = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF4285F4).copy(alpha = 0.16f),
                                                Color(0xFF9B72CB).copy(alpha = 0.14f),
                                                Color(0xFFD96570).copy(alpha = 0.10f),
                                            ),
                                        ),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Thinking & matching tracks across Hush...",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Compact Track Count Selector Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                item {
                    Text(
                        text = "Tracks",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 2.dp),
                    )
                }
                items(COUNT_PRESETS) { count ->
                    val selected = selectedCount == count
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable {
                                selectedCount = count
                                if (lastSubmittedPrompt.isNotBlank() && !isGenerating) {
                                    generatePlaylist(lastSubmittedPrompt, variationSeed = shuffleSeed, appendUserTurn = false)
                                }
                            }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (count == null) "Auto" else "$count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Animated Gemini Input Box with Subtle Multi-Stop Sweep Rim
            val radSweep = borderSweepAngle * (PI / 180.0)
            val inputShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(inputShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = if (isGenerating || customPrompt.isNotBlank()) 1.5.dp else 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF4285F4).copy(alpha = 0.72f),
                                Color(0xFF9B72CB).copy(alpha = 0.72f),
                                Color(0xFFD96570).copy(alpha = 0.65f),
                                Color(0xFFF4B400).copy(alpha = 0.65f),
                            ),
                            start = Offset(
                                (150 * cos(radSweep)).toFloat(),
                                (150 * sin(radSweep)).toFloat(),
                            ),
                            end = Offset(
                                (150 * cos(radSweep + PI)).toFloat(),
                                (150 * sin(radSweep + PI)).toFloat(),
                            ),
                        ),
                        shape = inputShape,
                    ),
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    placeholder = {
                        Text(
                            "Ask Hush AI for any mood, artist, or mix...",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    trailingIcon = {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (customPrompt.isNotBlank()) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                )
                                .expressiveClickable(enabled = customPrompt.isNotBlank() && !isGenerating) {
                                    shuffleSeed = 0
                                    generatePlaylist(customPrompt)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(
                                    imageVector = if (customPrompt.isNotBlank()) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.AutoAwesome,
                                    contentDescription = "Ask Hush AI",
                                    tint = if (customPrompt.isNotBlank()) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            shuffleSeed = 0
                            generatePlaylist(customPrompt)
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = inputShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                    ),
                    singleLine = true,
                )
            }
        }
    }
}

/**
 * Centered promo shown occasionally (once every 15 launches) highlighting Playlist Maker.
 */
@Composable
fun PlaylistMakerPromoCard(
    hazeState: HazeState,
    onTryNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val reduceBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    HushCenteredCard(
        onDismiss = onDismiss,
        hazeState = hazeState,
        reduceBlur = reduceBlur,
        title = "Playlist Maker",
        subtitle = "Hush Tip",
        maxWidth = 356.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Build a curated playlist for any mood, artist mix, similar track, or exact song count in seconds.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Not Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onTryNow),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Try Now",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

private data class PromptIntent(
    val rawPrompt: String,
    val cleanTopic: String,
    val explicitSongs: List<String>,
    val likeSeed: String?,
    val artistHint: String?,
    val targetCount: Int,
    val singleArtistRequested: Boolean,
)

private data class CuratedPlaylistOutcome(
    val title: String,
    val songs: List<Song>,
)

private data class AiTracklistPlan(
    val title: String,
    val tracks: List<String>,
)

private fun parsePromptIntent(prompt: String, selectedCount: Int?): PromptIntent {
    val explicitCount = parseRequestedTrackCount(prompt) ?: selectedCount
    val explicitSongs = parseExplicitSongQueries(prompt)
    val likeSeed = parseSimilaritySeed(prompt)
    val artistHint = parseArtistHint(prompt)
    val cleanTopic = cleanSearchPrompt(prompt)
    val singleArtist = artistHint != null &&
        !prompt.contains(',') &&
        !prompt.contains(" and ", ignoreCase = true) &&
        !prompt.contains('&')
    val count = explicitCount ?: when {
        explicitSongs.size >= 2 -> explicitSongs.size.coerceAtMost(30)
        else -> 10
    }
    return PromptIntent(
        rawPrompt = prompt,
        cleanTopic = cleanTopic,
        explicitSongs = explicitSongs,
        likeSeed = likeSeed,
        artistHint = artistHint,
        targetCount = count,
        singleArtistRequested = singleArtist,
    )
}

private fun parseRequestedTrackCount(prompt: String): Int? {
    val match = Regex("\\b(\\d{1,2})\\s*(?:songs?|tracks?|tunes?|picks?)\\b", RegexOption.IGNORE_CASE)
        .find(prompt)
        ?: Regex("^\\s*(?:top|best|give\\s+me|make\\s+me|create|build)?\\s*(\\d{1,2})\\b", RegexOption.IGNORE_CASE)
            .find(prompt)
    val count = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return null
    return count.coerceIn(1, 30)
}

private fun parseExplicitSongQueries(prompt: String): List<String> {
    if (!prompt.contains(',') && !prompt.contains('\n') && !prompt.contains(';')) return emptyList()
    return prompt.split(',', '\n', ';')
        .map { it.trim() }
        .filter { it.length >= 2 }
        .distinct()
}

private fun parseSimilaritySeed(prompt: String): String? {
    val match = Regex(
        "(?:songs?|tracks?|music|vibes?|something)\\s+(?:like|similar\\s+to)\\s+(.+)$",
        RegexOption.IGNORE_CASE,
    ).find(prompt.trim())
        ?: Regex("^(?:like|similar\\s+to)\\s+(.+)$", RegexOption.IGNORE_CASE).find(prompt.trim())
    return match?.groupValues?.getOrNull(1)
        ?.replace(Regex("\\b\\d{1,2}\\s*(?:songs?|tracks?)\\b", RegexOption.IGNORE_CASE), "")
        ?.trim()
        ?.takeIf { it.length >= 2 }
}

private fun parseArtistHint(prompt: String): String? {
    val byMatch = Regex("\\b(?:by|from)\\s+([\\p{L}0-9 .&'-]{2,40})$", RegexOption.IGNORE_CASE)
        .find(prompt.trim())
        ?: Regex("^([\\p{L}0-9 .&'-]{2,36})\\s+(?:songs?|tracks?|mix|essentials?|hits|playlist)$", RegexOption.IGNORE_CASE)
            .find(cleanSearchPrompt(prompt).trim())
    val candidate = byMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val genericWords = setOf(
        "chill", "sad", "happy", "workout", "gym", "study", "focus", "sleep", "party",
        "night", "late night", "morning", "roadtrip", "hindi", "english", "pop", "rock",
        "jazz", "hip hop", "rap", "lofi", "lo-fi", "r&b", "indie", "phonk", "bollywood",
        "punjabi", "romantic", "90s", "80s", "2000s",
    )
    if (candidate.lowercase(Locale.ROOT) in genericWords) return null
    return candidate.takeIf { it.length >= 2 }
}

private fun cleanSearchPrompt(prompt: String): String {
    return prompt
        .replace(Regex("\\b\\d{1,2}\\s*(?:songs?|tracks?|tunes?|picks?)\\b", RegexOption.IGNORE_CASE), " ")
        .replace(
            Regex(
                "^(?:please\\s+)?(?:make|create|build|generate|give|curate|find)\\s+(?:me\\s+)?(?:a\\s+)?(?:playlist\\s+)?(?:of|for|with|about)?\\s*",
                RegexOption.IGNORE_CASE,
            ),
            "",
        )
        .replace(Regex("\\b(?:playlist|tracks?|songs?)\\b", RegexOption.IGNORE_CASE), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { prompt.trim() }
}

private fun deriveEditorialTitle(topic: String): String {
    val words = topic.replace(',', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
        .split(' ')
        .filter { it.isNotBlank() }
        .take(4)
    if (words.isEmpty()) return "Custom Playlist"
    return words.joinToString(" ") { w ->
        w.replaceFirstChar { c -> if (c.isLowerCase()) c.titlecase(Locale.getDefault()) else c.toString() }
    }
}

private suspend fun curateSmartPlaylist(
    intent: PromptIntent,
    localPool: List<Song>,
    variationSeed: Int,
): CuratedPlaylistOutcome = coroutineScope {
    // 1) Explicit comma/newline separated song list: resolve each named song cleanly
    if (intent.explicitSongs.size >= 2) {
        val exactTracks = resolveTrackQueries(
            queries = intent.explicitSongs.take(intent.targetCount),
            localPool = localPool,
        )
        val deduped = deduplicateSongs(exactTracks, maxPerArtist = Int.MAX_VALUE).take(intent.targetCount)
        return@coroutineScope CuratedPlaylistOutcome(
            title = deriveEditorialTitle(intent.cleanTopic),
            songs = deduped,
        )
    }

    // 2) Run Neural Curator + YouTube Music Multi-Strategy Discovery in parallel!
    val aiDeferred = async {
        requestAiTracklistPlan(
            prompt = intent.rawPrompt,
            requestedCount = intent.targetCount,
            variationSeed = variationSeed,
        )
    }
    val ytMusicDeferred = async {
        curateFromYtMusic(
            intent = intent,
            variationSeed = variationSeed,
        )
    }

    val aiPlan = aiDeferred.await()
    val aiResolved = if (aiPlan != null && aiPlan.tracks.isNotEmpty()) {
        resolveTrackQueries(
            queries = aiPlan.tracks.take(intent.targetCount + 4),
            localPool = localPool,
        )
    } else {
        emptyList()
    }

    val ytCurated = ytMusicDeferred.await()

    // Merge real AI-resolved tracks first, supplemented seamlessly by YouTube Music curated tracks
    val combined = deduplicateSongs(
        songs = aiResolved + ytCurated,
        maxPerArtist = if (intent.singleArtistRequested) Int.MAX_VALUE else 2,
    ).take(intent.targetCount)

    // Only if ALL network searches returned nothing (e.g. completely offline), inspect exact topic matches offline
    val finalSongs = if (combined.isNotEmpty()) {
        combined
    } else {
        offlineMatchedTracks(intent.cleanTopic, localPool, intent.targetCount)
    }

    val resolvedTitle = aiPlan?.title?.takeIf { it.isNotBlank() }
        ?: deriveEditorialTitle(intent.cleanTopic)

    CuratedPlaylistOutcome(
        title = resolvedTitle,
        songs = finalSongs,
    )
}

/**
 * Genuine YouTube Music Curation Engine:
 * Combines curated YTM Playlists, Song Similarity Radio (RDAMVM), Artist catalogues,
 * and direct track searches so prompts ALWAYS return real genre/mood/artist tracks.
 */
private suspend fun curateFromYtMusic(
    intent: PromptIntent,
    variationSeed: Int,
): List<Song> = coroutineScope {
    val collected = mutableListOf<Song>()
    val cleanQuery = intent.cleanTopic

    // Strategy A: Acoustic similarity radio when prompt says "like <Song>"
    val radioDeferred = async {
        val seedQuery = intent.likeSeed ?: return@async emptyList<Song>()
        val seedResults = YtMusicRepository.search(seedQuery, SearchFilter.SONGS)
            .getOrDefault(emptyList())
            .mapNotNull { it.asSong() }
        val seed = seedResults.firstOrNull() ?: return@async emptyList<Song>()
        val radio = YtMusicRepository.watchQueue(
            WatchTarget(playlistId = "RDAMVM${seed.videoId}", videoId = seed.videoId),
        ).getOrDefault(emptyList())
        if (radio.isNotEmpty()) (listOf(seed) + radio).distinctBy { it.videoId } else seedResults
    }

    // Strategy B: Curated YouTube Music Playlists (best for moods/eras/genres/vibes)
    val playlistsDeferred = async {
        val playlistItems = YtMusicRepository.search(cleanQuery, SearchFilter.PLAYLISTS)
            .getOrDefault(emptyList())
            .filterIsInstance<SearchResult.Browse>()
            .map { it.item }
            .filter { it.type == BrowseType.PLAYLIST }

        if (playlistItems.isEmpty()) return@async emptyList<Song>()

        val startIdx = if (playlistItems.size > 1) variationSeed % minOf(3, playlistItems.size) else 0
        val rotated = playlistItems.drop(startIdx) + playlistItems.take(startIdx)
        val topPlaylists = rotated.take(3)

        val tracksPerPlaylist = topPlaylists.map { pl ->
            async {
                val id = pl.browseId.removePrefix("VL")
                val watchAudio = YtMusicRepository.playlistAsAudio(id).getOrDefault(emptyList())
                if (watchAudio.isNotEmpty()) {
                    watchAudio
                } else {
                    YtMusicRepository.browseSongs(pl.browseId).getOrNull()?.songs.orEmpty()
                }
            }
        }.awaitAll()

        // Interleave across the curated playlists so the result blends multiple curators
        interleaveLists(tracksPerPlaylist)
    }

    // Strategy C: Artist catalogue when an artist is named
    val artistDeferred = async {
        val hint = intent.artistHint ?: return@async emptyList<Song>()
        val artistBrowse = YtMusicRepository.search(hint, SearchFilter.ARTISTS)
            .getOrDefault(emptyList())
            .filterIsInstance<SearchResult.Browse>()
            .firstOrNull { it.item.type == BrowseType.ARTIST }
            ?.item
        val page = artistBrowse?.let { YtMusicRepository.artistPage(it.browseId).getOrNull() }
        val pageSongs = page?.songs.orEmpty()
        val extraFromMore = page?.moreSongsBrowseId?.let { id ->
            YtMusicRepository.allSongs(id).getOrNull().orEmpty()
        }.orEmpty()
        val songHits = YtMusicRepository.search(hint, SearchFilter.SONGS)
            .getOrDefault(emptyList())
            .mapNotNull { it.asSong() }
        (pageSongs + extraFromMore + songHits).distinctBy { it.videoId }
    }

    // Strategy D: Mixed/All Search + Direct Song Search
    val directSongsDeferred = async {
        val songSearch = YtMusicRepository.search(cleanQuery, SearchFilter.SONGS)
            .getOrDefault(emptyList())
            .mapNotNull { it.asSong() }
        val allSearch = YtMusicRepository.search(cleanQuery, SearchFilter.ALL)
            .getOrDefault(emptyList())
            .mapNotNull { it.asSong() }
        (allSearch + songSearch).distinctBy { it.videoId }
    }

    val radioTracks = radioDeferred.await()
    val playlistTracks = playlistsDeferred.await()
    val artistTracks = artistDeferred.await()
    val directTracks = directSongsDeferred.await()

    if (intent.likeSeed != null) collected += radioTracks
    if (intent.artistHint != null) collected += artistTracks
    collected += playlistTracks
    collected += directTracks

    if (variationSeed > 0 && collected.size > intent.targetCount) {
        val offset = (variationSeed * 3) % (collected.size - 1).coerceAtLeast(1)
        val rotated = collected.drop(offset) + collected.take(offset)
        rotated
    } else {
        collected
    }
}

private fun SearchResult.asSong(): Song? = when (this) {
    is SearchResult.TopTrack -> song
    is SearchResult.Track -> song
    is SearchResult.Browse -> null
}

private fun <T> interleaveLists(lists: List<List<T>>): List<T> {
    val maxLen = lists.maxOfOrNull { it.size } ?: return emptyList()
    val out = ArrayList<T>()
    for (i in 0 until maxLen) {
        for (list in lists) {
            if (i < list.size) out += list[i]
        }
    }
    return out
}

private fun deduplicateSongs(songs: List<Song>, maxPerArtist: Int): List<Song> {
    val seenIds = HashSet<String>()
    val seenKeys = HashSet<String>()
    val artistCounts = HashMap<String, Int>()
    val chosen = ArrayList<Song>()
    val overflow = ArrayList<Song>()

    for (song in songs) {
        if (song.videoId.isBlank() || !seenIds.add(song.videoId)) continue
        val titleKey = song.title.lowercase(Locale.ROOT)
            .replace(Regex("\\([^)]*\\)|\\[[^]]*\\]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val artistKey = song.artist.lowercase(Locale.ROOT)
            .split(',', '&', '·')
            .firstOrNull()
            ?.trim()
            .orEmpty()
        if (!seenKeys.add("$titleKey|$artistKey")) continue

        val count = artistCounts.getOrDefault(artistKey, 0)
        if (artistKey.isBlank() || count < maxPerArtist) {
            chosen += song
            if (artistKey.isNotBlank()) artistCounts[artistKey] = count + 1
        } else {
            overflow += song
        }
    }
    return chosen + overflow
}

private fun offlineMatchedTracks(topic: String, localPool: List<Song>, limit: Int): List<Song> {
    val tokens = topic.lowercase(Locale.ROOT)
        .split(Regex("[\\s,;:.\\-_/()\\[\\]]+"))
        .filter { it.length > 2 }
    if (tokens.isEmpty()) return emptyList()
    return localPool.mapNotNull { song ->
        val haystack = "${song.title} ${song.artist} ${song.albumName.orEmpty()}".lowercase(Locale.ROOT)
        val hits = tokens.count { it in haystack }
        if (hits > 0) song to hits else null
    }
        .sortedByDescending { it.second }
        .take(limit)
        .map { it.first }
}

private fun requestAiTracklistPlan(
    prompt: String,
    requestedCount: Int,
    variationSeed: Int,
): AiTracklistPlan? {
    val systemPrompt =
        "You are an expert music curator. Reply with ONLY valid raw JSON (no markdown fences) matching: " +
            "{\"title\":\"Short Playlist Title\",\"tracks\":[\"Song Name - Artist Name\"]}. " +
            "List EXACTLY $requestedCount real, well-known songs matching the user prompt" +
            if (variationSeed > 0) " (fresh variation #$variationSeed)." else "."

    // 1) OpenAI-compatible POST endpoint
    val openAiResult = runCatching {
        val payload = JSONObject().apply {
            put("model", "openai")
            put("jsonMode", true)
            put("seed", 42 + variationSeed)
            val msgs = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }
            put("messages", msgs)
        }.toString()

        val conn = (URL("https://text.pollinations.ai/openai").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 6500
            readTimeout = 7500
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "HushMusic/1.0")
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val rawBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            extractContentFromOpenAiOrRaw(rawBody)?.let { parseAiResponseText(it, prompt) }
        } else {
            null
        }
    }.getOrNull()
    if (openAiResult != null && openAiResult.tracks.isNotEmpty()) return openAiResult

    // 2) Legacy / GET Pollinations fallback
    return runCatching {
        val encoded = URLEncoder.encode("$systemPrompt User request: $prompt", "UTF-8")
        val url = URL("https://text.pollinations.ai/$encoded?json=true&seed=${42 + variationSeed}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6500
            readTimeout = 7500
            setRequestProperty("User-Agent", "HushMusic/1.0")
        }
        if (conn.responseCode !in 200..299) return@runCatching null
        val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
        parseAiResponseText(raw, prompt)
    }.getOrNull()
}

private fun extractContentFromOpenAiOrRaw(raw: String): String? {
    if (raw.isBlank()) return null
    val asObj = runCatching { JSONObject(raw) }.getOrNull()
    val choices = asObj?.optJSONArray("choices")
    if (choices != null && choices.length() > 0) {
        val msg = choices.optJSONObject(0)?.optJSONObject("message")?.optString("content")
        if (!msg.isNullOrBlank()) return msg.trim()
    }
    return raw
}

private fun parseAiResponseText(raw: String, fallbackPrompt: String): AiTracklistPlan? {
    val clean = raw
        .replace("```json", "")
        .replace("```", "")
        .trim()
    val jsonStart = clean.indexOf('{')
    val jsonEnd = clean.lastIndexOf('}')
    if (jsonStart >= 0 && jsonEnd > jsonStart) {
        val obj = runCatching { JSONObject(clean.substring(jsonStart, jsonEnd + 1)) }.getOrNull()
        if (obj != null) {
            val title = obj.optString("title").trim()
            val arr = obj.optJSONArray("tracks") ?: obj.optJSONArray("songs") ?: JSONArray()
            val tracks = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.opt(i)
                    when (item) {
                        is String -> item.trim().takeIf { it.isNotBlank() }?.let(::add)
                        is JSONObject -> {
                            val t = item.optString("title").ifBlank { item.optString("song") }
                            val a = item.optString("artist")
                            if (t.isNotBlank()) add(if (a.isNotBlank()) "$t - $a" else t)
                        }
                    }
                }
            }
            if (tracks.isNotEmpty()) return AiTracklistPlan(title = title, tracks = tracks)
        }
    }

    val arrStart = clean.indexOf('[')
    val arrEnd = clean.lastIndexOf(']')
    if (arrStart >= 0 && arrEnd > arrStart) {
        val arr = runCatching { JSONArray(clean.substring(arrStart, arrEnd + 1)) }.getOrNull()
        if (arr != null) {
            val tracks = buildList {
                for (i in 0 until arr.length()) {
                    val entry = arr.optString(i).trim()
                    if (entry.isNotBlank()) add(entry)
                }
            }
            if (tracks.isNotEmpty()) {
                return AiTracklistPlan(title = deriveEditorialTitle(cleanSearchPrompt(fallbackPrompt)), tracks = tracks)
            }
        }
    }

    val lines = clean.lineSequence()
        .map { it.replace(Regex("^\\s*\\d+[.)\\s-]+"), "").trim(' ', '"', '\'', '-', '•') }
        .filter { it.length >= 4 && !it.startsWith("{") && !it.startsWith("}") && " - " in it }
        .toList()
    return if (lines.isNotEmpty()) {
        AiTracklistPlan(title = deriveEditorialTitle(cleanSearchPrompt(fallbackPrompt)), tracks = lines)
    } else {
        null
    }
}

private suspend fun resolveTrackQueries(
    queries: List<String>,
    localPool: List<Song>,
): List<Song> = coroutineScope {
    queries.map { query ->
        async {
            findBestSongMatch(query, localPool)
        }
    }.awaitAll().filterNotNull()
}

private suspend fun findBestSongMatch(query: String, localPool: List<Song>): Song? {
    val parts = query.split(" - ", " by ", limit = 2).map { it.trim() }
    val wantTitle = parts.firstOrNull().orEmpty().lowercase(Locale.ROOT)
    val wantArtist = parts.getOrNull(1).orEmpty().lowercase(Locale.ROOT)

    fun scoreMatch(song: Song): Int {
        val title = song.title.lowercase(Locale.ROOT)
        val artist = song.artist.lowercase(Locale.ROOT)
        var s = 0
        if (wantTitle.isNotBlank()) {
            if (title == wantTitle) s += 14
            else if (title.contains(wantTitle) || wantTitle.contains(title)) s += 8
            else {
                val words = wantTitle.split(' ').filter { it.length > 2 }
                s += words.count { it in title } * 2
            }
        }
        if (wantArtist.isNotBlank()) {
            if (artist.contains(wantArtist) || wantArtist.contains(artist)) s += 10
            else {
                val words = wantArtist.split(' ').filter { it.length > 2 }
                s += words.count { it in artist } * 2
            }
        }
        return s
    }

    val localExact = localPool
        .map { it to scoreMatch(it) }
        .filter { it.second >= 18 }
        .maxByOrNull { it.second }
        ?.first
    if (localExact != null) return localExact

    val cleanQuery = query.replace(" - ", " ").trim()
    val results = YtMusicRepository.search(cleanQuery, SearchFilter.SONGS)
        .getOrDefault(emptyList())
        .mapNotNull { it.asSong() }
        .ifEmpty {
            YtMusicRepository.search(cleanQuery, SearchFilter.ALL)
                .getOrDefault(emptyList())
                .mapNotNull { it.asSong() }
        }

    if (results.isEmpty()) return null
    return results.maxByOrNull { scoreMatch(it) } ?: results.first()
}
