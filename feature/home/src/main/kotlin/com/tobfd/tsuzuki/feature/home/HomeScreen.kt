package com.tobfd.tsuzuki.feature.home

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.tobfd.tsuzuki.core.common.AppError
import com.tobfd.tsuzuki.core.data.home.FeedScope
import com.tobfd.tsuzuki.core.designsystem.component.PagerTabRow
import com.tobfd.tsuzuki.core.designsystem.component.PagerTextTab
import com.tobfd.tsuzuki.core.designsystem.component.PlusOneButton
import com.tobfd.tsuzuki.core.designsystem.component.ProgressButton
import com.tobfd.tsuzuki.core.designsystem.component.SectionHeader
import com.tobfd.tsuzuki.core.designsystem.component.SegmentedToggle
import com.tobfd.tsuzuki.core.designsystem.component.TabPager
import com.tobfd.tsuzuki.core.designsystem.component.TsuzukiLoadingIndicator
import com.tobfd.tsuzuki.core.designsystem.component.TsuzukiPullToRefresh
import com.tobfd.tsuzuki.core.designsystem.component.rememberTabPagerState
import com.tobfd.tsuzuki.core.designsystem.icon.TsuzukiIcons
import com.tobfd.tsuzuki.core.designsystem.preview.ThemePreviews
import com.tobfd.tsuzuki.core.designsystem.preview.TsuzukiPreview
import com.tobfd.tsuzuki.core.designsystem.theme.TsuzukiSizes
import com.tobfd.tsuzuki.core.designsystem.theme.TsuzukiSpacing
import com.tobfd.tsuzuki.core.designsystem.theme.TsuzukiTheme
import com.tobfd.tsuzuki.core.designsystem.theme.bleedHorizontally
import com.tobfd.tsuzuki.core.model.Activity
import com.tobfd.tsuzuki.core.model.AppUpdate
import com.tobfd.tsuzuki.core.model.ListEntryActions
import com.tobfd.tsuzuki.core.model.MediaListEntry
import com.tobfd.tsuzuki.core.model.MediaLite
import com.tobfd.tsuzuki.core.model.MediaType
import com.tobfd.tsuzuki.core.model.UserLite
import com.tobfd.tsuzuki.core.ui.ActivityCard
import com.tobfd.tsuzuki.core.ui.MediaCover
import com.tobfd.tsuzuki.core.ui.MediaCoverCard
import com.tobfd.tsuzuki.core.ui.PreviewListEntries
import com.tobfd.tsuzuki.core.ui.ScrollToTopOnTabReselect
import com.tobfd.tsuzuki.core.ui.coverColorOrNull
import com.tobfd.tsuzuki.core.ui.labelRes
import com.tobfd.tsuzuki.core.ui.message
import com.tobfd.tsuzuki.core.ui.progressText
import java.time.Instant
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** Root of the Home tab. */
@Serializable
data object HomeRoute : NavKey

private val InProgressTitleHeight = 48.dp
private val UpNextCoverWidth = 40.dp

/**
 * The Home tab (docs/DESIGN.md, Home): Overview with In Progress and Up next from Room and Trending now,
 * and Activity with the feed. The app shell draws the top bar; [contentPadding] keeps clear of it.
 */
@Composable
fun HomeScreen(
    onOpenMedia: (mediaId: Int) -> Unit,
    onOpenUser: (id: Int, name: String) -> Unit,
    onEditEntry: (mediaId: Int) -> Unit,
    onSeeAllLists: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    HomeContent(
        viewModel = hiltViewModel(),
        onOpenMedia = onOpenMedia,
        onOpenUser = onOpenUser,
        onEditEntry = onEditEntry,
        onSeeAllLists = onSeeAllLists,
        modifier = modifier,
        contentPadding = contentPadding
    )
}

