package com.dramaclips.shortdrama.reel.story.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpisodeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisode(episode: EpisodeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisodes(episodes: List<EpisodeEntity>)

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    suspend fun getEpisodeById(episodeId: Long): EpisodeEntity?

    @Query("SELECT * FROM episodes WHERE movieId = :movieId ORDER BY episodeNumber ASC")
    fun getEpisodesForMovie(movieId: Long): Flow<List<EpisodeEntity>>

    // Lấy toàn bộ danh sách tập của phim trực tiếp dưới dạng List
    @Query("SELECT * FROM episodes WHERE movieId = :movieId ORDER BY episodeNumber ASC")
    suspend fun getEpisodesForMovieDirect(movieId: Long): List<EpisodeEntity>

    // Chỉ lấy các tập đã phát vượt ngưỡng "đã xem" (lastWatchedAt > 0)
    @Query("SELECT * FROM episodes WHERE lastWatchedAt > 0 ORDER BY lastWatchedAt DESC")
    fun getRecentlyWatched(): Flow<List<EpisodeEntity>>

    // Lấy danh sách tập yêu thích: sắp xếp theo thời điểm thêm yêu thích mới nhất lên đầu
    @Query("SELECT * FROM episodes WHERE isFavorite = 1 ORDER BY favoritedAt DESC, lastWatchedAt DESC, cachedAt DESC")
    fun getFavoriteEpisodes(): Flow<List<EpisodeEntity>>

    // Danh sách id các tập đang được yêu thích - dùng để merge cờ isFavorite vào MovieCard ở màn Home
    @Query("SELECT id FROM episodes WHERE isFavorite = 1")
    fun getFavoriteEpisodeIds(): Flow<List<Long>>

    // Cập nhật cả cờ yêu thích và mốc thời gian yêu thích
    @Query("UPDATE episodes SET isFavorite = :isFavorite, favoritedAt = :favoritedAt WHERE id = :episodeId")
    suspend fun updateFavorite(episodeId: Long, isFavorite: Boolean, favoritedAt: Long)

    @Query("UPDATE episodes SET lastWatchedAt = :timestamp WHERE id = :episodeId")
    suspend fun updateLastWatchedAt(episodeId: Long, timestamp: Long)
}