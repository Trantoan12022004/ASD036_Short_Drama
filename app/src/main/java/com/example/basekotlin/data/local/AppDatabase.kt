package com.example.basekotlin.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.basekotlin.data.local.converter.Converters
import com.example.basekotlin.data.local.dao.EpisodeDao
import com.example.basekotlin.data.local.dao.MovieCatalogDao
import com.example.basekotlin.model.CategoryEntity
import com.example.basekotlin.model.EpisodeEntity
import com.example.basekotlin.model.MovieCategoryCrossRef
import com.example.basekotlin.model.MovieEntity

// Nâng version lên 7 vì thay đổi schema của 3 bảng:
// - movies: title/posterUrl → names/covers (List<LocaleTextResponse>)
// - episodes: movieTitle/posterUrl → movieNames/posters (List<LocaleTextResponse>)
// - categories: name → translations (List<LocaleTextResponse>)
// fallbackToDestructiveMigration() sẽ xóa cache cũ, app tự sync lại từ API.
@Database(
    entities = [
        CategoryEntity::class,
        MovieEntity::class,
        MovieCategoryCrossRef::class,
        EpisodeEntity::class
    ],
    version = 7,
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