@Composable
internal fun HomeContent(
    viewModel: HomeViewModel,
    onOpenMedia: (mediaId: Int) -> Unit,
    onOpenUser: (id: Int, name: String) -> Unit,
    onEditEntry: (mediaId: Int) -> Unit,
    onSeeAllLists: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    var actionError by remember { mutableStateOf<AppError?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is HomeEvent.Completed -> launch {
                    val before = event.before
                    val message = resources.getString(
                        if (before.type ==
                            MediaType.ANIME
                        ) {
                            R.string.home_completed_anime
                        } else {
                            R.string.home_completed_manga
                        },
                        before.media.title.userPreferred
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = resources.getString(R.string.home_undo),
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.onUndo(before)
                }

                is HomeEvent.LikeFailed -> actionError = event.error

                is HomeEvent.FeedFailed -> actionError = event.error
            }
        }
    }
    actionError?.let { error ->
        val message = error.message()
        LaunchedEffect(error) {
            snackbarHostState.showSnackbar(message)
            actionError = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomePages(
            state = state,
            actions = HomeActions(
                onOpenMedia = onOpenMedia,
                onOpenUser = onOpenUser,
                onEditEntry = onEditEntry,
                onSeeAllLists = onSeeAllLists,
                onPlusOne = viewModel::onPlusOne,
                onStart = viewModel::onStart,
                onFeedScopeSelected = viewModel::onFeedScopeSelected,
                onToggleLike = viewModel::onToggleLike,
                onLoadMore = viewModel::onLoadMore,
                onRetryFeed = viewModel::onRetryFeed,
                onRefresh = viewModel::onRefresh,
                onRefreshFeed = viewModel::onRefreshFeed,
                onDownloadUpdate = { update ->
                    // The release page opens in the browser; the app installs nothing itself.
                    uriHandler.openUri(update.url)
                    viewModel.onUpdateDismissed(update)
                },
                onDismissUpdate = viewModel::onUpdateDismissed
            ),
            contentPadding = contentPadding
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = contentPadding.calculateBottomPadding())
        )
    }
}

/** What the user can do on Home. */
internal class HomeActions(
    val onOpenMedia: (mediaId: Int) -> Unit = {},
    val onOpenUser: (id: Int, name: String) -> Unit = { _, _ -> },
    val onEditEntry: (mediaId: Int) -> Unit = {},
    val onSeeAllLists: () -> Unit = {},
    val onPlusOne: (entryId: Int) -> Unit = {},
    val onStart: (entryId: Int) -> Unit = {},
    val onFeedScopeSelected: (FeedScope) -> Unit = {},
    val onToggleLike: (Activity) -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onRetryFeed: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRefreshFeed: () -> Unit = {},
    val onDownloadUpdate: (AppUpdate) -> Unit = {},
    val onDismissUpdate: (AppUpdate) -> Unit = {}
)

/** The tabs of Home (logged in only), in the order shown. */
private enum class HomeTab(@StringRes val labelRes: Int) {
    Overview(R.string.home_overview),
    Activity(R.string.home_activity)
}

/**
 * Home as two swipeable tabs: Overview (the viewer's own entries and trending) and Activity (the feed),
 * each with its own scroll position and pull to refresh. Guests have no entries of their own, so they
 * get one page without tabs: trending above the global feed.
 */
