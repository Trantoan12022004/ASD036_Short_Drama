package com.dramaclips.shortdrama.reel.story.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.dramaclips.shortdrama.reel.story.model.CategoryEntity
import com.dramaclips.shortdrama.reel.story.model.MovieCategoryCrossRef
import com.dramaclips.shortdrama.reel.story.model.MovieEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieCatalogDao {

    // Đồng bộ toàn bộ catalog trong 1 transaction: xóa dữ liệu cũ rồi chèn dữ liệu mới,
    // tránh trường hợp phim bị mất cờ section (vd hết trending) nhưng row cũ vẫn còn sót lại
    @Transaction
    suspend fun replaceAll(
        categories: List<CategoryEntity>,
        movies: List<MovieEntity>,
        crossRefs: List<MovieCategoryCrossRef>
    ) {
        clearCrossRefs()
        clearMovies()
        clearCategories()
        insertCategories(categories)
        insertMovies(movies)
        insertCrossRefs(crossRefs)
    }

    @Query("DELETE FROM movie_category_cross_ref")
    suspend fun clearCrossRefs()

    @Query("DELETE FROM movies")
    suspend fun clearMovies()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovies(movies: List<MovieEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCrossRefs(crossRefs: List<MovieCategoryCrossRef>)

    @Query("SELECT * FROM movies WHERE isTrending = 1 ORDER BY trendingOrder ASC")
    fun getTrendingMovies(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE isNewRelease = 1 ORDER BY newReleaseOrder ASC")
    fun getNewReleaseMovies(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE isSpotlight = 1 ORDER BY spotlightOrder ASC")
    fun getSpotlightMovies(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE isTopSearch = 1")
    fun getTopSearchMovies(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE id = :movieId LIMIT 1")
    suspend fun getMovieById(movieId: Long): MovieEntity?

    @Query("SELECT * FROM categories")
    fun getAllCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM movies WHERE id IN (SELECT movieId FROM movie_category_cross_ref WHERE categoryId = :categoryId)")
    fun getMoviesByCategoryId(categoryId: Long): Flow<List<MovieEntity>>
}