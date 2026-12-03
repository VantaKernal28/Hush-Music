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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.IosSwitch
import com.music.bitchord.ui.components.expressive.ExpressiveMotion
import com.music.bitchord.ui.components.expressive.M3EShapes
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
    "Expressive Clover-Edge" to "Organic scalloped clover-edged container",
)

/**
 * Dedicated Material UI Menu Bar Settings Screen:
 * - Live interactive M3E Menu Bar preview banner at top reflecting geometry & optics in real time
 * - Shape Selector: Pill, Rounded Stadium, Squircle Dock, Expressive Clover-Edge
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

    val previewShape = when (navBarShape) {
        "Pill", "Rounded Stadium" -> RoundedCornerShape(percent = 50)
        "Squircle Dock" -> RoundedCornerShape(navBarCornerRadius.dp)
        "Expressive Clover-Edge" -> M3EShapes.WavyOctagon8
        else -> RoundedCornerShape(navBarCornerRadius.dp)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) Color(0xFF0F0F12) else MaterialTheme.colorScheme.background),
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
                        .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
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

            Spacer(Modifier.height(8.dp))

            // Top Live Interactive M3E Menu Bar Preview Banner
            var previewSelectedId by remember { mutableStateOf("home") }
            val previewHaze = remember { HazeState() }
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF18181E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = navBarPadding.dp.coerceAtLeast(6.dp)),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    // Simulated home cards background to show frosted blur effect via Haze
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(state = previewHaze)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)),
                            )
                        }
                    }

                    // Live M3E Menu Bar Interactive Preview Dock
                    val surfaceAlpha = (0.15f + navBarTransparency * 0.85f).coerceIn(0.15f, 1f)
                    val barSurface = if (isDark) {
                        Color(0xFF222228).copy(alpha = surfaceAlpha)
                    } else {
                        Color(0xFFF0EFF4).copy(alpha = surfaceAlpha)
                    }
                    val effectiveBlur = (navBarFrostedBlur * 28f).coerceIn(0f, 32f).dp
                    val hasSearch = "search" in visibleTabIds
                    val corePreviewIds = remember(visibleTabIds, hasSearch) {
                        if (hasSearch && visibleTabIds.size > 1) visibleTabIds.filterNot { it == "search" } else visibleTabIds
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth(navBarWidth)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Main Tab Capsule Dock
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(navBarHeight.dp)
                                .shadow(8.dp, previewShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                                .clip(previewShape)
                                .then(
                                    if (effectiveBlur > 1.dp) {
                                        Modifier.hazeEffect(
                                            state = previewHaze,
                                            style = HazeMaterials.regular(barSurface).copy(blurRadius = effectiveBlur),
                                        )
                                    } else Modifier
                                )
                                .background(barSurface)
                                .border(
                                    1.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                    previewShape,
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                corePreviewIds.forEach { tabId ->
                                    val (label, icon) = tabMeta[tabId] ?: return@forEach
                                    val isSelected = previewSelectedId == tabId
                                    val tabScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.05f else 1.0f,
                                        animationSpec = ExpressiveMotion.FastSpatialFloat,
                                        label = "previewTabScale_$tabId",
                                    )

                                    Box(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = tabScale
                                                scaleY = tabScale
                                            }
                                            .clip(RoundedCornerShape(50))
                                            .then(
                                                if (isSelected) {
                                                    Modifier
                                                        .background(MaterialTheme.colorScheme.primary)
                                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                                } else {
                                                    Modifier
                                                        .clickable { previewSelectedId = tabId }
                                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = label,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else if (isDark) Color.White.copy(alpha = 0.7f)
                                                else Color.Black.copy(alpha = 0.7f),
                                                modifier = Modifier.size(19.dp),
                                            )
                                            if (isSelected && showLabels) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 11.sp,
                                                    ),
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Detached Search Circle Button
                        if (hasSearch && visibleTabIds.size > 1) {
                            val isSearchSelected = previewSelectedId == "search"
                            val searchScale by animateFloatAsState(
                                targetValue = if (isSearchSelected) 1.08f else 1.0f,
                                animationSpec = ExpressiveMotion.FastSpatialFloat,
                                label = "previewSearchScale",
                            )
                            Box(
                                modifier = Modifier
                                    .size(navBarHeight.dp)
                                    .graphicsLayer {
                                        scaleX = searchScale
                                        scaleY = searchScale
                                    }
                                    .shadow(8.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                                    .clip(CircleShape)
                                    .then(
                                        if (!isSearchSelected && effectiveBlur > 1.dp) {
                                            Modifier.hazeEffect(
                                                state = previewHaze,
                                                style = HazeMaterials.regular(barSurface).copy(blurRadius = effectiveBlur),
                                            )
                                        } else Modifier
                                    )
                                    .background(if (isSearchSelected) MaterialTheme.colorScheme.primaryContainer else barSurface)
                                    .border(
                                        1.dp,
                                        if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                        CircleShape,
                                    )
                                    .clickable { previewSelectedId = "search" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = if (isSearchSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else if (isDark) Color.White.copy(alpha = 0.85f)
                                    else Color.Black.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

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

            Spacer(Modifier.navigationBarsPadding().height(120.dp))
        }
    }
}
