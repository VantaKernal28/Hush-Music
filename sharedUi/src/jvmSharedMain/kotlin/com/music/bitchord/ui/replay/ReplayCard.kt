package com.music.bitchord.ui.replay

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.rememberArtworkColors
import com.music.bitchord.ui.components.expressive.SquircleShape
import com.music.bitchord.ui.components.expressive.expressiveClickable
import com.music.bitchord.ui.theme.UiStyleMode
import com.music.bitchord.ui.theme.currentUiStyleMode
import java.util.Locale

/**
 * One headline number, as a card you could keep in a wallet.
 *
 * ## Why a card
 *
 * A Replay's four headline facts — minutes, artist, song, album — are four
 * unlike things, and a grid of tiles gives no clue that they are peers or that
 * any of them leads anywhere. A card is a thing people already know how to read:
 * it holds one fact, it has a *front* you look at rather than a list you scan,
 * and a row of them says "there are four of these" without a heading saying so.
 * Tapping one opens Replay at the chart it summarises, which is the other half
 * of why it is a card — a card is an object, and objects can be picked up.
 *
 * ## Why it is built like a real one
 *
 * Every part of the anatomy is doing the job its real counterpart does, which is
 * what stops this reading as a rounded rectangle with a chip sticker on it:
 *
 *  - the **proportions** are the real ones, 85.6 × 54mm, so 1.586:1 — this alone
 *    accounts for most of the recognition;
 *  - the **cardholder line and member-since date** are the part that makes it
 *    *yours*. A card with nobody's name on it is a graphic; with a name on it,
 *    it is an artefact of an account, which is exactly what a year of listening
 *    is. There is no chip: a contact plate is the one piece of card anatomy
 *    that exists to be *inserted into something*, and on a card that is only
 *    ever looked at it reads as a sticker;
 *  - the **embossing** — a monospaced face, wide tracking, a dark offset shadow
 *    under a pale gradient fill — is how a real card's raised type catches the
 *    light, and it is why those lines read as pressed into the card rather than
 *    printed on it;
 *  - the **logo sits top-right**, opposite what the card is for, so the two
 *    corners of the head each carry one fact and neither is a caption for the
 *    other.
 *
 * ## Why the background is the player's own mesh
 *
 * Sampled from the artwork this card is about, so no two people's cards look
 * alike and each one is lit by the record it is describing. It is drawn once
 * and held still — [MeshGradientBackground]'s `animated = false` — rather
 * than crossfading or drifting, since a row of these redrawing a blurred
 * layer every time a card is opened or swiped past is the expensive case the
 * class note there warns about, multiplied by however many cards are on
 * screen.
 */
