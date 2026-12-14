package com.music.bitchord.ui.screens

import com.music.bitchord.ui.components.trackArtSize
import com.music.bitchord.ui.components.contextClick
import com.music.bitchord.ui.AppUi
import com.music.bitchord.ui.components.expressive.SquircleShape
import com.music.bitchord.ui.components.expressive.expressiveClickable
import com.music.bitchord.ui.components.expressive.AnimatedEqualizerIndicator
import com.music.bitchord.ui.theme.UiStyleMode
import com.music.bitchord.ui.theme.currentUiStyleMode
import com.music.bitchord.ui.theme.hushSurfaceCard
import com.music.bitchord.ui.theme.rememberHushModeTokens
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import androidx.compose.material.icons.rounded.Settings
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.painterResource
import com.music.bitchord.ui.festive.GoldenLogo
import org.jetbrains.compose.resources.DrawableResource
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.music.bitchord.ui.components.longPressMenuClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import com.music.bitchord.ui.components.ShelfRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Storage
import com.music.bitchord.ui.icons.BitChordIcons
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.CARD_ART_PX
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ROW_ART_PX
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.ShelfLayout
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.TopPick
import com.music.bitchord.data.model.TopPickMood
import com.music.bitchord.data.model.UiState
import java.util.Locale
import com.music.bitchord.data.model.artworkAt
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.PAGE_GUTTER
import com.music.bitchord.ui.components.RowMoreButton
import com.music.bitchord.ui.components.PullToRefresh
import com.music.bitchord.ui.components.SHELF_CARD_WIDTH
import com.music.bitchord.ui.components.VideoThumbnails
import com.music.bitchord.ui.components.SearchPlayingBars
import com.music.bitchord.ui.components.SignInBanner
import com.music.bitchord.ui.components.feedMoreSkeleton
import com.music.bitchord.ui.components.feedSkeleton
import com.music.bitchord.ui.components.recentlyPlayedSkeleton
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.components.trackColumnWidth
import com.music.bitchord.ui.player.MeshGradientBackground
import com.music.bitchord.ui.player.MeshPalette

/** How far the Listen now heading and feed sit above the shared top inset. */
private val HOME_TITLE_LIFT = 28.dp

private const val RECENTS_TITLE = "Recents"
private const val RECENT_TRACKS_PER_COLUMN = 3

internal enum class HomeFeedCategory(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    MIXES("Albums & Mixes"),
    VIDEOS("Videos"),
}

internal fun HomeShelf.matchesCategory(category: HomeFeedCategory): Boolean = when (category) {
    HomeFeedCategory.ALL -> true
    HomeFeedCategory.SONGS -> layout == ShelfLayout.LIST || items.any { it.videoId != null && !it.isVideo }
    HomeFeedCategory.MIXES -> items.any { it.browseId != null }
    HomeFeedCategory.VIDEOS -> items.any { it.isVideo }
}

internal fun List<HomeShelf>.availableCategories(): List<HomeFeedCategory> {
    val shelves = this
    if (shelves.isEmpty()) return listOf(HomeFeedCategory.ALL)
    return buildList {
        add(HomeFeedCategory.ALL)
        if (shelves.any { it.matchesCategory(HomeFeedCategory.SONGS) }) add(HomeFeedCategory.SONGS)
        if (shelves.any { it.matchesCategory(HomeFeedCategory.MIXES) }) add(HomeFeedCategory.MIXES)
        if (shelves.any { it.matchesCategory(HomeFeedCategory.VIDEOS) }) add(HomeFeedCategory.VIDEOS)
    }
}

internal fun List<HomeShelf>.filterByCategory(category: HomeFeedCategory): List<HomeShelf> =
    if (category == HomeFeedCategory.ALL) this else filter { it.matchesCategory(category) }

