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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.music.bitchord.ui.components.expressive.SquircleShape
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
 * About Hush screen for Hush 1.5 Stable:
 * - Sculpted Hero Bento Card with CherryBombOne wordmark and Scallop12 inverted emblem
 * - Update status & 2x2 device/build telemetry Bento grid
 * - Creator credits for Dhruv Patel & Srikar
 * - GitHub repository & release notes links
 */
@Composable
fun AboutSheet(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dhruvFirst = remember { Random.nextBoolean() }
    var checkingUpdate by remember { mutableStateOf(false) }
    var checkedOnce by remember { mutableStateOf(false) }
    val updateAvailable by AppUpdateChecker.available.collectAsStateWithLifecycle()
    val downloadState by AppUpdateChecker.download.collectAsStateWithLifecycle()

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF1A1A20) else MaterialTheme.colorScheme.surfaceContainerHigh
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val inkColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val subInkColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryAccent = MaterialTheme.colorScheme.primary
    val emblemBg = if (isDark) Color.White else Color(0xFF141418)
    val emblemFg = if (isDark) Color(0xFF121215) else Color.White

    val heroCardShape = remember { SquircleShape(28.dp) }
    val cardShape = remember { SquircleShape(22.dp) }
    val emblemShape = remember { M3EShapes.Scallop12 }
    val cherryFont = remember { FontFamily(Font(R.font.cherry_bomb_one_regular)) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = if (isDark) 0.26f else 0.14f),
                            primaryAccent.copy(alpha = if (isDark) 0.08f else 0.04f),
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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    val backPressed by backInteraction.collectIsPressedAsState()
                    val backScale by animateFloatAsState(
                        targetValue = if (backPressed) 0.90f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "aboutBackScale",
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .graphicsLayer {
                                scaleX = backScale
                                scaleY = backScale
                            }
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
                            .border(1.dp, cardBorder, CircleShape)
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null,
                                onClick = onBack,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    Text(
                        text = "About Hush",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                        ),
                        color = inkColor,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(primaryAccent.copy(alpha = 0.14f))
                        .border(1.dp, primaryAccent.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = primaryAccent,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding() + 48.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Flagship Hero Card
                item(key = "about_hero") {
                    val emblemInteraction = remember { MutableInteractionSource() }
                    val emblemPressed by emblemInteraction.collectIsPressedAsState()
                    val emblemScale by animateFloatAsState(
                        targetValue = if (emblemPressed) 0.91f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        label = "aboutEmblemScale",
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(heroCardShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        cardBg,
                                        primaryAccent.copy(alpha = if (isDark) 0.14f else 0.08f),
                                    ),
                                ),
                            )
                            .border(1.dp, primaryAccent.copy(alpha = 0.28f), heroCardShape)
                            .padding(22.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(primaryAccent.copy(alpha = 0.16f))
                                        .border(1.dp, primaryAccent.copy(alpha = 0.35f), CircleShape)
                                        .padding(horizontal = 11.dp, vertical = 4.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = primaryAccent,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Hush ${BuildConfig.VERSION_NAME} · Stable",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.3.sp,
                                            ),
                                            color = primaryAccent,
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                Text(
                                    text = "Hush",
                                    fontFamily = cherryFont,
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp),
                                    color = inkColor,
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = "Lossless playback, live lyrics & expressive motion",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = subInkColor,
                                )
                            }

                            Spacer(Modifier.width(16.dp))

                            Box(
                                modifier = Modifier
                                    .size(82.dp)
                                    .graphicsLayer {
                                        scaleX = emblemScale
                                        scaleY = emblemScale
                                    }
                                    .clip(emblemShape)
                                    .background(emblemBg)
                                    .border(1.5.dp, primaryAccent.copy(alpha = 0.45f), emblemShape)
                                    .clickable(
                                        interactionSource = emblemInteraction,
                                        indication = null,
                                        onClick = {},
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "h",
                                    fontFamily = cherryFont,
                                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp),
                                    color = emblemFg,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                // 2. Software Update Action Card
                item(key = "about_update") {
                    val currentUpdate = updateAvailable
                    val currentDownload = downloadState
                    val updateSubtitle = when {
                        checkingUpdate -> "Checking GitHub releases..."
                        currentDownload is AppUpdateChecker.DownloadState.Downloading ->
                            "Downloading (${(currentDownload.fraction * 100).toInt()}%)..."
                        currentDownload is AppUpdateChecker.DownloadState.Ready ->
                            "Update ready · Tap to install"
                        currentDownload is AppUpdateChecker.DownloadState.Failed ->
                            currentDownload.message.ifBlank { "Download failed · Tap to retry" }
                        currentUpdate != null ->
                            "Version ${currentUpdate.version} available · Tap to download"
                        checkedOnce ->
                            "Up to date (${BuildConfig.VERSION_NAME})"
                        else -> "Check GitHub for the latest release"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cardBg)
                            .border(
                                1.dp,
                                if (currentUpdate != null) primaryAccent.copy(alpha = 0.40f) else cardBorder,
                                cardShape,
                            )
                            .clickable {
                                if (checkingUpdate) return@clickable
                                when {
                                    currentDownload is AppUpdateChecker.DownloadState.Ready -> {
                                        AppUpdateChecker.installApk(context, currentDownload.file)
                                    }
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
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (checkingUpdate || currentDownload is AppUpdateChecker.DownloadState.Downloading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = primaryAccent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = null,
                                        tint = primaryAccent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (currentUpdate != null) "Update Available" else "Check for Updates",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = inkColor,
                                )
                                Text(
                                    text = updateSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (currentUpdate != null) primaryAccent else subInkColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = subInkColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // 3. 2x2 Bento Spec Grid
                item(key = "about_specs") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoSpecCard(
                                icon = Icons.Rounded.Memory,
                                label = "Architecture",
                                value = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
                                shape = cardShape,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                modifier = Modifier.weight(1f),
                            )
                            BentoSpecCard(
                                icon = Icons.Rounded.PhoneAndroid,
                                label = "System",
                                value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                                shape = cardShape,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoSpecCard(
                                icon = Icons.Rounded.Devices,
                                label = "Device",
                                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
                                shape = cardShape,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                modifier = Modifier.weight(1f),
                            )
                            BentoSpecCard(
                                icon = Icons.Rounded.Info,
                                label = "Build",
                                value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                shape = cardShape,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 4. Creators Card (Dhruv Patel & Srikar)
                item(key = "about_creators") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(heroCardShape)
                            .background(cardBg)
                            .border(1.dp, cardBorder, heroCardShape)
                            .padding(20.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = primaryAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (dhruvFirst) {
                                    "Made with love by Dhruv & Srikar"
                                } else {
                                    "Made with love by Srikar & Dhruv"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = inkColor,
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        if (dhruvFirst) {
                            DeveloperCard(
                                name = "Dhruv Patel",
                                handle = "@$DHRUV_HANDLE",
                                role = "Creator & Core Architecture",
                                avatarUrl = DHRUV_AVATAR,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                onClick = { uriHandler.openUri(DHRUV_URL) },
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = cardBorder, thickness = 0.8.dp)
                            Spacer(Modifier.height(12.dp))
                            DeveloperCard(
                                name = "Srikar",
                                handle = "@$PHOENIX_HANDLE",
                                role = "Creator & Lead Designer",
                                avatarUrl = PHOENIX_AVATAR,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                onClick = { uriHandler.openUri(PHOENIX_URL) },
                            )
                        } else {
                            DeveloperCard(
                                name = "Srikar",
                                handle = "@$PHOENIX_HANDLE",
                                role = "Creator & Lead Designer",
                                avatarUrl = PHOENIX_AVATAR,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                onClick = { uriHandler.openUri(PHOENIX_URL) },
                            )
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = cardBorder, thickness = 0.8.dp)
                            Spacer(Modifier.height(12.dp))
                            DeveloperCard(
                                name = "Dhruv Patel",
                                handle = "@$DHRUV_HANDLE",
                                role = "Creator & Core Architecture",
                                avatarUrl = DHRUV_AVATAR,
                                inkColor = inkColor,
                                accentColor = primaryAccent,
                                onClick = { uriHandler.openUri(DHRUV_URL) },
                            )
                        }
                    }
                }

                // 5. Source & Releases Links
                item(key = "about_links") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(cardBg)
                            .border(1.dp, cardBorder, cardShape),
                    ) {
                        AboutLinkRow(
                            icon = Icons.Rounded.Code,
                            title = "GitHub Repository",
                            subtitle = "VantaKernal28/Hush-Music",
                            inkColor = inkColor,
                            subInkColor = subInkColor,
                            accentColor = primaryAccent,
                            onClick = { uriHandler.openUri(REPO_URL) },
                        )
                        HorizontalDivider(
                            color = cardBorder,
                            thickness = 0.8.dp,
                            modifier = Modifier.padding(horizontal = 18.dp),
                        )
                        AboutLinkRow(
                            icon = Icons.Rounded.NewReleases,
                            title = "Releases & Changelog",
                            subtitle = "View Hush ${BuildConfig.VERSION_NAME} builds",
                            inkColor = inkColor,
                            subInkColor = subInkColor,
                            accentColor = primaryAccent,
                            onClick = { uriHandler.openUri(RELEASES_URL) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoSpecCard(
    icon: ImageVector,
    label: String,
    value: String,
    shape: SquircleShape,
    cardBg: Color,
    cardBorder: Color,
    inkColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .padding(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = inkColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DeveloperCard(
    name: String,
    handle: String,
    role: String,
    avatarUrl: String,
    inkColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "devCardScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = "$name Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.12f))
                .border(1.5.dp, accentColor.copy(alpha = 0.75f), CircleShape),
        )

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = inkColor,
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = handle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor,
                    )
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = role,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    inkColor: Color,
    subInkColor: Color,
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
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = inkColor,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subInkColor,
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subInkColor,
            modifier = Modifier.size(20.dp),
        )
    }
}
