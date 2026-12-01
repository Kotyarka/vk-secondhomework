package com.example.hw2

import android.app.Application
import android.os.Build
import androidx.room.Room
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.example.hw2.data.CommonsApi
import com.example.hw2.data.CommonsService
import com.example.hw2.data.GalleryDatabase
import com.example.hw2.data.GalleryRepository
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class GalleryApplication : Application(), SingletonImageLoader.Factory {
    private val client by lazy {
        OkHttpClient.Builder()
            .callTimeout(REQUEST_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", getString(R.string.commons_user_agent))
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    internal val repository by lazy {
        val database = Room.databaseBuilder(this, GalleryDatabase::class.java, DATABASE_NAME).build()
        val service = Retrofit.Builder()
            .baseUrl(getString(R.string.commons_base_url))
            .client(client)
            .build()
            .create(CommonsService::class.java)
        GalleryRepository(this, database, CommonsApi(service))
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { client }))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()

    private companion object {
        const val DATABASE_NAME = "gallery.db"
        const val REQUEST_TIMEOUT_SECONDS = 20L
    }
}
