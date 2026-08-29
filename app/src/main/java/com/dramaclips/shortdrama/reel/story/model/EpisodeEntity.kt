package com.dramaclips.shortdrama.reel.story.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dramaclips.shortdrama.reel.story.api.LocaleTextResponse

// Bảng episode - lưu toàn bộ dữ liệu metadata của tất cả các tập của phim,
// cùng trạng thái "đã xem gần đây" và "yêu thích" của người dùng.
// Lưu toàn bộ danh sách đa ngôn ngữ (movieNames, posters) để resolve đúng ngôn ngữ khi hiển thị.
@Entity(tableName = "episodes", indices = [Index("movieId")])
data class EpisodeEntity(
    @PrimaryKey val id: Long,
    val movieId: Long,
    // Toàn bộ tên bộ phim theo từng ngôn ngữ - resolve khi đọc ra UI theo codeLang hiện tại
    val movieNames: List<LocaleTextResponse>,
    // Toàn bộ URL poster/thumbnail theo từng ngôn ngữ - resolve khi đọc ra UI theo codeLang hiện tại
    val posters: List<LocaleTextResponse>,
    val episodeNumber: Int,
    val totalEpisode: Int,
    val url: String?,
    val premium: Boolean,
    val rating: Float?,
    val viewCount: Long,
    val subtitleUrl: String?,
    // Danh sách toàn bộ phụ đề đa ngôn ngữ từ API
    val subtitles: List<LocaleTextResponse>? = null,
    // Danh sách toàn bộ hình thu nhỏ từ API
    val thumbnails: List<LocaleTextResponse>? = null,
    // Trạng thái yêu thích của tập phim này (tập 1 = trạng thái yêu thích của cả phim)
    val isFavorite: Boolean = false,
    // Thời điểm tập này được thêm vào danh sách yêu thích để sắp xếp tập mới thêm lên đầu
    val favoritedAt: Long = 0L,
    // Thời điểm tập này được tính là "đã xem" (đã phát > 10 giây). 0 = chưa từng xem đủ ngưỡng
    val lastWatchedAt: Long = 0L,
    val cachedAt: Long = System.currentTimeMillis()
)

// Resolve tên phim theo ngôn ngữ ưu tiên, fallback sang ngôn ngữ đầu tiên nếu không có
fun EpisodeEntity.resolveTitle(lang: String): String {
    val matched = movieNames.firstOrNull { it.languageCode == lang }?.value
    if (matched != null) {
        return matched
    }
    return movieNames.firstOrNull()?.value ?: ""
}

// Resolve URL poster theo ngôn ngữ ưu tiên, fallback sang ngôn ngữ đầu tiên nếu không có
fun EpisodeEntity.resolvePoster(lang: String): String {
    val matched = posters.firstOrNull { it.languageCode == lang }?.value
    if (matched != null) {
        return matched
    }
    return posters.firstOrNull()?.value ?: ""
}