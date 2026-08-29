package com.dramaclips.shortdrama.reel.story.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.dramaclips.shortdrama.reel.story.api.LocaleTextResponse

// Bảng thể loại phim (Category/Genre), đồng bộ từ /short-dram/categories.
// Lưu toàn bộ danh sách đa ngôn ngữ (translations) để resolve đúng ngôn ngữ khi hiển thị.
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Long,
    val slug: String,
    // Toàn bộ tên thể loại theo từng ngôn ngữ - resolve khi đọc ra UI theo codeLang hiện tại
    val translations: List<LocaleTextResponse>
)

// Resolve tên thể loại theo ngôn ngữ ưu tiên, fallback sang slug nếu không có bản dịch
fun CategoryEntity.resolveName(lang: String): String {
    val matched = translations.firstOrNull { it.languageCode == lang }?.value
    if (matched != null) {
        return matched
    }
    val firstValue = translations.firstOrNull()?.value
    if (!firstValue.isNullOrBlank()) {
        return firstValue
    }
    return slug
}