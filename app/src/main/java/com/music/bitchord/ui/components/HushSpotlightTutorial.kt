package com.music.bitchord.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.composed
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeState

object SpotlightAnchorIds {
    const val PLAYLIST_MAKER = "playlist_maker"
    const val TOP_ACCOUNT = "top_account"
    const val BOTTOM_BAR = "bottom_bar"
    const val MINI_PLAYER = "mini_player"
}

@Stable
class SpotlightAnchorRegistry {
    val anchors = mutableStateMapOf<String, Rect>()

    fun update(id: String, rect: Rect) {
        if (rect.width > 0f && rect.height > 0f && anchors[id] != rect) {
            anchors[id] = rect
        }
    }

    fun resolve(ids: List<String>): Rect? = ids.firstNotNullOfOrNull { anchors[it] }
}

val LocalSpotlightAnchors = staticCompositionLocalOf<SpotlightAnchorRegistry?> { null }

fun Modifier.spotlightAnchor(id: String): Modifier = composed {
    val registry = LocalSpotlightAnchors.current
    if (registry == null) {
        this
    } else {
        onGloballyPositioned { coords ->
            if (coords.isAttached) {
                registry.update(id, coords.boundsInRoot())
            }
        }
    }
}

private data class SpotlightStep(
    val title: String,
    val subtitle: String,
    val description: String,
    val gestureHint: String,
    val icon: ImageVector,
    val accent: Color,
    val anchorIds: List<String>,
    val paddingDp: Float,
    val cornerDp: Float,
)

/**
 * Interactive 4-step Spotlight Blur Tutorial shown once after onboarding or
 * whenever re-launched via "Restart Tutorial" in Settings.
 * Anchors directly onto live UI element bounds via [LocalSpotlightAnchors]
 * so cutouts stay pixel-accurate across screen sizes and visual modes.
 */
