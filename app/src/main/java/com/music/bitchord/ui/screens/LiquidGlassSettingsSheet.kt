package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.IosSwitch
import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.music.bitchord.ui.components.liquidGlass
import com.music.bitchord.ui.components.rememberLiquidGlassConfig
import com.music.bitchord.ui.icons.SfIcons
import kotlin.math.roundToInt

/**
 * Dedicated Liquid Glass Customization Screen:
 * - Live interactive glass preview banner at top reflecting optical controls in real time
 * - Optical Effects: Vibrancy, Blur Radius, Lens Refraction Height, Lens Refraction Amount,
 *   Chromatic Aberration, Depth Effect
 * - Appearance: Surface Tint, Surface Opacity, Highlight Opacity, Adaptive Contrast
 * - Per Component: Glass Mini Player, Glass Navigation Bar
 */
@Composable
fun LiquidGlassSettingsSheet(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val glassTransparency by AppSettings.glassTransparency.collectAsStateWithLifecycle()
    val glassRefraction by AppSettings.glassRefraction.collectAsStateWithLifecycle()
    val glassBlurPercentage by AppSettings.glassBlurPercentage.collectAsStateWithLifecycle()
    val glassVibrancy by AppSettings.glassVibrancy.collectAsStateWithLifecycle()
    val glassLensRefractionHeight by AppSettings.glassLensRefractionHeight.collectAsStateWithLifecycle()
    val glassLensRefractionAmount by AppSettings.glassLensRefractionAmount.collectAsStateWithLifecycle()
    val glassChromaticAberration by AppSettings.glassChromaticAberration.collectAsStateWithLifecycle()
    val glassHighlightOpacity by AppSettings.glassHighlightOpacity.collectAsStateWithLifecycle()
    val glassAdaptiveContrast by AppSettings.glassAdaptiveContrast.collectAsStateWithLifecycle()
    val glassDepthEffect by AppSettings.glassDepthEffect.collectAsStateWithLifecycle()
    val glassMiniPlayerEnabled by AppSettings.glassMiniPlayerEnabled.collectAsStateWithLifecycle()
    val glassNavBarEnabled by AppSettings.glassNavBarEnabled.collectAsStateWithLifecycle()
    val glassConfig = rememberLiquidGlassConfig()
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDark = (0.299f * surfaceColor.red + 0.587f * surfaceColor.green + 0.114f * surfaceColor.blue) < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(contentPadding)
                .padding(horizontal = 20.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            CircleShape,
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Text(
                    text = "Liquid Glass",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Live Interactive Preview
            LiquidGlassLivePreview(
                config = glassConfig,
                isDark = isDark,
                showMiniPlayer = glassMiniPlayerEnabled,
                showNavBar = glassNavBarEnabled,
            )

            Spacer(Modifier.height(16.dp))

            // Section 1: EFFECTS
            Text(
                text = "EFFECTS",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF18181E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SliderRow(
                        icon = SfIcons.AutoAwesome,
                        title = "Vibrancy",
                        value = "${(glassVibrancy * 100).roundToInt()}%",
                        sliderValue = glassVibrancy,
                        onSliderValue = AppSettings::setGlassVibrancy,
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SliderRow(
                        icon = SfIcons.BlurOn,
                        title = "Blur Radius",
                        value = "${(glassBlurPercentage * 100).roundToInt()}%",
                        sliderValue = glassBlurPercentage,
                        onSliderValue = AppSettings::setGlassBlurPercentage,
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SliderRow(
                        icon = SfIcons.Sliders,
                        title = "Lens Refraction Height",
                        value = "${(glassLensRefractionHeight * 100).roundToInt()}%",
                        sliderValue = glassLensRefractionHeight,
                        onSliderValue = AppSettings::setGlassLensRefractionHeight,
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SliderRow(
                        icon = SfIcons.Tune,
                        title = "Lens Refraction Amount",
                        value = "${(glassLensRefractionAmount * 100).roundToInt()}%",
                        sliderValue = glassLensRefractionAmount,
                        onSliderValue = {
                            AppSettings.setGlassLensRefractionAmount(it)
                            AppSettings.setGlassRefraction(it)
                        },
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SettingsRow(
                        icon = SfIcons.Gradient,
                        title = "Chromatic Aberration",
                        subtitle = "Simulate optical prism color dispersion",
                        trailing = {
                            IosSwitch(
                                checked = glassChromaticAberration,
                                onCheckedChange = AppSettings::setGlassChromaticAberration,
                            )
                        },
                        onClick = { AppSettings.setGlassChromaticAberration(!glassChromaticAberration) },
                    )
                    SettingsRow(
                        icon = SfIcons.Album,
                        title = "Depth Effect",
                        subtitle = "Multi-layer volumetric glass elevation",
                        trailing = {
                            IosSwitch(
                                checked = glassDepthEffect > 0.05f,
                                onCheckedChange = { AppSettings.setGlassDepthEffect(if (it) 0.65f else 0f) },
                            )
                        },
                        onClick = { AppSettings.setGlassDepthEffect(if (glassDepthEffect > 0.05f) 0f else 0.65f) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Section 2: APPEARANCE
            Text(
                text = "APPEARANCE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF18181E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SliderRow(
                        icon = SfIcons.Gradient,
                        title = "Surface Opacity",
                        value = "${(glassTransparency * 100).roundToInt()}%",
                        sliderValue = glassTransparency,
                        onSliderValue = AppSettings::setGlassTransparency,
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SliderRow(
                        icon = SfIcons.AutoAwesome,
                        title = "Highlight Opacity",
                        value = "${(glassHighlightOpacity * 100).roundToInt()}%",
                        sliderValue = glassHighlightOpacity,
                        onSliderValue = AppSettings::setGlassHighlightOpacity,
                        valueRange = 0f..1f,
                        steps = 20,
                    )
                    SettingsRow(
                        icon = SfIcons.Sliders,
                        title = "Adaptive Contrast",
                        subtitle = "Dynamically boost text contrast over light backgrounds",
                        trailing = {
                            IosSwitch(
                                checked = glassAdaptiveContrast,
                                onCheckedChange = AppSettings::setGlassAdaptiveContrast,
                            )
                        },
                        onClick = { AppSettings.setGlassAdaptiveContrast(!glassAdaptiveContrast) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Section 3: PER COMPONENT
            Text(
                text = "PER COMPONENT",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp,
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(8.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF18181E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsRow(
                        icon = SfIcons.Play,
                        title = "Glass Mini Player",
                        subtitle = "Enable liquid glass materials on floating mini player",
                        trailing = {
                            IosSwitch(
                                checked = glassMiniPlayerEnabled,
                                onCheckedChange = AppSettings::setGlassMiniPlayerEnabled,
                            )
                        },
                        onClick = { AppSettings.setGlassMiniPlayerEnabled(!glassMiniPlayerEnabled) },
                    )
                    SettingsRow(
                        icon = SfIcons.Apps,
                        title = "Glass Navigation Bar",
                        subtitle = "Enable liquid glass materials on bottom dock navigation bar",
                        trailing = {
                            IosSwitch(
                                checked = glassNavBarEnabled,
                                onCheckedChange = AppSettings::setGlassNavBarEnabled,
                            )
                        },
                        onClick = { AppSettings.setGlassNavBarEnabled(!glassNavBarEnabled) },
                    )
                }
            }

            Spacer(Modifier.navigationBarsPadding().height(24.dp))
        }
    }
}

@Composable
private fun LiquidGlassLivePreview(
    config: com.music.bitchord.ui.components.LiquidGlassConfig,
    isDark: Boolean,
    showMiniPlayer: Boolean,
    showNavBar: Boolean,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val previewBackdrop = rememberLayerBackdrop()
    val previewShape = RoundedCornerShape(24.dp)
    val inkColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(previewShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                shape = previewShape,
            ),
    ) {
        // High-contrast vibrant artwork swatch layer for optical refraction & blur preview
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFF1A1E3D),
                                Color(0xFF5D2148),
                                Color(0xFF0E4D64),
                            )
                        } else {
                            listOf(
                                Color(0xFFFFD6C4),
                                Color(0xFFBFD9FF),
                                Color(0xFFFFEBA8),
                            )
                        },
                    ),
                )
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFFF6E40), Color(0xFFFFAB91), Color(0xFFE53935)),
                            ),
                        ),
                )
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = "MIDNIGHT SYNTH",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        color = if (isDark) Color.White.copy(alpha = 0.9f) else Color(0xFF1A1A24),
                    )
                    Text(
                        text = "Optical preview behind live lenses",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF3A3A48),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981).copy(alpha = 0.85f)),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showMiniPlayer) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .then(
                            Modifier.liquidGlass(
                                shape = CircleShape,
                                config = config,
                                backdrop = previewBackdrop,
                            ),
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
                    )
                    Text(
                        text = "Resonance — Analog Mix",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = inkColor,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = inkColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (showNavBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .then(
                            Modifier.liquidGlass(
                                shape = CircleShape,
                                config = config,
                                backdrop = previewBackdrop,
                            ),
                        )
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val items = listOf(
                        Icons.Rounded.Home to "Home",
                        Icons.Rounded.Search to "Search",
                        Icons.Rounded.LibraryMusic to "Library",
                    )
                    items.forEachIndexed { idx, (icon, label) ->
                        val active = idx == selectedTab
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) inkColor.copy(alpha = if (isDark) 0.14f else 0.10f)
                                    else Color.Transparent,
                                )
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) inkColor else inkColor.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) inkColor else inkColor.copy(alpha = 0.65f),
                            )
                        }
                    }
                }
            }
        }
    }
}
