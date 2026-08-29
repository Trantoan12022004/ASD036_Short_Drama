package com.dramaclips.shortdrama.reel.story.data.local.converter

import androidx.room.TypeConverter
import com.dramaclips.shortdrama.reel.story.api.LocaleTextResponse
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()

    // Chuyển đổi danh sách LocaleTextResponse sang chuỗi JSON để lưu trong Room
    @TypeConverter
    fun fromLocaleTextList(value: List<LocaleTextResponse>?): String? {
        if (value == null) {
            return null
        }
        return gson.toJson(value)
    }

    // Chuyển đổi chuỗi JSON từ Room ngược lại thành List<LocaleTextResponse>
    @TypeConverter
    fun toLocaleTextList(value: String?): List<LocaleTextResponse>? {
        if (value.isNullOrBlank()) {
            return null
        }
        val type = object : TypeToken<List<LocaleTextResponse>>() {}.type
        return gson.fromJson(value, type)
    }
}