@Composable
internal fun HomePages(
    state: HomeUiState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues()
) {
    if (!state.loaded) return
    if (state.isGuest) {
        TsuzukiPullToRefresh(
            isRefreshing = state.feed.isRefreshing,
            onRefresh = actions.onRefresh,
            modifier = modifier.fillMaxSize()
        ) {
            FeedGrid(state = state, actions = actions, contentPadding = contentPadding, isVisiblePage = true) { side ->
                state.update?.let { UpdateSection(it, actions, side) }
                TrendingSection(state.trending, actions.onOpenMedia, side)
                SectionHeader(
                    title = stringResource(R.string.home_activity),
                    modifier = Modifier.padding(side).padding(top = TsuzukiSpacing.large)
                )
            }
        }
        return
    }

    val layoutDirection = LocalLayoutDirection.current
    val pagePadding = PaddingValues(
        start = contentPadding.calculateStartPadding(layoutDirection),
        end = contentPadding.calculateEndPadding(layoutDirection),
        top = TsuzukiSpacing.medium,
        bottom = contentPadding.calculateBottomPadding()
    )
    var tab by rememberSaveable { mutableStateOf(HomeTab.Overview) }
    val pagerState = rememberTabPagerState(
        selectedIndex = tab.ordinal,
        pageCount = HomeTab.entries.size,
        onPageSelected = { tab = HomeTab.entries[it] }
    )
    Column(modifier = modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        PagerTabRow(pagerState = pagerState, containerColor = MaterialTheme.colorScheme.surface) {
                index,
                selected,
                onClick
            ->
            PagerTextTab(
                label = { Text(stringResource(HomeTab.entries[index].labelRes)) },
                selected = selected,
                onClick = onClick
            )
        }
        TabPager(
            pagerState = pagerState,
            pageKey = { HomeTab.entries[it].name },
            modifier = Modifier.weight(1f)
        ) { page ->
            val isVisiblePage = page == pagerState.currentPage
            when (HomeTab.entries[page]) {
                HomeTab.Overview -> TsuzukiPullToRefresh(
                    isRefreshing = state.feed.isRefreshing,
                    onRefresh = actions.onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    OverviewPage(state, actions, contentPadding = pagePadding, isVisiblePage = isVisiblePage)
                }

                HomeTab.Activity -> TsuzukiPullToRefresh(
                    isRefreshing = state.feed.isRefreshing,
                    onRefresh = actions.onRefreshFeed,
                    modifier = Modifier.fillMaxSize()
                ) {
                    FeedGrid(state, actions, contentPadding = pagePadding, isVisiblePage = isVisiblePage) { side ->
                        FeedScopeToggle(
                            selected = state.feedScope,
                            onSelect = actions.onFeedScopeSelected,
                            modifier = Modifier.padding(side)
                        )
                    }
                }
            }
        }
    }
}

/**
 * In Progress and Up next from Room, then Trending now. With nothing to show yet it says why: the
 * first request is loading or has failed.
 */
@Composable
private fun OverviewPage(
    state: HomeUiState,
    actions: HomeActions,
    contentPadding: PaddingValues,
    isVisiblePage: Boolean
) {
    val side = contentPadding.sides()
    val scrollState = rememberScrollState()
    if (isVisiblePage) ScrollToTopOnTabReselect(scrollState) { scrollState.animateScrollTo(0) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = contentPadding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding()),
        verticalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap)
    ) {
        state.update?.let { UpdateSection(it, actions, side) }
        if (state.inProgress.isNotEmpty()) {
            SectionHeader(
                title = stringResource(R.string.home_in_progress),
                onSeeAllClick = actions.onSeeAllLists,
                modifier = Modifier.padding(side)
            )
            LazyRow(
                contentPadding = side,
                horizontalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap)
            ) {
                items(state.inProgress, key = { it.id }) { entry ->
                    InProgressCard(
                        entry = entry,
                        onClick = { actions.onEditEntry(entry.mediaId) },
                        onPlusOne = { actions.onPlusOne(entry.id) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
        if (state.upNext.isNotEmpty()) {
            SectionHeader(
                title = stringResource(R.string.home_up_next),
                modifier = Modifier.padding(side).padding(top = TsuzukiSpacing.large)
            )
            state.upNext.forEach { entry ->
                UpNextRow(
                    entry = entry,
                    onClick = { actions.onOpenMedia(entry.mediaId) },
                    onStart = { actions.onStart(entry.id) },
                    modifier = Modifier.padding(side)
                )
            }
        }
        TrendingSection(state.trending, actions.onOpenMedia, side)
        if (state.inProgress.isEmpty() && state.upNext.isEmpty() && state.trending.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = TsuzukiSpacing.large),
                contentAlignment = Alignment.TopCenter
            ) {
                when {
                    state.feed.isLoading -> TsuzukiLoadingIndicator()
                    state.feed.error != null -> FeedError(state.feed.error, actions.onRetryFeed)
                }
            }
        }
    }
}

@Composable
private fun TrendingSection(trending: ImmutableList<MediaLite>, onOpenMedia: (Int) -> Unit, side: PaddingValues) {
    if (trending.isEmpty()) return
    SectionHeader(
        title = stringResource(R.string.home_trending),
        modifier = Modifier.padding(side).padding(top = TsuzukiSpacing.large)
    )
    LazyRow(
        contentPadding = side,
        horizontalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap)
    ) {
        items(trending, key = { it.id }) { media ->
            MediaCoverCard(media = media, onClick = { onOpenMedia(media.id) })
        }
    }
}

