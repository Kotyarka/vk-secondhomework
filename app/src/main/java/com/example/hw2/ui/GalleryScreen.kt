package com.example.hw2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.hw2.R
import com.example.hw2.data.GalleryCollection
import com.example.hw2.data.GalleryImage

@Composable
internal fun GalleryScreen(
    viewModel: GalleryViewModel,
    onImageClick: (GalleryImage) -> Unit,
    onSourceClick: (String) -> Unit
) {
    val collection by viewModel.selected.collectAsStateWithLifecycle()
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val savedScroll = rememberSaveableStateHolder()

    Scaffold { insets ->
        Column(Modifier.fillMaxSize().padding(insets)) {
            GalleryHeader(collection, viewModel::select)
            savedScroll.SaveableStateProvider(collection.name) {
                GalleryFeed(
                    feed = feeds[collection] ?: GalleryFeedState(),
                    onLoadMore = { viewModel.loadMore(collection) },
                    onRetry = { viewModel.retry(collection) },
                    onImageClick = onImageClick,
                    onSourceClick = onSourceClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun GalleryHeader(
    collection: GalleryCollection,
    onSelect: (GalleryCollection) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().padding(
            horizontal = dimensionResource(R.dimen.screen_padding),
            vertical = dimensionResource(R.dimen.grid_gap)
        )
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.gallery_source),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.padding(top = dimensionResource(R.dimen.grid_gap)),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.small_gap))
        ) {
            GalleryCollection.entries.forEach { option ->
                FilterChip(
                    selected = collection == option,
                    onClick = { onSelect(option) },
                    label = { Text(stringResource(option.title)) }
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun GalleryFeed(
    feed: GalleryFeedState,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onImageClick: (GalleryImage) -> Unit,
    onSourceClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val grid = rememberLazyStaggeredGridState()
    val padding = dimensionResource(R.dimen.screen_padding)
    val gap = dimensionResource(R.dimen.grid_gap)

    if (feed.images.isEmpty()) {
        Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (feed.status) {
                LoadState.INITIAL, LoadState.LOADING_MORE -> CircularProgressIndicator()
                LoadState.ERROR -> RetryMessage(stringResource(R.string.initial_error), onRetry)
                LoadState.READY -> Text(stringResource(R.string.empty_collection))
            }
        }
        return
    }

    LaunchedEffect(grid, feed.images.size, feed.status, feed.hasMore) {
        if (feed.status == LoadState.READY && feed.hasMore) {
            snapshotFlow {
                grid.layoutInfo.visibleItemsInfo.any { it.index >= feed.images.size - PREFETCH_ITEMS }
            }.collect { nearEnd ->
                if (nearEnd) onLoadMore()
            }
        }
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Adaptive(dimensionResource(R.dimen.card_min_width)),
        state = grid,
        contentPadding = PaddingValues(padding),
        verticalItemSpacing = gap,
        horizontalArrangement = Arrangement.spacedBy(gap),
        modifier = modifier.fillMaxWidth()
    ) {
        items(feed.images, key = { it.id }) { image ->
            GalleryCard(
                image = image,
                onClick = { onImageClick(image) },
                onSourceClick = { onSourceClick(image.sourceUrl) }
            )
        }

        when (feed.status) {
            LoadState.LOADING_MORE -> item(span = StaggeredGridItemSpan.FullLine) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(dimensionResource(R.dimen.card_radius)),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Box(
                        modifier = Modifier.padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(dimensionResource(R.dimen.pagination_spinner))
                        )
                    }
                }
            }
            LoadState.ERROR -> item(span = StaggeredGridItemSpan.FullLine) {
                RetryMessage(stringResource(R.string.pagination_error), onRetry)
            }
            else -> Unit
        }
    }
}

@Composable
private fun GalleryCard(
    image: GalleryImage,
    onClick: () -> Unit,
    onSourceClick: () -> Unit
) {
    val gap = dimensionResource(R.dimen.small_gap)
    val description = stringResource(R.string.image_description, image.position, image.title)

    Surface(
        shape = RoundedCornerShape(dimensionResource(R.dimen.card_radius)),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column {
            GalleryImageContent(
                imageUrl = image.imageUrl,
                description = description,
                modifier = Modifier.fillMaxWidth().aspectRatio(image.width.toFloat() / image.height),
                onClick = onClick
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = dimensionResource(R.dimen.grid_gap)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                Text(
                    text = image.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (image.sourceUrl.isNotBlank()) {
                    IconButton(onClick = onSourceClick) {
                        Icon(
                            painterResource(R.drawable.ic_external_link),
                            contentDescription = stringResource(R.string.open_source)
                        )
                    }
                }
            }
        }
    }
}

private enum class ImageState { LOADING, SUCCESS, ERROR }

@Composable
internal fun GalleryImageContent(
    imageUrl: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    var attempt by remember(imageUrl) { mutableIntStateOf(0) }
    var state by remember(imageUrl, attempt) { mutableStateOf(ImageState.LOADING) }
    val interaction = if (state == ImageState.SUCCESS && onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .then(interaction),
        contentAlignment = Alignment.Center
    ) {
        key(attempt) {
            AsyncImage(
                model = imageUrl,
                contentDescription = description,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Fit,
                onLoading = { state = ImageState.LOADING },
                onSuccess = { state = ImageState.SUCCESS },
                onError = { state = ImageState.ERROR }
            )
        }

        when (state) {
            ImageState.LOADING -> CircularProgressIndicator(
                modifier = Modifier.size(dimensionResource(R.dimen.card_spinner)),
                strokeWidth = dimensionResource(R.dimen.card_spinner_stroke)
            )
            ImageState.ERROR -> TextButton(onClick = { attempt++ }) {
                Text(stringResource(R.string.retry))
            }
            ImageState.SUCCESS -> Unit
        }
    }
}

@Composable
private fun RetryMessage(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.padding(dimensionResource(R.dimen.screen_padding)),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.grid_gap)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )
        Button(onClick = onRetry) {
            Text(stringResource(R.string.retry))
        }
    }
}

private const val PREFETCH_ITEMS = 4
