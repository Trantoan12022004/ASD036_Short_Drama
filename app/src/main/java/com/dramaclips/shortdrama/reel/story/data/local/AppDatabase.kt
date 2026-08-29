package com.dramaclips.shortdrama.reel.story.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dramaclips.shortdrama.reel.story.data.local.converter.Converters
import com.dramaclips.shortdrama.reel.story.data.local.dao.EpisodeDao
import com.dramaclips.shortdrama.reel.story.data.local.dao.MovieCatalogDao
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import com.dramaclips.shortdrama.reel.story.model.MovieCategoryCrossRef
import com.dramaclips.shortdrama.reel.story.model.MovieEntity

// Nâng version lên 8 vì thêm trường favoritedAt vào bảng episodes để sắp xếp danh sách yêu thích
@Database(
    entities = [
        CategoryEntity::class,
        MovieEntity::class,
        MovieCategoryCrossRef::class,
        EpisodeEntity::class
    ],
    version = 8,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun movieCatalogDao(): MovieCatalogDao
    abstract fun episodeDao(): EpisodeDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            if (INSTANCE != null) {
                return INSTANCE!!
            }
            synchronized(this) {
                if (INSTANCE != null) {
                    return INSTANCE!!
                }
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                return instance
            }
        }
    }
}