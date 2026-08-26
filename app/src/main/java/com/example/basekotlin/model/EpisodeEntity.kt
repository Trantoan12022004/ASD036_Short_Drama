package com.example.basekotlin.model
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
// Bảng episode - vừa là cache metadata tập phim (lazy load khi mở chi tiết phim / đồng bộ catalog),
// vừa lưu trạng thái "đã xem gần đây" và "yêu thích" (thay thế hoàn toàn 2 bảng watched_episodes
// và movie_cards cũ). isFavorite/lastWatchedAt là các cột "trạng thái người dùng" và LUÔN được giữ
// nguyên mỗi khi metadata được refresh lại từ API (xem LocalEpisodeRepository.upsertEpisodeMetadata).
@Entity(tableName = "episodes", indices = [Index("movieId")])
data class EpisodeEntity(
    @PrimaryKey val id: Long,
    val movieId: Long,
    val movieTitle: String,
    val posterUrl: String,
    val episodeNumber: Int,
    val totalEpisode: Int,
    val url: String?,
    val premium: Boolean,
    val rating: Float?,
    val viewCount: Long,
    val subtitleUrl: String?,
    // Trạng thái yêu thích của tập phim này (tập 1 = trạng thái yêu thích của cả phim)
    val isFavorite: Boolean = false,
    // Thời điểm tập này được tính là "đã xem" (đã phát > 10 giây). 0 = chưa từng xem đủ ngưỡng
    val lastWatchedAt: Long = 0L,
    val cachedAt: Long = System.currentTimeMillis()
)