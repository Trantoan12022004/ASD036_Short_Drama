package com.dramaclips.shortdrama.reel.story.data.local.repository

import android.content.Context
import com.dramaclips.shortdrama.reel.story.data.local.AppDatabase
import com.dramaclips.shortdrama.reel.story.model.EpisodeEntity
import kotlinx.coroutines.flow.Flow

class LocalEpisodeRepository(context: Context) {

    private val episodeDao = AppDatabase.Companion.getInstance(context).episodeDao()

    fun getRecentlyWatched(): Flow<List<EpisodeEntity>> {
        return episodeDao.getRecentlyWatched()
    }

    fun getFavoriteEpisodes(): Flow<List<EpisodeEntity>> {
        return episodeDao.getFavoriteEpisodes()
    }

    fun getFavoriteEpisodeIds(): Flow<List<Long>> {
        return episodeDao.getFavoriteEpisodeIds()
    }

    fun getEpisodesForMovie(movieId: Long): Flow<List<EpisodeEntity>> {
        return episodeDao.getEpisodesForMovie(movieId)
    }

    suspend fun getEpisodesForMovieDirect(movieId: Long): List<EpisodeEntity> {
        return episodeDao.getEpisodesForMovieDirect(movieId)
    }

    suspend fun getEpisodeById(episodeId: Long): EpisodeEntity? {
        return episodeDao.getEpisodeById(episodeId)
    }

    // Lưu/cập nhật metadata 1 tập lấy từ API, LUÔN giữ nguyên isFavorite/favoritedAt/lastWatchedAt cũ nếu tập đã
    // tồn tại, để việc đồng bộ lại catalog hoặc mở lại chi tiết phim không làm mất trạng thái người dùng
    suspend fun upsertEpisodeMetadata(newData: EpisodeEntity) {
        val existing = episodeDao.getEpisodeById(newData.id)
        val merged: EpisodeEntity
        if (existing != null) {
            merged = newData.copy(
                isFavorite = existing.isFavorite,
                favoritedAt = existing.favoritedAt,
                lastWatchedAt = existing.lastWatchedAt
            )
        } else {
            merged = newData
        }
        episodeDao.insertEpisode(merged)
    }

    suspend fun upsertEpisodesMetadata(newDataList: List<EpisodeEntity>) {
        for (item in newDataList) {
            upsertEpisodeMetadata(item)
        }
    }

    // Đánh dấu 1 tập là "đã xem gần đây" - chỉ nên gọi khi đã phát vượt ngưỡng thời gian quy định (10s)
    suspend fun markAsRecentlyWatched(episodeId: Long) {
        episodeDao.updateLastWatchedAt(episodeId, System.currentTimeMillis())
    }

    // Toggle yêu thích theo episodeId - dùng cho tab "Yêu thích" trong Playlist và Player
    suspend fun toggleFavorite(episodeId: Long) {
        val existing = episodeDao.getEpisodeById(episodeId)
        if (existing != null) {
            val nextFavorite = !existing.isFavorite
            val favoritedAt: Long
            if (nextFavorite) {
                favoritedAt = System.currentTimeMillis()
            } else {
                favoritedAt = 0L
            }
            episodeDao.updateFavorite(episodeId, nextFavorite, favoritedAt)
        }
    }

    // Set thẳng trạng thái yêu thích cho 1 tập. Nếu tập chưa từng được cache (vd yêu thích 1 phim
    // ngay từ Home trước khi kịp đồng bộ xong), tự tạo 1 row mới từ placeholder được truyền vào.
    suspend fun setFavorite(episodeId: Long, isFavorite: Boolean, placeholderIfMissing: EpisodeEntity) {
        val existing = episodeDao.getEpisodeById(episodeId)
        val favoritedAt: Long
        if (isFavorite) {
            favoritedAt = System.currentTimeMillis()
        } else {
            favoritedAt = 0L
        }
        if (existing != null) {
            episodeDao.updateFavorite(episodeId, isFavorite, favoritedAt)
        } else {
            episodeDao.insertEpisode(
                placeholderIfMissing.copy(
                    isFavorite = isFavorite,
                    favoritedAt = favoritedAt
                )
            )
        }
    }
}