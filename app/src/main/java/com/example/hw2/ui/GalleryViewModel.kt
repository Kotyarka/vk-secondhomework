package com.example.hw2.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.hw2.data.GalleryCollection
import com.example.hw2.data.GalleryImage
import com.example.hw2.data.GalleryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal enum class LoadState { INITIAL, LOADING_MORE, READY, ERROR }

internal data class GalleryFeedState(
    val images: List<GalleryImage> = emptyList(),
    val status: LoadState = LoadState.INITIAL,
    val hasMore: Boolean = false
)

internal class GalleryViewModel(
    private val repository: GalleryRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {
    val selected = savedStateHandle.getStateFlow(SELECTION, GalleryCollection.PHOTOS)
    private val _feeds = MutableStateFlow<Map<GalleryCollection, GalleryFeedState>>(emptyMap())
    val feeds = _feeds.asStateFlow()

    init {
        restoreFeed(selected.value)
    }

    fun select(collection: GalleryCollection) {
        savedStateHandle[SELECTION] = collection
        if (collection !in _feeds.value) restoreFeed(collection)
    }

    fun loadMore(collection: GalleryCollection) {
        val feed = _feeds.value[collection] ?: return
        if (feed.status == LoadState.READY && feed.hasMore) requestMore(collection, feed)
    }

    fun retry(collection: GalleryCollection) {
        val feed = _feeds.value[collection] ?: return
        if (feed.status != LoadState.ERROR) return
        if (feed.images.isEmpty()) restoreFeed(collection) else requestMore(collection, feed)
    }

    private fun restoreFeed(collection: GalleryCollection) {
        load(collection, GalleryFeedState()) {
            val cached = repository.savedFeed(collection)
            val page = if (cached == null || (cached.images.isEmpty() && cached.hasMore)) {
                repository.loadNext(collection)
            } else {
                cached
            }
            GalleryFeedState(page.images, LoadState.READY, page.hasMore)
        }
    }

    private fun requestMore(collection: GalleryCollection, feed: GalleryFeedState) {
        load(collection, feed.copy(status = LoadState.LOADING_MORE)) {
            val page = repository.loadNext(collection)
            GalleryFeedState(feed.images + page.images, LoadState.READY, page.hasMore)
        }
    }

    private fun load(
        collection: GalleryCollection,
        loading: GalleryFeedState,
        request: suspend () -> GalleryFeedState
    ) {
        _feeds.update { it + (collection to loading) }
        viewModelScope.launch {
            val result = try {
                request()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                loading.copy(status = LoadState.ERROR)
            }
            _feeds.update { it + (collection to result) }
        }
    }

    private companion object {
        const val SELECTION = "gallery_collection"
    }
}
