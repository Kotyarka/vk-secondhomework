package com.example.hw2.data

import androidx.annotation.StringRes
import com.example.hw2.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.QueryMap
import java.io.IOException

enum class GalleryCollection(@get:StringRes val title: Int, @get:StringRes val category: Int) {
    PHOTOS(R.string.photos, R.string.commons_photo_category),
    GIFS(R.string.gifs, R.string.commons_gif_category)
}

internal interface CommonsService {
    @GET("w/api.php?action=query&generator=categorymembers&gcmnamespace=6&gcmtype=file&gcmsort=timestamp&gcmdir=desc&prop=imageinfo&iiprop=url%7Csize%7Cmime&format=json&formatversion=2")
    suspend fun images(
        @Query("gcmtitle") category: String,
        @Query("gcmlimit") limit: Int,
        @Query("iiurlwidth") thumbnailWidth: Int,
        @QueryMap continuation: Map<String, String>
    ): ResponseBody
}

internal data class RemoteImage(
    val id: Long,
    val title: String,
    val imageUrl: String,
    val sourceUrl: String,
    val width: Int,
    val height: Int
)

internal data class ImagePage(val images: List<RemoteImage>, val continuation: String?)

internal class CommonsApi(private val service: CommonsService) {
    suspend fun loadPage(
        collection: GalleryCollection,
        category: String,
        continuation: String?
    ): ImagePage = withContext(Dispatchers.IO) {
        val cursor = continuation?.let(::JSONObject)
        val parameters = cursor?.let { it.keys().asSequence().associateWith(it::getString) }.orEmpty()
        val response = service.images(category, PAGE_SIZE, THUMBNAIL_WIDTH, parameters)
            .use { JSONObject(it.string()) }
        if (response.has("error")) throw IOException("Wikimedia Commons request failed")

        val files = response.optJSONObject("query")?.optJSONArray("pages")
        val images = List(files?.length() ?: 0) { files?.optJSONObject(it) }
            .mapNotNull { it?.toImage(collection) }
            .distinctBy { it.id }
        ImagePage(images, response.optJSONObject("continue")?.toString())
    }

    private fun JSONObject.toImage(collection: GalleryCollection): RemoteImage? {
        val info = optJSONArray("imageinfo")?.optJSONObject(0) ?: return null
        val mime = info.optString("mime")
        val url = when {
            collection == GalleryCollection.GIFS && mime == GIF -> info.optString("url")
            collection == GalleryCollection.PHOTOS && mime in PHOTO_TYPES -> info.optString("thumburl")
                .ifEmpty { info.optString("url") }
            else -> return null
        }
        val id = optLong("pageid")
        val width = info.optInt("width")
        val height = info.optInt("height")
        if (id <= 0 || width <= 0 || height <= 0 || url.isBlank()) return null

        return RemoteImage(
            id = id,
            title = optString("title").removePrefix("File:").substringBeforeLast('.')
                .replace('_', ' '),
            imageUrl = url.substringBefore('?'),
            sourceUrl = info.optString("descriptionurl"),
            width = width,
            height = height
        )
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val THUMBNAIL_WIDTH = 640
        const val GIF = "image/gif"
        val PHOTO_TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }
}