@Composable
fun ReplayCreditCard(
    label: String,
    value: String,
    detail: String?,
    artworkUrl: String?,
    /** Whose card it is. Empty falls back to the localized listener label. */
    holder: String,
    /** `MM/YY`, or null when there is nothing to date it from. */
    memberSince: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = rememberArtworkColors(artworkUrl)
    val uiMode = currentUiStyleMode()
    val isM3E = uiMode.isMaterial
    val isRetro = uiMode.isRetro
    val actualCardShape = when (uiMode) {
        UiStyleMode.MATERIAL_EXPRESSIVE -> SquircleShape(28.dp)
        UiStyleMode.RETRO_HARDWARE -> RoundedCornerShape(14.dp)
        UiStyleMode.LIQUID_GLASS -> CardShape
    }
    val cardBg = when (uiMode) {
        UiStyleMode.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.surfaceContainerHigh
        UiStyleMode.RETRO_HARDWARE -> MaterialTheme.colorScheme.surfaceContainer
        UiStyleMode.LIQUID_GLASS -> Color(0xFF14151A)
    }
    val titleTint = if (isM3E || isRetro) MaterialTheme.colorScheme.onSurface else Color.White
    val subtitleTint = if (isM3E || isRetro) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.68f)

    Box(
        modifier = modifier
            .aspectRatio(CARD_RATIO)
            .shadow(if (isM3E) 4.dp else if (isRetro) 2.dp else 12.dp, actualCardShape, clip = false)
            .clip(actualCardShape)
            .background(cardBg)
            .border(
                width = if (isRetro) 1.dp else 0.5.dp,
                color = when (uiMode) {
                    UiStyleMode.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    UiStyleMode.RETRO_HARDWARE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    UiStyleMode.LIQUID_GLASS -> Color.White.copy(alpha = 0.18f)
                },
                shape = actualCardShape,
            )
            .then(
                if (isM3E) Modifier.expressiveClickable(onClick = onClick)
                else Modifier.clickable(onClick = onClick)
            ),
    ) {
        if (!isM3E && !isRetro) {
            MeshGradientBackground(
                palette = palette,
                trackKey = artworkUrl ?: label,
                blurRadius = 34.dp,
                animated = false,
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.24f),
                            1.0f to Color.Black.copy(alpha = 0.62f),
                        ),
                    ),
            )
        }

        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(if (isRetro) RoundedCornerShape(6.dp) else CircleShape)
                        .background(
                            when (uiMode) {
                                UiStyleMode.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.primaryContainer
                                UiStyleMode.RETRO_HARDWARE -> MaterialTheme.colorScheme.primary
                                UiStyleMode.LIQUID_GLASS -> Color.White.copy(alpha = 0.14f)
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.your_listening_experience),
                        style = MaterialTheme.typography.labelSmall.let {
                            if (isRetro) it.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold) else it
                        },
                        fontWeight = FontWeight.SemiBold,
                        color = when (uiMode) {
                            UiStyleMode.MATERIAL_EXPRESSIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                            UiStyleMode.RETRO_HARDWARE -> MaterialTheme.colorScheme.onPrimary
                            UiStyleMode.LIQUID_GLASS -> Color.White.copy(alpha = 0.90f)
                        },
                    )
                }
                Spacer(Modifier.width(10.dp))
                Image(
                    painter = painterResource(if (isM3E) Res.drawable.ic_hush_transparent_logo else Res.drawable.ic_logo),
                    contentDescription = null,
                    modifier = Modifier.size(if (isM3E) 26.dp else 24.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 27.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.W800,
                ),
                color = titleTint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = subtitleTint,
            )

            // Weighted either side rather than pinned to the foot, so the figure
            // sits where a card's number sits — across the middle — instead of
            // leaving the whole upper half of a full-width card empty.
            Spacer(Modifier.weight(0.85f))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Embossed(
                        text = holder.ifBlank { stringResource(Res.string.default_replay_holder) }
                            .uppercase(Locale.getDefault()),
                        size = 13.sp,
                    )
                    if (detail != null) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (memberSince != null) {
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(Res.string.member_since).uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 7.sp,
                            lineHeight = 8.sp,
                            letterSpacing = 0.8.sp,
                            color = Color.White.copy(alpha = 0.55f),
                            // Both lines to the right edge, not just the block.
                            // Column alignment places the text *box*; inside it
                            // the two lines still set from the left, which left
                            // "MEMBER / SINCE" hanging a few pixels off the date
                            // under it — the one misalignment on the card that
                            // catches the eye every time.
                            textAlign = TextAlign.End,
                        )
                        Embossed(text = memberSince, size = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * A line pressed into the card rather than printed on it.
 *
 * Monospaced and widely tracked because that is what a card embosser produces —
 * fixed-pitch dies on a fixed-pitch wheel — and it is more of the recognition
 * than the shadow is. The shadow supplies the rest: dark, offset down, under a
 * fill that is brightest at the top edge, which is a raised surface lit from
 * above.
 */
@Composable
private fun Embossed(text: String, size: TextUnit) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.W600,
            fontSize = size,
            letterSpacing = 1.6.sp,
            brush = PolishedInk,
            shadow = EmbossShadow,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * A rank badge. Number one is the accent; the rest are quiet, because a chart
 * where every position shouts has no first place.
 */
@Composable
fun RankBadge(rank: Int, accent: Color, modifier: Modifier = Modifier) {
    Text(
        text = rank.toString(),
        style = if (rank == 1) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.titleMedium
        },
        fontWeight = FontWeight.W800,
        color = if (rank == 1) accent else Color.White.copy(alpha = 0.45f),
        modifier = modifier.width(28.dp),
    )
}

/**
 * A stand-in cover for a row that has no artwork — a genre, which is a word
 * rather than a release. Its initial on a colour derived from the word itself,
 * so the same genre is the same colour every time the page is opened.
 */
@Composable
fun InitialTile(text: String, size: Dp, shape: Shape) {
    val hue = (text.hashCode().toFloat() % 360f + 360f) % 360f
    val color = Color.hsl(hue, 0.55f, 0.45f)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text.take(1).uppercase(Locale.ROOT),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.W800,
            color = Color.White,
        )
    }
}

/** The fill on every raised line: bright along the top edge, cooler below. */
private val PolishedInk = Brush.verticalGradient(
    listOf(Color(0xFFFFFFFF), Color(0xFFF3F4F8), Color(0xFFC9CCD6)),
)

/** What makes the fill above read as raised rather than merely pale. */
private val EmbossShadow = Shadow(
    color = Color(0x99000000),
    offset = Offset(0f, 2.5f),
    blurRadius = 4f,
)

private val CardShape = RoundedCornerShape(20.dp)

/** Whose card it is when there is no signed-in account to name. */

/** 85.6mm × 54mm, which is what makes the shape read as a card. */
private const val CARD_RATIO = 1.586f
