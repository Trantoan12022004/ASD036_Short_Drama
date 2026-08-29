package com.dramaclips.shortdrama.reel.story.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dramaclips.shortdrama.reel.story.api.LocaleTextResponse

// Bảng catalog phim đầy đủ - nguồn dữ liệu chính cho toàn bộ màn Home.
// Lưu toàn bộ danh sách đa ngôn ngữ (names, covers) từ API để resolve đúng ngôn ngữ khi hiển thị.
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: Long,
    val legacyId: String,
    // Toàn bộ tên phim theo từng ngôn ngữ - resolve khi đọc ra UI theo codeLang hiện tại
    val names: List<LocaleTextResponse>,
    // Toàn bộ URL poster theo từng ngôn ngữ - resolve khi đọc ra UI theo codeLang hiện tại
    val covers: List<LocaleTextResponse>,
    val rating: Float,
    val viewCount: Long,
    val searchCount: Long,
    val totalEpisode: Int,
    val subtitle: Boolean,
    val firstEpisodeId: Long?,
    // Cờ đánh dấu phim thuộc mục nào trên Home, được set khi đồng bộ từ từng API tương ứng
    val isTrending: Boolean = false,
    val isNewRelease: Boolean = false,
    val isSpotlight: Boolean = false,
    val isTopSearch: Boolean = false,
    // Giữ thứ tự trả về gốc của mỗi API để hiển thị đúng thứ tự trên RecyclerView
    val trendingOrder: Int = Int.MAX_VALUE,
    val newReleaseOrder: Int = Int.MAX_VALUE,
    val spotlightOrder: Int = Int.MAX_VALUE,
    val syncedAt: Long = System.currentTimeMillis()
)

// Resolve tên phim theo ngôn ngữ ưu tiên, fallback sang ngôn ngữ đầu tiên nếu không có
fun MovieEntity.resolveTitle(lang: String): String {
    val matched = names.firstOrNull { it.languageCode == lang }?.value
    if (matched != null) {
        return matched
    }
    return names.firstOrNull()?.value ?: ""
}

// Resolve URL poster theo ngôn ngữ ưu tiên, fallback sang ngôn ngữ đầu tiên nếu không có
fun MovieEntity.resolvePoster(lang: String): String {
    val matched = covers.firstOrNull { it.languageCode == lang }?.value
    if (matched != null) {
        return matched
    }
    return covers.firstOrNull()?.value ?: ""
}