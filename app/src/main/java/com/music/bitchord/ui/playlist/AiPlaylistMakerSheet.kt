package com.music.bitchord.ui.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.Surface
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
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.WatchTarget
import com.music.bitchord.ui.components.ContinuousCornerShape
import com.music.bitchord.ui.components.expressive.expressiveClickable
import com.music.bitchord.ui.theme.PixelRoundFontFamily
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

private val SUGGESTION_PROMPTS = listOf(
    "Late night R&B drive" to "Velvet Midnight",
    "10 upbeat indie & synth pop" to "Neon Pulse",
    "Songs like Blinding Lights" to "After Hours",
    "Deep focus lo-fi & ambient" to "Quiet Study",
)

private sealed interface AiChatTurn {
    val id: String

    data class UserPrompt(override val id: String, val text: String) : AiChatTurn
    data class AssistantChat(
        override val id: String,
        val message: String,
        val followUps: List<String> = emptyList(),
    ) : AiChatTurn
    data class AssistantError(override val id: String, val message: String) : AiChatTurn
    data class AssistantPlaylist(
        override val id: String,
        val prompt: String,
        val title: String,
        val comment: String = "",
        val songs: MutableList<Song>,
        val followUps: List<String> = emptyList(),
    ) : AiChatTurn
}

/** Flat, gradient-free four-point star emblem that softly spins while active. */
@Composable
private fun GeminiSparkleOrb(
    size: Dp = 36.dp,
    spinning: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val angleState = if (spinning) {
        rememberInfiniteTransition(label = "hushAiSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orbAngle",
        )
    } else null
    val sparklePath = remember { Path() }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { rotationZ = angleState?.value ?: 0f },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(r, r)
            val arm = r * 0.72f
            val waist = r * 0.20f
            sparklePath.reset()
            sparklePath.moveTo(center.x, center.y - arm)
            sparklePath.quadraticTo(center.x + waist * 0.4f, center.y - waist * 0.4f, center.x + arm, center.y)
            sparklePath.quadraticTo(center.x + waist * 0.4f, center.y + waist * 0.4f, center.x, center.y + arm)
            sparklePath.quadraticTo(center.x - waist * 0.4f, center.y + waist * 0.4f, center.x - arm, center.y)
            sparklePath.quadraticTo(center.x - waist * 0.4f, center.y - waist * 0.4f, center.x, center.y - arm)
            sparklePath.close()
            drawPath(path = sparklePath, color = primary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPlaylistMakerSheet(
    availableSongs: List<Song>,
    onDismiss: () -> Unit,
    onCreatePlaylist: (title: String, songIds: List<String>, songs: List<Song>, playImmediately: Boolean) -> Unit,
    onPlaySong: ((Song) -> Unit)? = null,
    hazeState: HazeState? = null,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var customPrompt by remember { mutableStateOf("") }
    var lastSubmittedPrompt by remember { mutableStateOf("") }
    var selectedCount by remember { mutableStateOf<Int?>(null) }
    var isGenerating by remember { mutableStateOf(false) }
    var shuffleSeed by remember { mutableIntStateOf(0) }
    var turnCounter by remember { mutableIntStateOf(0) }
    val chatTurns = remember { mutableStateListOf<AiChatTurn>() }
    val listState = rememberLazyListState()

    LaunchedEffect(chatTurns.size, isGenerating) {
        val total = chatTurns.size + if (isGenerating) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    fun submitTurn(rawInput: String, variationSeed: Int = 0, appendUserTurn: Boolean = true) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || isGenerating) return
        focusManager.clearFocus()
        lastSubmittedPrompt = trimmed
        if (appendUserTurn) {
            turnCounter += 1
            chatTurns.add(AiChatTurn.UserPrompt(id = "u_$turnCounter", text = trimmed))
            customPrompt = ""
        }

        val recentHistory = chatTurns.takeLast(8).mapNotNull { turn ->
            when (turn) {
                is AiChatTurn.UserPrompt -> "user" to turn.text
                is AiChatTurn.AssistantChat -> "assistant" to turn.message
                is AiChatTurn.AssistantPlaylist -> "assistant" to "Created playlist ${turn.title}: ${turn.songs.take(5).joinToString { it.title }}"
                is AiChatTurn.AssistantError -> null
            }
        }

        scope.launch {
            isGenerating = true
            try {
                val intent = parsePromptIntent(trimmed, selectedCount)
                val reply = withContext(Dispatchers.IO) {
                    requestAiConversation(
                        history = recentHistory,
                        prompt = trimmed,
                        requestedCount = intent.targetCount,
                        variationSeed = variationSeed,
                    )
                }

                val wantsPlaylist = when {
                    intent.explicitSongs.size >= 2 -> true
                    reply?.mode == "playlist" -> true
                    reply?.mode == "chat" -> false
                    else -> looksLikePlaylistRequest(trimmed)
                }

                if (!wantsPlaylist && reply != null && reply.reply.isNotBlank()) {
                    turnCounter += 1
                    chatTurns.add(
                        AiChatTurn.AssistantChat(
                            id = "c_$turnCounter",
                            message = reply.reply,
                            followUps = reply.followUps.ifEmpty {
                                listOf("Build a playlist from this", "Recommend 5 songs")
                            },
                        ),
                    )
                } else {
                    val outcome = withContext(Dispatchers.IO) {
                        curateSmartPlaylist(
                            intent = intent,
                            localPool = availableSongs,
                            variationSeed = variationSeed,
                            prePlanned = reply?.tracks?.takeIf { it.isNotEmpty() }?.let {
                                AiTracklistPlan(title = reply.title.ifBlank { deriveEditorialTitle(intent.cleanTopic) }, tracks = it)
                            },
                        )
                    }
                    val picked = outcome.songs.take(intent.targetCount).toMutableList()
                    val title = outcome.title.ifBlank { deriveEditorialTitle(intent.cleanTopic) }
                    turnCounter += 1
                    if (picked.isEmpty()) {
                        val fallbackChat = offlineChatFallback(trimmed)
                        chatTurns.add(
                            AiChatTurn.AssistantChat(
                                id = "c_$turnCounter",
                                message = fallbackChat.first,
                                followUps = fallbackChat.second,
                            ),
                        )
                    } else {
                        chatTurns.add(
                            AiChatTurn.AssistantPlaylist(
                                id = "a_$turnCounter",
                                prompt = trimmed,
                                title = title,
                                comment = reply?.reply.orEmpty(),
                                songs = picked,
                                followUps = reply?.followUps.orEmpty(),
                            ),
                        )
                    }
                }
            } catch (_: Throwable) {
                turnCounter += 1
                chatTurns.add(
                    AiChatTurn.AssistantError(
                        id = "e_$turnCounter",
                        message = "Unable to respond right now. Retry in a moment.",
                    ),
                )
            } finally {
                isGenerating = false
            }
        }
    }

    BackHandler(onBack = onDismiss)

    val primaryAccent = MaterialTheme.colorScheme.primary

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp),
        ) {
            // Minimal flat header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GeminiSparkleOrb(size = 28.dp, spinning = isGenerating)
                    Text(
                        text = "Hush AI",
                        fontFamily = PixelRoundFontFamily,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (lastSubmittedPrompt.isNotBlank() && !isGenerating) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    shuffleSeed += 1
                                    submitTurn(lastSubmittedPrompt, variationSeed = shuffleSeed, appendUserTurn = false)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Regenerate",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                if (chatTurns.isEmpty() && !isGenerating) {
                    item(key = "hush_ai_welcome") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = "What should we mix next?",
                                fontFamily = PixelRoundFontFamily,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SUGGESTION_PROMPTS.forEach { (promptText, labelTitle) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                width = 1.dp,
                                                color = primaryAccent.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            )
                                            .expressiveClickable {
                                                shuffleSeed = 0
                                                submitTurn(promptText)
                                            }
                                            .padding(horizontal = 15.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = labelTitle,
                                            fontFamily = PixelRoundFontFamily,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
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
                                            fontFamily = PixelRoundFontFamily,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }

                            is AiChatTurn.AssistantChat -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    GeminiSparkleOrb(size = 24.dp, spinning = false, modifier = Modifier.padding(top = 6.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(ContinuousCornerShape(18.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                        ) {
                                            Text(
                                                text = turn.message,
                                                fontFamily = PixelRoundFontFamily,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                        if (turn.followUps.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                turn.followUps.forEach { idea ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(primaryAccent.copy(alpha = 0.14f))
                                                            .clickable(enabled = !isGenerating) { submitTurn(idea) }
                                                            .padding(horizontal = 11.dp, vertical = 6.dp),
                                                    ) {
                                                        Text(
                                                            text = idea,
                                                            fontFamily = PixelRoundFontFamily,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = primaryAccent,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            is AiChatTurn.AssistantError -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    GeminiSparkleOrb(size = 24.dp, spinning = false)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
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
                                    GeminiSparkleOrb(size = 24.dp, spinning = false, modifier = Modifier.padding(top = 4.dp))
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(ContinuousCornerShape(20.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .border(
                                                1.dp,
                                                primaryAccent.copy(alpha = 0.24f),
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
                                                    fontFamily = PixelRoundFontFamily,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = if (turn.comment.isNotBlank()) turn.comment else "${trackSnapshot.size} tracks",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                                    .clickable(enabled = !isGenerating) {
                                                        shuffleSeed += 1
                                                        submitTurn(turn.prompt, variationSeed = shuffleSeed, appendUserTurn = false)
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = "Remix",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = primaryAccent,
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
                                                        .clickable(enabled = onPlaySong != null) { onPlaySong?.invoke(song) }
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

                                        if (turn.followUps.isNotEmpty()) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                turn.followUps.forEach { idea ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(CircleShape)
                                                            .background(primaryAccent.copy(alpha = 0.12f))
                                                            .clickable(enabled = !isGenerating) { submitTurn(idea) }
                                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                                    ) {
                                                        Text(
                                                            text = idea,
                                                            fontFamily = PixelRoundFontFamily,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                            color = primaryAccent,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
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
                    item(key = "hush_ai_thinking") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GeminiSparkleOrb(size = 24.dp, spinning = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                            ) {
                                Text(
                                    text = "Thinking…",
                                    fontFamily = PixelRoundFontFamily,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    submitTurn(lastSubmittedPrompt, variationSeed = shuffleSeed, appendUserTurn = false)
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

            // Flat Solid-Rim Composer Box with Bold Google Sans Input
            val inputShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(inputShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .border(
                        width = if (isGenerating || customPrompt.isNotBlank()) 1.5.dp else 1.dp,
                        color = if (isGenerating || customPrompt.isNotBlank()) primaryAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = inputShape,
                    ),
            ) {
                OutlinedTextField(
                    value = customPrompt,
                    onValueChange = { customPrompt = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = PixelRoundFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    placeholder = {
                        Text(
                            "Ask Hush AI",
                            fontFamily = PixelRoundFontFamily,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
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
                                    submitTurn(customPrompt)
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
                            submitTurn(customPrompt)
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
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** Keeps source compatibility cleanly when unused promo call sites exist. */
@Composable
fun PlaylistMakerPromoCard(
    @Suppress("UNUSED_PARAMETER") hazeState: HazeState,
    @Suppress("UNUSED_PARAMETER") onTryNow: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDismiss: () -> Unit,
) = Unit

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

private data class AiConversationResponse(
    val mode: String,
    val title: String,
    val reply: String,
    val tracks: List<String>,
    val followUps: List<String>,
)

private fun looksLikePlaylistRequest(prompt: String): Boolean {
    val p = prompt.trim().lowercase(Locale.ROOT)
    val explicitPlaylistWords = listOf(
        "playlist", "mix", "songs like", "tracks like", "songs for", "songs by",
        "tracks for", "queue", "give me", "build me", "create ", "make me",
    )
    if (explicitPlaylistWords.any { it in p }) return true
    if (Regex("\\b\\d{1,2}\\s*(songs?|tracks?|picks?)\\b").containsMatchIn(p)) return true
    val chatStarters = listOf("hi", "hello", "hey", "who ", "what ", "why ", "how ", "when ", "explain ", "tell me", "thanks")
    if (chatStarters.any { p.startsWith(it) || p == it.trim() }) return false
    return false
}

private fun offlineChatFallback(prompt: String): Pair<String, List<String>> {
    val p = prompt.lowercase(Locale.ROOT)
    return when {
        p.startsWith("hi") || p.startsWith("hello") || p.startsWith("hey") ->
            "Hey! Ask me about artists, vibes, or tell me a mood to mix together." to listOf(
                "Late night R&B drive",
                "10 upbeat synth pop",
            )
        else ->
            "Try asking about an artist, mood, or tell me to build a mix for how you feel right now." to listOf(
                "Make a playlist for $prompt",
                "Late night chill mix",
            )
    }
}

private suspend fun curateSmartPlaylist(
    intent: PromptIntent,
    localPool: List<Song>,
    variationSeed: Int,
    prePlanned: AiTracklistPlan? = null,
): CuratedPlaylistOutcome = coroutineScope {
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

    val aiDeferred = async {
        prePlanned ?: requestAiTracklistPlan(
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

    val combined = deduplicateSongs(
        songs = aiResolved + ytCurated,
        maxPerArtist = if (intent.singleArtistRequested) Int.MAX_VALUE else 2,
    ).take(intent.targetCount)

    val rawPool = if (combined.isNotEmpty()) {
        combined
    } else {
        offlineMatchedTracks(intent.cleanTopic, localPool, intent.targetCount)
    }
    val finalSongs = if (rawPool.size >= 3) {
        val anchor = rawPool.first()
        val ordered = com.music.bitchord.playback.smart.HushMusicIntelligence.rankCompatibleTracks(
            seed = anchor,
            pool = rawPool.drop(1),
            vibeHint = intent.cleanTopic,
            limit = rawPool.size - 1,
        ).map { it.song }
        listOf(anchor) + ordered
    } else {
        rawPool
    }

    val resolvedTitle = aiPlan?.title?.takeIf { it.isNotBlank() }
        ?: deriveEditorialTitle(intent.cleanTopic)

    CuratedPlaylistOutcome(
        title = resolvedTitle,
        songs = finalSongs,
    )
}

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

private fun requestAiConversation(
    history: List<Pair<String, String>>,
    prompt: String,
    requestedCount: Int,
    variationSeed: Int,
): AiConversationResponse? {
    // 1) Try Hush Music lightweight backend /api/ai/chat endpoint first
    val backendBase = "https://bitchord-67v8.onrender.com"
    val backendResp = runCatching {
        val msgs = JSONArray().apply {
            history.forEach { (role, text) ->
                put(JSONObject().apply {
                    put("role", role)
                    put("content", text)
                })
            }
            if (history.lastOrNull()?.second != prompt) {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }
        }
        val payload = JSONObject().apply {
            put("messages", msgs)
            put("count", requestedCount)
            put("variation", variationSeed)
        }.toString()

        val conn = (URL("$backendBase/api/ai/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 3500
            readTimeout = 4500
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "HushMusic/1.5")
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val rawBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            parseAiConversationJson(rawBody, prompt)
        } else {
            null
        }
    }.getOrNull()
    if (backendResp != null) return backendResp

    // 2) Small optimized fast LLM direct fallback
    val systemPrompt =
        "You are a concise, friendly music companion. Reply with ONLY valid JSON (no markdown): " +
            "If the user wants a mix or playlist, reply " +
            "{\"mode\":\"playlist\",\"title\":\"Short Title\",\"reply\":\"1 short warm sentence\",\"tracks\":[\"Song - Artist\"],\"followUps\":[\"2 short follow-up prompts\"]} " +
            "with $requestedCount real songs. " +
            "Otherwise (greeting, question, chat), reply " +
            "{\"mode\":\"chat\",\"reply\":\"Concise 1-3 sentence answer\",\"followUps\":[\"2 short next prompts\"]}."

    val fastResp = runCatching {
        val msgs = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
            })
            history.takeLast(6).forEach { (role, text) ->
                put(JSONObject().apply {
                    put("role", role)
                    put("content", text)
                })
            }
            if (history.lastOrNull()?.second != prompt) {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", prompt)
                })
            }
        }
        val payload = JSONObject().apply {
            put("model", "openai-fast")
            put("jsonMode", true)
            put("temperature", 0.65)
            put("max_tokens", 360)
            put("seed", 42 + variationSeed)
            put("messages", msgs)
        }.toString()

        val conn = (URL("https://text.pollinations.ai/openai").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5500
            readTimeout = 6500
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "HushMusic/1.5")
        }
        conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
        if (conn.responseCode in 200..299) {
            val rawBody = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }.trim()
            extractContentFromOpenAiOrRaw(rawBody)?.let { parseAiConversationJson(it, prompt) }
        } else {
            null
        }
    }.getOrNull()
    return fastResp
}

private fun parseAiConversationJson(raw: String, fallbackPrompt: String): AiConversationResponse? {
    val clean = raw.replace("```json", "").replace("```", "").trim()
    val start = clean.indexOf('{')
    val end = clean.lastIndexOf('}')
    if (start >= 0 && end > start) {
        val obj = runCatching { JSONObject(clean.substring(start, end + 1)) }.getOrNull()
        if (obj != null) {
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
            val followArr = obj.optJSONArray("followUps") ?: JSONArray()
            val followUps = buildList {
                for (i in 0 until followArr.length()) {
                    followArr.optString(i).trim().takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            val replyText = obj.optString("reply").trim()
            val mode = obj.optString("mode").trim().ifBlank { if (tracks.isNotEmpty()) "playlist" else "chat" }
            val title = obj.optString("title").trim().ifBlank { deriveEditorialTitle(cleanSearchPrompt(fallbackPrompt)) }
            return AiConversationResponse(mode = mode, title = title, reply = replyText, tracks = tracks, followUps = followUps)
        }
    }
    if (clean.isNotBlank() && !clean.startsWith("[")) {
        return AiConversationResponse(mode = "chat", title = "", reply = clean, tracks = emptyList(), followUps = emptyList())
    }
    return null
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

    val openAiResult = runCatching {
        val payload = JSONObject().apply {
            put("model", "openai-fast")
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