@Composable
fun HushSpotlightTutorial(
    hazeState: HazeState?,
    onComplete: () -> Unit,
    onOpenTips: (() -> Unit)? = null,
) {
    BackHandler(enabled = true) { onComplete() }

    val primary = MaterialTheme.colorScheme.primary
    val darkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val anchorRegistry = LocalSpotlightAnchors.current
    val density = LocalDensity.current

    val steps = remember(primary) {
        listOf(
            SpotlightStep(
                title = "Playlist Maker",
                subtitle = "Exact Custom Playlists",
                description = "Tap the Playlist Maker icon in the top bar to curate exact songs, artists, or custom track counts in seconds.",
                gestureHint = "Top-right toolbar · Available on Home",
                icon = Icons.Rounded.AutoAwesome,
                accent = primary,
                anchorIds = listOf(SpotlightAnchorIds.PLAYLIST_MAKER),
                paddingDp = 6f,
                cornerDp = 22f,
            ),
            SpotlightStep(
                title = "Player, Lyrics & Cards",
                subtitle = "Swipe Up, Tap Cover & Share",
                description = "Open the player from the bottom dock to view live song gradients, tap cover art for synced lyrics, or export a Lyrics Card.",
                gestureHint = "Tap Dock or Swipe Up · Tap Cover -> Lyrics",
                icon = Icons.Rounded.Lyrics,
                accent = primary,
                anchorIds = listOf(SpotlightAnchorIds.MINI_PLAYER, SpotlightAnchorIds.BOTTOM_BAR),
                paddingDp = 6f,
                cornerDp = 24f,
            ),
            SpotlightStep(
                title = "Remix Studio & 2-Deck Mix",
                subtitle = "Live Speed, Pitch, EQ & Export",
                description = "Inside the player controls, open Remix Studio to adjust tempo and pitch, blend a second live track on Deck B, or save locally as WAV.",
                gestureHint = "Player Controls -> Remix · Auto-resets per track",
                icon = Icons.Rounded.Tune,
                accent = primary,
                anchorIds = listOf(SpotlightAnchorIds.MINI_PLAYER, SpotlightAnchorIds.BOTTOM_BAR),
                paddingDp = 6f,
                cornerDp = 24f,
            ),
            SpotlightStep(
                title = "Appearance Modes & Settings",
                subtitle = "Liquid Glass · Material · Retro",
                description = "Tap your profile badge to switch between Liquid Glass, Material 3 Expressive, and Retro Vinyl & Reel, or rotate for StandBy clock.",
                gestureHint = "Top-right Profile -> Settings · Rotate for StandBy",
                icon = Icons.Rounded.Schedule,
                accent = primary,
                anchorIds = listOf(SpotlightAnchorIds.TOP_ACCOUNT),
                paddingDp = 6f,
                cornerDp = 22f,
            ),
        )
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val step = steps[currentStep.coerceIn(0, steps.lastIndex)]

    var overlayRootOffset by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(Size.Zero) }
    val rawTarget = anchorRegistry?.resolve(step.anchorIds)
    val padPx = with(density) { step.paddingDp.dp.toPx() }
    val resolvedTarget = remember(rawTarget, overlayRootOffset, overlaySize, padPx) {
        val r = rawTarget ?: return@remember null
        if (overlaySize.width <= 0f || overlaySize.height <= 0f) return@remember null
        val localLeft = (r.left - overlayRootOffset.x - padPx).coerceIn(8f, overlaySize.width - 24f)
        val localTop = (r.top - overlayRootOffset.y - padPx).coerceIn(8f, overlaySize.height - 24f)
        val localRight = (r.right - overlayRootOffset.x + padPx).coerceIn(localLeft + 24f, overlaySize.width - 8f)
        val localBottom = (r.bottom - overlayRootOffset.y + padPx).coerceIn(localTop + 24f, overlaySize.height - 8f)
        Rect(localLeft, localTop, localRight, localBottom)
    }

    val targetAlpha by animateFloatAsState(
        targetValue = if (resolvedTarget != null) 1f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "holeAlpha",
    )
    val animLeft by animateFloatAsState(resolvedTarget?.left ?: 0f, tween(300, easing = FastOutSlowInEasing), label = "hl")
    val animTop by animateFloatAsState(resolvedTarget?.top ?: 0f, tween(300, easing = FastOutSlowInEasing), label = "ht")
    val animWidth by animateFloatAsState(resolvedTarget?.width ?: 0f, tween(300, easing = FastOutSlowInEasing), label = "hw")
    val animHeight by animateFloatAsState(resolvedTarget?.height ?: 0f, tween(300, easing = FastOutSlowInEasing), label = "hh")

    val targetCenterY = resolvedTarget?.center?.y ?: (overlaySize.height * 0.5f)
    val targetInTopHalf = overlaySize.height > 0f && targetCenterY < overlaySize.height * 0.45f

    val infinite = rememberInfiniteTransition(label = "spotlightRing")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ringScale",
    )

    val cardBg = if (darkTheme) Color(0xFF1B1C22).copy(alpha = 0.96f) else Color(0xFFFDFCFD).copy(alpha = 0.98f)
    val cardBorder = if (darkTheme) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(950f)
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val b = coords.boundsInRoot()
                    overlayRootOffset = Offset(b.left, b.top)
                    overlaySize = Size(b.width, b.height)
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        // Dimmed scrim with dynamic Spotlight Hole anchored to measured UI bounds
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.72f))

            if (targetAlpha > 0.01f && animWidth > 4f && animHeight > 4f) {
                val r = step.cornerDp.dp.toPx().coerceAtMost(minOf(animWidth, animHeight) / 2f)

                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animLeft, animTop),
                    size = Size(animWidth, animHeight),
                    cornerRadius = CornerRadius(r, r),
                    blendMode = BlendMode.Clear,
                )

                val pad = (pulse - 1f) * 40f
                drawRoundRect(
                    color = step.accent.copy(alpha = 0.88f * targetAlpha),
                    topLeft = Offset(animLeft - pad, animTop - pad),
                    size = Size(animWidth + pad * 2f, animHeight + pad * 2f),
                    cornerRadius = CornerRadius(r + pad * 0.5f, r + pad * 0.5f),
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }

        // Position card opposite the active spotlight so it never obscures the target
        val cardAlignment = when {
            resolvedTarget == null -> Alignment.Center
            targetInTopHalf -> Alignment.BottomCenter
            else -> Alignment.TopCenter
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(
                    start = 22.dp,
                    end = 22.dp,
                    top = if (cardAlignment == Alignment.TopCenter) 32.dp else 20.dp,
                    bottom = if (cardAlignment == Alignment.BottomCenter) 32.dp else 20.dp,
                ),
            contentAlignment = cardAlignment,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .shadow(28.dp, ContinuousCornerShape(30.dp))
                    .clip(ContinuousCornerShape(30.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, ContinuousCornerShape(30.dp))
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Header: Top-left Circular X + Centered Progress Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .clickable(onClick = onComplete),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Skip Tutorial",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        steps.indices.forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .size(width = if (idx == currentStep) 20.dp else 7.dp, height = 7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == currentStep) step.accent
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                                    ),
                            )
                        }
                    }

                    Text(
                        text = "${currentStep + 1}/${steps.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = step.accent,
                    )
                }

                Spacer(Modifier.height(16.dp))

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "spotlightStepContent",
                ) { idx ->
                    val s = steps[idx]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(s.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = s.icon,
                                contentDescription = null,
                                tint = s.accent,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = s.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = s.subtitle,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = s.accent,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = s.description,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(s.accent.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = s.gestureHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = s.accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentStep > 0) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { currentStep = (currentStep - 1).coerceAtLeast(0) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Back",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable(onClick = onComplete)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    if (onOpenTips != null && currentStep == steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable {
                                    onComplete()
                                    onOpenTips()
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "All Tips",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    val isLast = currentStep >= steps.lastIndex
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(step.accent)
                            .clickable {
                                if (isLast) onComplete() else currentStep++
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isLast) "Start Listening" else "Next",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}
