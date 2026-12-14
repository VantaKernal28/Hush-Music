package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.IosSwitch
import com.music.bitchord.ui.components.expressive.ExpressiveMotion
import com.music.bitchord.ui.components.expressive.M3EShapes
import com.music.bitchord.ui.components.resolveNavBarShape
import com.music.bitchord.ui.icons.SfIcons
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import kotlin.math.roundToInt

private val MENU_BAR_SHAPES = listOf(
    "Pill" to "Classic floating rounded stadium capsule",
    "Rounded Stadium" to "Full 50% border radius stadium dock",
    "Squircle Dock" to "Smooth continuous curvature squircle",
    "Elevated Capsule" to "Compact tonal pill with subtle rim",
)

/**
 * Dedicated Material UI Menu Bar Settings Screen:
 * - Live interactive M3E Menu Bar preview banner at top reflecting geometry & optics in real time
 * - Shape Selector: Pill, Rounded Stadium, Squircle Dock, Elevated Capsule
 * - Corner Radius slider (12dp–40dp)
 * - Dimension sliders: Width (70%–100%), Height (52dp–80dp), Padding (4dp–18dp)
 * - Surface & Optics sliders: Transparency (0%–100%), Frosted Blur (0%–100%)
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun MaterialMenuBarSettingsSheet(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val navBarShape by AppSettings.m3eNavBarShape.collectAsStateWithLifecycle()
    val navBarCornerRadius by AppSettings.m3eNavBarCornerRadius.collectAsStateWithLifecycle()
    val navBarWidth by AppSettings.m3eNavBarWidth.collectAsStateWithLifecycle()
    val navBarHeight by AppSettings.m3eNavBarHeight.collectAsStateWithLifecycle()
    val navBarPadding by AppSettings.m3eNavBarPadding.collectAsStateWithLifecycle()
    val navBarIconSize by AppSettings.m3eNavBarIconSize.collectAsStateWithLifecycle()
    val navBarTransparency by AppSettings.m3eNavBarTransparency.collectAsStateWithLifecycle()
    val navBarFrostedBlur by AppSettings.m3eNavBarFrostedBlur.collectAsStateWithLifecycle()
    val tabOrderRaw by AppSettings.m3eNavBarTabOrder.collectAsStateWithLifecycle()
    val hiddenTabsRaw by AppSettings.m3eNavBarHiddenTabs.collectAsStateWithLifecycle()
    val showLabels by AppSettings.m3eNavBarShowLabels.collectAsStateWithLifecycle()

    val tabMeta = remember {
        mapOf(
            "home" to ("Home" to Icons.Rounded.Home),
            "explore" to ("Explore" to Icons.Rounded.Explore),
            "library" to ("Library" to Icons.Rounded.LibraryMusic),
            "search" to ("Search" to Icons.Rounded.Search),
        )
    }
    val orderedIds = remember(tabOrderRaw) {
        val valid = listOf("home", "explore", "library", "search")
        val parsed = tabOrderRaw.split(',').map { it.trim() }.filter { it in valid }
        (parsed + valid.filterNot { it in parsed }).distinct()
    }
    val hiddenIds = remember(hiddenTabsRaw) {
        hiddenTabsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() && it != "home" }.toSet()
    }
    val visibleTabIds = remember(orderedIds, hiddenIds) {
        orderedIds.filterNot { it in hiddenIds }
    }

    val isDark = MaterialTheme.colorScheme.surface.let {
        (0.299f * it.red + 0.587f * it.green + 0.114f * it.blue) < 0.5f
    }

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
                    text = "Material Menu Bar",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            MaterialMenuBarLivePreview(
                shapeName = navBarShape,
                cornerRadius = navBarCornerRadius,
                barWidth = navBarWidth,
                barHeight = navBarHeight,
                bottomPadding = navBarPadding,
                iconSize = navBarIconSize,
                transparency = navBarTransparency,
                frostedBlur = navBarFrostedBlur,
                visibleTabIds = visibleTabIds,
                tabMeta = tabMeta,
                showLabels = showLabels,
                isDark = isDark,
            )

            Spacer(Modifier.height(16.dp))

            // Section 0: TABS, ORDER & LABELS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TABS, ORDER & LABELS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 1.sp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                )
                TextButton(
                    onClick = {
                        AppSettings.setM3eNavBarTabOrder(listOf("home", "explore", "library", "search"))
                        AppSettings.setM3eNavBarHiddenTabs(emptySet())
                        AppSettings.setM3eNavBarShowLabels(true)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF18181E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { AppSettings.setM3eNavBarShowLabels(!showLabels) }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Show Tab Labels",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Display active tab text beside or under icons",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IosSwitch(
                            checked = showLabels,
                            onCheckedChange = AppSettings::setM3eNavBarShowLabels,
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 6.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )

                    orderedIds.forEachIndexed { idx, tabId ->
                        val (label, icon) = tabMeta[tabId] ?: return@forEachIndexed
                        val isVisible = tabId !in hiddenIds
                        val isLocked = tabId == "home"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isVisible) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = if (isVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val mutable = orderedIds.toMutableList()
                                        mutable[idx] = mutable[idx - 1].also { mutable[idx - 1] = mutable[idx] }
                                        AppSettings.setM3eNavBarTabOrder(mutable)
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Move $label up",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (idx < orderedIds.lastIndex) {
                                        val mutable = orderedIds.toMutableList()
                                        mutable[idx] = mutable[idx + 1].also { mutable[idx + 1] = mutable[idx] }
                                        AppSettings.setM3eNavBarTabOrder(mutable)
                                    }
                                },
                                enabled = idx < orderedIds.lastIndex,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDownward,
                                    contentDescription = "Move $label down",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            IosSwitch(
                                checked = isVisible,
                                enabled = !isLocked,
                                onCheckedChange = { checked ->
                                    if (!isLocked) {
                                        val next = if (checked) hiddenIds - tabId else hiddenIds + tabId
                                        AppSettings.setM3eNavBarHiddenTabs(next)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Section 1: SHAPE & GEOMETRY
            Text(
                text = "SHAPE & GEOMETRY",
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
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Menu Bar Shape",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MENU_BAR_SHAPES.forEach { (name, _) ->
                            val isSelected = navBarShape == name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else if (isDark) Color.White.copy(alpha = 0.08f)
                                        else Color.Black.copy(alpha = 0.06f)
                                    )
                                    .clickable { AppSettings.setM3eNavBarShape(name) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    SliderRow(
                        icon = SfIcons.Sliders,
                        title = "Corner Radius",
                        value = "$navBarCornerRadius dp",
                        sliderValue = navBarCornerRadius.toFloat(),
                        onSliderValue = { AppSettings.setM3eNavBarCornerRadius(it.roundToInt()) },
                        valueRange = 0f..40f,
                        steps = 39,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Section 2: DIMENSIONS
            Text(
                text = "DIMENSIONS",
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
                        icon = SfIcons.Tune,
                        title = "Menu Bar Width",
                        value = "${(navBarWidth * 100).roundToInt()}%",
                        sliderValue = navBarWidth,
                        onSliderValue = AppSettings::setM3eNavBarWidth,
                        valueRange = 0.70f..1.0f,
                        steps = 29,
                    )
                    SliderRow(
                        icon = SfIcons.Sliders,
                        title = "Menu Bar Height",
                        value = "$navBarHeight dp",
                        sliderValue = navBarHeight.toFloat(),
                        onSliderValue = { AppSettings.setM3eNavBarHeight(it.roundToInt()) },
                        valueRange = 56f..84f,
                        steps = 27,
                    )
                    SliderRow(
                        icon = SfIcons.Apps,
                        title = "Menu Bar Bottom Padding",
                        value = "$navBarPadding dp",
                        sliderValue = navBarPadding.toFloat(),
                        onSliderValue = { AppSettings.setM3eNavBarPadding(it.roundToInt()) },
                        valueRange = 0f..24f,
                        steps = 23,
                    )
                    SliderRow(
                        icon = SfIcons.AutoAwesome,
                        title = "Tab Icon Size",
                        value = "$navBarIconSize dp",
                        sliderValue = navBarIconSize.toFloat(),
                        onSliderValue = { AppSettings.setM3eNavBarIconSize(it.roundToInt()) },
                        valueRange = 18f..32f,
                        steps = 13,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Section 3: SURFACE & OPTICS
            Text(
                text = "SURFACE & OPTICS",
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
                        title = "Surface Transparency",
                        value = "${(navBarTransparency * 100).roundToInt()}%",
                        sliderValue = navBarTransparency,
                        onSliderValue = AppSettings::setM3eNavBarTransparency,
                        valueRange = 0f..1f,
                        steps = 19,
                    )
                    SliderRow(
                        icon = SfIcons.BlurOn,
                        title = "Frosted Blur Intensity",
                        value = "${(navBarFrostedBlur * 100).roundToInt()}%",
                        sliderValue = navBarFrostedBlur,
                        onSliderValue = {
                            AppSettings.setM3eNavBarFrostedBlur(it)
                            AppSettings.setM3eFrostedGlassIntensity(it)
                        },
                        valueRange = 0f..1f,
                        steps = 19,
                    )
                }
            }

            Spacer(Modifier.navigationBarsPadding().height(24.dp))
        }
    }
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun MaterialMenuBarLivePreview(
    shapeName: String,
    cornerRadius: Int,
    barWidth: Float,
    barHeight: Int,
    bottomPadding: Int,
    iconSize: Int,
    transparency: Float,
    frostedBlur: Float,
    visibleTabIds: List<String>,
    tabMeta: Map<String, Pair<String, ImageVector>>,
    showLabels: Boolean,
    isDark: Boolean,
) {
    var selectedId by remember(visibleTabIds) { mutableStateOf(visibleTabIds.firstOrNull() ?: "home") }
    val previewHaze = remember { HazeState() }
    val previewShape = RoundedCornerShape(24.dp)
    val barShape = remember(shapeName, cornerRadius) {
        resolveNavBarShape(shapeName, cornerRadius)
    }
    val surfaceAlpha = (0.15f + transparency * 0.85f).coerceIn(0.15f, 1.0f)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = surfaceAlpha)
    val hasDetachedSearch = visibleTabIds.contains("search") && visibleTabIds.size > 1
    val coreIds = visibleTabIds.filterNot { hasDetachedSearch && it == "search" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(previewShape)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                previewShape,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(previewHaze)
                .background(
                    Brush.linearGradient(
                        if (isDark) {
                            listOf(Color(0xFF1F2433), Color(0xFF2D1E36), Color(0xFF1A2F2C))
                        } else {
                            listOf(Color(0xFFE9E2FF), Color(0xFFD6F1EB), Color(0xFFFFE4D6))
                        },
                    ),
                )
                .padding(16.dp),
        ) {
            Text(
                text = "EXPRESSIVE MENU DOCK PREVIEW",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(barWidth.coerceIn(0.70f, 1f))
                .padding(horizontal = 12.dp)
                .padding(bottom = bottomPadding.dp.coerceIn(4.dp, 20.dp)),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(barHeight.dp.coerceIn(48.dp, 80.dp))
                    .clip(barShape)
                    .then(
                        if (frostedBlur > 0.02f) {
                            Modifier
                                .hazeEffect(
                                    state = previewHaze,
                                    style = HazeMaterials.regular(containerColor).copy(
                                        blurRadius = (frostedBlur * 32f).coerceIn(4f, 32f).dp,
                                    ),
                                )
                                .background(containerColor)
                        } else {
                            Modifier.background(containerColor)
                        },
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        barShape,
                    )
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                coreIds.forEach { id ->
                    val meta = tabMeta[id] ?: return@forEach
                    val selected = id == selectedId
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .then(
                                if (selected) Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                                else Modifier,
                            )
                            .clickable { selectedId = id }
                            .padding(horizontal = if (selected) 12.dp else 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = meta.second,
                            contentDescription = meta.first,
                            tint = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size((iconSize * 0.78f).roundToInt().coerceIn(14, 26).dp),
                        )
                        if (selected && showLabels) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = meta.first,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (hasDetachedSearch) {
                val searchMeta = tabMeta["search"]
                val searchSelected = selectedId == "search"
                val searchSize = barHeight.dp.coerceIn(48.dp, 80.dp)
                if (searchMeta != null) {
                    Box(
                        modifier = Modifier
                            .size(searchSize)
                            .clip(CircleShape)
                            .then(
                                if (searchSelected) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                                } else if (frostedBlur > 0.02f) {
                                    Modifier
                                        .hazeEffect(
                                            state = previewHaze,
                                            style = HazeMaterials.regular(containerColor).copy(
                                                blurRadius = (frostedBlur * 32f).coerceIn(4f, 32f).dp,
                                            ),
                                        )
                                        .background(containerColor)
                                } else {
                                    Modifier.background(containerColor)
                                },
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                CircleShape,
                            )
                            .clickable { selectedId = "search" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = searchMeta.second,
                            contentDescription = searchMeta.first,
                            tint = if (searchSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size((iconSize * 0.78f).roundToInt().coerceIn(14, 26).dp),
                        )
                    }
                }
            }
        }
    }
}
