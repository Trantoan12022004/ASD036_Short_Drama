package com.example.basekotlin.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// Bảng thể loại phim (Category/Genre), đồng bộ từ /short-dram/categories
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Long,
    val slug: String,
    // Tên đã resolve theo ngôn ngữ hiện tại (codeLang) tại thời điểm đồng bộ
    val name: String
)