@Composable
private fun UpdateSection(update: AppUpdate, actions: HomeActions, side: PaddingValues) {
    UpdateCard(
        update = update,
        onDownload = { actions.onDownloadUpdate(update) },
        onDismiss = { actions.onDismissUpdate(update) },
        modifier = Modifier.padding(side).padding(top = TsuzukiSpacing.small)
    )
}

@Composable
private fun PaddingValues.sides(): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(start = calculateStartPadding(layoutDirection), end = calculateEndPadding(layoutDirection))
}

/**
 * The activity feed with "Load more" below it and [header] above it, scrolling along. The header gets
 * the side padding for its own rows, so horizontal ones can scroll from edge to edge.
 */
@Composable
private fun FeedGrid(
    state: HomeUiState,
    actions: HomeActions,
    contentPadding: PaddingValues,
    isVisiblePage: Boolean,
    header: @Composable ColumnScope.(side: PaddingValues) -> Unit
) {
    val layoutDirection = LocalLayoutDirection.current
    val side = contentPadding.sides()
    val gridState = rememberLazyStaggeredGridState()
    if (isVisiblePage) ScrollToTopOnTabReselect(gridState)

    // While the feed shows no cards (switching between Following and Global, the first load, empty
    // or failed), its footer is at least as tall as the grid. Otherwise the list would get shorter
    // than the place it is scrolled to and jump up, taking the toggle away from under the finger.
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val feedMinHeight = if (state.feed.activities.isEmpty()) maxHeight else Dp.Unspecified
        // One column of activity cards on phones; on tablets the feed fills two or more columns,
        // staggered so short and long posts don't leave gaps.
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Adaptive(TsuzukiSizes.feedGridMinWidth),
            state = gridState,
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap),
            verticalItemSpacing = TsuzukiSpacing.cardGap,
            modifier = Modifier.fillMaxSize()
        ) {
            // One item for everything above the feed: sections that fill in later (the trending row)
            // then grow the list at the top instead of pushing the first visible item away. It
            // reaches under the grid's side padding so its rows scroll from edge to edge.
            item(key = "top", span = StaggeredGridItemSpan.FullLine) {
                Column(
                    modifier = Modifier.bleedHorizontally(
                        side.calculateStartPadding(layoutDirection),
                        side.calculateEndPadding(layoutDirection)
                    ),
                    verticalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap)
                ) {
                    header(side)
                }
            }
            items(state.feed.activities, key = { "activity-${it.id}" }) { activity ->
                ActivityCard(
                    activity = activity.withLike(state.likes[activity.id]),
                    onLikeClick = { actions.onToggleLike(activity) },
                    onUserClick = { actions.onOpenUser(activity.user.id, activity.user.name) },
                    onMediaClick = actions.onOpenMedia
                )
            }
            item(key = "feedFooter", span = StaggeredGridItemSpan.FullLine) {
                FeedFooter(
                    feed = state.feed,
                    isGuest = state.isGuest,
                    onLoadMore = actions.onLoadMore,
                    onRetry = actions.onRetryFeed,
                    minHeight = feedMinHeight
                )
            }
        }
    }
}

