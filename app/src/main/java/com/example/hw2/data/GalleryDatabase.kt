package com.example.hw2.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(primaryKeys = ["collection", "id"], indices = [Index(value = ["collection", "position"])])
data class GalleryImage(
    val collection: String,
    val id: Long,
    val position: Int,
    val title: String,
    val imageUrl: String,
    val sourceUrl: String,
    val width: Int,
    val height: Int
)

@Entity
internal data class CachedFeed(
    @PrimaryKey val collection: String,
    val continuation: String?
)

@Dao
internal interface GalleryDao {
    @Query("SELECT * FROM GalleryImage WHERE collection = :collection ORDER BY position")
    suspend fun images(collection: String): List<GalleryImage>

    @Query("SELECT COUNT(*) FROM GalleryImage WHERE collection = :collection")
    suspend fun imageCount(collection: String): Int

    @Query("SELECT id FROM GalleryImage WHERE collection = :collection AND id IN (:ids)")
    suspend fun existingIds(collection: String, ids: List<Long>): List<Long>

    @Query("SELECT * FROM CachedFeed WHERE collection = :collection")
    suspend fun feed(collection: String): CachedFeed?

    @Insert
    suspend fun insertImages(images: List<GalleryImage>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFeed(feed: CachedFeed)
}

@Database(entities = [GalleryImage::class, CachedFeed::class], version = 1, exportSchema = false)
internal abstract class GalleryDatabase : RoomDatabase() {
    abstract fun galleryDao(): GalleryDao
}
