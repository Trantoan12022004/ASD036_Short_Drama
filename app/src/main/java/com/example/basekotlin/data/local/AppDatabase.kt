package com.example.basekotlin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.basekotlin.data.local.dao.EpisodeDao
import com.example.basekotlin.data.local.dao.MovieCatalogDao
import com.example.basekotlin.model.CategoryEntity
import com.example.basekotlin.model.EpisodeEntity
import com.example.basekotlin.model.MovieCategoryCrossRef
import com.example.basekotlin.model.MovieEntity

// Bỏ hẳn WatchedEpisode/MovieCard khỏi schema Room: toàn bộ trạng thái "đã xem"/"yêu thích"
// giờ nằm trong bảng episodes (EpisodeEntity). Nâng version lên 5 vì đổi cấu trúc bảng episodes.
@Database(
    entities = [
        CategoryEntity::class,
        MovieEntity::class,
        MovieCategoryCrossRef::class,
        EpisodeEntity::class
    ],
    version = 5,
    exportSchema = false
)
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