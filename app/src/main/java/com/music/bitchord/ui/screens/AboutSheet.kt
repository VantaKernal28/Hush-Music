/*
 * Hush Music 1.5 Stable
 * About Screen & Creator Credits.
 */

package com.music.bitchord.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.AppUpdateChecker
import com.music.bitchord.ui.components.expressive.M3EShapes
import com.music.bitchord.ui.theme.PixelRoundFontFamily
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val DHRUV_HANDLE = "VantaKernal28"
private const val DHRUV_AVATAR = "https://github.com/$DHRUV_HANDLE.png"
private const val DHRUV_URL = "https://github.com/$DHRUV_HANDLE"

private const val PHOENIX_HANDLE = "phoenixdevellopment75"
private const val PHOENIX_AVATAR = "https://github.com/$PHOENIX_HANDLE.png"
private const val PHOENIX_URL = "https://github.com/$PHOENIX_HANDLE"

private const val REPO_URL = "https://github.com/VantaKernal28/Hush-Music"
private const val RELEASES_URL = "$REPO_URL/releases"

/**
 * Clean editorial About screen for Hush 1.5 Stable.
 */
@Composable
fun AboutSheet(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dhruvFirst = remember { Random.nextBoolean() }

    var checkingUpdate by remember { mutableStateOf(false) }
    var checkedOnce by remember { mutableStateOf(false) }
    var emblemInverted by remember { mutableStateOf(false) }

    val updateAvailable by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val downloadState by AppUpdateChecker.download.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val surfaceGroupBg = if (isDark) {
        Color(0xFF17171D)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
    }
    val dividerColor = if (isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }
    val primaryAccent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onBackground
    val subInk = MaterialTheme.colorScheme.onSurfaceVariant
    val groupShape = remember { RoundedCornerShape(20.dp) }
    val emblemShape = remember { M3EShapes.Scallop12 }
    val cherryFont = remember { FontFamily(Font(R.font.cherry_bomb_one_regular)) }

    val emblemInteraction = remember { MutableInteractionSource() }
    val emblemPressed by emblemInteraction.collectIsPressedAsState()
    val emblemScale by animateFloatAsState(
        targetValue = if (emblemPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "aboutCrestScale",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Subtle ambient top aura fading into surface background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            primaryAccent.copy(alpha = if (isDark) 0.20f else 0.12f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Minimal Chrome Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(surfaceGroupBg)
                        .border(0.75.dp, dividerColor, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = ink,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "About",
                    fontFamily = PixelRoundFontFamily,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 48.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // 1. Unboxed Editorial Crest & Wordmark
                item(key = "about_crest") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val crestFill = when {
                            emblemInverted -> primaryAccent
                            isDark -> Color.White
                            else -> Color(0xFF131317)
                        }
                        val crestInk = when {
                            emblemInverted -> MaterialTheme.colorScheme.onPrimary
                            isDark -> Color(0xFF131317)
                            else -> Color.White
                        }

                        Box(
                            modifier = Modifier
                                .size(86.dp)
                                .graphicsLayer {
                                    scaleX = emblemScale
                                    scaleY = emblemScale
                                }
                                .clip(emblemShape)
                                .background(crestFill)
                                .border(
                                    width = 1.5.dp,
                                    color = primaryAccent.copy(alpha = if (emblemInverted) 0.85f else 0.35f),
                                    shape = emblemShape,
                                )
                                .clickable(
                                    interactionSource = emblemInteraction,
                                    indication = null,
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    emblemInverted = !emblemInverted
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "h",
                                fontFamily = cherryFont,
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp),
                                color = crestInk,
                                textAlign = TextAlign.Center,
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Hush",
                            fontFamily = cherryFont,
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 42.sp),
                            color = ink,
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}",
                            fontFamily = PixelRoundFontFamily,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = subInk,
                        )
                    }
                }

                // 2. Updates Group
                item(key = "about_update_group") {
                    val currentUpdate = updateAvailable
                    val currentDownload = downloadState
                    val updateSubtitle = when {
                        checkingUpdate -> "Checking GitHub releases…"
                        currentDownload is AppUpdateChecker.DownloadState.Downloading ->
                            "Downloading ${(currentDownload.fraction * 100).toInt()}%"
                        currentDownload is AppUpdateChecker.DownloadState.Ready ->
                            "Ready to install"
                        currentDownload is AppUpdateChecker.DownloadState.Failed ->
                            currentDownload.message.ifBlank { "Download failed · Retry" }
                        currentUpdate != null ->
                            "Version ${currentUpdate.version} ready to download"
                        checkedOnce -> "Up to date"
                        else -> "Check for new releases"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(groupShape)
                            .background(surfaceGroupBg)
                            .border(0.75.dp, dividerColor, groupShape),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checkingUpdate) return@clickable
                                    when {
                                        currentDownload is AppUpdateChecker.DownloadState.Ready ->
                                            AppUpdateChecker.installApk(context, currentDownload.file)
                                        currentUpdate != null && currentDownload !is AppUpdateChecker.DownloadState.Downloading -> {
                                            if (currentUpdate.apkUrl != null) {
                                                scope.launch { AppUpdateChecker.downloadApk(context) }
                                            } else {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUpdate.releaseUrl)))
                                            }
                                        }
                                        else -> {
                                            checkingUpdate = true
                                            scope.launch {
                                                AppUpdateChecker.check()
                                                checkingUpdate = false
                                                checkedOnce = true
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                if (checkingUpdate || currentDownload is AppUpdateChecker.DownloadState.Downloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = primaryAccent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = primaryAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (currentUpdate != null) "Update Available" else "Software Update",
                                        fontFamily = PixelRoundFontFamily,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ink,
                                    )
                                    Text(
                                        text = updateSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (currentUpdate != null) primaryAccent else subInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = subInk,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // 3. Creators Section
                item(key = "about_creators_group") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("CREATORS", subInk)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(groupShape)
                                .background(surfaceGroupBg)
                                .border(0.75.dp, dividerColor, groupShape),
                        ) {
                            val firstRow: @Composable () -> Unit = {
                                CreatorRow(
                                    name = "Dhruv Patel",
                                    handle = "@$DHRUV_HANDLE",
                                    avatarUrl = DHRUV_AVATAR,
                                    ink = ink,
                                    subInk = subInk,
                                    accentColor = primaryAccent,
                                    onClick = { runCatching { uriHandler.openUri(DHRUV_URL) } },
                                )
                            }
                            val secondRow: @Composable () -> Unit = {
                                CreatorRow(
                                    name = "Srikar",
                                    handle = "@$PHOENIX_HANDLE",
                                    avatarUrl = PHOENIX_AVATAR,
                                    ink = ink,
                                    subInk = subInk,
                                    accentColor = primaryAccent,
                                    onClick = { runCatching { uriHandler.openUri(PHOENIX_URL) } },
                                )
                            }
                            if (dhruvFirst) {
                                firstRow()
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    thickness = 0.75.dp,
                                    color = dividerColor,
                                )
                                secondRow()
                            } else {
                                secondRow()
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    thickness = 0.75.dp,
                                    color = dividerColor,
                                )
                                firstRow()
                            }
                        }
                    }
                }

                // 4. Repository & Diagnostics Group
                item(key = "about_project_diagnostics") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionEyebrow("SOURCE & ENVIRONMENT", subInk)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(groupShape)
                                .background(surfaceGroupBg)
                                .border(0.75.dp, dividerColor, groupShape),
                        ) {
                            ActionRow(
                                icon = Icons.Rounded.Code,
                                title = "GitHub Repository",
                                trailing = "VantaKernal28/Hush-Music",
                                ink = ink,
                                subInk = subInk,
                                accentColor = primaryAccent,
                                onClick = { runCatching { uriHandler.openUri(REPO_URL) } },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                thickness = 0.75.dp,
                                color = dividerColor,
                            )
                            ActionRow(
                                icon = Icons.Rounded.NewReleases,
                                title = "Release Notes",
                                trailing = "v${BuildConfig.VERSION_NAME}",
                                ink = ink,
                                subInk = subInk,
                                accentColor = primaryAccent,
                                onClick = { runCatching { uriHandler.openUri(RELEASES_URL) } },
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                thickness = 0.75.dp,
                                color = dividerColor,
                            )
                            TelemetryRow(
                                label = "Audio & AI Engine",
                                value = "Essentia DSP · MERT · ONNX · Oboe",
                                ink = ink,
                                subInk = subInk,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                thickness = 0.75.dp,
                                color = dividerColor,
                            )
                            TelemetryRow(
                                label = "Device",
                                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                ink = ink,
                                subInk = subInk,
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                thickness = 0.75.dp,
                                color = dividerColor,
                            )
                            TelemetryRow(
                                label = "ABI & Android",
                                value = "${Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"} · Android ${Build.VERSION.RELEASE}",
                                ink = ink,
                                subInk = subInk,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionEyebrow(label: String, color: Color) {
    Text(
        text = label,
        fontFamily = PixelRoundFontFamily,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
        ),
        color = color,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun CreatorRow(
    name: String,
    handle: String,
    avatarUrl: String,
    ink: Color,
    subInk: Color,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.25.dp, accentColor.copy(alpha = 0.45f), CircleShape),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontFamily = PixelRoundFontFamily,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = handle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subInk,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    title: String,
    trailing: String,
    ink: Color,
    subInk: Color,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = title,
                fontFamily = PixelRoundFontFamily,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = ink,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = subInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = subInk,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun TelemetryRow(
    label: String,
    value: String,
    ink: Color,
    subInk: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = subInk,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = ink.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