@Composable
private fun FeedScopeToggle(selected: FeedScope, onSelect: (FeedScope) -> Unit, modifier: Modifier = Modifier) {
    SegmentedToggle(
        options = persistentListOf(stringResource(R.string.home_following), stringResource(R.string.home_global)),
        selectedIndex = FeedScope.entries.indexOf(selected),
        onSelect = { onSelect(FeedScope.entries[it]) },
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Below the cards: "Load more", or the first page loading, failed (with retry) or empty. [minHeight]
 * keeps the list from getting shorter while there are no cards; the content then sits at its top,
 * right under the toggle.
 */
@Composable
private fun FeedFooter(
    feed: FeedUiState,
    isGuest: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = Dp.Unspecified
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .padding(vertical = TsuzukiSpacing.large),
        contentAlignment = Alignment.TopCenter
    ) {
        when {
            feed.activities.isNotEmpty() -> if (feed.hasMore) {
                ProgressButton(
                    text = stringResource(R.string.home_load_more),
                    loading = feed.isLoadingMore,
                    onClick = onLoadMore
                )
            }

            feed.isLoading -> TsuzukiLoadingIndicator()

            feed.error != null -> FeedError(feed.error, onRetry)

            else -> Text(
                text = stringResource(
                    if (isGuest) R.string.home_feed_empty_global else R.string.home_feed_empty_following
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FeedError(error: AppError, onRetry: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = error.message(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.home_retry)) }
    }
}

/**
 * A filled card (M3 filled card, `surfaceContainerHighest`) with a 144 dp cover and its progress
 * bar, title, progress and +1. Chosen over a plain and an outlined card (2026-10-01); the cover has no
 * "EP x / y" badge, which would repeat the progress below.
 */
@Composable
fun InProgressCard(entry: MediaListEntry, onClick: () -> Unit, onPlusOne: () -> Unit, modifier: Modifier = Modifier) {
    val media = entry.media
    val total = media.total
    val done = total != null && entry.progress >= total
    Card(modifier = modifier, shape = MaterialTheme.shapes.large) {
        Column(
            modifier = Modifier
                .clickable(
                    onClickLabel = stringResource(com.tobfd.tsuzuki.core.ui.R.string.ui_list_edit_entry),
                    onClick = onClick
                )
                .padding(TsuzukiSpacing.small)
                .width(TsuzukiSizes.inProgressCover.width),
            verticalArrangement = Arrangement.spacedBy(TsuzukiSpacing.small)
        ) {
            MediaCover(
                imageUrl = media.coverUrl,
                contentDescription = null,
                placeholderColor = coverColorOrNull(media.coverColor),
                progress = total?.let { entry.progress.toFloat() / it },
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = media.title.userPreferred,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(InProgressTitleHeight)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = progressText(entry.progress, total),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (done) {
                    CompletedChip()
                } else if (ListEntryActions.canPlusOne(entry)) {
                    PlusOneButton(
                        onClick = onPlusOne,
                        dense = true,
                        completesEntry =
                            total != null && entry.progress + 1 >= total
                    )
                }
            }
        }
    }
}

/** A small card about a newer release on GitHub: "Download" opens its page, the cross closes it. */
@Composable
private fun UpdateCard(
    update: AppUpdate,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = TsuzukiSpacing.large, end = TsuzukiSpacing.extraSmall)
        ) {
            Column(modifier = Modifier.weight(1f).padding(vertical = TsuzukiSpacing.medium)) {
                Text(
                    text = stringResource(R.string.home_update_title, update.version),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(text = stringResource(R.string.home_update_text), style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = onDownload, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.home_update_download))
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(TsuzukiIcons.Close),
                    contentDescription = stringResource(R.string.home_update_dismiss)
                )
            }
        }
    }
}

