package com.example.basekotlin.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Bảng catalog phim đầy đủ - nguồn dữ liệu chính cho toàn bộ màn Home
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: Long,
    val legacyId: String,
    val title: String,
    val posterUrl: String,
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