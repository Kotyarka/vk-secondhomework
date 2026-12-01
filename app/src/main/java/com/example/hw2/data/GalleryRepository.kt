package com.example.hw2.data

import android.content.Context
import androidx.room.withTransaction
import java.io.IOException

internal data class FeedPage(val images: List<GalleryImage>, val hasMore: Boolean)

internal class GalleryRepository(
    private val context: Context,
    private val database: GalleryDatabase,
    private val api: CommonsApi
) {
    private val dao = database.galleryDao()

    suspend fun savedFeed(collection: GalleryCollection): FeedPage? = database.withTransaction {
        val feed = dao.feed(collection.name) ?: return@withTransaction null
        FeedPage(dao.images(collection.name), feed.continuation != null)
    }

    suspend fun loadNext(collection: GalleryCollection): FeedPage {
        val key = collection.name
        val savedFeed = dao.feed(key)
        if (savedFeed != null && savedFeed.continuation == null) return FeedPage(emptyList(), false)
        var continuation = savedFeed?.continuation

        do {
            val page = api.loadPage(collection, context.getString(collection.category), continuation)
            if (page.continuation != null && page.continuation == continuation) {
                throw IOException("Wikimedia Commons repeated the page cursor")
            }
            val added = database.withTransaction {
                val images = if (page.images.isEmpty()) {
                    emptyList()
                } else {
                    val knownIds = dao.existingIds(key, page.images.map { it.id }).toSet()
                    val firstPosition = dao.imageCount(key) + 1
                    page.images.filterNot { it.id in knownIds }.mapIndexed { index, image ->
                        GalleryImage(
                            collection = key,
                            id = image.id,
                            position = firstPosition + index,
                            title = image.title,
                            imageUrl = image.imageUrl,
                            sourceUrl = image.sourceUrl,
                            width = image.width,
                            height = image.height
                        )
                    }
                }
                if (images.isNotEmpty()) dao.insertImages(images)
                dao.saveFeed(CachedFeed(key, page.continuation))
                images
            }
            continuation = page.continuation
            if (added.isNotEmpty()) return FeedPage(added, continuation != null)
        } while (continuation != null)

        return FeedPage(emptyList(), false)
    }
}