private fun List<ShelfItem>.playingItemMatcher(song: Song?): (ShelfItem) -> Boolean {
    song ?: return { false }
    // The card that was played, when the shelf holds it, and only that one —
    // see [com.music.bitchord.data.model.playingRowMatcher], which rows use.
    if (any { it.videoId == song.videoId }) return { it.videoId == song.videoId }
    val byName = firstOrNull { it.videoId != null && it.title == song.title && it.subtitle == song.artist }
        ?: return { false }
    return { it == byName }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState<List<HomeShelf>>,
    listState: LazyListState,
    /** The tapped item and the recommendation shelf it came from. */
    onItemClick: (ShelfItem, String) -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: PullToRefreshState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    /** The page's heading, or null for none — the desktop's pages carry no heading. */
    title: String?,
    /** Casts the wordmark above the heading in glowing gold, for a festival. */
    festiveLogo: Boolean = false,
    /** Tapping the festive wordmark, e.g. to bring its greeting back. */
    onFestiveLogoClick: (() -> Unit)? = null,
    signedIn: Boolean = true,
    onSignIn: (() -> Unit)? = null,
    /**
     * Holding a card rather than tapping it. Every card on the feed answers,
     * whichever kind it is: the caller reads the item the same way it does for
     * a tap, so a track card opens the track menu and a card that points at a
     * collection opens the album / playlist one.
     */
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    // Explore doesn't page — only Home has a continuation worth following.
    onLoadMore: (() -> Unit)? = null,
    loadingMore: Boolean = false,
    recentlyPlayedLoading: Boolean = false,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    /**
     * The "Top Picks for You" row above Recents. Null while it has not been
     * built yet, empty when there is nothing to pick from. The row is only
     * drawn by a caller that can act on it, i.e. passes [onTopPickClick].
     */
    topPicks: List<TopPick>? = null,
    topPicksLoading: Boolean = false,
    /** The signed-in account's name, for the personal station's "Name's Station". */
    listenerName: String? = null,
    onTopPickClick: ((TopPick, String) -> Unit)? = null,
    onTopPickLongPress: ((TopPick) -> Unit)? = null,
    /** A Find Your Mood tile, and its name. The shelf is only drawn when this is set. */
    onMoodClick: ((TopPickMood, String) -> Unit)? = null,
    /** Find Your Mood's Show all: every mood and activity. */
    onMoodsShowAll: () -> Unit = {},
    /** Interactive M3E Hero "Your Mix" Shuffle action. */
    onShuffleMix: (() -> Unit)? = null,
    /** Opens the interactive "Your Mix" liquid popup card when the hero artwork shape is tapped. */
    onHeroMixClick: (() -> Unit)? = null,
    /** Opens Hush Music Wrap directly from Home. */
    onOpenWrap: (() -> Unit)? = null,
    /** Whether the Top Picks and mood artwork may animate — see [LocalArtworkMotion]. */
    artworkMotion: Boolean = true,
) {
    // Top Picks' pictures and motion wait for the feed — see LocalArtworkImages.
    val feedReady = state !is UiState.Loading
    CompositionLocalProvider(
        LocalArtworkMotion provides (artworkMotion && feedReady),
        LocalArtworkImages provides feedReady,
    ) {
    // The loops also hold still while the feed is being scrolled — see
    // LocalArtworkScrolling for why that is asked rather than provided.
    PausedWhileScrolling(listState) {

    PullToRefresh(
        refreshing = refreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
    ) {
        val uiMode = currentUiStyleMode()
        val isM3E = uiMode.isMaterial
        val categories = remember(state) {
            (state as? UiState.Success)?.data?.availableCategories() ?: listOf(HomeFeedCategory.ALL)
        }
        var selectedCategory by remember { mutableStateOf(HomeFeedCategory.ALL) }
        if (selectedCategory !in categories) selectedCategory = HomeFeedCategory.ALL
        val visibleShelves = remember(state, selectedCategory) {
            (state as? UiState.Success)?.data?.filterByCategory(selectedCategory).orEmpty()
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // The heading sits higher than the other tabs' first row: pull the
            // whole feed up by [HOME_TITLE_LIFT] with it.
            contentPadding = if (title != null) {
                if (isM3E) {
                    PaddingValues(
                        top = contentPadding.calculateTopPadding(),
                        bottom = contentPadding.calculateBottomPadding(),
                    )
                } else {
                    PaddingValues(
                        top = (contentPadding.calculateTopPadding() - HOME_TITLE_LIFT).coerceAtLeast(0.dp),
                        bottom = contentPadding.calculateBottomPadding(),
                    )
                }
            } else {
                contentPadding
            },
        ) {
            if (title != null) {
                val heroArt = currentSong?.thumbnailUrl
                    ?: topPicks?.firstOrNull()?.images?.firstOrNull()
                    ?: (state as? UiState.Success)?.data?.firstOrNull()?.items?.firstOrNull()?.thumbnailUrl
                item {
                    HomeTitle(
                        title = title,
                        listenerName = listenerName,
                        festiveLogo = festiveLogo,
                        onFestiveLogoClick = onFestiveLogoClick,
                        heroArtworkUri = heroArt,
                        onShuffleMix = onShuffleMix,
                        onHeroMixClick = onHeroMixClick,
                        onOpenWrap = onOpenWrap,
                        categories = categories,
                        selectedCategory = selectedCategory,
                        onCategorySelected = { selectedCategory = it },
                    )
                }
            }
            if (!isM3E && !signedIn && onSignIn != null) {
                item {
                    // Read in this item, so a scroll starting or ending
                    // recomposes the banner alone.
                    SignInBanner(
                        onSignIn = onSignIn,
                        modifier = Modifier.padding(bottom = 8.dp),
                        motion = LocalArtworkMotion.current && !listState.isScrollInProgress,
                    )
                }
            }
            if (onTopPickClick != null) {
                when {
                    !topPicks.isNullOrEmpty() -> item(key = "top-picks") {
                        TopPicksShelf(
                            picks = topPicks,
                            listenerName = listenerName,
                            onClick = onTopPickClick,
                            onLongPress = onTopPickLongPress,
                        )
                    }
                    topPicks == null && topPicksLoading -> topPicksSkeleton()
                }
            }
            when (state) {
                is UiState.Loading -> {
                    if (recentlyPlayedLoading) {
                        recentlyPlayedSkeleton()
                    }
                    feedSkeleton()
                }
                is UiState.Error -> item {
                    MessageState(state.message, actionLabel = stringResource(Res.string.retry), onAction = onRetry)
                }
                is UiState.Success -> {
                    if (recentlyPlayedLoading) {
                        recentlyPlayedSkeleton()
                    }
                    itemsIndexedShelves(
                        shelves = visibleShelves,
                        onMoodClick = onMoodClick,
                        onMoodsShowAll = onMoodsShowAll,
                        onItemClick = onItemClick,
                        onItemLongPress = onItemLongPress,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                    )
                    if (loadingMore) feedMoreSkeleton()
                }
            }
        }
    }

    }
    }

    if (onLoadMore != null && state is UiState.Success) {
        val loadMore by rememberUpdatedState(onLoadMore)
        // Re-checked on every layout change, rather than on the rising edge of
        // "the tail is in view". A page that appends only a shelf or two leaves
        // the list still near its end, so an edge-triggered effect would never
        // fire a second time: the feed dead-ended at the bottom with no
        // skeleton and no request in flight to explain it. Restarting on
        // [loadingMore] re-checks the moment a page settles, so the next one is
        // asked for while the tail is still on screen to show it loading.
        LaunchedEffect(listState, loadingMore) {
            snapshotFlow {
                val layout = listState.layoutInfo
                (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
            }.collect { (lastVisible, total) ->
                if (!loadingMore && total > 0 && lastVisible >= total - 3) loadMore()
            }
        }
    }
}

/** Recents mirrors the artist page's top-tracks pager; other shelves use square cards. */
private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedShelves(
    shelves: List<HomeShelf>,
    onItemClick: (ShelfItem, String) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
    onMoodClick: ((TopPickMood, String) -> Unit)? = null,
    onMoodsShowAll: () -> Unit = {},
) {
    shelves.forEachIndexed { index, shelf ->
        // Find Your Mood follows the lead shelf, as on Apple Music's Home.
        if (index == 1 && onMoodClick != null) {
            item(key = "find-your-mood") { FindYourMoodShelf(onMoodClick, onMoodsShowAll) }
        }
        item(key = shelf.title + index) {
            val openItem: (ShelfItem) -> Unit = { item -> onItemClick(item, shelf.title) }
            // Listen again and Quick picks are lists on the web player, as
            // Recents is here: one pager for all three.
            if (shelf.layout == ShelfLayout.LIST ||
                (index == 0 && shelf.title.equals(RECENTS_TITLE, ignoreCase = true))
            ) {
                RecentShelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                )
            } else {
                Shelf(
                    shelf = shelf,
                    onItemClick = openItem,
                    onItemLongPress = onItemLongPress,
                    currentSong = currentSong,
                    isPlaying = isPlaying,
                )
            }
        }
    }
}

