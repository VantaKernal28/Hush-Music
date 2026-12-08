package com.music.bitchord.ui.components.expressive

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.ui.components.BottomTab
import com.music.bitchord.ui.components.NAV_BAR_GUTTER
import com.music.bitchord.ui.components.NAV_BAR_LIFT
import com.music.bitchord.ui.components.PILL_INSET
import com.music.bitchord.ui.components.floatingBarInsets
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.hazeEffect

/**
 * Material 3 Expressive (M3E) Navigation Bar.
 *
 * Visual & Motion Craft:
 * - Floating tactile stadium pill with bouncy spring animated indicator.
 * - Indicator travels between tabs using [ExpressiveMotion.SpatialSpring] with natural inertia.
 * - Individual tab press squish & overshoot recoil using [expressiveClickable] and tactile haptics.
 * - Bold chunky icon and label hierarchy matching M3E standards.
 */
@OptIn(ExperimentalHazeMaterialsApi::class, ExperimentalFoundationApi::class)
@Composable
fun ExpressiveNavBar(
    tabs: List<BottomTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onTabLongClick: ((Int) -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val materialUi by AppSettings.materialUiMode.collectAsStateWithLifecycle()
    val frostedGlass by AppSettings.frostedGlass.collectAsStateWithLifecycle()
    val navBarShapeName by AppSettings.m3eNavBarShape.collectAsStateWithLifecycle()
    val navBarCornerRadius by AppSettings.m3eNavBarCornerRadius.collectAsStateWithLifecycle()
    val navBarWidth by AppSettings.m3eNavBarWidth.collectAsStateWithLifecycle()
    val navBarHeight by AppSettings.m3eNavBarHeight.collectAsStateWithLifecycle()
    val navBarPadding by AppSettings.m3eNavBarPadding.collectAsStateWithLifecycle()
    val navBarTransparency by AppSettings.m3eNavBarTransparency.collectAsStateWithLifecycle()
    val navBarFrostedBlur by AppSettings.m3eNavBarFrostedBlur.collectAsStateWithLifecycle()
    val showLabels by AppSettings.m3eNavBarShowLabels.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    val currentShape = remember(navBarShapeName, navBarCornerRadius) {
        when (navBarShapeName) {
            "Pill", "Rounded Stadium" -> RoundedCornerShape(percent = 50)
            "Squircle Dock" -> RoundedCornerShape(navBarCornerRadius.dp)
            "Expressive Clover-Edge" -> M3EShapes.WavyOctagon8
            else -> RoundedCornerShape(navBarCornerRadius.dp)
        }
    }
    val pillShape = remember { RoundedCornerShape(percent = 50) }

    val surfaceAlpha = (0.15f + navBarTransparency * 0.85f).coerceIn(0.15f, 1.0f)
    val containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = surfaceAlpha)
    val isFrosted = (navBarFrostedBlur > 0.02f || frostedGlass) && hazeState != null
    val scaleSpec = if (reduceAnimation) snap() else ExpressiveMotion.FastSpatialFloat

    if (materialUi && tabs.isNotEmpty()) {
        val searchTab = remember(tabs) { tabs.firstOrNull { it.id == "search" } }
        val coreTabs = remember(tabs, searchTab) {
            if (searchTab != null && tabs.size > 1) tabs.filterNot { it === searchTab } else tabs
        }
        val circleShape = remember { CircleShape }

        Box(
            modifier = modifier
                .windowInsetsPadding(floatingBarInsets)
                .padding(bottom = navBarPadding.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(navBarWidth)
                    .padding(horizontal = if (navBarWidth > 0.96f) NAV_BAR_GUTTER else 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Main tabs pill (Home, Explore, Library)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(navBarHeight.dp)
                        .clip(currentShape)
                        .then(
                            if (isFrosted && hazeState != null) {
                                Modifier
                                    .hazeEffect(
                                        state = hazeState,
                                        style = HazeMaterials.regular(containerColor).copy(
                                            blurRadius = (navBarFrostedBlur * 32f).coerceIn(4f, 32f).dp,
                                        ),
                                    )
                                    .background(containerColor)
                            } else {
                                Modifier.background(containerColor)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            shape = currentShape,
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        coreTabs.forEachIndexed { index, tab ->
                            val tabIdx = tab.resolvedIndex(index)
                            val isSelected = tabIdx == selectedIndex
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val tabScale by animateFloatAsState(
                                targetValue = if (!reduceAnimation && isPressed) 0.90f else 1.0f,
                                animationSpec = scaleSpec,
                                label = "coreTabScale_$tabIdx",
                            )

                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = tabScale
                                        scaleY = tabScale
                                    }
                                    .clip(pillShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        onClick = {
                                            if (!isSelected) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onTabSelected(tabIdx)
                                        },
                                        onLongClick = onTabLongClick?.let { longClick ->
                                            {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                longClick(tabIdx)
                                            }
                                        },
                                    )
                                    .padding(
                                        horizontal = if (isSelected) 14.dp else 12.dp,
                                        vertical = 8.dp,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label,
                                        tint = if (isSelected) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(24.dp),
                                    )
                                    AnimatedVisibility(
                                        visible = isSelected && showLabels,
                                        enter = fadeIn(
                                            if (reduceAnimation) snap() else ExpressiveMotion.fastEffects(),
                                        ) + expandHorizontally(
                                            if (reduceAnimation) snap() else ExpressiveMotion.defaultSpatial(),
                                        ),
                                        exit = fadeOut(
                                            if (reduceAnimation) snap() else ExpressiveMotion.fastEffects(),
                                        ) + shrinkHorizontally(
                                            if (reduceAnimation) snap() else ExpressiveMotion.defaultSpatial(),
                                        ),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Detached Circular Search Button
                if (searchTab != null) {
                    val searchIdx = searchTab.resolvedIndex(3)
                    val isSearchSelected = selectedIndex == searchIdx
                    val searchInteraction = remember { MutableInteractionSource() }
                    val isSearchPressed by searchInteraction.collectIsPressedAsState()
                    val searchScale by animateFloatAsState(
                        targetValue = if (!reduceAnimation && isSearchPressed) 0.90f else 1.0f,
                        animationSpec = scaleSpec,
                        label = "searchTabScale",
                    )

                    Box(
                        modifier = Modifier
                            .size(navBarHeight.dp)
                            .graphicsLayer {
                                scaleX = searchScale
                                scaleY = searchScale
                            }
                            .clip(circleShape)
                            .then(
                                if (isSearchSelected) {
                                    Modifier.background(MaterialTheme.colorScheme.secondaryContainer)
                                } else if (isFrosted && hazeState != null) {
                                    Modifier
                                        .hazeEffect(
                                            state = hazeState,
                                            style = HazeMaterials.regular(containerColor).copy(
                                                blurRadius = (navBarFrostedBlur * 32f).coerceIn(4f, 32f).dp,
                                            ),
                                        )
                                        .background(containerColor)
                                } else {
                                    Modifier.background(containerColor)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                shape = circleShape,
                            )
                            .combinedClickable(
                                interactionSource = searchInteraction,
                                indication = null,
                                onClick = {
                                    if (!isSearchSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onTabSelected(searchIdx)
                                },
                                onLongClick = onTabLongClick?.let { longClick ->
                                    {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        longClick(searchIdx)
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = searchTab.icon,
                            contentDescription = searchTab.label,
                            tint = if (isSearchSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
        return
    }

    val tabCount = tabs.size

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val gapPx = with(density) { 6.dp.toPx() }

    val tabWidthPx = if (rowSize.width > 0 && tabCount > 0) {
        (rowSize.width - gapPx * (tabCount - 1)) / tabCount
    } else 0f
    val tabStepPx = if (rowSize.width > 0 && tabCount > 0) {
        (rowSize.width + gapPx) / tabCount
    } else 0f

    val activePosition = remember(tabs, selectedIndex) {
        tabs.indexOfFirst { tab -> tab.resolvedIndex(tabs.indexOf(tab)) == selectedIndex }.coerceAtLeast(0)
    }

    val indicatorOffsetPx by animateFloatAsState(
        targetValue = activePosition * tabStepPx,
        animationSpec = ExpressiveMotion.DefaultSpatialFloat,
        label = "m3eIndicatorOffset",
    )

    Box(
        modifier = modifier
            .windowInsetsPadding(floatingBarInsets)
            .padding(bottom = navBarPadding.dp)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(navBarWidth)
                .padding(horizontal = (NAV_BAR_GUTTER * (1f - (1f - navBarWidth))).coerceAtLeast(0.dp))
                .height(navBarHeight.dp)
                .shadow(elevation = 12.dp, shape = currentShape, ambientColor = Color.Black.copy(alpha = 0.25f))
                .clip(currentShape)
                .then(
                    if (isFrosted && hazeState != null) {
                        Modifier
                            .hazeEffect(
                                state = hazeState,
                                style = HazeMaterials.regular(containerColor).copy(
                                    blurRadius = (navBarFrostedBlur * 32f).coerceIn(4f, 32f).dp,
                                ),
                            )
                            .background(containerColor)
                    } else {
                        Modifier.background(containerColor)
                    }
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    shape = currentShape,
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
        // Sliding Active Indicator Pill
        if (tabWidthPx > 0f) {
            Box(
                modifier = Modifier
                    .width(with(density) { tabWidthPx.toDp() })
                    .height(with(density) { rowSize.height.toDp() })
                    .graphicsLayer { translationX = indicatorOffsetPx }
                    .clip(pillShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
            )
        }

        // Tabs Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { rowSize = it },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val tabIdx = tab.resolvedIndex(index)
                val isSelected = tabIdx == selectedIndex
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val tabScale by animateFloatAsState(
                    targetValue = if (isPressed) 0.88f else 1.0f,
                    animationSpec = ExpressiveMotion.FastSpatialFloat,
                    label = "tabScale_$tabIdx",
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    },
                    animationSpec = ExpressiveMotion.FastEffectsColor,
                    label = "tabColor_$tabIdx",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabSelected(tabIdx)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onTabLongClick?.invoke(tabIdx)
                            },
                        )
                        .graphicsLayer {
                            scaleX = tabScale
                            scaleY = tabScale
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(24.dp),
                        )
                        if (showLabels) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp,
                                ),
                                color = contentColor,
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
