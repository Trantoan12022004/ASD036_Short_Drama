package com.dramaclips.shortdrama.reel.story.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dramaclips.shortdrama.reel.story.model.MovieCard
import com.dramaclips.shortdrama.reel.story.model.WatchedEpisode
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {

    // Thêm hoặc cập nhật tập phim đã xem (nếu episodeId trùng thì ghi đè)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(episode: WatchedEpisode)

    // Thêm các tập phim được đánh dấu yêu thích vào bảng movie_cards
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovie(movie: MovieCard)

    @Query("SELECT * FROM movie_cards")
    fun getAllFavoriteMovies(): Flow<List<MovieCard>>

    @Delete
    suspend fun deleteMovie(movie: MovieCard)
    // Cập nhật trạng thái yêu thích của 1 bộ phim
    @Query("UPDATE movie_cards SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavoriteMovie(id: Long, isFavorite: Boolean)

    @Query("SELECT * FROM movie_cards WHERE id = :id LIMIT 1")
    suspend fun getMovieById(id: Long): MovieCard?

    @Query("DELETE FROM movie_cards WHERE id = :id")
    suspend fun deleteMovieById(id: Long)

    // Lấy danh sách các tập phim đã xem gần đây, sắp xếp theo thời gian xem mới nhất
    @Query("SELECT * FROM watched_episodes ORDER BY lastWatchedAt DESC")
    fun getRecentlyWatched(): Flow<List<WatchedEpisode>>

    // Lấy danh sách các tập phim yêu thích, sắp xếp theo thời gian xem mới nhất
    @Query("SELECT * FROM watched_episodes WHERE isFavorite = 1 ORDER BY lastWatchedAt DESC")
    fun getFavorites(): Flow<List<WatchedEpisode>>

    // Lấy 1 tập phim theo episodeId
    @Query("SELECT * FROM watched_episodes WHERE episodeId = :episodeId LIMIT 1")
    suspend fun getByEpisodeId(episodeId: Long): WatchedEpisode?

    // Cập nhật trạng thái yêu thích của 1 tập phim
    @Query("UPDATE watched_episodes SET isFavorite = :isFavorite WHERE episodeId = :episodeId")
    suspend fun updateFavoriteStatus(episodeId: Long, isFavorite: Boolean)

    // Xóa 1 tập phim khỏi bảng
    @Delete
    suspend fun delete(episode: WatchedEpisode)
}

