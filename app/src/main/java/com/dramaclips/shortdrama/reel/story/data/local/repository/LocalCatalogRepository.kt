package com.dramaclips.shortdrama.reel.story.data.local.repository

import android.content.Context
import com.dramaclips.shortdrama.reel.story.data.local.AppDatabase
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import kotlinx.coroutines.flow.Flow

class LocalCatalogRepository(context: Context) {

    private val movieCatalogDao = AppDatabase.Companion.getInstance(context).movieCatalogDao()

    // Lấy danh sách phim Trending, tự cập nhật khi Room thay đổi
    fun getTrendingMovies(): Flow<List<MovieEntity>> {
        return movieCatalogDao.getTrendingMovies()
    }

    // Lấy danh sách phim New Release
    fun getNewReleaseMovies(): Flow<List<MovieEntity>> {
        return movieCatalogDao.getNewReleaseMovies()
    }

    // Lấy danh sách phim Spotlight
    fun getSpotlightMovies(): Flow<List<MovieEntity>> {
        return movieCatalogDao.getSpotlightMovies()
    }

    // Lấy danh sách phim Top Search
    fun getTopSearchMovies(): Flow<List<MovieEntity>> {
        return movieCatalogDao.getTopSearchMovies()
    }

    // Lấy toàn bộ thể loại
    fun getAllCategories(): Flow<List<CategoryEntity>> {
        return movieCatalogDao.getAllCategories()
    }

    // Lấy danh sách phim theo thể loại (dùng cho MovieTagActivity sau này)
    fun getMoviesByCategoryId(categoryId: Long): Flow<List<MovieEntity>> {
        return movieCatalogDao.getMoviesByCategoryId(categoryId)
    }

    // Lấy 1 phim theo id từ cache, không gọi API
    suspend fun getMovieById(movieId: Long): MovieEntity? {
        return movieCatalogDao.getMovieById(movieId)
    }
}