/** The same four-rows-per-page treatment used by an artist's Top songs. */
@Composable
private fun RecentShelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)?,
    currentSong: Song?,
    isPlaying: Boolean,
) {
    Column(Modifier.padding(bottom = 22.dp)) {
        RecentSectionHeader(title = localizeShelfTitle(shelf.title), subtitle = localizeShelfSubtitle(shelf.subtitle))
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        BoxWithConstraints {
            val columnWidth = trackColumnWidth(maxWidth)
            ShelfRow(
                contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shelf.items.chunked(RECENT_TRACKS_PER_COLUMN)) { column ->
                    Column(
                        modifier = Modifier.width(columnWidth),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        column.forEach { item ->
                            RecentTrackRow(
                                item = item,
                                onClick = { onItemClick(item) },
                                onLongPress = onItemLongPress?.let { { it(item) } },
                                isCurrent = isCurrentItem(item),
                                isPlaying = isCurrentItem(item) && isPlaying,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSectionHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RecentTrackRow(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean,
    isPlaying: Boolean,
) {
    CompactTrackRow(
        title = item.title,
        subtitle = item.subtitle,
        thumbnailUrl = item.thumbnailUrl,
        onClick = onClick,
        onLongPress = onLongPress,
        isCurrent = isCurrent,
        isPlaying = isPlaying,
        isVideo = item.isVideo,
    )
}

/**
 * One row of Recents' four-to-a-column pager. Public so the desktop artist page
 * can list its top songs the same way.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactTrackRow(
    title: String,
    subtitle: String,
    thumbnailUrl: String?,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    /** A music video: its thumbnail at 16:9 rather than squared off. */
    isVideo: Boolean = false,
) {
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isM3E = uiMode.isMaterial
    val trackShape = when (uiMode) {
        UiStyleMode.MATERIAL_EXPRESSIVE -> RoundedCornerShape(16.dp)
        UiStyleMode.LIQUID_GLASS -> RoundedCornerShape(10.dp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isM3E) {
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else Color.Transparent,
                        )
                } else {
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isCurrent) {
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.11f)
                            } else {
                                Color.Transparent
                            },
                        )
                },
            )
            .longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
            .contextClick(onLongPress)
            .padding(
                horizontal = if (isCurrent) 8.dp else 0.dp,
                vertical = if (isM3E) 6.dp else 4.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.trackArtSize(48.dp, isVideo)) {
            AsyncImage(
                model = thumbnailUrl.artworkAt(ROW_ART_PX),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .clip(trackShape)
                    .thumbnailBorder(trackShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
            if (isCurrent && isPlaying) {
                if (isM3E) {
                    AnimatedEqualizerIndicator(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    SearchPlayingBars(Modifier.align(Alignment.Center))
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isM3E && isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onLongPress != null) {
            RowMoreButton(onClick = onLongPress)
        }
    }
}

/**
 * Personalized greeting / M3E hero mix header with dynamic category filter pills.
 */
@Composable
private fun HomeTitle(
    title: String,
    listenerName: String? = null,
    modifier: Modifier = Modifier,
    festiveLogo: Boolean = false,
    onFestiveLogoClick: (() -> Unit)? = null,
    heroArtworkUri: String? = null,
    onShuffleMix: (() -> Unit)? = null,
    onHeroMixClick: (() -> Unit)? = null,
    onOpenWrap: (() -> Unit)? = null,
    categories: List<HomeFeedCategory> = listOf(HomeFeedCategory.ALL),
    selectedCategory: HomeFeedCategory = HomeFeedCategory.ALL,
    onCategorySelected: (HomeFeedCategory) -> Unit = {},
) {
    val hour = remember { java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) }
    val name = listenerName?.takeIf { it.isNotBlank() && it != "Listener" }
    val fullGreeting = remember(name, hour) {
        val prompts = when (hour) {
            in 5..11 -> listOf(
                if (name != null) "Discover something fresh today, $name?" else "Discover something fresh today?",
                if (name != null) "Ready to wake up with fresh beats, $name?" else "Ready for morning beats?",
                if (name != null) "Good morning, $name" else "Good morning",
            )
            in 12..16 -> listOf(
                if (name != null) "Wanna hop into Jazz, $name?" else "Wanna hop into Jazz today?",
                if (name != null) "Turn up the energy, $name?" else "Turn up the energy today?",
                if (name != null) "Good afternoon, $name" else "Good afternoon",
            )
            in 17..21 -> listOf(
                if (name != null) "Ready to unwind with Lo-Fi, $name?" else "Ready to unwind with Lo-Fi?",
                if (name != null) "Wanna sink into something smooth, $name?" else "Craving smooth melodies?",
                if (name != null) "Good evening, $name" else "Good evening",
            )
            else -> listOf(
                if (name != null) "Craving some late-night Indie, $name?" else "Craving some late-night Indie?",
                if (name != null) "Ready to unwind with Lo-Fi, $name?" else "Ready to unwind with Lo-Fi?",
                if (name != null) "Late night listening session, $name?" else "Late night listening session",
            )
        }
        val seed = (System.currentTimeMillis() / (1000 * 60 * 30)).toInt()
        prompts[kotlin.math.abs(seed) % prompts.size]
    }

    val uiMode = currentUiStyleMode()

    when (uiMode) {
        UiStyleMode.MATERIAL_EXPRESSIVE -> {
            val bentoShape = remember { SquircleShape(30.dp) }
            val playPillShape = remember { CircleShape }
            val shuffleShape = remember { RoundedCornerShape(16.dp) }
            val heroArtShape = remember { SquircleShape(24.dp) }
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val heroBackdrop = Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerHigh,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.42f else 0.52f),
                ),
            )
            Column(
                modifier = modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp),
            ) {
                Spacer(Modifier.height(4.dp))

                // Upper-half Material 3 Expressive Bento Mix Showcase (greeting = center of attraction)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 216.dp)
                        .clip(bentoShape)
                        .background(heroBackdrop)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.38f),
                            bentoShape,
                        )
                        .padding(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "TODAY'S MIX",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.9.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = fullGreeting,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 31.sp,
                                        lineHeight = 35.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.8).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(Modifier.width(14.dp))

                            Box(
                                modifier = Modifier
                                    .size(114.dp)
                                    .clip(heroArtShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), heroArtShape)
                                    .expressiveClickable { (onHeroMixClick ?: onShuffleMix)?.invoke() },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!heroArtworkUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = heroArtworkUri,
                                        contentDescription = "Mix Artwork",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.LibraryMusic,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(46.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(playPillShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .expressiveClickable { (onHeroMixClick ?: onShuffleMix)?.invoke() }
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Mix",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "Play Mix",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(shuffleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), shuffleShape)
                                    .expressiveClickable { (onShuffleMix ?: onHeroMixClick)?.invoke() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            if (onOpenWrap != null) {
                                Box(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), CircleShape)
                                        .expressiveClickable(onClick = onOpenWrap)
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        androidx.compose.foundation.Image(
                                            painter = org.jetbrains.compose.resources.painterResource(
                                                com.music.bitchord.sharedui.resources.Res.drawable.ic_hush_transparent_logo,
                                            ),
                                            contentDescription = "Hush Wrap",
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Wrap",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (categories.size > 1) {
                    Spacer(Modifier.height(14.dp))
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(categories) { category ->
                            val active = selectedCategory == category
                            val pillBg = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                            val pillFg = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            val icon = when (category) {
                                HomeFeedCategory.ALL -> Icons.Rounded.Folder
                                HomeFeedCategory.SONGS -> Icons.Rounded.LibraryMusic
                                HomeFeedCategory.MIXES -> Icons.Rounded.GraphicEq
                                HomeFeedCategory.VIDEOS -> Icons.Rounded.PlayArrow
                            }
                            Box(
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .expressiveClickable { onCategorySelected(category) }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    modifier = Modifier.wrapContentWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = pillFg,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = category.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = pillFg,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        UiStyleMode.LIQUID_GLASS -> {
            val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            val glassFill = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFEEEFF6)
            val heroSurface = if (isDark) {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                    ),
                )
            } else {
                Brush.linearGradient(
                    listOf(
                        Color(0xFFF6F7FB),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ),
                )
            }
            val glassRim = Brush.verticalGradient(
                listOf(
                    if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.12f),
                    if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                ),
            )
            val heroShape = remember { RoundedCornerShape(28.dp) }
            val heroArtShape = remember { RoundedCornerShape(20.dp) }
            Column(modifier = modifier.padding(horizontal = PAGE_GUTTER, vertical = 8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 212.dp)
                        .clip(heroShape)
                        .background(heroSurface)
                        .border(0.9.dp, glassRim, heroShape)
                        .padding(20.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "FOR YOU • DAILY MIX",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.0.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = fullGreeting,
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 31.sp,
                                        lineHeight = 35.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.75).sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (!heroArtworkUri.isNullOrBlank()) {
                                Spacer(Modifier.width(14.dp))
                                AsyncImage(
                                    model = heroArtworkUri,
                                    contentDescription = "Mix Artwork",
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(heroArtShape)
                                        .border(0.9.dp, glassRim, heroArtShape)
                                        .clickable { (onHeroMixClick ?: onShuffleMix)?.invoke() },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (onHeroMixClick != null || onShuffleMix != null) {
                                Box(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .clickable { (onHeroMixClick ?: onShuffleMix)?.invoke() }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play Mix",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Play Mix",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .clip(CircleShape)
                                        .background(glassFill, CircleShape)
                                        .border(0.75.dp, glassRim, CircleShape)
                                        .clickable { (onShuffleMix ?: onHeroMixClick)?.invoke() }
                                        .padding(horizontal = 13.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = "Quick Shuffle",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Shuffle",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                            if (onOpenWrap != null) {
                                Box(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .clip(CircleShape)
                                        .background(glassFill, CircleShape)
                                        .border(0.75.dp, glassRim, CircleShape)
                                        .clickable(onClick = onOpenWrap)
                                        .padding(horizontal = 13.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        androidx.compose.foundation.Image(
                                            painter = org.jetbrains.compose.resources.painterResource(
                                                com.music.bitchord.sharedui.resources.Res.drawable.ic_hush_transparent_logo,
                                            ),
                                            contentDescription = "Hush Wrap",
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = "Wrap",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (categories.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(categories) { category ->
                            val active = selectedCategory == category
                            val pillBg = if (active) MaterialTheme.colorScheme.onBackground else glassFill
                            val pillFg = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg, CircleShape)
                                    .then(
                                        if (!active) Modifier.border(0.75.dp, glassRim, CircleShape)
                                        else Modifier,
                                    )
                                    .clickable { onCategorySelected(category) }
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = pillFg,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The wordmark's height against the heading's font size. */
private const val LOGO_TO_FONT = 0.9f

/** ic_logo's viewport, 730 x 484. */
private const val LOGO_ASPECT = 730f / 484f

/**
 * Shared by the home feed, Explore and Library so headings line up across tabs.
 *
 * [onShowAll] is only ever set on Library, whose rows stop at five cards
 * rather than running the shelf's whole length — see [LibraryGridShelf].
 * Home and Explore never pass it, so their heading is unchanged.
 */
@Composable
internal fun SectionHeader(title: String, subtitle: String = "", onShowAll: (() -> Unit)? = null) {
    val uiMode = currentUiStyleMode()
    val displayTitle = localizeShelfTitle(title)
    val displaySubtitle = localizeShelfSubtitle(subtitle)
    Row(
        modifier = Modifier
            .padding(horizontal = PAGE_GUTTER, vertical = 10.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = displayTitle,
                style = when (uiMode) {
                    UiStyleMode.MATERIAL_EXPRESSIVE -> MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                    )
                    UiStyleMode.LIQUID_GLASS -> MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (displaySubtitle.isNotBlank()) {
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onShowAll != null) {
            Text(
                text = stringResource(Res.string.show_all),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable(onClick = onShowAll)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
            )
        }
    }
}
@Composable
internal fun localizeShelfTitle(title: String): String {
    val trimmed = title.trim()
    return when {
        trimmed.equals("Recents", ignoreCase = true) ||
            trimmed.equals("Recently played", ignoreCase = true) ||
            trimmed.equals("Gần đây", ignoreCase = true) ||
            trimmed.equals("最近", ignoreCase = true) ->
            stringResource(Res.string.shelf_recents)
        trimmed.equals("Playlists", ignoreCase = true) ||
            trimmed.equals("Danh sách phát", ignoreCase = true) ||
            trimmed.equals("再生リスト", ignoreCase = true) ->
            stringResource(Res.string.playlists)
        trimmed.equals("Albums", ignoreCase = true) ||
            trimmed.equals("Album", ignoreCase = true) ||
            trimmed.equals("アルバム", ignoreCase = true) ->
            stringResource(Res.string.albums)
        trimmed.equals("Artists", ignoreCase = true) ||
            trimmed.equals("Nghệ sĩ", ignoreCase = true) ||
            trimmed.equals("アーティスト", ignoreCase = true) ->
            stringResource(Res.string.artists)
        trimmed.equals("Subscriptions", ignoreCase = true) ||
            trimmed.equals("Đã đăng ký", ignoreCase = true) ||
            trimmed.equals("登録チャンネル", ignoreCase = true) ->
            stringResource(Res.string.subscriptions)
        trimmed.equals("Trending community playlists", ignoreCase = true) ||
            trimmed.equals("Danh sách phát cộng đồng thịnh hành", ignoreCase = true) ||
            trimmed.equals("Danh sách phát thịnh hành trong cộng đồng người dùng", ignoreCase = true) ||
            trimmed.equals("急上昇のコミュニティ再生リスト", ignoreCase = true) ->
            stringResource(Res.string.shelf_trending_community_playlists)
        trimmed.equals("Featured playlists for you", ignoreCase = true) ||
            trimmed.equals("Danh sách phát đề xuất cho bạn", ignoreCase = true) ||
            trimmed.equals("Danh sách phát nổi bật dành cho bạn", ignoreCase = true) ||
            trimmed.equals("おすすめの再生リスト", ignoreCase = true) ->
            stringResource(Res.string.shelf_featured_playlists_for_you)
        trimmed.equals("Quick picks", ignoreCase = true) ||
            trimmed.equals("Lựa chọn nhanh", ignoreCase = true) ||
            trimmed.equals("Chọn nhanh đài phát", ignoreCase = true) ||
            trimmed.equals("クイック ミックス", ignoreCase = true) ->
            stringResource(Res.string.shelf_quick_picks)
        trimmed.equals("Listen again", ignoreCase = true) ||
            trimmed.equals("Nghe lại", ignoreCase = true) ||
            trimmed.equals("もう一度聴く", ignoreCase = true) ->
            stringResource(Res.string.shelf_listen_again)
        trimmed.equals("Mixed for you", ignoreCase = true) ||
            trimmed.equals("Dành riêng cho bạn", ignoreCase = true) ||
            trimmed.equals("ミックス", ignoreCase = true) ->
            stringResource(Res.string.shelf_mixed_for_you)
        trimmed.startsWith("Similar to", ignoreCase = true) -> {
            val rest = trimmed.substring(10).trim()
            stringResource(Res.string.shelf_similar_to, rest)
        }
        trimmed.startsWith("Tương tự như", ignoreCase = true) -> {
            val rest = trimmed.substring(12).trim()
            stringResource(Res.string.shelf_similar_to, rest)
        }
        trimmed.equals("Forgotten favorites", ignoreCase = true) ||
            trimmed.equals("Giai điệu quen thuộc", ignoreCase = true) ||
            trimmed.equals("よく聴いたお気に入りの曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_forgotten_favorites)
        trimmed.equals("Recommended music videos", ignoreCase = true) ||
            trimmed.equals("Video âm nhạc đề xuất", ignoreCase = true) ||
            trimmed.equals("おすすめのミュージック ビデオ", ignoreCase = true) ->
            stringResource(Res.string.shelf_recommended_music_videos)
        trimmed.equals("From your library", ignoreCase = true) ||
            trimmed.equals("Từ thư viện của bạn", ignoreCase = true) ||
            trimmed.equals("ライブラリから", ignoreCase = true) ->
            stringResource(Res.string.shelf_from_your_library)
        trimmed.equals("Charts", ignoreCase = true) ||
            trimmed.equals("Bảng xếp hạng", ignoreCase = true) ||
            trimmed.equals("チャート", ignoreCase = true) ->
            stringResource(Res.string.shelf_charts)
        trimmed.equals("New releases", ignoreCase = true) ||
            trimmed.equals("Bản phát hành mới", ignoreCase = true) ||
            trimmed.equals("最新リリース", ignoreCase = true) ->
            stringResource(Res.string.shelf_new_releases)
        trimmed.equals("Top music videos", ignoreCase = true) ||
            trimmed.equals("Video âm nhạc hàng đầu", ignoreCase = true) ||
            trimmed.equals("人気のミュージック ビデオ", ignoreCase = true) ->
            stringResource(Res.string.shelf_top_music_videos)
        trimmed.equals("For you", ignoreCase = true) ||
            trimmed.equals("Dành cho bạn", ignoreCase = true) ||
            trimmed.equals("あなたへのおすすめ", ignoreCase = true) ->
            stringResource(Res.string.shelf_for_you)
        trimmed.equals("Hits today", ignoreCase = true) ||
            trimmed.equals("Today's Hits", ignoreCase = true) ||
            trimmed.equals("Bản hit hôm nay", ignoreCase = true) ||
            trimmed.equals("今日のヒット曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_hits_today)
        trimmed.equals("Artists on the rise", ignoreCase = true) ||
            trimmed.equals("Nghệ sĩ đang lên", ignoreCase = true) ->
            stringResource(Res.string.shelf_artists_on_the_rise)
        trimmed.equals("Concerts", ignoreCase = true) ||
            trimmed.equals("Buổi hòa nhạc", ignoreCase = true) ||
            trimmed.equals("コンサート", ignoreCase = true) ->
            stringResource(Res.string.shelf_concerts)
        trimmed.startsWith("Shorts", ignoreCase = true) ||
            trimmed.equals("Shorts nổi bật", ignoreCase = true) ||
            trimmed.equals("ショート", ignoreCase = true) ->
            stringResource(Res.string.shelf_shorts)
        trimmed.equals("Trending", ignoreCase = true) ||
            trimmed.equals("Thịnh hành", ignoreCase = true) ||
            trimmed.equals("急上昇", ignoreCase = true) ->
            stringResource(Res.string.shelf_trending)
        else -> title
    }
}
@Composable
internal fun localizeShelfSubtitle(subtitle: String): String {
    val trimmed = subtitle.trim()
    return when {
        trimmed.equals("TOP TUNES RIGHT NOW", ignoreCase = true) ||
            trimmed.equals("Top tunes right now", ignoreCase = true) ||
            trimmed.equals("Giai điệu hàng đầu hiện nay", ignoreCase = true) ||
            trimmed.equals("注目の曲", ignoreCase = true) ->
            stringResource(Res.string.shelf_top_tunes_right_now)
        trimmed.equals("From the community", ignoreCase = true) ||
            trimmed.equals("Từ cộng đồng", ignoreCase = true) ||
            trimmed.equals("コミュニティより", ignoreCase = true) ->
            stringResource(Res.string.shelf_from_the_community)
        trimmed.equals("YouTube Charts", ignoreCase = true) ||
            trimmed.equals("Bảng xếp hạng YouTube", ignoreCase = true) ||
            trimmed.equals("YouTube チャート", ignoreCase = true) ->
            stringResource(Res.string.shelf_youtube_charts)
        else -> subtitle
    }
}

@Composable
internal fun localizeCardSubtitle(subtitle: String): String {
    if (subtitle.isBlank()) return subtitle
    val delimiter = " • "
    val parts = subtitle.split(delimiter)
    val songLabel = stringResource(Res.string.shelf_song_item)
    val singleLabel = stringResource(Res.string.shelf_single)
    val chartLabel = stringResource(Res.string.shelf_chart)
    val playlistLabel = stringResource(Res.string.playlist)
    val localizedParts = parts.map { part ->
        val trimmed = part.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        when {
            trimmed.equals("Song", ignoreCase = true) || trimmed.equals("Titre", ignoreCase = true) ||
                trimmed.equals("Bài hát", ignoreCase = true) || trimmed.equals("曲", ignoreCase = true) -> songLabel
            trimmed.equals("Single", ignoreCase = true) || trimmed.equals("Đĩa đơn", ignoreCase = true) ||
                trimmed.equals("シングル", ignoreCase = true) -> singleLabel
            trimmed.equals("Chart", ignoreCase = true) || trimmed.equals("Bảng xếp hạng", ignoreCase = true) ||
                trimmed.equals("チャート", ignoreCase = true) -> chartLabel
            trimmed.equals("Playlist", ignoreCase = true) || trimmed.equals("Danh sách phát", ignoreCase = true) ||
                trimmed.equals("再生リスト", ignoreCase = true) -> playlistLabel
            lower.endsWith(" views") || lower.endsWith(" view") || lower.endsWith(" lượt xem") ||
                lower.endsWith(" 回視聴") || lower.endsWith("回視聴") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_views_format, count) else part
            }
            lower.endsWith(" plays") || lower.endsWith(" play") || lower.endsWith(" lượt phát") ||
                lower.endsWith(" 回再生") || lower.endsWith("回再生") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_plays_format, count) else part
            }
            lower.endsWith(" songs") || lower.endsWith(" song") || lower.endsWith(" bài hát") ||
                lower.endsWith(" 曲") || lower.endsWith("曲") -> {
                val count = trimmed.substringBeforeLast(' ', "").trim()
                if (count.any { it.isDigit() }) stringResource(Res.string.card_songs_format, count) else part
            }
            else -> part
        }
    }
    return localizedParts.joinToString(delimiter)
}

/**
 * [leadingCard] rides at the head of the row, ahead of the content — the
 * Library tab's "New playlist" tile, which belongs among the playlists rather
 * than in a bar somewhere above them. [onItemLongPress] opens the album /
 * playlist menu, and is null only where a card points at something with no
 * track list behind it to act on.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Shelf(
    shelf: HomeShelf,
    onItemClick: (ShelfItem) -> Unit,
    onItemLongPress: ((ShelfItem) -> Unit)? = null,
    leadingCard: (@Composable () -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
) {
    Column(Modifier.padding(bottom = 26.dp)) {
        SectionHeader(shelf.title, shelf.subtitle)
        val isCurrentItem = shelf.items.playingItemMatcher(currentSong)
        ShelfRow(
            contentPadding = PaddingValues(horizontal = PAGE_GUTTER),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leadingCard?.let { card -> item(key = "leading") { card() } }
            items(shelf.items) { item ->
                if (shelf.layout == ShelfLayout.VIDEO) {
                    VideoShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                } else {
                    ShelfCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        onLongPress = onItemLongPress?.let { { it(item) } },
                        isCurrent = isCurrentItem(item),
                        isPlaying = isCurrentItem(item) && isPlaying,
                    )
                }
            }
        }
    }
}

/**
 * A music video, as the web player lays one out: the thumbnail at its own
 * 16:9 rather than cropped into a square, the title and credit under it. About
 * as tall as the square cards, so a video shelf sits in the feed's rhythm.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VideoShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier.width(VIDEO_CARD_WIDTH),
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    placeholderColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val isM3E = uiMode.isMaterial
    val videoShape = tokens.videoShape

    Column(
        modifier = modifier
            .then(
                if (isM3E) {
                    Modifier.expressiveClickable(onClick = onClick, onLongClick = onLongPress)
                } else {
                    Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
                }
            )
            .contextClick(onLongPress),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(VIDEO_ASPECT)
                .clip(videoShape)
                .thumbnailBorder(videoShape)
                .background(if (isM3E) MaterialTheme.colorScheme.surfaceContainerHigh else placeholderColor),
            contentAlignment = Alignment.Center,
        ) {
            var videoArtFailed by remember(item.thumbnailUrl) { mutableStateOf(false) }
            if (item.thumbnailUrl.isNullOrBlank() || videoArtFailed) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(30.dp),
                )
            }
            AsyncImage(
                // Video stills are not resizable googleusercontent art; the
                // largest the row listed is already about card size.
                model = item.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { state ->
                    videoArtFailed = state is coil3.compose.AsyncImagePainter.State.Error
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (isCurrent && isPlaying) {
                if (isM3E) {
                    AnimatedEqualizerIndicator(
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    SearchPlayingBars(Modifier.align(Alignment.Center))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = localizeCardSubtitle(item.subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** A music video's frame, or a square one when the listener asked for that — see [VideoThumbnails]. */
val VIDEO_ASPECT: Float get() = if (VideoThumbnails.square) 1f else 16f / 9f

/** Wide enough that a 16:9 card stands about as tall as a square [SHELF_CARD_WIDTH] one. */
val VIDEO_CARD_WIDTH: Dp get() = if (VideoThumbnails.square) SHELF_CARD_WIDTH else 248.dp

/**
 * A card that isn't a thing yet — the dashed "New playlist" tile at the head
 * of the Library's playlist row, sized to sit in line with the covers beside
 * it rather than as a button bolted above them.
 */
@Composable
internal fun NewShelfCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
    /** A full-colour mark drawn in place of [icon], for a card that stands for a brand. */
    logo: DrawableResource? = null,
) {
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val artShape = tokens.cardInnerShape
    val artBg = when {
        uiMode.isMaterial -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.35f else 0.55f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color(0xFFF0F2FA)
    }

    Column(
        modifier = modifier
            .then(
                if (uiMode.isMaterial) Modifier.expressiveClickable(onClick = onClick)
                else Modifier.clickable(onClick = onClick),
            )
            .then(
                if (uiMode.isMaterial) {
                    Modifier
                        .hushSurfaceCard(
                            tokens = tokens,
                            shape = tokens.cardOuterShape,
                            fillColor = tokens.containerColor,
                        )
                        .padding(8.dp)
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artShape)
                .background(artBg)
                .border(
                    width = 0.8.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                    shape = artShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (logo != null) {
                Icon(
                    painter = painterResource(logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(44.dp),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A device-folder or uploaded-media tile: light/dark adaptive gradient card with a
 * centered glass/tonal medallion and glyph so folders look crisp in both Light & Dark modes.
 */
@Composable
private fun ServiceCard(
    darkColors: List<Color>,
    lightColors: List<Color>,
    icon: ImageVector,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp),
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val colors = if (isDark) darkColors else lightColors
    val medallionBg = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
    val iconTint = if (isDark) Color.White else Color(0xFF141824)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .border(
                width = 0.85.dp,
                color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                shape = shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(medallionBg)
                .border(
                    width = 0.75.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f),
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ShelfCard(
    item: ShelfItem,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier.width(SHELF_CARD_WIDTH),
    /** Set on a Library playlist card that's in [AppSettings.pinnedPlaylists][com.music.bitchord.data.settings.AppSettings.pinnedPlaylists]. */
    isPinned: Boolean = false,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
) {
    val uiMode = currentUiStyleMode()
    val tokens = rememberHushModeTokens(uiMode)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val isM3E = uiMode.isMaterial

    val outerShape = tokens.cardOuterShape
    val cardShape = tokens.cardInnerShape
    val cardContainerModifier = when (uiMode) {
        UiStyleMode.MATERIAL_EXPRESSIVE -> Modifier
            .hushSurfaceCard(
                tokens = tokens,
                shape = outerShape,
                fillColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            .padding(8.dp)
        UiStyleMode.LIQUID_GLASS -> Modifier
    }
    val clickModifier = if (isM3E) {
        Modifier.expressiveClickable(onClick = onClick, onLongClick = onLongPress)
    } else {
        Modifier.longPressMenuClickable(onClick = onClick, onLongClick = onLongPress)
    }

    Column(
        modifier = modifier
            .then(clickModifier)
            .contextClick(onLongPress)
            .then(cardContainerModifier),
    ) {
        when (item.browseId) {
            "local:downloads" -> ServiceCard(
                darkColors = listOf(Color(0xFF1E3C72), Color(0xFF2A5298)),
                lightColors = listOf(Color(0xFFDCE8FF), Color(0xFFBBD3FF)),
                icon = BitChordIcons.Download,
                shape = cardShape,
            )
            "local:all" -> ServiceCard(
                darkColors = listOf(Color(0xFF134E5E), Color(0xFF3E8E7E)),
                lightColors = listOf(Color(0xFFD2F4EA), Color(0xFFA8E6CF)),
                icon = Icons.Rounded.LibraryMusic,
                shape = cardShape,
            )
            "local:cache" -> ServiceCard(
                darkColors = listOf(Color(0xFF42275A), Color(0xFF734B6D)),
                lightColors = listOf(Color(0xFFF3E2FF), Color(0xFFE0C3FC)),
                icon = Icons.Rounded.Cached,
                shape = cardShape,
            )
            "local:webdav" -> ServiceCard(
                darkColors = listOf(Color(0xFF3A1C71), Color(0xFF9C4D82)),
                lightColors = listOf(Color(0xFFFFE1EE), Color(0xFFF6C2DC)),
                icon = Icons.Rounded.Folder,
                shape = cardShape,
            )
            "local:smb" -> ServiceCard(
                darkColors = listOf(Color(0xFF142D4C), Color(0xFF385170)),
                lightColors = listOf(Color(0xFFE0EEFF), Color(0xFFC4DCF8)),
                icon = Icons.Rounded.Storage,
                shape = cardShape,
            )
            else -> {
                val isUploaded = remember(item.title, item.subtitle, item.browseId) {
                    item.title.contains("upload", ignoreCase = true) ||
                        item.subtitle?.contains("upload", ignoreCase = true) == true ||
                        item.browseId?.contains("upload", ignoreCase = true) == true
                }
                var artFailed by remember(item.thumbnailUrl) { mutableStateOf(false) }
                val fallbackBg = when {
                    isUploaded && isDark -> Color(0xFF1A2A3E)
                    isUploaded -> Color(0xFFE4F0FF)
                    isM3E -> MaterialTheme.colorScheme.surfaceContainerHigh
                    isDark -> Color(0xFF20222C)
                    else -> Color(0xFFEEEFF6)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(cardShape)
                        .background(fallbackBg)
                        .border(
                            width = 0.75.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                            shape = cardShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (item.thumbnailUrl.isNullOrBlank() || artFailed) {
                        Icon(
                            imageVector = if (isUploaded) Icons.Rounded.CloudUpload else Icons.Rounded.LibraryMusic,
                            contentDescription = null,
                            tint = if (isDark) Color.White.copy(alpha = 0.75f) else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    AsyncImage(
                        model = item.thumbnailUrl.artworkAt(CARD_ART_PX),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        onState = { state ->
                            artFailed = state is coil3.compose.AsyncImagePainter.State.Error
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (isCurrent && isPlaying) {
                        if (isM3E) {
                            AnimatedEqualizerIndicator(
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        } else {
                            SearchPlayingBars(Modifier.align(Alignment.Center))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isPinned) {
                Icon(
                    imageVector = BitChordIcons.Pin,
                    contentDescription = stringResource(Res.string.pinned),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        val displaySubtitle = localizeCardSubtitle(item.subtitle)
        Text(
            text = displaySubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