@Composable
private fun CompletedChip() {
    val colors = TsuzukiTheme.statusColors.completed
    Surface(shape = MaterialTheme.shapes.small, color = colors.container, contentColor = colors.onContainer) {
        Text(
            text = stringResource(R.string.home_completed_chip),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = TsuzukiSpacing.small, vertical = TsuzukiSpacing.extraSmall)
        )
    }
}

/** A planned entry: small cover, title, "TV · 12 episodes · Airing", Start. */
@Composable
private fun UpNextRow(entry: MediaListEntry, onClick: () -> Unit, onStart: () -> Unit, modifier: Modifier = Modifier) {
    val media = entry.media
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TsuzukiSpacing.medium)
    ) {
        MediaCover(
            imageUrl = media.coverUrl,
            contentDescription = null,
            placeholderColor = coverColorOrNull(media.coverColor),
            modifier = Modifier.width(UpNextCoverWidth)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = media.title.userPreferred,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = upNextMeta(entry),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        FilledTonalButton(onClick = onStart, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(com.tobfd.tsuzuki.core.ui.R.string.ui_list_start))
        }
    }
}

@Composable
private fun upNextMeta(entry: MediaListEntry): String {
    val media = entry.media
    val total = media.total
    return listOfNotNull(
        media.format?.let { stringResource(it.labelRes()) },
        total?.let {
            if (media.type == MediaType.ANIME) {
                pluralStringResource(R.plurals.home_episodes, it, it)
            } else {
                pluralStringResource(R.plurals.home_chapters, it, it)
            }
        },
        media.status?.let { stringResource(it.labelRes()) }
    ).joinToString(" · ")
}

@ThemePreviews
@Composable
private fun HomePagesPreview() {
    TsuzukiPreview {
        HomePages(
            state = HomeUiState(
                loaded = true,
                inProgress = persistentListOf(PreviewListEntries.frieren, PreviewListEntries.onePiece),
                trending = persistentListOf(PreviewListEntries.frieren.media, PreviewListEntries.onePiece.media)
            ),
            actions = HomeActions()
        )
    }
}

@ThemePreviews
@Composable
private fun FeedFooterPreview() {
    val shown = FeedUiState(
        activities = persistentListOf(
            Activity.Text(
                id = 1,
                user = UserLite(1, "tobfd", null),
                createdAt = Instant.EPOCH,
                likeCount = 0,
                isLiked = false,
                replyCount = 0,
                siteUrl = null,
                html = ""
            )
        ),
        isLoading = false,
        hasMore = true
    )
    TsuzukiPreview {
        FeedFooter(feed = shown, isGuest = false, onLoadMore = {}, onRetry = {})
        FeedFooter(feed = shown.copy(isLoadingMore = true), isGuest = false, onLoadMore = {}, onRetry = {})
        FeedFooter(feed = FeedUiState(isLoading = false), isGuest = false, onLoadMore = {}, onRetry = {})
        FeedFooter(
            feed = FeedUiState(isLoading = false, error = AppError.Offline),
            isGuest = false,
            onLoadMore = {},
            onRetry = {}
        )
    }
}

@ThemePreviews
@Composable
private fun UpdateCardPreview() {
    TsuzukiPreview {
        UpdateCard(
            update = AppUpdate("1.1.0", "https://github.com/tobfd/tsuzuki/releases/tag/v1.1.0"),
            onDownload = {},
            onDismiss = {}
        )
    }
}

@ThemePreviews
@Composable
private fun InProgressCardPreview() {
    TsuzukiPreview {
        Row(horizontalArrangement = Arrangement.spacedBy(TsuzukiSpacing.cardGap)) {
            InProgressCard(entry = PreviewListEntries.frieren, onClick = {}, onPlusOne = {})
            InProgressCard(entry = PreviewListEntries.onePiece, onClick = {}, onPlusOne = {})
        }
    }
}
